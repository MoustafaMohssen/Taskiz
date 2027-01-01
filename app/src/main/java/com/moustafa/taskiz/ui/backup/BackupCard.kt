package com.moustafa.taskiz.ui.backup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moustafa.taskiz.R

/** What the last export or import did, so the card can say it in one line. */
enum class BackupMessage { EXPORTED, IMPORTED, EXPORT_FAILED, TOO_NEW, BROKEN }

/**
 * Export and import, as two buttons and one line of feedback.
 *
 * There is no cloud and no account in this app, so a file is the whole answer
 * to "what if the phone goes": the user picks where it goes with the system
 * picker, and the app never learns the path.
 */
@Composable
fun BackupCard(
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
    message: BackupMessage? = null,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.backup_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(R.string.backup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackupButton(
                    text = stringResource(R.string.backup_export),
                    primary = true,
                    onClick = onExport,
                )
                BackupButton(
                    text = stringResource(R.string.backup_import),
                    primary = false,
                    onClick = onImport,
                )
            }
            if (message != null) {
                Text(
                    text = stringResource(message.textRes()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private fun BackupMessage.textRes(): Int = when (this) {
    BackupMessage.EXPORTED -> R.string.backup_exported
    BackupMessage.IMPORTED -> R.string.backup_imported
    BackupMessage.EXPORT_FAILED -> R.string.backup_export_failed
    BackupMessage.TOO_NEW -> R.string.backup_too_new
    BackupMessage.BROKEN -> R.string.backup_broken
}

@Composable
private fun BackupButton(text: String, primary: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = if (primary) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        modifier = Modifier
            .background(
                color = if (primary) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                },
                shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    )
}
