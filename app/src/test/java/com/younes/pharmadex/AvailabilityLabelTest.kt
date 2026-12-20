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
            checkLabel(status, "No data recorded", "مفيش بيانات")
        }
    }

    private fun checkLabel(status: String?, en: String, ar: String) {
        assertEquals(en, availabilityLabel(status, arabic = false))
        assertEquals(ar, availabilityLabel(status, arabic = true))
    }
}
