package com.younes.pharmadex

import com.younes.pharmadex.data.DoseValue
import com.younes.pharmadex.data.isAnsweredWithoutDose
import com.younes.pharmadex.data.sourceDoseFigure
import com.younes.pharmadex.data.sourceDoseDailyTotal
import com.younes.pharmadex.data.sourceDoseElementalLine
import com.younes.pharmadex.data.sourceDoseIndication
import com.younes.pharmadex.data.sourceDoseFrequency
import com.younes.pharmadex.data.sourceDoseRoute
import com.younes.pharmadex.data.sourceDoseMethod
import com.younes.pharmadex.data.sourceDosesByMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceDoseMethodsTest {
    @Test fun usesDistinctLoadedRowsNotStaleLinkCounts() {
        val product = SourceDoseMethodFixtures.product(false)
        assertEquals(23, product.rules.size)
        assertEquals(23, product.rules.map { it.doseId }.distinct().size)
        val methods = sourceDosesByMethod(product)
        assertEquals(mapOf("weight" to 2, "age" to 15, "fixed" to 3), methods.mapValues { it.value.size })
        assertEquals(setOf("PD-DOSE-02442", "PD-DOSE-02443", "PD-DOSE-02444"), methods.getValue("fixed").map { it.doseId }.toSet())
    }

    @Test fun aPlaceholderCannotBecomeAMethodOrAFigure() {
        val p = SourceDoseMethodFixtures.product(true)
        assertEquals(1, p.rules.size)
        assertTrue(p.shownRules.isEmpty())
        assertTrue(sourceDosesByMethod(p).isEmpty())
        assertNull(sourceDoseFigure(p.rules.single()))
    }

    @Test fun aPartialTypedDoseDoesNotOverrideTheSource() {
        val r = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "PD-DOSE-02446" }
        assertNull(sourceDoseFigure(r.copy(doseValue = DoseValue.Weight("18", "mg/kg/day", "kg"))))
        assertNull(sourceDoseFigure(r.copy(doseText = "9 to 18 mg", doseValue = DoseValue.Single("18", "mg"))))
        assertEquals("18 mg", sourceDoseFigure(r.copy(doseText = "18 mg", doseValue = DoseValue.Single("18", "mg"))))
        // bsa and renal are real methods in this engine (the card offers a Mosteller BSA field), so
        // the guard here is about a method the pack never names, not about bsa.
        assertEquals("bsa", sourceDoseMethod(r.copy(calcMethod = "bsa")))
        assertEquals("renal", sourceDoseMethod(r.copy(calcMethod = "crcl")))
        assertNull(sourceDoseMethod(r.copy(calcMethod = "body_fat")))
    }
    @Test fun structuredDailyTotalAndElementalAmountDoNotInventAMaximum() {
        val r = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "PD-DOSE-02443" }
        assertEquals("600 mg", sourceDoseDailyTotal(r) { it })
        assertEquals("600–900 mg", sourceDoseDailyTotal(r.copy(totalDailyHigh = "900.0")) { it })
        assertNull(sourceDoseDailyTotal(r.copy(totalDailyUnit = null)) { it })
        assertNull(sourceDoseDailyTotal(r.copy(totalDailyHigh = "500.0")) { it })
        assertNull(r.maxDailyText)
        assertEquals("Equals 200 mg elemental iron", sourceDoseElementalLine(r, false) { it })
        assertEquals("يعادل 200 مجم حديد عنصري", sourceDoseElementalLine(r, true) { "مجم" })
        assertNull(sourceDoseElementalLine(r.copy(elementalUnit = null), false) { it })
    }

    @Test fun arabicIndicationUsesCuratedColumnWithEnglishFallbackOnOlderPack() {
        val r = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "PD-DOSE-02443" }
        assertEquals(r.indication, sourceDoseIndication(r, true))
        val withArabic = r.copy(indicationAr = "فقر الدم المصاحب للفشل الكلوي المزمن")
        assertEquals(withArabic.indicationAr, sourceDoseIndication(withArabic, true))
        assertEquals(r.indication, sourceDoseIndication(withArabic, false))
    }
    @Test fun arabicFrequencyAndRouteAreOptionalAndNeverChangeTheSourceQuote() {
        val r = SourceDoseMethodFixtures.product(false).rules.first { it.doseId == "PD-DOSE-02443" }
        assertEquals("1 to 3 times daily", sourceDoseFrequency(r, true))
        assertEquals("oral", sourceDoseRoute(r, true))
        val localized = r.copy(frequencyAr = "من مرة إلى 3 مرات يوميًا", routeAr = "عن طريق الفم")
        assertEquals(localized.frequencyAr, sourceDoseFrequency(localized, true))
        assertEquals(localized.routeAr, sourceDoseRoute(localized, true))
        assertEquals(r.frequencyText, sourceDoseFrequency(localized, false))
        assertEquals(r.routeForm, sourceDoseRoute(localized, false))
        assertEquals(r.frequencyText, sourceDoseFrequency(localized.copy(frequencyAr = " "), true))
        assertEquals(r.routeForm, sourceDoseRoute(localized.copy(routeAr = " "), true))
        assertEquals(r.doseText, localized.doseText)
    }
    @Test fun onlyExplicitTextAnswersBypassTheUsableFlagWithoutExposingAFigure() {
        val product = SourceDoseMethodFixtures.product(false)
        val bare = product.rules.first().copy(usable = false, calcMethod = "fixed",
            doseText = "No dose adjustments recommended", doseValue = DoseValue.None)
        assertTrue(product.copy(rules = listOf(bare)).shownRules.isEmpty())
        val textAnswer = bare.copy(doseShape = "answered_no_dose")
        assertTrue(textAnswer.isAnsweredWithoutDose)
        assertEquals(listOf(textAnswer), product.copy(rules = listOf(textAnswer)).shownRules)
        assertNull(sourceDoseMethod(textAnswer))
        assertNull(sourceDoseFigure(textAnswer.copy(usable = true, doseValue = DoseValue.Single("600", "mg"))))
        assertTrue(product.copy(rules = listOf(textAnswer.copy(doseText = " "))).shownRules.isEmpty())
        assertTrue(product.copy(rules = listOf(bare.copy(doseShape = "prose_no_number"))).shownRules.isEmpty())
    }
}
