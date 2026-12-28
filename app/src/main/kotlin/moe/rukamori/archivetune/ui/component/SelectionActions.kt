package moe.rukamori.archivetune.ui.component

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
import androidx.compose.ui.res.painterResource
import moe.rukamori.archivetune.R

/** Three-dot menu that starts, uses and ends multi-selection. */
@Composable
fun SelectionActionsMenu(
    selecting: Boolean,
    selectedCount: Int,
    onStart: () -> Unit,
    onSelectAll: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        androidx.compose.material3.IconButton(onClick = { expanded = true }) {
            Icon(painterResource(R.drawable.more_vert), contentDescription = "More options")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            @Composable
            fun entry(label: String, action: () -> Unit) {
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        expanded = false
                        action()
                    },
                )
            }
            if (selecting) {
                if (selectedCount > 0) entry("Download selected ($selectedCount)", onDownload)
                entry("Select all", onSelectAll)
                entry("Cancel selection", onCancel)
            } else {
                entry("Select", onStart)
            }
        }
    }
}
