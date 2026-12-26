package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.WhoWeightForAge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The standard weight for an age, against the published WHO medians.
 *
 * These are the table's own numbers (Child Growth Standards 2006 for 0-60 months, Growth Reference
 * 2007 for 61-120), so a change in the asset that moves one of them fails here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class WhoWeightForAgeTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun boysMediansMatchThePublishedTables() {
        assertEquals(3.3, WhoWeightForAge.standardWeight(ctx, 0.0, false)!!.medianKg, 0.001)
        assertEquals(9.6, WhoWeightForAge.standardWeight(ctx, 12.0, false)!!.medianKg, 0.001)
        assertEquals(12.2, WhoWeightForAge.standardWeight(ctx, 24.0, false)!!.medianKg, 0.001)
        assertEquals(18.3, WhoWeightForAge.standardWeight(ctx, 60.0, false)!!.medianKg, 0.001)
    }

    @Test
    fun girlsMediansMatchThePublishedTables() {
        assertEquals(3.2, WhoWeightForAge.standardWeight(ctx, 0.0, true)!!.medianKg, 0.001)
        assertEquals(8.9, WhoWeightForAge.standardWeight(ctx, 12.0, true)!!.medianKg, 0.001)
        assertEquals(11.5, WhoWeightForAge.standardWeight(ctx, 24.0, true)!!.medianKg, 0.001)
        assertEquals(18.2, WhoWeightForAge.standardWeight(ctx, 60.0, true)!!.medianKg, 0.001)
    }

    @Test
    fun theTwoReferencesJoinAtSixtyMonths() {
        // 60 months is the last month of the 2006 standards, 61 the first of the 2007 reference.
        assertNotNull(WhoWeightForAge.standardWeight(ctx, 60.0, false))
        assertNotNull(WhoWeightForAge.standardWeight(ctx, 61.0, false))
    }

    @Test
    fun noSexGivesTheMeanOfBothPublishedMedians() {
        val mean = WhoWeightForAge.standardWeight(ctx, 24.0, null)!!.medianKg
        assertEquals((12.2 + 11.5) / 2.0, mean, 0.001)
    }

    @Test
    fun theCdcSegmentCoversTenToTwentyYears() {
        // CDC 2000 weight-for-age P50 at 10 years (121 months) and 18 years (216 months).
        assertEquals(32.09, WhoWeightForAge.standardWeight(ctx, 121.0, false)!!.medianKg, 0.02)
        assertEquals(33.06, WhoWeightForAge.standardWeight(ctx, 121.0, true)!!.medianKg, 0.02)
        assertEquals(67.11, WhoWeightForAge.standardWeight(ctx, 216.0, false)!!.medianKg, 0.02)
        assertEquals(56.14, WhoWeightForAge.standardWeight(ctx, 216.0, true)!!.medianKg, 0.02)
    }

    @Test
    fun adultsUseTheNchsBandMediansAndKeepTheLastBand() {
        // NCHS Series 3 No. 50, Table 3, 50th percentile: 20-29 and 30-39, then the 80+ band kept.
        assertEquals(83.7, WhoWeightForAge.standardWeight(ctx, 241.0, false)!!.medianKg, 0.001)
        assertEquals(68.9, WhoWeightForAge.standardWeight(ctx, 241.0, true)!!.medianKg, 0.001)
        assertEquals(87.1, WhoWeightForAge.standardWeight(ctx, 400.0, false)!!.medianKg, 0.001)
        assertEquals(79.9, WhoWeightForAge.standardWeight(ctx, 1000.0, false)!!.medianKg, 0.001)
        assertEquals(65.7, WhoWeightForAge.standardWeight(ctx, 1200.0, true)!!.medianKg, 0.001)
    }
}
