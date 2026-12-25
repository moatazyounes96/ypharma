package com.younes.pharmadex

import com.younes.pharmadex.data.DoseEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The stored rewritten line is a transcription and two of them collapsed the number by a factor of
 * a thousand: PD-DOSE-16166 said "1 mg (once daily)" for 1,000 mg, and PD-DOSE-23026 said
 * "12-500 IU" for 12,000-500,000 IU (25 Dec 2026). The card now refuses a rewritten line whose
 * first number disagrees with the stored dose by ten times or more, so those two cannot reach the
 * screen even though the data still carries them.
 */
class DoseRewrittenTextTest {

    @Test
    fun `a collapsed number is not shown`() {
        assertFalse(DoseEngine.rewrittenIsTrustworthy("1 mg (once daily); Max 2500 mg/day", 1000.0))
        assertFalse(DoseEngine.rewrittenIsTrustworthy("12-500 IU (daily)", 12000.0))
    }

    @Test
    fun `a faithful line is shown`() {
        assertTrue(DoseEngine.rewrittenIsTrustworthy("1,000 mg daily (19-50 years, pregnant)", 1000.0))
        assertTrue(DoseEngine.rewrittenIsTrustworthy("12,000 to 500,000 IU daily", 12000.0))
        assertTrue(DoseEngine.rewrittenIsTrustworthy("500 mg (every 6 to 8 hours)", 500.0))
        assertTrue(DoseEngine.rewrittenIsTrustworthy("0.5-1 g (3 times daily)", 0.5))
    }

    @Test
    fun `an empty or unreadable line is not shown`() {
        assertFalse(DoseEngine.rewrittenIsTrustworthy(null, 100.0))
        assertFalse(DoseEngine.rewrittenIsTrustworthy("  ", 100.0))
        assertTrue(DoseEngine.rewrittenIsTrustworthy("dose as printed", 100.0))
    }
}
