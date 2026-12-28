package com.younes.pharmadex.ui.screens2

/**
 * Spelling tolerance for the search box and the family suggestion strip.
 *
 * The owner's rule (28 Dec 2026): a missing, extra, swapped or transposed letter is one error, an
 * adjacent key on the Arabic keyboard is half an error, and the allowance grows with the word -
 * two errors up to seven letters, three from eight. Everything is compared on a folded form of the
 * name so that the Arabic variants a person actually types (ا/أ/إ/آ, ة/ه, ى/ي, ؤ/و, ئ/ي, with or
 * without tashkeel and the definite article) never count as errors at all.
 */
object FuzzyNames {

    /** How many errors a word of this length may carry. */
    fun allowance(word: String): Double {
        val n = word.trim().length
        return if (n <= 7) 2.0 else 3.0
    }

    /** The folded form both sides of a comparison are reduced to. */
    fun fold(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val out = StringBuilder(raw.length)
        for (ch in raw.trim().lowercase()) {
            when (ch) {
                in '\u064B'..'\u0652', '\u0670', '\u0640' -> {}          // tashkeel and tatweel
                'أ', 'إ', 'آ', 'ٱ' -> out.append('ا')
                'ة' -> out.append('ه')
                'ى' -> out.append('ي')
                'ؤ' -> out.append('و')
                'ئ' -> out.append('ي')
                else -> if (ch.isLetterOrDigit()) out.append(ch) else out.append(' ')
            }
        }
        // The definite article is not part of the name: "الباراسيتامول" and "باراسيتامول" are one.
        val words = out.toString().split(' ').filter { it.isNotEmpty() }.map { w ->
            if (w.length > 3 && w.startsWith("ال")) w.substring(2) else w
        }
        return words.joinToString(" ")
    }

    // The Arabic keyboard, one string per row. Two letters next to each other on a row are one
    // key apart, which is the typo the owner types most (ح/ج, ق/ف, ن/م).
    private val keyboardRows = listOf("ضصثقفغعهخحجد", "شسيبلاتنمكط", "ئءؤرلاىةوزظ")
    private val adjacent: Set<Long> = buildSet {
        for (row in keyboardRows) {
            for (i in 1 until row.length) {
                val a = row[i - 1].code.toLong()
                val b = row[i].code.toLong()
                add(a shl 16 or b)
                add(b shl 16 or a)
            }
        }
    }

    private fun nearKey(a: Char, b: Char): Boolean =
        adjacent.contains(a.code.toLong() shl 16 or b.code.toLong())

    /**
     * Damerau-Levenshtein over the folded words, with a transposition costing one error and an
     * adjacent keyboard key costing half. [limit] stops the walk once every cell of a row exceeds
     * it, so a search over the whole index does not pay for words that cannot match.
     */
    fun distance(a: String, b: String, limit: Double = 3.0): Double {
        if (a == b) return 0.0
        if (a.isEmpty()) return b.length.toDouble()
        if (b.isEmpty()) return a.length.toDouble()
        if (kotlin.math.abs(a.length - b.length) > limit + 1) return limit + 1
        var twoBack: DoubleArray? = null
        var previous = DoubleArray(b.length + 1) { it.toDouble() }
        var current = DoubleArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i.toDouble()
            var rowBest = current[0]
            for (j in 1..b.length) {
                val ca = a[i - 1]
                val cb = b[j - 1]
                val cost = when {
                    ca == cb -> 0.0
                    nearKey(ca, cb) -> 0.5
                    else -> 1.0
                }
                var v = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
                val back = twoBack
                if (back != null && i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                    v = minOf(v, back[j - 2] + 1)
                }
                current[j] = v
                if (v < rowBest) rowBest = v
            }
            if (rowBest > limit) return limit + 1
            twoBack = previous
            val swap = previous
            previous = current
            current = swap
        }
        return previous[b.length]
    }

    /** True when [typed] is the same name as [name] within the allowance. */
    fun matches(typed: String, name: String): Boolean {
        val t = fold(typed)
        val n = fold(name)
        if (t.isEmpty() || n.isEmpty()) return false
        return distance(t, n, allowance(t)) <= allowance(t)
    }

    /**
     * The closest names to what was typed, best first: distance, then a name that starts with the
     * typed letters, then the name with more products. Never an empty screen - when nothing is
     * inside the allowance the closest few come back anyway (owner, 28 Dec 2026).
     */
    fun suggest(
        typed: String,
        candidates: List<Pair<String, Int>>,
        take: Int = 6,
    ): List<String> {
        val t = fold(typed)
        if (t.isEmpty()) return emptyList()
        val limit = allowance(t)
        val scored = ArrayList<Scored>(candidates.size)
        for ((name, count) in candidates) {
            val n = fold(name)
            if (n.isEmpty()) continue
            if (kotlin.math.abs(n.length - t.length) > limit + 2) continue
            val d = distance(t, n, limit + 1)
            if (d > limit + 1) continue
            scored.add(Scored(d, if (n.startsWith(t)) 0 else 1, -count, name))
        }
        scored.sortWith(compareBy({ it.distance }, { it.startsWithTyped }, { it.countRank }))
        return scored.take(take).map { it.name }
    }

    private data class Scored(
        val distance: Double,
        val startsWithTyped: Int,
        val countRank: Int,
        val name: String,
    )
}
