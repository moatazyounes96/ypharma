package com.younes.pharmadex

import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.NotifUpdateRow
import com.younes.pharmadex.data.isSupersededDataUpdate
import com.younes.pharmadex.data.supersededDataUpdateIds
import com.younes.pharmadex.ui.screens2.NotifCategory
import com.younes.pharmadex.ui.screens2.builtDate
import com.younes.pharmadex.ui.screens2.classifyNotification
import com.younes.pharmadex.ui.screens2.contentsLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The database notification, and the card that shows the same numbers.
 *
 * The rule that matters is the one that decides when a "new database" notice disappears: a data row
 * names a build id (2026121401), not a version name, so the app-version comparison cannot answer for
 * it. Getting this wrong in either direction is visible to the user: too eager and the notice for
 * the build they have not downloaded vanishes before they can tap it; too slow and a notice sits
 * there for data the phone already holds, which is the exact complaint he made about app updates.
 */
class DbNotificationTest {

    private fun row(kind: String, title: String, body: String = "", id: String = "n1") =
        NotifUpdateRow(id = id, targetKind = kind, title = title, body = body, unread = true)

    @Test
    fun `a data update draws as an update, not as a grey system bell`() {
        assertEquals(NotifCategory.UPDATE, classifyNotification("data_update", "anything"))
        assertEquals(NotifCategory.UPDATE, classifyNotification("db_update", "anything"))
        assertEquals(NotifCategory.UPDATE, classifyNotification("app_update", "anything"))
        // And the kinds that are not updates stay as they were.
        assertEquals(NotifCategory.REMINDER, classifyNotification("reminder", "تحديث جرعة"))
    }

    @Test
    fun `a database notice clears once the phone holds that build`() {
        assertTrue(isSupersededDataUpdate("data_update", "قاعدة بيانات جديدة 2026121401", "", 2026121401))
        assertTrue(isSupersededDataUpdate("data_update", "قاعدة بيانات جديدة", "الإصدار 2026121401", 2026121501))
    }

    @Test
    fun `a database notice stays while the phone is behind it, or has none`() {
        assertFalse(isSupersededDataUpdate("data_update", "قاعدة بيانات جديدة 2026121501", "", 2026121401))
        // No database on the phone: the notice is the only pointer to the download.
        assertFalse(isSupersededDataUpdate("data_update", "قاعدة بيانات جديدة 2026121401", "", 0))
    }

    @Test
    fun `an app update row is never judged by the database version`() {
        assertFalse(isSupersededDataUpdate("updates", "تحديث التطبيق 2026121401", "", 2026121401))
        assertFalse(isSupersededDataUpdate("talk", "2026121401", "", 2026121401))
    }

    @Test
    fun `a row that names no build, or two, is left alone`() {
        assertFalse(isSupersededDataUpdate("data_update", "قاعدة بيانات جديدة", "", 2026121401))
        assertFalse(isSupersededDataUpdate("data_update", "من 2026121301 إلى 2026121401", "", 2026121401))
    }

    @Test
    fun `only the rows the phone has reached are picked`() {
        val rows = listOf(
            row("data_update", "قاعدة بيانات 2026121301", id = "old"),
            row("data_update", "قاعدة بيانات 2026121501", id = "new"),
            row("updates", "تحديث التطبيق 1.0.264", id = "app"),
            row("reminder", "تحديث جرعة 2026121301", id = "dose"),
        )
        assertEquals(listOf("old"), supersededDataUpdateIds(rows, 2026121401))
    }

    @Test
    fun `the card's date is the release date in the screen's language, with Western digits`() {
        assertEquals("14 ديسمبر 2026", builtDate("2026-12-14", arabic = true))
        assertEquals("14 December 2026", builtDate("2026-12-14", arabic = false))
        // A version file without a date, or a broken one, draws nothing rather than a wrong date.
        assertNull(builtDate(null, arabic = true))
        assertNull(builtDate("  ", arabic = false))
        // A full timestamp is accepted too: the build writes a date, but nothing here breaks on one.
        assertEquals("14 December 2026", builtDate("2026-12-14T20:48:59Z", arabic = false))
    }

    @Test
    fun `the contents line reads the same in both languages`() {
        // The two version files exactly as the host serves them on 15 Dec. The static one states the
        // product count and nothing else; the pairs and dose rules live in the changing one, which is
        // why the line has to read both. A hand-built Meta hid that and the phone showed
        // "81,191 products · 0 interactions · 0 dose rules" on a healthy install.
        val staticText = """{"file":"catalogue-static.v1.db.xz","codec":"xz","version":2026121401,"bytes":21359584,"db_bytes":191680512,"sha256":"d39468324cb1304bd4b4446a6d4db3a68ab894ad1c0cb1559d4611dd9ac91f25","built":"2026-12-14","products":81191,"packs":52824,"ingredients":11516,"companies":13065}"""
        val changingText = """{"file":"catalogue-changing.v1.db.xz","codec":"xz","version":2026121401,"bytes":1381296,"db_bytes":25305088,"sha256":"d2aaff8db11c59631f3122687e18149423857540445ccfa48e43c803c0a8724b","built":"2026-12-14","interaction_pairs":116244,"interaction_texts":1262,"dose_rules":281,"prices":171}"""
        val static = DeviceDb.parseMeta(staticText)!!
        val changing = DeviceDb.parseMeta(changingText)!!
        assertEquals(81_191L, static.products)
        assertEquals(0L, static.pairs)
        assertEquals(116_244L, changing.pairs)
        assertEquals(281L, changing.doseRules)
        // Each item is now its own right-to-left isolate (U+2067...U+2069) rather than one leading
        // right-to-left mark over the whole line: with one mark the items still reordered inside it,
        // and with an isolate per item the count and its unit keep their order wherever the line
        // falls in the paragraph. The counts are the same three numbers.
        assertEquals(
            rtlRun("81,191 دواء") + " · " + rtlRun("116,244 تفاعل") + " · " + rtlRun("281 قاعدة جرعة"),
            contentsLine(static, changing, null, arabic = true),
        )
        assertEquals("81,191 products · 116,244 interactions · 281 dose rules", contentsLine(static, changing, null, arabic = false))
    }
}
