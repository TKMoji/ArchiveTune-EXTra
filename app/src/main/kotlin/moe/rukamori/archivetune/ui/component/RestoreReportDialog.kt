/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.backup.RestoreReport
import moe.rukamori.archivetune.backup.SettingsChange

/** Tells the person what differs between the backup they restored and this version. */
@Composable
fun RestoreReportDialog(
    report: RestoreReport,
    onDismiss: () -> Unit,
    onOpen: (route: String) -> Unit,
) {
    val changes = report.changes
    DefaultDialog(
        onDismiss = onDismiss,
        icon = { Icon(painterResource(R.drawable.restore), null) },
        title = { Text(stringResource(R.string.restore_report_title)) },
        horizontalAlignment = Alignment.Start,
        contentScrollable = true,
        constrainContentHeight = true,
        buttons = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.restore_report_nothing_removed),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (report.backupVersionCode == null && changes.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.restore_report_unknown_version),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ChangeList(changes, onOpen)
            ReportHeading(stringResource(R.string.restore_report_check))
            Text(
                text = stringResource(R.string.restore_report_check_items),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Shown once after an update that changed settings the person has turned on. */
@Composable
fun UpdateNoticeDialog(
    changes: List<SettingsChange>,
    onDismiss: () -> Unit,
    onOpen: (route: String) -> Unit,
) {
    DefaultDialog(
        onDismiss = onDismiss,
        icon = { Icon(painterResource(R.drawable.update), null) },
        title = { Text(stringResource(R.string.update_notice_title)) },
        horizontalAlignment = Alignment.Start,
        contentScrollable = true,
        constrainContentHeight = true,
        buttons = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) }
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.update_notice_intro),
                style = MaterialTheme.typography.bodyMedium,
            )
            ChangeList(changes, onOpen)
        }
    }
}

@Composable
private fun ChangeList(
    changes: List<SettingsChange>,
    onOpen: (route: String) -> Unit,
) {
    SettingsChange.Kind.entries.forEach { kind ->
        val ofKind = changes.filter { it.kind == kind }
        if (ofKind.isNotEmpty()) {
            ReportHeading(
                stringResource(
                    when (kind) {
                        SettingsChange.Kind.REMOVED -> R.string.restore_report_removed
                        SettingsChange.Kind.NEW -> R.string.restore_report_new
                        SettingsChange.Kind.MOVED -> R.string.restore_report_moved
                        SettingsChange.Kind.CHANGED -> R.string.restore_report_changed
                    },
                ),
            )
            ofKind.forEach { change ->
                Column {
                    Text(stringResource(change.title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(change.advice),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    change.route?.let { route ->
                        TextButton(onClick = { onOpen(route) }) {
                            Text(stringResource(R.string.restore_report_open))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
    )
}
