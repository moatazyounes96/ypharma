package com.younes.pharmadex

import com.younes.pharmadex.ui.screens2.NotifCategory
import com.younes.pharmadex.ui.screens2.classifyNotification
import org.junit.Assert.assertEquals
import org.junit.Test

/** One case per branch of the classifier, including the title fallbacks. */
class NotifClassifierTest {

    // UPDATE by kind, all three spellings the server uses
    @Test fun updatesKindIsUpdate() = assertEquals(NotifCategory.UPDATE, classifyNotification("updates", ""))
    @Test fun updateKindIsUpdate() = assertEquals(NotifCategory.UPDATE, classifyNotification("update", ""))
    @Test fun appUpdateKindIsUpdate() = assertEquals(NotifCategory.UPDATE, classifyNotification("app_update", ""))

    // TALK by kind, the whole set the spec lists
    @Test fun talkKindsAreTalk() {
        listOf("talk", "community", "reply", "post", "comment", "like", "follow", "dm", "message")
            .forEach { assertEquals("kind=$it", NotifCategory.TALK, classifyNotification(it, "")) }
    }

    // REMINDER by kind
    @Test fun reminderKindsAreReminder() {
        listOf("reminder", "dose", "medication")
            .forEach { assertEquals("kind=$it", NotifCategory.REMINDER, classifyNotification(it, "")) }
    }

    // TITLE fallbacks, when the kind is empty or unknown
    @Test fun talkTitleInArabicIsTalk() = assertEquals(NotifCategory.TALK, classifyNotification("", "رد في توك"))
    @Test fun talkTitleIsTalk() = assertEquals(NotifCategory.TALK, classifyNotification("", "Talk"))
    @Test fun updateTitleInArabicIsUpdate() = assertEquals(NotifCategory.UPDATE, classifyNotification("", "تحديث جديد"))
    @Test fun updateTitleIsUpdate() = assertEquals(NotifCategory.UPDATE, classifyNotification("", "New update available"))

    // the reason the kind wins: a dose reminder titled with the word تحديث stays a reminder
    @Test fun reminderWithUpdateWordInTitleStaysReminder() =
        assertEquals(NotifCategory.REMINDER, classifyNotification("reminder", "تحديث جرعة أوجمنتين"))

    // SYSTEM is the fallback and is not the grey-bell trap for a known kind
    @Test fun unknownKindAndTitleIsSystem() = assertEquals(NotifCategory.SYSTEM, classifyNotification("mystery", "شيء ما"))
    @Test fun blankEverythingIsSystem() = assertEquals(NotifCategory.SYSTEM, classifyNotification("", ""))
    @Test fun kindIsCaseAndSpaceInsensitive() = assertEquals(NotifCategory.TALK, classifyNotification("  TALK ", ""))
}
