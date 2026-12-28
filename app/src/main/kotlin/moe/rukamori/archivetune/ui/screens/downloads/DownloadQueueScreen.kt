@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package moe.rukamori.archivetune.ui.screens.downloads

import androidx.compose.material3.ExperimentalMaterial3Api
import moe.rukamori.archivetune.ui.utils.backToMain
import moe.rukamori.archivetune.ui.component.IconButton as AppIconButton
import moe.rukamori.archivetune.ui.component.EmptyPlaceholder
import moe.rukamori.archivetune.constants.DownloadSourceConfig
import moe.rukamori.archivetune.LocalDatabase
import coil3.compose.AsyncImage
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.remember
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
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
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.download_queue), fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    AppIconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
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
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface,
                    ),
            )
        },
    ) { padding ->
        if (sections.isEmpty()) {
            EmptyPlaceholder(
                icon = R.drawable.download,
                text = stringResource(R.string.download_queue_empty),
                modifier = Modifier.padding(padding),
            )
        } else {
            val playerPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                contentPadding =
                    PaddingValues(
                        start = 16.dp,
                        top = padding.calculateTopPadding() + 8.dp,
                        end = 16.dp,
                        bottom = playerPadding.calculateBottomPadding() + 24.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { (title, entries) ->
                    item(key = title) {
                        Text(
                            text = stringResource(title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp).padding(top = 8.dp),
                        )
                    }
                    items(entries, key = { it.request.id }) { download ->
                        DownloadQueueItem(
                            download = download,
                            onRemove = { remove(download) },
                            modifier = Modifier.fillMaxWidth().widthIn(max = 840.dp).animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadQueueItem(
    download: Download,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val database = LocalDatabase.current
    val songId = DownloadSourceConfig.downloadIdToSongId(download.request.id)
    val songFlow = remember(songId) { database.song(songId) }
    val song by songFlow.collectAsStateWithLifecycle(initialValue = null)
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text =
                        song?.song?.title
                            ?: Util.fromUtf8Bytes(download.request.data).ifBlank { download.request.id },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    song?.artists?.joinToString { it.name }?.takeIf { it.isNotBlank() }?.let { artists ->
                        Text(text = artists, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    when (download.state) {
                        Download.STATE_DOWNLOADING -> {
                            val percent = download.percentDownloaded
                            if (percent >= 0f) {
                                Text(
                                    text = stringResource(R.string.download_progress_percent, percent.toInt()),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                LinearWavyProgressIndicator(
                                    progress = { percent / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearWavyProgressIndicator(Modifier.fillMaxWidth())
                            }
                        }

                        Download.STATE_FAILED ->
                            Text(
                                text = stringResource(R.string.download_failed_state),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                    }
                }
            },
            leadingContent = {
                AsyncImage(
                    model = song?.song?.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(R.drawable.music_note),
                    error = painterResource(R.drawable.music_note),
                    modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.medium),
                )
            },
            trailingContent = {
                FilledTonalIconButton(onClick = onRemove) {
                    Icon(painterResource(R.drawable.close), stringResource(android.R.string.cancel))
                }
            },
            colors = ListItemDefaults.colors(containerColor = containerColor),
        )
    }
}
