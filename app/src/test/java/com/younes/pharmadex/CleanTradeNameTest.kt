package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.cleanTradeName
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The catalogue's name column carries extractor debris into the UI: two products end in an instruction
 * to a typesetter, and the app printed it verbatim in the suggestion list (frame 19-state-print-junk,
 * 14 Dec 2026). The display layer drops that note; this pins what it drops and, more importantly, what
 * it must leave alone.
 */
class CleanTradeNameTest {

    @Test
    fun theTypesetterNoteIsDropped() {
        assertEquals("Melanoxidil 2%",
            cleanTradeName("""Melanoxidil 2% (print: "Melanoxidil 2% W/V Topical solution""""))
        assertEquals("Winlevi® 1%",
            cleanTradeName("""Winlevi® 1% (print: "Winlevi® 1% Cream""""))
        assertEquals("Panadol", cleanTradeName("Panadol  (PRINT: Panadol Extra"))
    }

    @Test
    fun ordinaryNamesAreUntouched() {
        for (name in listOf(
            "Panadol Extra",
            "Diorshow Brow Styler Gel Gel Sourcils Structure &Brillaqnce",
            "15% Potassium Chloride For injection Concentrate",
            "Dark & Lovely Amla Legend Rejuvenating Ritual No Mix No Lye Relaxer",
            "بانادول إكسترا",
            "ميلانوكسيديل 5%",
            "A",
        )) {
            assertEquals(name, cleanTradeName(name))
        }
    }

    @Test
    fun aNameThatIsOnlyTheNoteIsKeptWhole() {
        // Nothing before the note: an empty title would be worse than a strange one.
        val only = """(print: something)"""
        assertEquals(only, cleanTradeName(only))
    }

    @Test
    fun blankInputStaysBlank() {
        assertEquals("", cleanTradeName(""))
        assertEquals("", cleanTradeName("   "))
        assertEquals("", cleanTradeName(null))
    }

    @Test
    fun theNoteIsOnlyRecognisedMidName() {
        // "(print:" must not be found inside a normal word, and the cut only happens when there is a
        // name in front of it.
        assertEquals("Panadol", cleanTradeName("Panadol"))
        assertEquals("Sprint", cleanTradeName("Sprint"))
    }
}
