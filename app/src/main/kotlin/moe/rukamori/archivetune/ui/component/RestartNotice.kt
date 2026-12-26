package moe.rukamori.archivetune.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import moe.rukamori.archivetune.LocalPlayerAwareWindowInsets
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.storage.restartApp

/** Settings that were changed since the app started and only apply after a restart. */
object RestartNotice {
    private val startValues = mutableMapOf<Int, Any>()
    val pending = mutableStateMapOf<Int, Boolean>()

    fun onChanged(nameRes: Int, oldValue: Any, newValue: Any) {
        val start = startValues.getOrPut(nameRes) { oldValue }
        if (start == newValue) pending.remove(nameRes) else pending[nameRes] = true
    }
}

@Composable
fun RestartNoticeBar() {
    if (RestartNotice.pending.isEmpty()) return
    val context = LocalContext.current
    Surface(color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                RestartNotice.pending.keys.forEach { nameRes ->
                    Text(stringResource(R.string.setting_needs_restart, stringResource(nameRes)))
                }
            }
            TextButton(onClick = { context.restartApp() }) {
                Text(stringResource(R.string.restart_app))
            }
        }
    }
}
