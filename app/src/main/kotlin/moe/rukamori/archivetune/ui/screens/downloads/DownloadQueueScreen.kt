@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package moe.rukamori.archivetune.ui.screens.downloads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import moe.rukamori.archivetune.LocalDownloadUtil
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.playback.ExoDownloadService

@Composable
fun DownloadQueueScreen(navController: NavController) {
    val context = LocalContext.current
    val downloads by LocalDownloadUtil.current.downloads.collectAsStateWithLifecycle()
    val queue = downloads.values.sortedBy { it.startTimeMs }
    val sections = listOf(
        R.string.download_queue_downloading to
            queue.filter { it.state == Download.STATE_DOWNLOADING || it.state == Download.STATE_RESTARTING },
        R.string.download_queue_waiting to
            queue.filter { it.state == Download.STATE_QUEUED || it.state == Download.STATE_STOPPED },
        R.string.download_queue_failed to queue.filter { it.state == Download.STATE_FAILED },
    ).filter { it.second.isNotEmpty() }
    val remove = { download: Download ->
        DownloadService.sendRemoveDownload(context, ExoDownloadService::class.java, download.request.id, false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.download_queue)) },
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(painterResource(R.drawable.arrow_back), stringResource(R.string.back_button_desc))
                    }
                },
                actions = {
                    if (sections.isNotEmpty()) {
                        TextButton(onClick = { sections.forEach { it.second.forEach(remove) } }) {
                            Text(stringResource(R.string.download_queue_cancel_all))
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (sections.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.download_queue_empty))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = LocalPlayerAwareWindowInsets.current
                    .asPaddingValues().let { insets ->
                        androidx.compose.foundation.layout.PaddingValues(bottom = insets.calculateBottomPadding())
                    },
            ) {
                sections.forEach { (title, entries) ->
                    item(key = title) {
                        Text(
                            text = stringResource(title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(entries, key = { it.request.id }) { download ->
                        ListItem(
                            headlineContent = {
                                Text(Util.fromUtf8Bytes(download.request.data).ifBlank { download.request.id })
                            },
                            supportingContent = {
                                if (download.state == Download.STATE_DOWNLOADING) {
                                    val percent = download.percentDownloaded
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (percent >= 0f) {
                                            Text("${percent.toInt()}%")
                                            LinearProgressIndicator(
                                                progress = { percent / 100f },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else {
                                            LinearProgressIndicator(Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            },
                            trailingContent = {
                                IconButton(onClick = { remove(download) }) {
                                    Icon(painterResource(R.drawable.close), stringResource(android.R.string.cancel))
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
