package com.younes.pharmadex

import com.younes.pharmadex.data.CloudCatalogRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PriceExtractionTest {
    @Test fun priceLineWithBullet() {
        val blob = "• Carton box containing 1 vial\n• Pack size of 1 vial.\n• Price: 2960.00 EGP"
        assertEquals("2960.00", CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun plainPriceLine() {
        assertEquals("10.00", CloudCatalogRepository.extractOfficialPrice("Price: 10.00 EGP"))
    }

    @Test fun numberedListPriceLine() {
        val blob = "1- Carton box of 3 strips\n2- Price: 49.00 EGP"
        assertEquals("49.00", CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun arabicPriceLine() {
        val blob = "• عبوة كرتون بها شريط\n• السعر: ٢٥ جنيه"
        // Arabic-Indic digits are not matched by the Latin-digit regex; no price extracted
        assertNull(CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun arabicPriceLineLatinDigits() {
        val blob = "• عبوة كرتون بها شريط\n• السعر: 25.00 جنيه"
        assertEquals("25.00", CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun noPriceLineMeansNull() {
        val blob = "1- Carton box containing clear glass vial\n2- product side"
        assertNull(CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun packTextNumbersAreNotPrices() {
        val blob = "• Carton box containing 1 or 5 Amber glass ampoules each containing 1 ml"
        assertNull(CloudCatalogRepository.extractOfficialPrice(blob))
    }

    @Test fun nullAndBlank() {
        assertNull(CloudCatalogRepository.extractOfficialPrice(null))
        assertNull(CloudCatalogRepository.extractOfficialPrice(""))
    }
}
