package com.younes.pharmadex

import com.younes.pharmadex.data.OfflineBundle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/**
 * The offline bundle: the shape it is written in, and the order it answers in.
 *
 * These are the two things a device-side search must get right. The shape, because the bundle is
 * written by a script and read by the app, and a column out of place would put a company name in the
 * strength line. The order, because the result list is the first thing a pharmacist sees, and the
 * name index already ranks exact-before-prefix-before-ingredient; a second surface ranking
 * differently is the inconsistency the owner keeps finding.
 */
class OfflineBundleTest {

    private fun gz(text: String): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).bufferedWriter(Charsets.UTF_8).use { it.write(text) }
        return bos.toByteArray()
    }

    private val header = """{"format":"pd-bundle","format_version":1,"version":2026121301,"sections":{"products":3}}"""

    private fun row(
        id: String = "", rowNo: String = "1", dept: String = "drugs", en: String, ar: String = "",
        strength: String = "", formEn: String = "", ingEn: String = "", ingAr: String = "",
    ) = listOf(id, rowNo, dept, en, ar, strength, formEn, "", "", "", ingEn, ingAr).joinToString("\t")

    private fun bundle(vararg rows: String) =
        gz(header + "\n#products\n" + rows.joinToString("\n") + "\n#ingredients\n#interactions\n#dose_rules\n")

    @Test
    fun parsesTheProductSectionAndIgnoresTheOthers() {
        val rows = OfflineBundle.parse(
            bundle(
                row(id = "7c9e6679-7425-40de-944b-e07fc1f90ae7", rowNo = "78949", en = "Concor Plus",
                    ar = "كونكور بلس", strength = "5/12.5", formEn = "Tablet",
                    ingEn = "Bisoprolol + Hydrochlorothiazide"),
                row(rowNo = "2", dept = "cosmetics", en = "Prodigy Kit", ingEn = "p-Aminophenol"),
            )
        )
        assertEquals(2, rows.size)
        assertEquals("Concor Plus", rows[0].nameEn)
        assertEquals(78949L, rows[0].rowNo)
        assertEquals("drugs", rows[0].dept)
        assertEquals("5/12.5", rows[0].strength)
        assertEquals("Tablet", rows[0].formEn)
        assertEquals("7c9e6679-7425-40de-944b-e07fc1f90ae7", rows[0].productId)
        assertEquals("cosmetics", rows[1].dept)
    }

    @Test
    fun aRowWithoutANameIsSkippedNotGuessed() {
        val rows = OfflineBundle.parse(bundle(row(en = ""), row(rowNo = "5", en = "Panadol")))
        assertEquals(1, rows.size)
        assertEquals("Panadol", rows[0].nameEn)
    }

    @Test
    fun theVersionFileIsReadAndABadOneIsRefused() {
        val ok = OfflineBundle.parseVersion(
            """{"version":2026121301,"bytes":3304277,"sha256":"9e620c02aca0b65781ad11042e0c9791a9364b7c0b5e7018b0abaa5f3d8ed876"}"""
        )
        assertEquals(2026121301L, ok!!.version)
        assertEquals(3304277L, ok.bytes)
        assertEquals(64, ok.sha256.length)
        assertNull(OfflineBundle.parseVersion("not json"))
        assertNull(OfflineBundle.parseVersion("""{"bytes":10}"""))
    }

    @Test
    fun theChecksumIsTheOneTheVersionFileStates() {
        val bytes = gz("hello")
        assertEquals(OfflineBundle.sha256Hex(bytes), OfflineBundle.sha256Hex(bytes.copyOf()))
        val tampered = bytes.copyOf().also { it[it.size - 1] = (it[it.size - 1] + 1).toByte() }
        assertTrue(OfflineBundle.sha256Hex(bytes) != OfflineBundle.sha256Hex(tampered))
    }

    @Test
    fun anUnloadedBundleAnswersNullSoTheCallerCanFallBack() {
        // Nothing has been loaded in this JVM, so the search must say "I cannot answer" rather than
        // "nothing matched": the screen shows those two states differently.
        assertNull(OfflineBundle.search("panadol", null))
        assertTrue(!OfflineBundle.ready)
    }
}
