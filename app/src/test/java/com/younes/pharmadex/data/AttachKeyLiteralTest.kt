package com.younes.pharmadex.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * The ATTACH ... KEY literal, which is the one place a raw key meets SQL as text.
 *
 * The raw key form is `x'<64 hex>'`. Inside a single-quoted SQL literal its own quotes have to be
 * doubled, or the statement ends early and the copy fails with a syntax error that reads, from the
 * outside, exactly like "the encrypted copy did not prove itself" (work order item 1, 23 Dec 2026).
 */
class AttachKeyLiteralTest {

    @Test
    fun aRawKeyIsQuotedSoTheStatementStaysOneLiteral() {
        val key = "x'" + "45dcdb8d65ffedab92cae824a64ddc93fbc297889b31728c1207fafff7e75e4d" + "'"
        assertEquals(
            "KEY 'x''45dcdb8d65ffedab92cae824a64ddc93fbc297889b31728c1207fafff7e75e4d'''",
            DeviceDb.attachKeyLiteral(key),
        )
    }

    @Test
    fun aPassphraseWithNoQuotesIsUnchanged() {
        assertEquals("KEY 'abcdef0123456789'", DeviceDb.attachKeyLiteral("abcdef0123456789"))
    }

    @Test
    fun theLiteralNeverContainsAnUnescapedQuote() {
        val literal = DeviceDb.attachKeyLiteral("x'deadbeef'")
        val body = literal.removePrefix("KEY '").removeSuffix("'")
        var i = 0
        while (i < body.length) {
            if (body[i] == '\'') {
                assertFalse("a quote inside the literal must be doubled", i + 1 >= body.length || body[i + 1] != '\'')
                i++
            }
            i++
        }
    }
}
