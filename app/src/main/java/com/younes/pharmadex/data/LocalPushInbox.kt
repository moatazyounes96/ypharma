package com.younes.pharmadex.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.time.OffsetDateTime
import java.time.ZoneId

/**
 * Persistent on-device inbox for every push notification delivered to the app.
 *
 * Ensures that any notification arriving via FCM (foreground or background tap) immediately
 * appears inside [com.younes.pharmadex.ui.screens2.NotificationsScreen], increments the unread
 * badge, and stays readable even when the device is offline or the user is browsing as a guest.
 */
internal object LocalPushInbox {

    private const val PREFS = "pd_local_push_inbox"
    private const val KEY_ITEMS = "items_v1"
    private const val MAX_ITEMS = 100
    const val ID_PREFIX = "push-"

    /** Observable counter bumped on every write so an open NotificationsScreen reloads live. */
    var revision by mutableIntStateOf(0)
        private set

    data class Entry(
        val id: String,
        val title: String,
        val body: String,
        val createdAt: String,
        val unread: Boolean,
        val kind: String,
        val target: String,
        val versionCode: Int? = null,
        val dedupeKey: String = "",
    )

    private val lock = Any()

    /**
     * Records an incoming push notification if not already stored.
     * Returns true if a new entry was inserted.
     */
    fun record(
        ctx: Context,
        messageId: String?,
        title: String,
        body: String,
        kind: String = "",
        target: String = "",
        versionCode: Int? = null,
    ): Boolean {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) return false
        val nowIso = OffsetDateTime.now(ZoneId.systemDefault()).toString()
        val dayKey = nowIso.take(10)
        val rawId = messageId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${System.currentTimeMillis()}-${(cleanTitle + cleanBody).hashCode()}"
        val id = if (rawId.startsWith(ID_PREFIX)) rawId else ID_PREFIX + rawId
        val dedupe = messageId?.trim()?.takeIf { it.isNotEmpty() }
            ?: "${cleanTitle.lowercase()}|${cleanBody.lowercase()}|$dayKey"

        synchronized(lock) {
            val current = readLocked(ctx).toMutableList()
            if (current.any { it.id == id || (it.dedupeKey.isNotEmpty() && it.dedupeKey == dedupe) }) {
                return false
            }
            val entry = Entry(
                id = id,
                title = cleanTitle.ifEmpty { "pharmadex" },
                body = cleanBody,
                createdAt = nowIso,
                unread = true,
                kind = kind.trim(),
                target = target.trim(),
                versionCode = versionCode?.takeIf { it > 0 },
                dedupeKey = dedupe,
            )
            current.add(0, entry)
            val trimmed = if (current.size > MAX_ITEMS) current.take(MAX_ITEMS) else current
            writeLocked(ctx, trimmed)
        }
        bumpRevision()
        return true
    }

    fun list(ctx: Context): List<Entry> = synchronized(lock) { readLocked(ctx) }

    fun unreadCount(ctx: Context): Int = synchronized(lock) {
        readLocked(ctx).count { it.unread }
    }

    fun markRead(ctx: Context, id: String) {
        var changed = false
        synchronized(lock) {
            val current = readLocked(ctx)
            val updated = current.map {
                if (it.id == id && it.unread) {
                    changed = true
                    it.copy(unread = false)
                } else it
            }
            if (changed) writeLocked(ctx, updated)
        }
        if (changed) bumpRevision()
    }

    fun markAllRead(ctx: Context) {
        var changed = false
        synchronized(lock) {
            val current = readLocked(ctx)
            val updated = current.map {
                if (it.unread) {
                    changed = true
                    it.copy(unread = false)
                } else it
            }
            if (changed) writeLocked(ctx, updated)
        }
        if (changed) bumpRevision()
    }

    fun delete(ctx: Context, id: String) {
        var changed = false
        synchronized(lock) {
            val current = readLocked(ctx)
            val updated = current.filterNot { it.id == id }
            if (updated.size != current.size) {
                changed = true
                writeLocked(ctx, updated)
            }
        }
        if (changed) bumpRevision()
    }

    fun deleteAll(ctx: Context) {
        var changed = false
        synchronized(lock) {
            if (readLocked(ctx).isNotEmpty()) {
                changed = true
                writeLocked(ctx, emptyList())
            }
        }
        if (changed) bumpRevision()
    }

    private fun bumpRevision() {
        try {
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                revision += 1
            }
        } catch (_: Throwable) {
            revision += 1
        }
    }

    private fun readLocked(ctx: Context): List<Entry> {
        val raw = ctx.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ITEMS, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
                    add(
                        Entry(
                            id = id,
                            title = o.optString("title"),
                            body = o.optString("body"),
                            createdAt = o.optString("created_at"),
                            unread = o.optBoolean("unread", true),
                            kind = o.optString("kind"),
                            target = o.optString("target"),
                            versionCode = if (o.isNull("version_code")) null else o.optInt("version_code", 0).takeIf { it > 0 },
                            dedupeKey = o.optString("dedupe_key"),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeLocked(ctx: Context, items: List<Entry>) {
        val arr = JSONArray()
        items.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("body", e.body)
                    put("created_at", e.createdAt)
                    put("unread", e.unread)
                    put("kind", e.kind)
                    put("target", e.target)
                    if (e.versionCode != null) put("version_code", e.versionCode)
                    put("dedupe_key", e.dedupeKey)
                }
            )
        }
        ctx.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ITEMS, arr.toString())
            .apply()
    }
}
