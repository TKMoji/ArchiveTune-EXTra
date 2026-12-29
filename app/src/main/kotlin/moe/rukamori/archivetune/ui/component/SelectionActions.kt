package moe.rukamori.archivetune.ui.component

import moe.rukamori.archivetune.utils.isLocalMediaId
import moe.rukamori.archivetune.ui.utils.sendAddMissingDownloads
import moe.rukamori.archivetune.ui.utils.HeaderDownloadItem
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.LocalDownloadUtil
import moe.rukamori.archivetune.LocalDatabase
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItem
import androidx.compose.foundation.clickable
import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.ui.menu.AddToPlaylistDialog

/** Three-dot menu that starts multi-selection. */
@Composable
fun SelectionStartMenu(onStart: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, onLongClick = {}) {
            Icon(painterResource(R.drawable.more_vert), stringResource(R.string.more_options))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.select_items)) },
                leadingIcon = { Icon(painterResource(R.drawable.select_all), null) },
                onClick = {
                    expanded = false
                    onStart()
                },
            )
        }
    }
}

/** Top bar title while selecting. */
@Composable
fun SelectionTitle(selectedCount: Int) {
    Text(pluralStringResource(R.plurals.n_selected, selectedCount, selectedCount))
}

/** Close button that leaves selection mode. */
@Composable
fun SelectionCloseButton(onClose: () -> Unit) {
    IconButton(onClick = onClose, onLongClick = {}) {
        Icon(painterResource(R.drawable.close), stringResource(R.string.close))
    }
}

/** Icon buttons that act on the current selection. */
@Composable
fun SelectionActionButtons(
    selectedCount: Int,
    totalCount: Int,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onDownload: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    val allSelected = totalCount > 0 && selectedCount >= totalCount
    IconButton(onClick = if (allSelected) onDeselectAll else onSelectAll, onLongClick = {}) {
        Icon(
            painterResource(if (allSelected) R.drawable.deselect else R.drawable.select_all),
            stringResource(R.string.select_all),
        )
    }
    IconButton(onClick = onDownload, onLongClick = {}, enabled = selectedCount > 0) {
        Icon(painterResource(R.drawable.download), stringResource(R.string.download))
    }
    IconButton(onClick = onAddToPlaylist, onLongClick = {}, enabled = selectedCount > 0) {
        Icon(painterResource(R.drawable.playlist_add), stringResource(R.string.add_to_playlist))
    }
}

/** The app's usual "Add to playlist" dialog, with the same confirmation messages. */
@Composable
fun SelectionPlaylistDialog(
    isVisible: Boolean,
    onGetSong: suspend () -> List<String>,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
) {
    val context = LocalContext.current
    AddToPlaylistDialog(
        isVisible = isVisible,
        onGetSong = onGetSong,
        onDismiss = onDismiss,
        onAddComplete = { songCount, playlistNames ->
            val message =
                when {
                    songCount == 1 && playlistNames.size == 1 ->
                        context.getString(R.string.added_to_playlist, playlistNames.first())

                    songCount > 1 && playlistNames.size == 1 ->
                        context.getString(R.string.added_n_songs_to_playlist, songCount, playlistNames.first())

                    songCount == 1 -> context.getString(R.string.added_to_n_playlists, playlistNames.size)

                    else -> context.getString(R.string.added_n_songs_to_n_playlists, songCount, playlistNames.size)
                }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            onAdded()
        },
    )
}

/** "Select" row for an album or playlist menu. */
@Composable
fun SelectSongsMenuRow(onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(R.string.select_items)) },
        leadingContent = { Icon(painterResource(R.drawable.select_all), null) },
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

/** Top bar button that starts selecting songs. */
@Composable
fun SelectionStartButton(onStart: () -> Unit) {
    IconButton(onClick = onStart, onLongClick = {}) {
        Icon(painterResource(R.drawable.select_all), stringResource(R.string.select_items))
    }
}

/** Download and "Add to playlist" for the selected songs, shown in the top bar. */
@Composable
fun SelectedSongsActions(
    selected: List<MediaMetadata>,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val downloadUtil = LocalDownloadUtil.current
    var forPlaylist by remember { mutableStateOf<List<MediaMetadata>>(emptyList()) }
    var showPlaylistDialog by remember { mutableStateOf(false) }

    SelectionPlaylistDialog(
        isVisible = showPlaylistDialog,
        onGetSong = {
            withContext(Dispatchers.IO) {
                database.withTransaction { forPlaylist.forEach { insert(it) } }
            }
            forPlaylist.map { it.id }
        },
        onDismiss = { showPlaylistDialog = false },
        onAdded = onDone,
    )

    IconButton(
        onClick = {
            // Songs that are already files on the phone have nothing to download.
            sendAddMissingDownloads(
                context,
                selected.filterNot { it.id.isLocalMediaId() }.map { HeaderDownloadItem(it.id, it.title) },
                downloadUtil.downloads.value,
            )
            Toast.makeText(context, R.string.added_to_downloads, Toast.LENGTH_SHORT).show()
            onDone()
        },
        onLongClick = {},
        enabled = selected.isNotEmpty(),
    ) {
        Icon(painterResource(R.drawable.download), stringResource(R.string.download))
    }
    IconButton(
        onClick = {
            forPlaylist = selected
            showPlaylistDialog = true
        },
        onLongClick = {},
        enabled = selected.isNotEmpty(),
    ) {
        Icon(painterResource(R.drawable.playlist_add), stringResource(R.string.add_to_playlist))
    }
}
