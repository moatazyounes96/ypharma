package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.availabilityLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class AvailabilityLabelTest {
    @Test fun recordedStatusesUseTheirOwnLabels() {
        checkLabel("available", "Available", "متوفر")
        checkLabel("scarce", "Scarce", "شحيح")
        checkLabel("unavailable", "Not found", "غير موجود")
        checkLabel(" AVAILABLE ", "Available", "متوفر")
    }

    @Test fun missingOrUnknownStatusDoesNotImplyUnavailable() {
        for (status in listOf(null, "", "   ", "unchecked", "unknown", "0")) {
            // The shipped line is «لا توجد بيانات»; the test still carried an older phrasing.
            checkLabel(status, "No data recorded", "لا توجد بيانات")
        }
    }

    private fun checkLabel(status: String?, en: String, ar: String) {
        assertEquals(en, availabilityLabel(status, arabic = false))
        assertEquals(ar, availabilityLabel(status, arabic = true))
    }
}
