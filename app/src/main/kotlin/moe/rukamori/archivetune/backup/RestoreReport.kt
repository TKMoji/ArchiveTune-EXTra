/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.backup

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import moe.rukamori.archivetune.R
import java.io.File

/** What a restored backup said about itself. Setting names only, never their values. */
@Immutable
data class RestoreReport(
    /** Null for backups made before 16.0.3, which did not record their version. */
    val backupVersionCode: Int?,
    val backupKeys: Set<String>,
    val seen: Boolean,
) {
    val changes: List<SettingsChange>
        get() =
            SETTINGS_CHANGES.filter { change ->
                val newerThanBackup = backupVersionCode == null || backupVersionCode < change.sinceVersionCode
                newerThanBackup && (change.key == null || change.key !in backupKeys)
            }
}

@Immutable
data class SettingsChange(
    val sinceVersionCode: Int,
    val kind: Kind,
    @StringRes val title: Int,
    @StringRes val advice: Int,
    val route: String? = null,
    /** A backup that already has this setting came from a build that had it. */
    val key: String? = null,
) {
    enum class Kind { NEW, MOVED, CHANGED }
}

// Add an entry here whenever a release adds, removes, moves or changes the meaning of a setting.
// 182 = v16.0, 183 = v16.0.1, 184 = v16.0.2, 185 = v16.0.3, 186 = v16.0.4.
private val SETTINGS_CHANGES =
    listOf(
        SettingsChange(
            sinceVersionCode = 182,
            kind = SettingsChange.Kind.NEW,
            title = R.string.restore_change_block_devices,
            advice = R.string.restore_change_block_devices_advice,
            route = "settings/android_auto",
            key = "blockExternalDevices",
        ),
        SettingsChange(
            sinceVersionCode = 182,
            kind = SettingsChange.Kind.NEW,
            title = R.string.restore_change_dns,
            advice = R.string.restore_change_dns_advice,
            route = "settings/internet",
            key = "dnsFallback",
        ),
        SettingsChange(
            sinceVersionCode = 182,
            kind = SettingsChange.Kind.NEW,
            title = R.string.restore_change_top_local,
            advice = R.string.restore_change_top_local_advice,
            key = "topIncludeLocal",
        ),
        SettingsChange(
            sinceVersionCode = 184,
            kind = SettingsChange.Kind.MOVED,
            title = R.string.restore_change_swipe,
            advice = R.string.restore_change_swipe_advice,
            route = "settings/player",
        ),
        SettingsChange(
            sinceVersionCode = 185,
            kind = SettingsChange.Kind.MOVED,
            title = R.string.restore_change_listed,
            advice = R.string.restore_change_listed_advice,
        ),
        SettingsChange(
            sinceVersionCode = 185,
            kind = SettingsChange.Kind.CHANGED,
            title = R.string.restore_change_automix,
            advice = R.string.restore_change_automix_advice,
            route = "settings/player",
        ),
        SettingsChange(
            sinceVersionCode = 186,
            kind = SettingsChange.Kind.CHANGED,
            title = R.string.show_connect_in_player,
            advice = R.string.restore_change_connect_button_advice,
            route = "settings/player",
        ),
    )

/** Keeps the last restore's report across the app restart that follows a restore. */
object RestoreReportStore {
    private const val FILE_NAME = "restore_report"

    fun write(
        context: Context,
        report: RestoreReport,
    ) {
        runCatching {
            file(context).writeText(
                listOf(
                    report.backupVersionCode?.toString().orEmpty(),
                    report.seen.toString(),
                    report.backupKeys.joinToString(","),
                ).joinToString("\n"),
            )
        }
    }

    fun read(context: Context): RestoreReport? =
        runCatching {
            val lines = file(context).takeIf { it.exists() }?.readLines() ?: return null
            RestoreReport(
                backupVersionCode = lines.getOrNull(0)?.toIntOrNull(),
                seen = lines.getOrNull(1).toBoolean(),
                backupKeys = lines.getOrNull(2).orEmpty().split(',').filterTo(HashSet()) { it.isNotBlank() },
            )
        }.getOrNull()

    private fun file(context: Context) = File(context.filesDir, FILE_NAME)
}
