/*
 * ArchiveTune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rukamori.archivetune.innertube.utils

/** A YouTube or YouTube Music link that points at a channel. */
sealed interface ChannelLink {
    /** The link already carries the channel id. */
    data class Id(
        val channelId: String,
    ) : ChannelLink

    /** A handle or custom address that YouTube has to translate into a channel id. */
    data class Address(
        val url: String,
    ) : ChannelLink

    companion object {
        private val Hosts = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com")
        private val ChannelId = Regex("UC[0-9A-Za-z_-]{22}")

        /** Returns null unless [text] is one channel link and nothing else. */
        fun parse(text: String): ChannelLink? {
            val trimmed = text.trim()
            if (trimmed.isEmpty() || trimmed.any(Char::isWhitespace)) return null

            val withoutScheme = trimmed.substringAfter("://", trimmed)
            val host = withoutScheme.substringBefore('/').substringBefore('?').lowercase()
            if (host !in Hosts) return null

            val segments =
                withoutScheme
                    .substringAfter('/', "")
                    .substringBefore('?')
                    .substringBefore('#')
                    .split('/')
                    .filter(String::isNotEmpty)
            val first = segments.firstOrNull() ?: return null
            val second = segments.getOrNull(1)

            return when {
                first == "channel" || first == "browse" -> second?.takeIf { ChannelId.matches(it) }?.let(::Id)
                first.startsWith("@") && first.length > 1 -> Address("https://www.youtube.com/$first")
                first.startsWith("%40") && first.length > 3 -> Address("https://www.youtube.com/$first")
                (first == "c" || first == "user") && second != null -> Address("https://www.youtube.com/$first/$second")
                else -> null
            }
        }
    }
}
