package com.younes.pharmadex

import com.younes.pharmadex.data.LeafletText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The catalog's leaflet sections arrive as a PDF line-wrap dump: a bullet on every physical
 * line, sentences cut mid-clause. These tests use the real Panadol Extra overdose text and the
 * Yasmin row, both copied from the live catalog on 2026-12-06.
 */
class LeafletTextTest {

    private val panadolAr = """
        • قد تسبب الجرعة الزائدة من paracetamol فشلًا كبديًا قد يؤدي إلى زرع الكبد أو
        • الوفاة.
        • لوحظ التهاب البنكرياس الحاد، عادةً مع خلل في وظيفة الكبد وسمية
        • كبدية.
    """.trimIndent()

    private val panadolEn = """
        • Paracetamol overdose may cause liver failure which can lead to liver transplant or.
        • death.
        • Acute pancreatitis has been observed, usually with hepatic dysfunction and liver.
        • toxicity.
    """.trimIndent()

    @Test
    fun `arabic fragments merge into whole sentences`() {
        val out = LeafletText.normalize(panadolAr)!!
        val lines = out.split("\n")
        assertEquals(2, lines.size)
        assertTrue(lines[0].endsWith("الوفاة."))
        assertFalse(lines[0].contains("•"))
        assertEquals("لوحظ التهاب البنكرياس الحاد، عادةً مع خلل في وظيفة الكبد وسمية كبدية.", lines[1])
    }

    @Test
    fun `english fragments merge on the lowercase rule`() {
        val out = LeafletText.normalize(panadolEn)!!
        val lines = out.split("\n")
        assertEquals(2, lines.size)
        assertEquals("Paracetamol overdose may cause liver failure which can lead to liver transplant or death.", lines[0])
        assertEquals("Acute pancreatitis has been observed, usually with hepatic dysfunction and liver toxicity.", lines[1])
    }

    @Test
    fun `a punctuated bullet list keeps its items`() {
        // Under the 80% threshold the bullets are real list markers, not extraction noise.
        val text = "• first item.\nsecond line without a bullet.\n• third item."
        val out = LeafletText.normalize(text)!!
        assertEquals(3, out.split("\n").size)
    }

    @Test
    fun `glossary is disabled and leaves every term as stored`() {
        val src = "قد تسبب الجرعة الزائدة من paracetamol ارتفاعًا في ALT وbilirubin مع انخفاض inr."
        val out = LeafletText.localizeArabic(src)!!
        assertEquals(src, out)
        assertTrue(out.contains("ALT"))
        assertTrue(out.contains("bilirubin"))
    }

    @Test
    fun `codes moa was unsure about stay latin`() {
        val src = "نواقل OATP وUGT وBCRP"
        val out = LeafletText.localizeArabic(src)!!
        assertTrue(out.contains("OATP"))
        assertTrue(out.contains("UGT"))
        assertTrue(out.contains("BCRP"))
    }

    @Test
    fun `yasmin address is not a description`() {
        assertTrue(LeafletText.looksLikeAddress("باير AG، شارع كايزر فيلهلم 1 51368 ليفركوزن، ألمانيا"))
        assertFalse(LeafletText.looksLikeAddress("أقراص مستديرة بيضاء منقوشة بحرف Y"))
    }

    @Test
    fun `stub atc class is dropped`() {
        assertTrue(LeafletText.isStubClass("("))
        assertTrue(LeafletText.isStubClass("-"))
        assertFalse(LeafletText.isStubClass("مضادات الحمل الفموية"))
    }

    @Test
    fun `strength sentence pairs two ingredients`() {
        val out = LeafletText.strengthSentence("إثينيليستراديول + دروسبيرينون", "0.030 مجم + 3 مجم + 46 مجم + 48.17 مجم", null)
        // Western digits in both languages (Moa, 10 Dec): the sentence keeps its Arabic words and
        // loses the Arabic-Indic figures it used to print.
        assertEquals("0.03 مجم من إثينيليستراديول و3 مجم من دروسبيرينون", out)
    }

    @Test
    fun `strength sentence is not invented when numbers do not pair`() {
        assertNull(LeafletText.strengthSentence("أ + ب + ج", "5 مجم", null))
    }

    @Test
    fun `blank input stays blank`() {
        assertNull(LeafletText.normalize(""))
        assertNull(LeafletText.normalize(null))
        assertNull(LeafletText.normalize("null"))
    }
}
