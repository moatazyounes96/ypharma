package com.younes.pharmadex

import com.younes.pharmadex.data.OfflineBundle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * His IMG_2662: the interactions picker said "No matches for para" while the catalogue held
 * paracetamol. A search tier that throws leaves zero rows, and zero rows was drawn as "nothing
 * matched" - a statement about the catalogue that nobody made. A broken read must read as unknown.
 */
class SearchUnreadableTest {

    @Test
    fun aFailedTierWithNoRowsIsUnknownNotEmpty() {
        assertTrue(OfflineBundle.searchIsUnreadable(rowCount = 0, failedTiers = 1))
        assertTrue(OfflineBundle.searchIsUnreadable(rowCount = 0, failedTiers = 5))
    }

    @Test
    fun aQueryThatRanAndFoundNothingIsStillAnAnswer() {
        assertFalse(OfflineBundle.searchIsUnreadable(rowCount = 0, failedTiers = 0))
    }

    @Test
    fun rowsFromAGoodTierAreAnAnswerEvenIfAnotherTierFailed() {
        assertFalse(OfflineBundle.searchIsUnreadable(rowCount = 12, failedTiers = 2))
    }
}
