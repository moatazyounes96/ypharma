package com.younes.ypharma.ui.screens2

/**
 * What a notification row is, which decides its icon, its tint and its badge.
 *
 * This is its own function rather than conditions inlined in the composable because the defect it
 * guards against is a Talk notification drawing as a generic grey bell: that is invisible in a frame
 * and only a per-branch test catches it.
 */
enum class NotifCategory { UPDATE, TALK, REMINDER, SYSTEM }

/**
 * The kind set decides first and the title only when the kind is not one we know, because a reminder
 * titled "تحديث جرعة" carries the word تحديث but is still a dose reminder: the server's kind is
 * evidence, a word in a title is a hint.
 */
internal fun classifyNotification(kind: String, title: String): NotifCategory {
    val k = kind.trim().lowercase()
    when (k) {
        "updates", "update", "app_update" -> return NotifCategory.UPDATE
        "talk", "community", "reply", "post", "comment", "like", "follow", "dm", "message" ->
            return NotifCategory.TALK
        "reminder", "dose", "medication" -> return NotifCategory.REMINDER
    }
    val t = title.trim().lowercase()
    if (t == "talk" || t.contains("توك") || t.contains("talk")) return NotifCategory.TALK
    if (t.contains("تحديث") || t.contains("update")) return NotifCategory.UPDATE
    return NotifCategory.SYSTEM
}
