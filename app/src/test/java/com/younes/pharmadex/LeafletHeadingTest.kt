package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.looksLikeHeading
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The leaflet heading rule, checked against real lines from the Yasmin record and the products the
 * rule was validated on (Moa, msg 63547547 and 63549855).
 */
class LeafletHeadingTest {

    @Test fun arabicLeadInWithColonIsAHeading() {
        assertTrue(looksLikeHeading("لا تُستخدم موانع الحمل الهرمونية المشتركة (CHCs) في هذه الحالات:"))
    }

    @Test fun englishLeadInWithColonIsAHeading() {
        assertTrue(looksLikeHeading("Do not use combined hormonal contraceptives (CHCs) in these conditions:"))
    }

    @Test fun sentenceBulletsStayBullets() {
        assertFalse(looksLikeHeading("أوقف الدواء فورًا إذا ظهرت أي حالة لأول مرة أثناء استخدام CHCs."))
        assertFalse(looksLikeHeading("Stop immediately if any condition first appears during CHC use."))
        assertFalse(looksLikeHeading("Current or past venous thromboembolism (VTE), such as DVT or PE, or anticoagulant use for VTE."))
    }

    @Test fun colonWithTextAfterItIsProse() {
        assertFalse(looksLikeHeading("General treatment: close supervision,"))
        assertFalse(looksLikeHeading("الاستعمال عند الأطفال: لا توجد دراسات."))
    }

    @Test fun numberedSectionMarkersAreHeadings() {
        assertTrue(looksLikeHeading("الأسبوع 1"))
        assertTrue(looksLikeHeading("Week 2"))
        assertTrue(looksLikeHeading("Step 3"))
    }

    @Test fun titleOpenersAreHeadings() {
        assertTrue(looksLikeHeading("كيفية تناول Yasmin."))
        assertTrue(looksLikeHeading("How to take Yasmin."))
        assertTrue(looksLikeHeading("الاستعمال الفموي"))
    }

    @Test fun allCapsTitleIsAHeading() {
        assertTrue(looksLikeHeading("MECHANISM OF ACTION / PHARMACODYNAMICS."))
    }

    @Test fun standardSectionWordsAreHeadings() {
        assertTrue(looksLikeHeading("Risk Summary"))
        assertTrue(looksLikeHeading("Impairment of fertility"))
        assertTrue(looksLikeHeading("ملخص المخاطر"))
        assertTrue(looksLikeHeading("الرضاعة الطبيعية"))
    }

    @Test fun numberedTitlesAreHeadings() {
        assertTrue(looksLikeHeading("1 Pregnancy"))
        assertTrue(looksLikeHeading("2 Lactation"))
        assertTrue(looksLikeHeading("3 V2-Receptor Agonist"))
        assertTrue(looksLikeHeading("2 الرضاعة"))
    }

    @Test fun aSectionWordWithAFullStopIsAContraindicationItem() {
        assertFalse(looksLikeHeading("Pregnancy."))
        assertFalse(looksLikeHeading("الحمل."))
    }

    @Test fun dosingTableCellsStayBullets() {
        assertFalse(looksLikeHeading("10 kg"))
        assertFalse(looksLikeHeading("5 ml"))
        assertFalse(looksLikeHeading("10 كجم"))
        assertFalse(looksLikeHeading("9 (83)"))
        assertFalse(looksLikeHeading("7 to 10"))
        assertFalse(looksLikeHeading("10 – 50 ml/min"))
    }

    @Test fun acronymsAndSeverityLabelsStayBullets() {
        assertFalse(looksLikeHeading("BSA."))
        assertFalse(looksLikeHeading("CYP2C19."))
        assertFalse(looksLikeHeading("VD (L)"))
        assertFalse(looksLikeHeading("AUC*"))
        assertFalse(looksLikeHeading("Very rare (<1/10,000)"))
    }

    @Test fun aWrapFragmentStartingWithASectionWordStaysABullet() {
        assertFalse(looksLikeHeading("الاستخدام المتزامن للفيبرات."))
        assertFalse(looksLikeHeading("Dosage raises might be needed."))
    }

    @Test fun realHeadingsAroundTheTableCellsStillPromote() {
        assertTrue(looksLikeHeading("DO NOT USE"))
        assertTrue(looksLikeHeading("DOSAGE"))
        assertTrue(looksLikeHeading("Blood and Lymphatic System Disorders"))
        assertTrue(looksLikeHeading("4 Panic Disorder"))
        assertTrue(looksLikeHeading("How to take Priligy."))
    }

    @Test fun listItemsAndWrappedFragmentsStayBullets() {
        assertFalse(looksLikeHeading("cardiogenic shock"))
        assertFalse(looksLikeHeading("hypotension"))
        assertFalse(looksLikeHeading("In rabbits, increased"))
        assertFalse(looksLikeHeading("بسبب"))
    }
}
