package com.younes.pharmadex

import com.younes.pharmadex.data.Countries
import com.younes.pharmadex.data.NameTitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CountriesTest {
    private val eg = Countries.default

    @Test fun egyptIsTheDefaultWithDialCode20() {
        assertEquals("EG", eg.iso); assertEquals("20", eg.dial)
    }
    @Test fun leadingZeroIsDropped() {
        assertTrue(Countries.isValid(eg, "01012345678"))
        assertTrue(Countries.isValid(eg, "1012345678"))
        assertEquals("+201012345678", Countries.e164(eg, "01012345678"))
    }
    @Test fun lengthIsCheckedPerCountry() {
        assertFalse(Countries.isValid(eg, "12345"))
        assertFalse(Countries.isValid(eg, ""))
        val kw = Countries.all.first { it.iso == "KW" }
        assertTrue(Countries.isValid(kw, "51234567"))
        assertFalse(Countries.isValid(kw, "512345678"))
    }
    @Test fun titleIsNeverDoubled() {
        assertEquals("Ahmed", NameTitle.strip("Dr. Ahmed"))
        assertEquals("Ahmed", NameTitle.strip("dr Ahmed"))
        assertEquals("أحمد", NameTitle.strip("د. أحمد"))
        assertEquals("Drake", NameTitle.strip("Drake"))
    }
}
