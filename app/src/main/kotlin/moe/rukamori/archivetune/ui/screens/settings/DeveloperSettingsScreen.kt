/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.screens.settings

import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import moe.rukamori.archivetune.BuildConfig
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import android.os.Process
import android.os.Build
import android.content.Intent
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.ui.component.IconButton
import moe.rukamori.archivetune.ui.component.PreferenceEntry
import moe.rukamori.archivetune.ui.component.PreferenceGroup
import moe.rukamori.archivetune.ui.utils.backToMain

/**
 * Developer submenu under System settings housing advanced diagnostics
 * (`DebugSettings`) and live `LogcatScreen` tools removed from root Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_developer_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .padding(top = innerPadding.calculateTopPadding())
                    .windowInsetsPadding(
                        LocalPlayerAwareWindowInsets.current.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                        ),
                    ).verticalScroll(rememberScrollState())
                    .padding(bottom = SettingsDimensions.ScreenBottomPadding),
        ) {
            PreferenceGroup(title = stringResource(R.string.settings_developer_title)) {
                item {
                    PreferenceEntry(
                        title = { Text("Share diagnostics") },
                        description = "App, device and recent log details. Check it for private data before sharing.",
                        icon = { Icon(painterResource(R.drawable.bug_report), null) },
                        onClick = { scope.launch { shareDiagnostics(context) } },
                    )
                }
                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.settings_developer_options_title)) },
                        description = stringResource(R.string.settings_developer_options_subtitle),
                        icon = { Icon(painterResource(R.drawable.bug_report), null) },
                        onClick = { navController.navigate(SettingsRepackTaxonomy.DEBUG_SETTINGS_ROUTE) },
                    )
                }
                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.debug_logs)) },
                        description = stringResource(R.string.view_debug_logs_description),
                        icon = { Icon(painterResource(R.drawable.solar_code), null) },
                        onClick = { navController.navigate(SettingsRepackTaxonomy.LOGCAT_ROUTE) },
                    )
                }
            }
        }
    }
}

private suspend fun shareDiagnostics(context: Context) {
    val report =
        withContext(Dispatchers.IO) {
            val log =
                runCatching {
                    ProcessBuilder("logcat", "-d", "-t", "600", "--pid=${Process.myPid()}")
                        .redirectErrorStream(true)
                        .start()
                        .inputStream
                        .bufferedReader()
                        .use { it.readText() }
                }.getOrElse { "Could not read the log: ${it.message}" }
            val safeLog =
                log
                    .replace(Regex("(https?://[^\\s?]+)\\?\\S+"), "$1?[removed]")
                    .replace(Regex("(?i)(authorization|cookie|token|sapisid|api[_-]?key)(\\s*[:=]\\s*).+"), "$1$2[removed]")
            buildString {
                appendLine("App: ${BuildConfig.APPLICATION_ID} ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                appendLine("Build: ${BuildConfig.BUILD_TYPE}, ${BuildConfig.ARCHITECTURE}")
                appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                appendLine()
                append(safeLog.takeLast(80_000))
            }
        }
    val intent =
        Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "ArchiveTune diagnostics")
            .putExtra(Intent.EXTRA_TEXT, report)
    context.startActivity(Intent.createChooser(intent, "Share diagnostics"))
}
