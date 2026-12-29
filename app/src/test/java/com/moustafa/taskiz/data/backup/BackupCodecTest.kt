package com.moustafa.taskiz.data.backup

import com.moustafa.taskiz.data.local.DayEntryEntity
import com.moustafa.taskiz.data.local.SettingsEntity
import com.moustafa.taskiz.data.local.TaskCheckEntity
import com.moustafa.taskiz.data.local.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The file is the only copy of the data the user has, so the round trip is
 * tested field by field, and a file from a newer build is refused rather than
 * read half-way.
 */
class BackupCodecTest {

    private val monday: LocalDate = LocalDate.of(2026, 12, 28)

    private val snapshot = BackupSnapshot(
        tasks = listOf(
            TaskEntity(
                id = 1,
                name = "التمرين",
                iconKey = "fitness",
                colorArgb = 0xFF14606F.toInt(),
                note = "ضغط 80",
                position = 0,
                scheduleKind = "WEEKDAYS",
                weekdayMask = 0b0000011,
                timesPerWeek = 7,
                reminderMinutes = 7 * 60,
                createdAt = 100L,
                deletedAt = null,
            ),
            TaskEntity(
                id = 2,
                name = "المذاكرة",
                iconKey = "book",
                colorArgb = 0xFF6A4C93.toInt(),
                note = "",
                position = 1,
                scheduleKind = "TIMES_PER_WEEK",
                weekdayMask = 0,
                timesPerWeek = 3,
                reminderMinutes = null,
                createdAt = 200L,
                deletedAt = 300L,
            ),
        ),
        checks = listOf(
            TaskCheckEntity(taskId = 1, date = monday, doneAt = 500L),
            TaskCheckEntity(taskId = 2, date = monday.minusDays(1), doneAt = 600L),
        ),
        days = listOf(
            DayEntryEntity(date = monday, steps = 6200, note = "يوم حلو", skipped = false),
            DayEntryEntity(date = monday.minusDays(1), steps = 0, note = "", skipped = true),
        ),
        settings = SettingsEntity(stepTarget = 9000, onboarded = true),
        exportedAt = 1700L,
    )

    @Test
    fun `a snapshot survives the round trip`() {
        val read = BackupCodec.decode(BackupCodec.encode(snapshot))

        assertTrue(read is BackupRead.Ready)
        val restored = (read as BackupRead.Ready).snapshot
        assertEquals(snapshot.tasks, restored.tasks)
        assertEquals(snapshot.checks, restored.checks)
        assertEquals(snapshot.days, restored.days)
        assertEquals(snapshot.settings, restored.settings)
        assertEquals(snapshot.exportedAt, restored.exportedAt)
    }

    @Test
    fun `the file names its schema version`() {
        val json = BackupCodec.encode(snapshot)

        assertTrue(json.contains("\"schemaVersion\": ${BackupCodec.SCHEMA_VERSION}"))
    }

    @Test
    fun `a file from a newer build is refused`() {
        val json = BackupCodec.encode(snapshot)
            .replace("\"schemaVersion\": 1", "\"schemaVersion\": 99")

        val read = BackupCodec.decode(json)

        assertTrue(read is BackupRead.TooNew)
        assertEquals(99, (read as BackupRead.TooNew).fileVersion)
    }

    @Test
    fun `a file that is not ours is refused`() {
        val read = BackupCodec.decode("""{"app":"something-else","schemaVersion":1}""")

        assertEquals(BackupRead.NotOurs, read)
    }

    @Test
    fun `a damaged file is refused`() {
        assertEquals(BackupRead.Corrupt, BackupCodec.decode("not json at all"))
        assertEquals(BackupRead.Corrupt, BackupCodec.decode("""{"app":"taskiz"}"""))
    }

    @Test
    fun `an empty database still writes a valid file`() {
        val read = BackupCodec.decode(BackupCodec.encode(BackupSnapshot()))

        assertTrue(read is BackupRead.Ready)
        assertTrue((read as BackupRead.Ready).snapshot.isEmpty)
    }

    @Test
    fun `the suggested file name carries the date`() {
        assertEquals("taskiz-backup-2026-12-28.json", BackupCodec.suggestedFileName(monday))
    }
}
