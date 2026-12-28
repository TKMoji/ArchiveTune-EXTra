/*
 * ArchiveTune (2026)
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rukamori.archivetune.innertube.utils

import java.text.Normalizer
import java.util.Locale

/**
 * Judges how closely a search result matches what was typed, so that clear matches can be shown
 * first. Results that do not clearly match keep the order YouTube returned them in.
 */
object SearchRelevance {
    const val NONE = 0
    const val STRONG = 2
    const val EXACT = 3

    private val LatinMarks = Regex("[\\u0300-\\u036f]+")
    private val Separators = Regex("[^\\p{L}\\p{M}\\p{N}]+")

    private fun words(text: String): List<String> =
        Normalizer
            .normalize(text, Normalizer.Form.NFKD)
            .replace(LatinMarks, "")
            .lowercase(Locale.ROOT)
            .split(Separators)
            .filter(String::isNotEmpty)

    /** Lower-case letters and digits only, for comparing names. */
    fun key(text: String): String = words(text).joinToString("")

    /**
     * @param title name of the song, video, album, artist or channel
     * @param people artists or uploader attached to it
     */
    fun score(
        query: String,
        title: String,
        people: List<String> = emptyList(),
    ): Int {
        val queryWords = words(query)
        if (queryWords.isEmpty()) return NONE
        val queryKey = queryWords.joinToString("")

        val names = listOf(title) + people
        val keys = names.map(::key)
        if (keys.any { it == queryKey }) return EXACT

        val phrase = queryWords.joinToString(" ", prefix = " ", postfix = " ")
        if (names.any { words(it).joinToString(" ", prefix = " ", postfix = " ").contains(phrase) }) return STRONG

        // "twosetviolin" should find "TwoSet Violin"; scripts without spaces need the same.
        val spaceless = queryKey.length >= 6 || queryKey.any { it.code >= 0x2E80 }
        if (spaceless && keys.any { it.contains(queryKey) }) return STRONG

        val nameWords = names.flatMap(::words).toSet()
        val everyWordFound =
            queryWords.withIndex().all { (index, word) ->
                word in nameWords || (index == queryWords.lastIndex && word.length >= 3 && nameWords.any { it.startsWith(word) })
            }
        return if (everyWordFound) STRONG else NONE
    }

    /** Moves clear matches to the front, best first. Everything else stays in its original order. */
    fun <T> promote(
        items: List<T>,
        score: (T) -> Int,
    ): List<T> = items.sortedByDescending { item -> score(item).takeIf { it >= STRONG } ?: NONE }
}
