package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.inboxItemFrom
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The payload contract for the screen, exercised on the shapes my_notifications actually returns.
 *
 * These rows are copied from the live table: a Talk row written by talk_notify_activity, and an
 * update row written for a published build. The point of testing this function rather than a frame
 * fixture is that a fixture reaches the screen by a different road than the app does, so a fixture
 * would go on passing while the real row lost its actor id and the avatar quietly stayed on initials.
 */
class NotifInboxPayloadTest {

    @Test fun aTalkRowCarriesTheActorItsPhotoIsLookedUpBy() {
        val row = inboxItemFrom(
            JSONObject(
                """
                {"id":"112789d1-70c8-4e54-a7ed-d4a168f05574","title":"Talk",
                 "body":"سمر محمد عمل لايك على البوست بتاعك","created_at":"2026-12-13T06:00:00+00:00",
                 "read_at":null,"target_kind":"post","target_id":"112789d1-70c8-4e54-a7ed-d4a168f05574",
                 "version_code":null,"actor_id":"8f14e45f-ceea-467a-9f0e-2f9b1a2c3d4e"}
                """.trimIndent(),
            ),
        )
        assertEquals("post", row.kind)
        assertEquals("8f14e45f-ceea-467a-9f0e-2f9b1a2c3d4e", row.actor)
        assertTrue(row.unread)
        assertNull(row.versionCode)
    }

    // Every row written before the column existed, and the two old Talk rows, look like this.
    @Test fun anOlderTalkRowHasNoActorAndDrawsInitials() {
        val row = inboxItemFrom(
            JSONObject(
                """{"id":"x","title":"Talk","body":"سمر محمد عمل لايك على البوست بتاعك","created_at":"2026-12-11T10:00:00+00:00","read_at":null,"target_kind":"post","target_id":"p1","actor_id":null}""",
            ),
        )
        assertNull(row.actor)
    }

    @Test fun anAbsentActorIdIsNullAndABlankOneToo() {
        assertNull(inboxItemFrom(JSONObject("""{"id":"a","title":"Talk","body":"x","target_kind":"post"}""")).actor)
        assertNull(inboxItemFrom(JSONObject("""{"id":"b","title":"Talk","body":"x","target_kind":"post","actor_id":""}""")).actor)
    }

    @Test fun anUpdateRowCarriesItsVersionAndNoActor() {
        val row = inboxItemFrom(
            JSONObject(
                """{"id":"u1","title":"تحديث جديد","body":"الإصدار 1.0.264 متاح الآن.","created_at":"2026-12-12T22:00:00+00:00","read_at":null,"target_kind":"updates","target_id":null,"version_code":1264,"actor_id":null}""",
            ),
        )
        assertEquals(1264, row.versionCode)
        assertNull(row.actor)
        assertEquals("", row.target)
    }

    @Test fun aReadRowIsNotUnreadAndAnAbsentKindIsEmpty() {
        val row = inboxItemFrom(
            JSONObject("""{"id":"v1","title":"تنبيه","body":"x","created_at":"2026-12-03T10:00:00+00:00","read_at":"2026-12-03T11:00:00+00:00"}"""),
        )
        assertEquals(false, row.unread)
        assertEquals("", row.kind)
        assertNull(row.versionCode)
    }
}
