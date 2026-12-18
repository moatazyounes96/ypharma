package com.younes.pharmadex

import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.screens2.ingredientRows
import com.younes.pharmadex.ui.screens2.localizeDose
import com.younes.pharmadex.ui.screens2.unpairedStrengthLine
import org.junit.Assert.*
import org.junit.Test

class IngredientPairingTest {
    private fun p(en: String?, ar: String?, strength: String?) = PackageDetail(
        category = "drugs", rowNo = 1L, tradeNameEn = "X",
        activeIngredientEn = en, activeIngredientAr = ar, nameStrengthEn = strength
    )

    @Test fun equalCountsArePaired() {
        val r = ingredientRows(p("Captopril + Hydrochlorothiazide", null, "50 mg + 25 mg"), false)
        assertEquals(listOf("Captopril" to "50 mg", "Hydrochlorothiazide" to "25 mg"), r)
    }

    @Test fun differingCountsAreNeverPaired() {
        val pk = p("A + B + C", null, "40 mg + 13.87 mg + 10 mg + 25 mg")
        val r = ingredientRows(pk, false)
        assertEquals(3, r.size)
        assertTrue(r.all { it.second == null })
        assertEquals("40 mg · 13.87 mg · 10 mg · 25 mg", unpairedStrengthLine(pk, false))
    }

    @Test fun arabicPairsOnlyWithSameCount() {
        val ok = p("Captopril + Hydrochlorothiazide", "كابتوبريل + هيدروكلوروثيازيد", "50 mg + 25 mg")
        // The app isolates every number-and-unit run so it cannot reorder in an RTL paragraph
        // (I18n.kt isolateNumbers, owner 16 Dec 2026), so the expected text carries the isolate too.
        assertEquals(isolateNumbers("50 مجم"), ingredientRows(ok, true)[0].second)
        val bad = p("A + B + C", "س + ص", "1 mg + 2 mg + 3 mg")
        assertTrue(ingredientRows(bad, true).all { it.second == null })
    }

    @Test fun localizeDoseKeepsNumbers() {
        assertEquals(isolateNumbers("6.5"), localizeDose("6.5"))
        assertEquals(isolateNumbers("5 مجم/جم"), localizeDose("5 mg/g"))
    }
}
