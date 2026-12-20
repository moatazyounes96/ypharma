package com.younes.pharmadex

import com.younes.pharmadex.data.LocalLeaflet
import com.younes.pharmadex.ui.screens2.parseWeightKg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.Deflater

class LocalLeafletAndSecurityTest {

    private fun compressZlib(text: String): ByteArray {
        val raw = text.toByteArray(Charsets.UTF_8)
        val def = Deflater(Deflater.DEFAULT_COMPRESSION)
        def.setInput(raw)
        def.finish()
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        while (!def.finished()) {
            val n = def.deflate(buf)
            out.write(buf, 0, n)
        }
        def.end()
        return out.toByteArray()
    }

    @Test
    fun localLeaflet_decodesBilingualZlibBlob() {
        val payload = listOf(
            "indications\u001Far\u001Fمسكن للألم وخافض للحرارة",
            "indications\u001Fen\u001FPain reliever and antipyretic",
            "dosage\u001Far\u001Fقرص واحد كل 8 ساعات",
        ).joinToString("\u001E")
        val blob = compressZlib(payload)

        val ar = LocalLeaflet.parseBlob(blob, "ar")
        assertNotNull(ar)
        assertEquals(2, ar!!.size)
        assertEquals("indications", ar[0].code)
        assertEquals("دواعي الاستعمال", ar[0].nameAr)
        assertEquals("مسكن للألم وخافض للحرارة", ar[0].blocks.first().text)

        val en = LocalLeaflet.parseBlob(blob, "en")
        assertNotNull(en)
        assertEquals(1, en!!.size)
        assertEquals("Pain reliever and antipyretic", en[0].blocks.first().text)
    }

    @Test
    fun appUpdater_enforcesHttpsHostAllowlist() {
        assertTrue(AppUpdater.isAllowedApkUrl("https://pharmadex.kineticegypt.com/releases/pharmadex-1269-r9.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("http://pharmadex.kineticegypt.com/releases/pharmadex-1269-r9.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("https://evil.example.com/fake.apk"))
        assertFalse(AppUpdater.isAllowedApkUrl("not-a-url"))
    }

    @Test
    fun doseWeight_supportsAdultRangeWhenEnabled_keepsPediatricDefault() {
        assertNull(parseWeightKg("55"))
        assertEquals(55.0, parseWeightKg("55", maxKg = 150.0)!!, 0.0)
        assertEquals(120.0, parseWeightKg("120", maxKg = 150.0)!!, 0.0)
        assertNull(parseWeightKg("200", maxKg = 150.0))
    }
}
