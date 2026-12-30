package com.moustafa.taskiz.data.backup

import com.moustafa.taskiz.data.local.DayEntryEntity
import com.moustafa.taskiz.data.local.SettingsEntity
import com.moustafa.taskiz.data.local.TaskCheckEntity
import com.moustafa.taskiz.data.local.TaskEntity
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Everything the app owns, in the shape the database holds it. */
data class BackupSnapshot(
    val tasks: List<TaskEntity> = emptyList(),
    val checks: List<TaskCheckEntity> = emptyList(),
    val days: List<DayEntryEntity> = emptyList(),
    val settings: SettingsEntity = SettingsEntity(),
    val exportedAt: Long = 0L,
) {
    val isEmpty: Boolean get() = tasks.isEmpty() && checks.isEmpty() && days.isEmpty()
}

/** What reading a file back produced. */
sealed interface BackupRead {

    /** A file this build understands. */
    data class Ready(val snapshot: BackupSnapshot, val version: Int) : BackupRead

    /** A file from a newer build. Refused instead of half-understood. */
    data class TooNew(val fileVersion: Int) : BackupRead

    /** Not a Taskiz backup at all. */
    data object NotOurs : BackupRead

    /** Ours, but damaged. */
    data object Corrupt : BackupRead
}

/**
 * The backup file: plain JSON, one object, no cloud and no account.
 *
 * The schema version is written first and checked first. A file from a newer
 * build is refused rather than read half-way, because a newer file can carry
 * fields this build does not know about, and importing it would silently drop
 * them. Older files are read as they are; there is only version 1 so far.
 */
object BackupCodec {

    const val SCHEMA_VERSION: Int = 1

    /** The name the system picker suggests for a new export. */
    fun suggestedFileName(today: LocalDate): String = "taskiz-backup-$today.json"

    private const val KEY_APP = "app"
    private const val KEY_VERSION = "schemaVersion"
    private const val KEY_EXPORTED_AT = "exportedAt"
    private const val KEY_TASKS = "tasks"
    private const val KEY_CHECKS = "checks"
    private const val KEY_DAYS = "days"
    private const val KEY_SETTINGS = "settings"
    private const val APP_VALUE = "taskiz"

    fun encode(snapshot: BackupSnapshot): String {
        val root = JSONObject()
        root.put(KEY_APP, APP_VALUE)
        root.put(KEY_VERSION, SCHEMA_VERSION)
        root.put(KEY_EXPORTED_AT, snapshot.exportedAt)

        val tasks = JSONArray()
        snapshot.tasks.forEach { task ->
            tasks.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("name", task.name)
                    put("iconKey", task.iconKey)
                    put("colorArgb", task.colorArgb)
                    put("note", task.note)
                    put("position", task.position)
                    put("scheduleKind", task.scheduleKind)
                    put("weekdayMask", task.weekdayMask)
                    put("timesPerWeek", task.timesPerWeek)
                    put("reminderMinutes", task.reminderMinutes ?: JSONObject.NULL)
                    put("createdAt", task.createdAt)
                    put("deletedAt", task.deletedAt ?: JSONObject.NULL)
                },
            )
        }
        root.put(KEY_TASKS, tasks)

        val checks = JSONArray()
        snapshot.checks.forEach { check ->
            checks.put(
                JSONObject().apply {
                    put("taskId", check.taskId)
                    put("date", check.date.toEpochDay())
                    put("doneAt", check.doneAt)
                },
            )
        }
        root.put(KEY_CHECKS, checks)

        val days = JSONArray()
        snapshot.days.forEach { day ->
            days.put(
                JSONObject().apply {
                    put("date", day.date.toEpochDay())
                    put("steps", day.steps)
                    put("note", day.note)
                    put("skipped", day.skipped)
                },
            )
        }
        root.put(KEY_DAYS, days)

        root.put(
            KEY_SETTINGS,
            JSONObject().apply {
                put("stepTarget", snapshot.settings.stepTarget)
                put("onboarded", snapshot.settings.onboarded)
            },
        )

        return root.toString(2)
    }

    fun decode(text: String): BackupRead {
        val root = try {
            JSONObject(text)
        } catch (error: Exception) {
            return BackupRead.Corrupt
        }

        if (root.optString(KEY_APP) != APP_VALUE) return BackupRead.NotOurs
        if (!root.has(KEY_VERSION)) return BackupRead.Corrupt

        val version = root.optInt(KEY_VERSION, -1)
        if (version <= 0) return BackupRead.Corrupt
        if (version > SCHEMA_VERSION) return BackupRead.TooNew(version)

        return try {
            BackupRead.Ready(
                snapshot = BackupSnapshot(
                    tasks = root.optJSONArray(KEY_TASKS).mapItems { readTask(it) },
                    checks = root.optJSONArray(KEY_CHECKS).mapItems { readCheck(it) },
                    days = root.optJSONArray(KEY_DAYS).mapItems { readDay(it) },
                    settings = root.optJSONObject(KEY_SETTINGS)?.let { readSettings(it) }
                        ?: SettingsEntity(),
                    exportedAt = root.optLong(KEY_EXPORTED_AT, 0L),
                ),
                version = version,
            )
        } catch (error: Exception) {
            BackupRead.Corrupt
        }
    }

    private fun readTask(json: JSONObject): TaskEntity = TaskEntity(
        id = json.getLong("id"),
        name = json.getString("name"),
        iconKey = json.optString("iconKey", "star"),
        colorArgb = json.optInt("colorArgb", 0xFF14606F.toInt()),
        note = json.optString("note"),
        position = json.optInt("position", 0),
        scheduleKind = json.optString("scheduleKind", "DAILY"),
        weekdayMask = json.optInt("weekdayMask", 0),
        timesPerWeek = json.optInt("timesPerWeek", 7),
        reminderMinutes = if (json.isNull("reminderMinutes")) null else json.optInt("reminderMinutes"),
        createdAt = json.optLong("createdAt", 0L),
        deletedAt = if (json.isNull("deletedAt")) null else json.optLong("deletedAt"),
    )

    private fun readCheck(json: JSONObject): TaskCheckEntity = TaskCheckEntity(
        taskId = json.getLong("taskId"),
        date = LocalDate.ofEpochDay(json.getLong("date")),
        doneAt = json.optLong("doneAt", 0L),
    )

    private fun readDay(json: JSONObject): DayEntryEntity = DayEntryEntity(
        date = LocalDate.ofEpochDay(json.getLong("date")),
        steps = json.optInt("steps", 0),
        note = json.optString("note"),
        skipped = json.optBoolean("skipped", false),
    )

    private fun readSettings(json: JSONObject): SettingsEntity = SettingsEntity(
        id = SettingsEntity.SINGLETON_ID,
        stepTarget = json.optInt("stepTarget", 8000),
        onboarded = json.optBoolean("onboarded", true),
    )

    /** A missing array is an empty one: a file with no checks is still a file. */
    private fun <T> JSONArray?.mapItems(read: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val items = ArrayList<T>(length())
        for (index in 0 until length()) {
            items += read(getJSONObject(index))
        }
        return items
    }
}
