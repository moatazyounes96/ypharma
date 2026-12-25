package com.younes.pharmadex

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CompanyLogoStore
import com.younes.pharmadex.ui.screens2.resolveMakerLogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The two rules the manufacturer logo depends on: which catalogue name reaches which key in the
 * logo table, and that the card draws from that table and from nothing else.
 *
 * His rule, 19 Dec 2026: every logo in every screen is a row in the logos pack. There is no hosted
 * URL and no bundled artwork left to fall back to, so "no row" has to mean "no logo" and this test
 * holds that.
 */
@RunWith(AndroidJUnit4::class)
class CompanyLogoPickTest {

    private fun px(color: Int): Bitmap =
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).also { it.eraseColor(color) }

    /** The keys the logos pack carries; the values only keep the map shaped like the old table. */
    private val table = mapOf(
        "kahira" to "Kahira",
        "القاهرة للأدوية" to "Kahira (ar)",
        "delta" to "Delta",
        "delta pharma" to "Delta Pharma",
        "abc" to "ABC",
    )
    private val keys = table.keys

    @Test fun exactKeyWins() {
        assertEquals("delta", CompanyLogoStore.pickLogoKey(keys, "Delta"))
    }

    @Test fun longLegalNameReachesTheShortKey() {
        assertEquals(
            "kahira",
            CompanyLogoStore.pickLogoKey(keys, "Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt"),
        )
    }

    @Test fun arabicLegalNameReachesItsKey() {
        assertEquals("القاهرة للأدوية", CompanyLogoStore.pickLogoKey(keys, "القاهرة للأدوية والصناعات الكيماوية"))
    }

    @Test fun theLongestPrefixWins() {
        assertEquals("delta pharma", CompanyLogoStore.pickLogoKey(keys, "Delta Pharma Industries"))
    }

    @Test fun aLongerWordIsNotAPrefixMatch() {
        assertNull(CompanyLogoStore.pickLogoKey(keys, "Deltacortril tablets"))
        assertNull(CompanyLogoStore.pickLogoKey(keys, "Kahiralogics"))
    }

    /**
     * A short key is allowed now - "gsk" is a real brand and the card shows it as "GSK" - so the
     * rule that keeps it safe is the word boundary, not a minimum length. Three letters must land on
     * a whole word and must never match inside one; two letters are never a prefix at all.
     */
    @Test fun aShortKeyOnlyMatchesAWholeWord() {
        assertEquals("abc", CompanyLogoStore.pickLogoKey(keys, "abc pharma"))
        assertNull(CompanyLogoStore.pickLogoKey(keys, "abcd pharma"))
        assertNull(CompanyLogoStore.pickLogoKey(setOf("ab"), "abc pharma"))
    }

    @Test fun blankNameFindsNothing() {
        assertNull(CompanyLogoStore.pickLogoKey(keys, "  "))
        assertNull(CompanyLogoStore.pickLogoKey(keys, null))
    }

    @Test fun thePackRowIsWhatTheCardDraws() {
        val pack = px(0xFF00FF00.toInt())
        val out = resolveMakerLogo(
            names = listOf("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt"),
            byName = { pack },
        )
        assertSame(pack, out)
    }

    @Test fun noRowMeansNoLogo() {
        assertNull(resolveMakerLogo(names = listOf("Unknown"), byName = { null }))
        assertNull(resolveMakerLogo(names = emptyList(), byName = { error("nothing to ask") }))
    }

    // ---------------------------------------------------------------- the pack the lookup reads

    @Test fun theMedicinesPackIsAlwaysAskedForALogo() {
        // The logos pack was retired and the logo table moved into the medicines pack. A lookup that
        // stopped at the first pack could find nothing on a fresh install, which is how the card drew
        // no mark at all on his phone (23 Dec 2026).
        assertTrue(CompanyLogoStore.logoPackKeys().contains("medicines"))
        assertTrue(CompanyLogoStore.logoPackKeys().first() == "logos")
    }

    @Test fun theCompanyTheCardPassesReachesTheKeyThePackHolds() {
        // What the card has on screen: the manufacturer name "GSK" against a row keyed "gsk".
        assertEquals("gsk", CompanyLogoStore.pickLogoKey(setOf("gsk", "pharco", "jedco"), "GSK"))
        assertEquals("gsk", CompanyLogoStore.pickLogoKey(setOf("gsk"), "GSK Consumer Healthcare"))
    }
}
