package com.younes.pharmadex

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CompanyLogoStore
import com.younes.pharmadex.ui.screens2.resolveMakerLogo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The two rules the manufacturer logo depends on: which catalogue name reaches which hosted logo,
 * and which source the card draws first. Both are checked without a network so a red run means the
 * rule changed, not that a request timed out.
 */
@RunWith(AndroidJUnit4::class)
class CompanyLogoPickTest {

    private fun px(color: Int): Bitmap =
        Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).also { it.eraseColor(color) }

    private val table = mapOf(
        "kahira" to "https://logos.test/kahira.png",
        "القاهرة للأدوية" to "https://logos.test/kahira.png",
        "delta" to "https://logos.test/delta.png",
        "delta pharma" to "https://logos.test/delta-pharma.png",
        "abc" to "https://logos.test/abc.png",
    )

    @Test fun exactKeyWins() {
        assertEquals("delta", CompanyLogoStore.pickLogoKey(table, "Delta"))
    }

    @Test fun longLegalNameReachesTheShortKey() {
        assertEquals(
            "kahira",
            CompanyLogoStore.pickLogoKey(table, "Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt"),
        )
    }

    @Test fun longArabicNameReachesTheShortKey() {
        assertEquals("القاهرة للأدوية", CompanyLogoStore.pickLogoKey(table, "القاهرة للأدوية والصناعات الكيماوية"))
    }

    @Test fun longestPrefixWins() {
        assertEquals("delta pharma", CompanyLogoStore.pickLogoKey(table, "Delta Pharma Industries"))
    }

    @Test fun aLongerWordIsNotAPrefixMatch() {
        assertNull(CompanyLogoStore.pickLogoKey(table, "Deltacortril tablets"))
        assertNull(CompanyLogoStore.pickLogoKey(table, "Kahiralogics"))
    }

    @Test fun keysShorterThanFourCharactersNeverPrefixMatch() {
        assertNull(CompanyLogoStore.pickLogoKey(table, "abc pharma"))
    }

    @Test fun blankNameFindsNothing() {
        assertNull(CompanyLogoStore.pickLogoKey(table, "  "))
        assertNull(CompanyLogoStore.pickLogoKey(table, null))
    }

    @Test fun storedUrlIsDrawnBeforeAnyNameLookup() {
        val hosted = px(0xFFFF0000.toInt())
        val byName = px(0xFF00FF00.toInt())
        val bundled = px(0xFF0000FF.toInt())
        var nameCalls = 0
        val out = resolveMakerLogo(
            hostedUrl = "https://logos.test/kahira.png",
            names = listOf("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt"),
            allowNameLookup = true,
            hosted = { hosted },
            byName = { nameCalls++; byName },
            bundled = { nameCalls++; bundled },
        )
        assertSame(hosted, out)
        assertEquals(0, nameCalls)
    }

    /**
     * The Kahira rule: a company the app already bundles keeps exactly that mark, whatever the hosted
     * table holds for it. His words were "لا حلو سيبه", and a hosted file appearing later must not
     * quietly swap it.
     */
    @Test fun theBundledMarkIsDrawnBeforeTheHostedNameLookup() {
        val byName = px(0xFF00FF00.toInt())
        val bundled = px(0xFF0000FF.toInt())
        var nameCalls = 0
        val out = resolveMakerLogo(
            hostedUrl = null,
            names = listOf("Kahira Pharmaceutical & Chemical Industries, Cairo, Egypt"),
            allowNameLookup = true,
            hosted = { error("no stored url expected") },
            byName = { nameCalls++; byName },
            bundled = { bundled },
        )
        assertSame(bundled, out)
        assertEquals(0, nameCalls)
    }

    /**
     * Amoun on 10 Dec: the app bundles 38 companies, the hosted table holds 1,174, and the card only
     * ever drew the first set, so every other company lost its logo. A company with no bundled mark
     * draws the hosted one.
     */
    @Test fun aCompanyWithNoBundledMarkDrawsTheHostedLogo() {
        val byName = px(0xFF00FF00.toInt())
        val out = resolveMakerLogo(
            hostedUrl = null,
            names = listOf("Amoun"),
            allowNameLookup = true,
            hosted = { error("no stored url expected") },
            byName = { byName },
            bundled = { null },
        )
        assertSame(byName, out)
    }

    @Test fun theBundledMarkStillDrawsWhenTheLookupFindsNothing() {
        val bundled = px(0xFF0000FF.toInt())
        val out = resolveMakerLogo(
            hostedUrl = "",
            names = listOf("Kahira"),
            allowNameLookup = true,
            hosted = { error("no stored url expected") },
            byName = { null },
            bundled = { bundled },
        )
        assertSame(bundled, out)
    }

    @Test fun aStoredUrlStillDrawsWhenNameLookupIsBlocked() {
        val hosted = px(0xFFFF0000.toInt())
        val out = resolveMakerLogo(
            hostedUrl = "https://logos.test/applicant.png",
            names = listOf("Applicant Ltd"),
            allowNameLookup = false,
            hosted = { hosted },
            byName = { error("name lookup must be skipped") },
            bundled = { error("bundled must be skipped") },
        )
        assertSame(hosted, out)
    }

    @Test fun noSourceMeansNoLogo() {
        assertNull(
            resolveMakerLogo(
                hostedUrl = null,
                names = listOf("Unknown"),
                allowNameLookup = false,
                hosted = { null },
                byName = { null },
                bundled = { null },
            ),
        )
    }
}
