/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.utils

import androidx.annotation.DrawableRes
import moe.rukamori.archivetune.BuildConfig
import moe.rukamori.archivetune.R

/** Status bar icon that tells the two builds apart: a flame for Moe, a water drop for Nya. */
@get:DrawableRes
internal val notificationSmallIcon: Int
    get() = if (BuildConfig.APPLICATION_ID.startsWith("nya.")) R.drawable.small_icon_water else R.drawable.small_icon_fire
