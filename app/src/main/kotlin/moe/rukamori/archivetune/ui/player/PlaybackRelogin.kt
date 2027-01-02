package moe.rukamori.archivetune.ui.player

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import moe.rukamori.archivetune.auth.YouTubeLoginRepository
import moe.rukamori.archivetune.constants.AccountChannelHandleKey
import moe.rukamori.archivetune.constants.AccountEmailKey
import moe.rukamori.archivetune.constants.AccountNameKey
import moe.rukamori.archivetune.constants.DataSyncIdKey
import moe.rukamori.archivetune.constants.InnerTubeCookieKey
import moe.rukamori.archivetune.constants.SavedAccountsKey
import moe.rukamori.archivetune.constants.SelectedYtmPlaylistsKey
import moe.rukamori.archivetune.constants.VisitorDataKey
import moe.rukamori.archivetune.constants.YtmSyncKey
import moe.rukamori.archivetune.innertube.YouTube
import moe.rukamori.archivetune.utils.SavedAccount
import moe.rukamori.archivetune.utils.clearWebAuthSession
import moe.rukamori.archivetune.utils.dataStore
import moe.rukamori.archivetune.utils.decodeSavedAccounts
import moe.rukamori.archivetune.utils.encodeSavedAccounts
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

/** Puts the signed-in account in the account switcher, or refreshes its copy there. */
private fun MutablePreferences.saveCurrentAccount(): SavedAccount? {
    val current = currentAccount()
    if (current.innerTubeCookie.isBlank()) return null
    val saved = decodeSavedAccounts(this[SavedAccountsKey].orEmpty())
    val index =
        saved.indexOfFirst {
            isSameAccount(it, current.innerTubeCookie, current.email, current.channelHandle)
        }
    val account = if (index < 0) current else current.copy(id = saved[index].id)
    val updated = if (index < 0) saved + account else saved.toMutableList().also { it[index] = account }
    this[SavedAccountsKey] = encodeSavedAccounts(updated)
    return account
}

/**
 * Logs out and back in with the saved account, without the login screen: the account is saved,
 * what is tied to the old session is dropped, and the saved cookie is signed in again with new
 * visitor data. The current sign-in is only replaced once that has worked, so a failed attempt
 * never leaves the user logged out.
 */
suspend fun refreshSignIn(
    context: Context,
    loginRepository: YouTubeLoginRepository,
): Boolean {
    var account: SavedAccount? = null
    context.dataStore.edit { account = it.saveCurrentAccount() }
    val saved = account ?: return false
    val visitorData = YouTube.visitorData().getOrNull() ?: return false
    clearWebAuthSession(context)
    val previousAuthState = YouTube.authState
    val result = loginRepository.switchSavedAccount(saved.copy(visitorData = visitorData))
    if (result.isFailure) YouTube.authState = previousAuthState
    return result.isSuccess
}
