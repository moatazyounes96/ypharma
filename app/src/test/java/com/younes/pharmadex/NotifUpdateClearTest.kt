package com.younes.pharmadex

import com.younes.pharmadex.data.NotifUpdateRow
import com.younes.pharmadex.data.notifUpdateRows
import com.younes.pharmadex.data.supersededUpdateIds
import com.younes.pharmadex.data.versionAtOrBelow
import com.younes.pharmadex.data.versionNamedBy
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * His sentence, twice over: the notification for a release goes away once that release is installed,
 * and on the latest version a new-update notice is not shown at all. Each test here is one way that
 * rule can be got wrong on a real phone.
 */
class NotifUpdateClearTest {

    private fun update(id: String, body: String, title: String = "تحديث جديد", unread: Boolean = true) =
        NotifUpdateRow(id = id, targetKind = "updates", title = title, body = body, unread = unread)

    private fun updateWithCode(id: String, code: Int?, body: String = "متاح الآن", title: String = "تحديث جديد") =
        NotifUpdateRow(id, "updates", title, body, unread = true, versionCode = code)

    // The shipped shape of the row: target_kind updates, body names the release.
    @Test fun theInstalledBuildsNotificationIsCleared() {
        assertEquals(
            listOf("n1"),
            supersededUpdateIds(listOf(update("n1", "الإصدار 1.0.264 متاح الآن.")), "1.0.264"),
        )
    }

    // He is past 1.0.264 after installing 1.0.265, whether or not he ever ran 264.
    @Test fun anOlderReleaseIsClearedAsWell() {
        assertEquals(
            listOf("n1"),
            supersededUpdateIds(listOf(update("n1", "الإصدار 1.0.264 متاح الآن.")), "1.0.265"),
        )
    }

    // The one case that must survive: a release newer than the phone still has something to offer.
    @Test fun aNewerReleaseIsKept() {
        assertTrue(
            supersededUpdateIds(listOf(update("n1", "الإصدار 1.0.266 متاح الآن.")), "1.0.265").isEmpty(),
        )
    }

    // Compared as numbers, not as text: 1.0.99 is older than 1.0.100, and 1.0.1000 is newer than 1.0.999.
    @Test fun versionsCompareAsNumbersNotAsText() {
        assertTrue(versionAtOrBelow("1.0.99", "1.0.100"))
        assertFalse(versionAtOrBelow("1.0.1000", "1.0.999"))
        assertTrue(versionAtOrBelow("1.0.264", "1.0.264"))
        assertFalse(versionAtOrBelow("1.1.0", "1.0.999"))
    }

    // The old bodies carried two versions in one string. That row cannot say which release it is for.
    @Test fun aRowNamingTwoVersionsIsLeftAlone() {
        assertTrue(
            supersededUpdateIds(listOf(update("n1", "الإصدار 1.0.263 أو 1.0.264 متاح الآن.")), "1.0.264")
                .isEmpty(),
        )
    }

    @Test fun aRowWithNoVersionIsLeftAlone() {
        assertTrue(supersededUpdateIds(listOf(update("n1", "تحديث جديد متاح الآن.")), "1.0.264").isEmpty())
    }

    // A Talk row whose action text happens to carry a version is still a Talk row.
    @Test fun talkRowsAreNeverCleared() {
        val talk = NotifUpdateRow(
            id = "t1",
            targetKind = "post",
            title = "تحديث جديد",
            body = "moataz علّق على الإصدار 1.0.264",
            unread = true,
        )
        assertTrue(supersededUpdateIds(listOf(talk), "1.0.264").isEmpty())
    }

    // The classifier's own rule: a dose reminder titled with the word تحديث stays a reminder.
    @Test fun reminderRowsAreNeverCleared() {
        val reminder = NotifUpdateRow(
            id = "r1",
            targetKind = "reminder",
            title = "تحديث جرعة أوجمنتين 1.0.264",
            body = "الجرعة القادمة 1.0.264 مل",
            unread = true,
        )
        assertTrue(supersededUpdateIds(listOf(reminder), "1.0.264").isEmpty())
    }

    // The case the first CI run caught: a verification notice titled like an update is not an update.
    @Test fun verificationRowsAreNeverCleared() {
        val verification = NotifUpdateRow(
            id = "v1",
            targetKind = "verification",
            title = "تحديث جديد",
            body = "تم توثيق حسابك في الإصدار 1.0.264",
            unread = true,
        )
        assertTrue(supersededUpdateIds(listOf(verification), "1.0.264").isEmpty())
    }

    // An untyped row is judged by its title through the same classifier, and only then by version.
    @Test fun anUntypedUpdateRowWithTheInstalledVersionIsCleared() {
        val untyped = NotifUpdateRow("u1", "", "تحديث جديد", "الإصدار 1.0.264 متاح الآن.", unread = true)
        assertEquals(listOf("u1"), supersededUpdateIds(listOf(untyped), "1.0.264"))
    }

    @Test fun aVPrefixedVersionInTheTextStillMatches() {
        assertEquals(
            listOf("n1"),
            supersededUpdateIds(listOf(update("n1", "Version v1.0.264 is available")), "1.0.264"),
        )
    }

    @Test fun aBlankInstalledVersionClearsNothing() {
        assertTrue(supersededUpdateIds(listOf(update("n1", "الإصدار 1.0.264 متاح الآن.")), "  ").isEmpty())
    }

    @Test fun everyRowAtOrBelowTheInstalledBuildIsClearedAndTheNewerOneIsNot() {
        val rows = listOf(
            update("n1", "الإصدار 1.0.264 متاح الآن."),
            update("n2", "الإصدار 1.0.263 متاح الآن."),
            update("n3", "الإصدار 1.0.266 متاح الآن."),
        )
        assertEquals(listOf("n1", "n2"), supersededUpdateIds(rows, "1.0.264"))
    }

    @Test fun versionNamedByReadsTheTitleAsWellAsTheBody() {
        assertEquals("1.0.264", versionNamedBy(update("n1", "متاح الآن", title = "تحديث 1.0.264")))
        assertNull(versionNamedBy(update("n2", "متاح الآن")))
    }

    // The parser the start-up path and the screen both use on the real my_notifications body.
    @Test fun theBodyParserReadsIdKindUnreadAndTheActor() {
        val body = JSONObject(
            """
            {"unread":2,"items":[
              {"id":"a","title":"تحديث جديد","body":"الإصدار 1.0.264 متاح الآن.","target_kind":"updates","read_at":null},
              {"id":"b","title":"Talk","body":"سمر محمد عمل لايك على البوست بتاعك","target_kind":"post","read_at":"2026-12-12T20:00:00Z"}
            ]}
            """.trimIndent(),
        )
        val rows = notifUpdateRows(body)
        assertEquals(2, rows.size)
        assertEquals("a", rows[0].id)
        assertEquals("updates", rows[0].targetKind)
        assertTrue(rows[0].unread)
        assertEquals("post", rows[1].targetKind)
        assertFalse(rows[1].unread)
    }

    @Test fun theBodyParserSkipsRowsWithoutAnIdAndBodiesWithoutItems() {
        val body = JSONObject("""{"items":[{"title":"no id","body":"x"}]}""")
        assertTrue(notifUpdateRows(body).isEmpty())
        assertTrue(notifUpdateRows(JSONObject("""{"unread":0}""")).isEmpty())
    }

    // ---- the column, once my_notifications carries it ---- //

    // The column exists so the app never reads a version out of prose: this row names none at all.
    @Test fun theColumnAloneIsEnoughWhenItMatches() {
        assertEquals(
            listOf("n1"),
            supersededUpdateIds(listOf(updateWithCode("n1", 1264)), "1.0.264", 1264),
        )
    }

    @Test fun aLowerColumnIsClearedAndAHigherOneIsKept() {
        assertEquals(
            listOf("old"),
            supersededUpdateIds(listOf(updateWithCode("old", 1263), updateWithCode("new", 1266)), "1.0.264", 1264),
        )
    }

    // A row carrying the column is not second-guessed by text that names another release.
    @Test fun theColumnWinsOverTheText() {
        val row = updateWithCode("n1", 1263, body = "الإصدار 1.0.266 متاح الآن.")
        assertEquals(listOf("n1"), supersededUpdateIds(listOf(row), "1.0.266", 1264))
        val newer = updateWithCode("n2", 1266, body = "الإصدار 1.0.264 متاح الآن.")
        assertTrue(supersededUpdateIds(listOf(newer), "1.0.264", 1264).isEmpty())
    }

    // The RPC that predates the column, or a row written before it was filled, still clears.
    @Test fun aMissingColumnFallsBackToTheText() {
        assertEquals(
            listOf("n1"),
            supersededUpdateIds(listOf(updateWithCode("n1", null, "الإصدار 1.0.264 متاح الآن.")), "1.0.264", 1264),
        )
    }

    // No usable installed code means no comparison against a number that is not a version.
    @Test fun anUnknownInstalledCodeLeavesAColumnRowAlone() {
        assertTrue(supersededUpdateIds(listOf(updateWithCode("n1", 1264)), "1.0.264", 0).isEmpty())
    }

    @Test fun theBodyParserReadsTheColumnAndTreatsAbsentOrNullAsUnknown() {
        val body = JSONObject(
            """
            {"items":[
              {"id":"a","title":"تحديث جديد","body":"x","target_kind":"updates","read_at":null,"version_code":1264},
              {"id":"b","title":"تحديث جديد","body":"x","target_kind":"updates","read_at":null,"version_code":null},
              {"id":"c","title":"تحديث جديد","body":"x","target_kind":"updates","read_at":null}
            ]}
            """.trimIndent(),
        )
        val rows = notifUpdateRows(body)
        assertEquals(1264, rows[0].versionCode)
        assertNull(rows[1].versionCode)
        assertNull(rows[2].versionCode)
    }
}
