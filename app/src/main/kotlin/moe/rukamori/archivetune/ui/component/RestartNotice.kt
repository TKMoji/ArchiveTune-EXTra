package moe.rukamori.archivetune.ui.component

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
    // A floating card, like the groups on the settings screens.
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier =
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom))
                .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.replay),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.weight(1f)) {
                RestartNotice.pending.keys.forEach { nameRes ->
                    Text(
                        text = stringResource(R.string.setting_needs_restart, stringResource(nameRes)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            FilledTonalButton(onClick = { context.restartApp() }) {
                Text(stringResource(R.string.restart_app))
            }
        }
    }
}
