/*
 * ArchiveTune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rukamori.archivetune.innertube.pages

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import moe.rukamori.archivetune.innertube.models.ArtistItem

data class ChannelSummary(
    val id: String,
    val title: String,
    val thumbnail: String?,
    val details: String? = null,
) {
    fun toArtistItem() =
        ArtistItem(
            id = id,
            title = title,
            thumbnail = thumbnail,
            channelId = id,
            shuffleEndpoint = null,
            radioEndpoint = null,
            subscriberCountText = details,
        )
}

/**
 * Reads the parts of regular (not Music) YouTube responses that describe channels. The responses
 * are walked by key name so that changes to the surrounding layout do not break them.
 */
object ChannelPages {
    fun searchResults(root: JsonElement): List<ChannelSummary> =
        buildList {
            root.forEachObjectNamed("channelRenderer") { renderer ->
                val id = renderer.string("channelId") ?: return@forEachObjectNamed
                val title = renderer["title"]?.text() ?: return@forEachObjectNamed
                val details =
                    listOfNotNull(renderer["subscriberCountText"]?.text(), renderer["videoCountText"]?.text())
                        .distinct()
                        .joinToString(" • ")
                        .takeIf(String::isNotEmpty)
                add(
                    ChannelSummary(
                        id = id,
                        title = title,
                        thumbnail = renderer["thumbnail"]?.largestImage(),
                        details = details,
                    ),
                )
            }
        }.distinctBy { it.id }

    fun metadata(
        root: JsonElement,
        channelId: String,
    ): ChannelSummary? {
        var summary: ChannelSummary? = null
        root.forEachObjectNamed("channelMetadataRenderer") { renderer ->
            val title = renderer.string("title") ?: return@forEachObjectNamed
            if (summary == null) {
                summary = ChannelSummary(id = channelId, title = title, thumbnail = renderer["avatar"]?.largestImage())
            }
        }
        return summary
    }

    /** Channel id in an answer to a "what does this address point to" request. */
    fun resolvedChannelId(root: JsonElement): String? =
        (root.child("endpoint")?.child("browseEndpoint") as? JsonObject)
            ?.string("browseId")
            ?.takeIf { it.startsWith("UC") }

    /** Set when YouTube answers with another address that has to be resolved in turn. */
    fun redirectUrl(root: JsonElement): String? =
        (root.child("endpoint")?.child("urlEndpoint") as? JsonObject)?.string("url")

    private fun JsonElement.child(name: String): JsonElement? = (this as? JsonObject)?.get(name)

    private fun JsonObject.string(name: String): String? =
        (this[name] as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)

    private fun JsonElement.forEachObjectNamed(
        name: String,
        action: (JsonObject) -> Unit,
    ) {
        when (this) {
            is JsonObject ->
                forEach { (key, value) ->
                    if (key == name && value is JsonObject) action(value) else value.forEachObjectNamed(name, action)
                }
            is JsonArray -> forEach { it.forEachObjectNamed(name, action) }
            else -> Unit
        }
    }

    private fun JsonElement.text(): String? {
        val node = this as? JsonObject ?: return null
        val plain = node.string("simpleText")
        val runs =
            (node["runs"] as? JsonArray)
                ?.mapNotNull { (it as? JsonObject)?.get("text") as? JsonPrimitive }
                ?.joinToString("") { it.content }
        return (plain ?: runs)?.takeIf(String::isNotBlank)
    }

    private fun JsonElement.largestImage(): String? {
        val images = (this as? JsonObject)?.get("thumbnails") as? JsonArray ?: return null
        val url =
            images
                .filterIsInstance<JsonObject>()
                .maxByOrNull { it.string("width")?.toIntOrNull() ?: 0 }
                ?.string("url")
                ?: return null
        return if (url.startsWith("//")) "https:$url" else url
    }
}
