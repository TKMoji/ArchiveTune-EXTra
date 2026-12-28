package moe.rukamori.archivetune.ui.player

import android.content.Context
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.constants.AccountChannelHandleKey
import moe.rukamori.archivetune.constants.AccountEmailKey
import moe.rukamori.archivetune.constants.AccountNameKey
import moe.rukamori.archivetune.constants.DataSyncIdKey
import moe.rukamori.archivetune.constants.InnerTubeCookieKey
import moe.rukamori.archivetune.constants.SavedAccountsKey
import moe.rukamori.archivetune.constants.SelectedYtmPlaylistsKey
import moe.rukamori.archivetune.constants.VisitorDataKey
import moe.rukamori.archivetune.constants.YtmSyncKey
import moe.rukamori.archivetune.utils.SavedAccount
import moe.rukamori.archivetune.utils.clearPlaybackAuthSession
import moe.rukamori.archivetune.utils.clearWebAuthSession
import moe.rukamori.archivetune.utils.dataStore
import moe.rukamori.archivetune.utils.decodeSavedAccounts
import moe.rukamori.archivetune.utils.encodeSavedAccounts
import moe.rukamori.archivetune.utils.rememberPreference
import java.util.UUID

/** True when [account] is the signed-in account, even if its cookie has since been refreshed. */
private fun isSameAccount(
    account: SavedAccount,
    cookie: String,
    email: String,
    channelHandle: String,
): Boolean =
    account.innerTubeCookie == cookie ||
        (email.isNotBlank() && account.email == email && account.channelHandle == channelHandle)

private fun Preferences.currentAccount(): SavedAccount =
    SavedAccount(
        id = UUID.randomUUID().toString(),
        name = this[AccountNameKey].orEmpty(),
        email = this[AccountEmailKey].orEmpty(),
        channelHandle = this[AccountChannelHandleKey].orEmpty(),
        innerTubeCookie = this[InnerTubeCookieKey].orEmpty(),
        visitorData = this[VisitorDataKey].orEmpty(),
        dataSyncId = this[DataSyncIdKey].orEmpty(),
        ytmSync = this[YtmSyncKey] ?: true,
        selectedYtmPlaylists = this[SelectedYtmPlaylistsKey].orEmpty(),
    )

/** Saves the signed-in account (or refreshes its saved copy), then signs it out. */
suspend fun saveAccountAndLogOut(context: Context) {
    context.dataStore.edit { preferences ->
        val current = preferences.currentAccount()
        if (current.innerTubeCookie.isNotBlank()) {
            val saved = decodeSavedAccounts(preferences[SavedAccountsKey].orEmpty())
            val index =
                saved.indexOfFirst {
                    isSameAccount(it, current.innerTubeCookie, current.email, current.channelHandle)
                }
            val updated =
                if (index < 0) {
                    saved + current
                } else {
                    saved.toMutableList().also { it[index] = current.copy(id = saved[index].id) }
                }
            preferences[SavedAccountsKey] = encodeSavedAccounts(updated)
        }
        preferences.clearPlaybackAuthSession()
    }
    clearWebAuthSession(context)
}

/** Asks before signing out, and says to save the account first when it has not been saved. */
@Composable
fun ReloginDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val (savedAccountsJson) = rememberPreference(SavedAccountsKey, "")
    val (cookie) = rememberPreference(InnerTubeCookieKey, "")
    val (email) = rememberPreference(AccountEmailKey, "")
    val (channelHandle) = rememberPreference(AccountChannelHandleKey, "")
    val isSaved =
        remember(savedAccountsJson, cookie, email, channelHandle) {
            decodeSavedAccounts(savedAccountsJson).any { isSameAccount(it, cookie, email, channelHandle) }
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isSaved) R.string.relogin_title else R.string.relogin_save_first_title))
        },
        text = {
            Text(stringResource(if (isSaved) R.string.relogin_saved_message else R.string.relogin_unsaved_message))
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(if (isSaved) R.string.relogin_confirm else R.string.relogin_save_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        },
    )
}
