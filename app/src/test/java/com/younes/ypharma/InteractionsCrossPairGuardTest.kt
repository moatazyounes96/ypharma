package com.younes.ypharma

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guard for the cross-medicine interaction card.
 *
 * A pharmacist adds a second medicine to see how it interacts with the first. The database answers
 * those pairs in their own array (`pairs` on the selection answer); the per-product arrays only ever
 * hold the pairs inside one product. On 10 Dec the card was rewritten to read the per-product arrays
 * only, so a pair between two different medicines — Metronidazol and Mebendazol, moderate, in DDInter
 * 2.0 — stopped being drawn and the screen went on to say no interaction was recorded. Nothing failed:
 * the screen compiled, the lookup returned the pair, and the tests only ever exercised one product.
 *
 * This reads the screen's source and fails if the selection's own pair array is not one of the sources
 * the cross card is built from.
 */
class InteractionsCrossPairGuardTest {

    private val screen = File("src/main/java/com/younes/ypharma/ui/screens2/InteractionsScreen.kt")

    @Test
    fun theCrossCardReadsTheSelectionPairs() {
        assertTrue("InteractionsScreen.kt not found at ${screen.absolutePath}", screen.exists())
        val source = screen.readText()

        assertTrue(
            "the cross-medicine card no longer reads the selection's own pairs (sel.data.pairs). " +
                "Per-product pairs only hold the pairs inside one product, so a pair between two " +
                "selected medicines would never be drawn.",
            source.contains("sel.data.pairs")
        )

        // The empty card must not be reachable while the selection reported pairs: both sources have
        // to feed the same "any pair at all" flag.
        val emptyCardIndex = source.indexOf("لا يوجد تداخل مسجّل")
        assertTrue("the empty-state card is gone; update this guard", emptyCardIndex > 0)
        val beforeEmptyCard = source.substring(0, emptyCardIndex)
        val pairsRead = beforeEmptyCard.indexOf("sel.data.pairs")
        val flagSet = beforeEmptyCard.indexOf("anyPairAtAll = true")
        assertTrue(
            "the selection's pairs are read after the empty-state card is decided, so the screen can " +
                "still say no interaction was recorded while the answer holds one",
            pairsRead in 1 until flagSet
        )
    }
}
