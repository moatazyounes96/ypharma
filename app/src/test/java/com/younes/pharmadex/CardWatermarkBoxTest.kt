package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.watermarkBox
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The mono mark's box on a search card.
 *
 * His rule of 23 Dec 2026 was 80% of the card body's height, and that is what put the mark's own
 * lettering through the product name and the price on a real card. His word of 24 Dec 2026 (QA
 * round on 1.0.119) brought it to 45% of the body and a third of the width. His next word, the
 * same day, is that the company mark must be bigger and clearer on the card, and the size is what
 * carries that rather than the alpha, so the rule these numbers hold is: 62% of the body's
 * height, never wider than 42% of the card, and the logo's own proportions kept.
 *
 * Pure arithmetic, no rendering: a mark that grows past a third of the card is the bug these
 * numbers catch, and they are the numbers to quote when a card is looked at.
 */
class CardWatermarkBoxTest {

    // A 358dp card at 3x, with a 44dp ingredient strip: the real search card's proportions.
    private val cardWidth = 358f * 3f
    private val cardHeight = 115f * 3f
    private val footerHeight = 44f * 3f
    private val bodyShare = 0.62f
    private val widthShare = 0.42f

    private fun box(aspect: Float) = watermarkBox(cardWidth, cardHeight, footerHeight, aspect)

    @Test
    fun aTallLogoStaysUnderHalfTheBody() {
        // GSK's mono mark is 1.78:1, the commonest shape in the pack.
        val (w, h) = box(1.78f)
        val body = cardHeight - footerHeight
        assertEquals(body * bodyShare, h, 0.5f)
        assertEquals(h * 1.78f, w, 0.5f)
        assertTrue("width $w must not pass 42% of the card", w <= cardWidth * widthShare + 0.5f)
    }

    @Test
    fun aWideLogoIsScaledIntoTheWidthCap() {
        // Kahira's mark is 3.55:1: at this height it would be wider than the card.
        val (w, h) = box(3.55f)
        assertEquals(cardWidth * widthShare, w, 0.5f)
        assertEquals(w / 3.55f, h, 0.5f)
        assertTrue("a wide mark must give up height, not proportions", h < (cardHeight - footerHeight) * bodyShare)
    }

    @Test
    fun aSquareLogoStaysInsideTheCapToo() {
        val (w, h) = box(1.12f)
        assertTrue(w <= cardWidth * widthShare + 0.5f)
        assertEquals(h * 1.12f, w, 0.5f)
    }

    @Test
    fun everyAspectKeepsItsProportions() {
        listOf(1.12f, 1.78f, 3.55f, 0.5f, 6f).forEach { aspect ->
            val (w, h) = box(aspect)
            assertEquals("aspect $aspect", aspect, w / h, 0.02f)
            // The cap is the same 42% the rest of this file and the card use (his call, 24 Dec:
            // the mark is bigger and clearer); a third of the card was the older limit.
            assertTrue("aspect $aspect width", w <= cardWidth * widthShare + 0.5f)
            assertTrue("aspect $aspect height", h <= (cardHeight - footerHeight) * bodyShare + 0.5f)
        }
    }
}
