package com.younes.pharmadex.data

import com.younes.pharmadex.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Client for the community and ratings backend, now Supabase RPC on the users project (talk_action, talk_rate, talk_rating_summary).
 * Every call needs the signed-in user's Supabase access token. Nothing here is invented: errors come back as codes.
 */
object CommunityApi {
    /** Server time minus device time, in ms, learned from the HTTP Date header, so relative times do not depend on the phone clock. */
    @Volatile var clockSkewMs: Long = 0L
    fun nowSec(): Long = (System.currentTimeMillis() + clockSkewMs) / 1000

    class ApiResult(val ok: Boolean, val status: Int, val data: JSONObject?, val error: String?)

    /**
     * True when the call failed because of the session, not the network or the server's data.
     *
     * His report of 22 Dec 2026: the Talk tab showed "تعذر تحميل المنشورات" - a broken-section panel -
     * for what is almost always an expired token. A token answer is not a broken section, so the feed
     * now retries once after a silent refresh and, if the token is still refused, asks the person to
     * sign in instead of telling them the section does not work.
     */
    fun isTokenFailure(r: ApiResult): Boolean {
        if (r.ok) return false
        if (r.status == 401 || r.status == 403) return true
        val e = r.error.orEmpty()
        return e == "AUTH_REQUIRED" || e.contains("PGRST301") || e.contains("JWT", ignoreCase = true)
    }

    private suspend fun action(action: String, payload: JSONObject, key: String? = null): ApiResult {
        val body = JSONObject().put("p_action", action).put("p_payload", payload)
        if (key != null) body.put("p_key", key)
        return rpc("talk_action", body)
    }

    /** scope: all | drug | mine | saved | followed | combined. cursor is "" for the first page. */
    suspend fun feed(scope: String = "all", drugId: String = "", cursor: String = "") =
        action("feed", JSONObject().put("scope", scope).put("drug_id", drugId).put("cursor", cursor))

    suspend fun post(id: String) = action("post", JSONObject().put("id", id))
    /**
     * Home feed: foryou | following | trending, optional hashtag filter, cursor paging.
     * [drug] must be the exact talk_posts.drug_id string (read from a post), never a product id or a display name.
     */
    suspend fun feed2(scope: String = "foryou", tag: String = "", cursor: String = "", drug: String = ""): ApiResult {
        val body = JSONObject().put("p_scope", scope).put("p_tag", tag).put("p_cursor", cursor).put("p_limit", 20).put("p_drug", drug)
        val first = rpc("talk_feed", body)
        if (!isTokenFailure(first)) return first
        // One silent refresh, one retry. A session that is merely stale recovers here and the person
        // never sees anything; a session that is genuinely gone comes back as a token failure again and
        // the screen asks them to sign in.
        if (!AuthStore.refreshSession()) return first
        return rpc("talk_feed", body)
    }

    /** Top hashtags with post counts: {data:{tags:[{tag,count}]}}. */
    suspend fun hashtags() = rpc("talk_hashtags", JSONObject().put("p_limit", 14))

    /** One vote per member per poll; returns {ok, poll}. */
    suspend fun pollVote(postId: String, idx: Int) = rpc("talk_poll_vote", JSONObject().put("p_post", postId).put("p_idx", idx))

    /** Repost on/off; returns {ok, reposts, mine}. */
    suspend fun repost(postId: String, on: Boolean) = rpc("talk_repost", JSONObject().put("p_post", postId).put("p_on", on))

    /** Attach poll options (2..4 strings) to a post the caller owns. */
    suspend fun setPoll(postId: String, options: org.json.JSONArray) =
        rpc("talk_set_poll", JSONObject().put("p_post", postId).put("p_options", options))

    /** type: "opinion" or "experience"; language: "ar" or "en"; catalog: legacy_market | legacy_ingredient | newcatalog_drug. */
    suspend fun createPost(catalog: String, drugId: String, type: String, title: String, body: String, language: String, poll: org.json.JSONArray? = null) =
        action("create", JSONObject().put("catalog", catalog).put("drug_id", drugId).put("type", type)
            .put("title", title).put("body", body).put("language", language)
            .also { if (poll != null) it.put("poll", poll) }, UUID.randomUUID().toString())

    /** target_type: post | comment; vote: 1, -1 or null to clear. */
    suspend fun vote(targetType: String, targetId: String, vote: Int?) =
        action("vote", JSONObject().put("target_type", targetType).put("target_id", targetId).put("vote", vote ?: JSONObject.NULL))

    suspend fun comment(postId: String, body: String) =
        action("comment", JSONObject().put("post_id", postId).put("body", body).put("key", UUID.randomUUID().toString()))

    suspend fun save(postId: String, saved: Boolean) =
        action("save", JSONObject().put("post_id", postId).put("saved", saved))

    suspend fun report(postId: String, reason: String, note: String) =
        action("report", JSONObject().put("post_id", postId).put("reason", reason).put("note", note))

    suspend fun deletePost(id: String, expectedVersion: Int) = action("delete_post", JSONObject().put("id", id).put("expected_version", expectedVersion))
    suspend fun editPost(id: String, expectedVersion: Int, title: String, body: String) =
        action("edit_post", JSONObject().put("id", id).put("expected_version", expectedVersion).put("title", title).put("body", body))

    /** Ratings: summary (POST) and the user's own rating (PUT 1..5). Revision is the 64-hex id registered server side. */
    /** Ratings now run on Supabase (users project) through security-definer RPCs, not the PHP endpoint. */
    private suspend fun rpc(name: String, body: JSONObject): ApiResult {
        val first = rpcOnce(name, body)
        if (!first.ok && (first.status == 401 || first.error == "AUTH_REQUIRED")) {
            if (AuthStore.refreshSession()) return rpcOnce(name, body)
        }
        return first
    }

    /** The same call with no user session: the publishable key only. Only for checks the server grants to anon. */
    private suspend fun rpcPublic(name: String, body: JSONObject): ApiResult = withContext(Dispatchers.IO) {
        var c: HttpURLConnection? = null
        try {
            c = (URL(BuildConfig.AUTH_URL.trimEnd('/') + "/rest/v1/rpc/" + name).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 10000; readTimeout = 15000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
            }
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(text) } catch (_: Exception) {
                try { JSONObject().put("items", org.json.JSONArray(text)) } catch (_: Exception) { null }
            }
            if (code in 200..299) ApiResult(true, code, json, null)
            else ApiResult(false, code, json, json?.optString("message")?.takeIf { it.isNotBlank() } ?: "HTTP_$code")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { ApiResult(false, 0, null, "NETWORK") }
        finally { c?.disconnect() }
    }

    private suspend fun rpcOnce(name: String, body: JSONObject): ApiResult = withContext(Dispatchers.IO) {
        val token = AuthStore.accessToken?.takeIf { it.isNotBlank() } ?: return@withContext ApiResult(false, 401, null, "AUTH_REQUIRED")
        var c: HttpURLConnection? = null
        try {
            c = (URL(BuildConfig.AUTH_URL.trimEnd('/') + "/rest/v1/rpc/" + name).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; connectTimeout = 10000; readTimeout = 15000; doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                setRequestProperty("Authorization", "Bearer $token")
            }
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val srv = c.getHeaderFieldDate("Date", 0L)
            if (srv > 0L) clockSkewMs = srv - System.currentTimeMillis()
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            // Some RPCs answer with a bare JSON array (hashtags, plain row lists). Parsing that as an
            // object threw, the caller saw null and fell back to placeholder data, so wrap arrays as
            // {"items": [...]} and let callers read .items.
            val json = try { JSONObject(text) } catch (_: Exception) {
                try { JSONObject().put("items", org.json.JSONArray(text)) } catch (_: Exception) { null }
            }
            if (code in 200..299) ApiResult(true, code, json, null)
            else ApiResult(false, code, json, json?.optString("message")?.takeIf { it.isNotBlank() } ?: "HTTP_$code")
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) { ApiResult(false, 0, null, "NETWORK") }
        finally { c?.disconnect() }
    }

    suspend fun ratingSummary(drugId: String, revision: String) =
        rpc("talk_rating_summary", JSONObject().put("p_drug", drugId).put("p_rev", revision))

    /** Rating with an optional comment, stored together in one transaction on the server (comment needs a rating). */
    suspend fun rate(drugId: String, revision: String, rating: Int, comment: String? = null): ApiResult {
        val body = JSONObject().put("p_drug", drugId).put("p_rev", revision).put("p_rating", rating)
        comment?.trim()?.takeIf { it.isNotEmpty() }?.let { body.put("p_comment", it) }
        return rpc("talk_rate", body)
    }

    fun items(r: ApiResult): JSONArray = r.data?.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()

    // ---- Author actions (content-keyed: the app never sees another user's id) ----
    /** action: block_author | unblock_author | report_author. Give postId or commentId. reason: spam|abuse|misinformation|privacy|other. */
    suspend fun authorAction(action: String, postId: String? = null, commentId: String? = null, reason: String = "other", note: String = ""): ApiResult {
        val p = JSONObject()
        if (commentId != null) p.put("comment_id", commentId) else p.put("post_id", postId ?: "")
        if (action == "report_author") p.put("reason", reason).put("note", note)
        return rpc("talk_author_action", JSONObject().put("p_action", action).put("p_payload", p))
    }

    /** Users the signed-in user blocked: items of {user_id, first_name, created_at}. */
    suspend fun blockedList() = action("blocked_list", JSONObject())
    suspend fun unblock(userId: String) = action("unblock", JSONObject().put("user_id", userId))

    /** Block a member from their profile. Blocking hides their posts, their profile and messages, both ways. */
    suspend fun block(userId: String) = action("block", JSONObject().put("user_id", userId))

    /** Public profile of a talk author: {author: {id, first_name, role, verified, joined_epoch, post_count, likes_received, follower_count, following}, posts: [...]}. */
    suspend fun publicProfile(authorId: String) = rpc("talk_public_profile", JSONObject().put("p_author_id", authorId))

    /** Private messages: {items:[{thread_id, other_id, first_name, role, verified, last_body, last_epoch, unread}]}. */
    suspend fun dmThreads() = rpc("talk_dm", JSONObject().put("p_action", "threads").put("p_payload", JSONObject()))

    /** One thread with a member (created on first open): {thread_id, other:{...}, items:[{id, sender_id, body, created_epoch}]}. */
    suspend fun dmThread(otherId: String) =
        rpc("talk_dm", JSONObject().put("p_action", "thread").put("p_payload", JSONObject().put("other_id", otherId)))

    suspend fun dmSend(otherId: String, body: String) =
        rpc("talk_dm", JSONObject().put("p_action", "send").put("p_payload", JSONObject().put("other_id", otherId).put("body", body)))

    /** Presence: marks this user online now (the other side sees it for 70 seconds). */
    suspend fun dmHeartbeat() = rpc("talk_dm", JSONObject().put("p_action", "heartbeat").put("p_payload", JSONObject()))

    /** Tells the server this user is typing in the thread with otherId (seen for 6 seconds). */
    suspend fun dmTyping(otherId: String) =
        rpc("talk_dm", JSONObject().put("p_action", "typing").put("p_payload", JSONObject().put("other_id", otherId)))

    /** Public profile extras: unique handle plus optional location, bio and specialty chips. */
    suspend fun setMyProfile(handle: String, location: String, bio: String, specialties: List<String>) = rpc(
        "set_my_profile",
        JSONObject().put("p_handle", handle).put("p_location", location).put("p_bio", bio)
            .put("p_specialties", JSONArray().apply { specialties.forEach { put(it) } })
    )

    /** Save the face the person picked at signup: an index inside their role avatar set. */
    suspend fun setMyAvatar(variant: Int) = rpc("set_my_avatar", JSONObject().put("p_variant", variant))

    /**
     * Handle availability. Sign-up needs this before the account exists, and [rpc] refuses to run
     * without a session (it returns AUTH_REQUIRED before any request leaves the phone), which is why
     * sign-up used to fail on every device with a "check your connection" message. talk_handle_check
     * is granted to anon on the server, so the same call goes out with the publishable key when there
     * is no session yet.
     */
    suspend fun handleCheck(handle: String): ApiResult {
        val body = JSONObject().put("p_handle", handle)
        return if (AuthStore.accessToken?.isNotBlank() == true) rpc("talk_handle_check", body)
        else rpcPublic("talk_handle_check", body)
    }

    /** My own public profile fields (handle, location, bio, specialties) for the edit screen. */
    suspend fun myProfile() = rpc("my_profile", JSONObject())

    /** Follow or unfollow another talk author; the Following tab lists followed drugs and followed people. */
    suspend fun followUser(authorId: String, follow: Boolean) =
        action(if (follow) "follow_user" else "unfollow_user", JSONObject().put("author_id", authorId))

    // ---- Professional verification ----
    /** status: none|pending|under_review|verified|rejected (as stored), note, docs, submitted_at, decision_reason. */
    suspend fun myVerification() = rpc("my_verification", JSONObject())

    /** Reports this device and app version; server keeps one row per user (user_devices). Silent on failure. */
    suspend fun reportDevice(model: String, os: String, appVersion: String) =
        rpc("report_device", JSONObject().put("p_model", model).put("p_os", os).put("p_app", appVersion))

    /** Records the app's current language so server notifications render in it. Silent on failure. */
    suspend fun reportLanguage(arabic: Boolean) =
        rpc("set_lang", JSONObject().put("p_lang", if (arabic) "ar" else "en"))

    /** Private notifications for the signed-in user: {unread: n, items: [{id,title,body,created_at,read_at}]}. */
    suspend fun myNotifications() = rpc("my_notifications", JSONObject())

    suspend fun markNotificationRead(id: String) = rpc("mark_notification_read", JSONObject().put("p_id", id))

    suspend fun notifDelete(id: String) = rpc("notif_action", JSONObject().put("p_action", "delete").put("p_id", id))

    suspend fun notifDeleteAll() = rpc("notif_action", JSONObject().put("p_action", "delete_all"))

    /**
     * Saves this device's FCM registration token so the panel can push private notifications.
     *
     * The package name travels with the token: the pre-rebrand app and this one register into the
     * same table, and without it the server cannot tell which app a token belongs to, so every
     * version notice was also delivered to the old app (19 Dec 2026).
     */
    suspend fun savePushToken(token: String) =
        rpc(
            "save_push_token",
            JSONObject()
                .put("p_token", token)
                .put("p_platform", "android")
                .put("p_app_package", BuildConfig.APPLICATION_ID),
        )

    suspend fun requestVerification(paths: List<String>, note: String): ApiResult {
        val docs = JSONArray(); paths.forEach { docs.put(JSONObject().put("path", it)) }
        val body = JSONObject().put("p_docs", docs)
        if (note.isNotBlank()) body.put("p_note", note.trim())
        return rpc("request_verification", body)
    }

    /** The signed-in user's id (sub claim), for telling my messages from the other side's. */
    fun currentUserId(): String? = userIdFromToken()

    private fun userIdFromToken(): String? {
        // A block body: this function answers "no id" with a return, and Kotlin forbids a return in
        // an expression body (the same rule that stopped run 463 in the backup manager).
        return try {
            val part = AuthStore.accessToken?.split('.')?.getOrNull(1) ?: return null
            val json = String(android.util.Base64.decode(part, android.util.Base64.URL_SAFE or android.util.Base64.NO_PADDING or android.util.Base64.NO_WRAP), Charsets.UTF_8)
            JSONObject(json).optString("sub").takeIf { it.isNotBlank() }
        } catch (_: Throwable) { null }
    }

    const val MAX_DOC_BYTES = 5 * 1024 * 1024
    const val MAX_DOCS = 5
    val DOC_TYPES = mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp", "application/pdf" to "pdf")

    private suspend fun uploadStorageObject(bucket: String, path: String, bytes: ByteArray, mime: String): ApiResult {
        suspend fun attempt(token: String): Int {
            val c = URL(BuildConfig.AUTH_URL.trimEnd('/') + "/storage/v1/object/" + bucket + "/" + path).openConnection() as HttpURLConnection
            return try {
                c.requestMethod = "POST"; c.connectTimeout = 15000; c.readTimeout = 60000; c.doOutput = true
                c.setRequestProperty("Content-Type", mime)
                c.setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                c.setRequestProperty("Authorization", "Bearer $token")
                c.setFixedLengthStreamingMode(bytes.size)
                c.outputStream.use { it.write(bytes) }
                c.responseCode
            } finally {
                c.disconnect()
            }
        }
        val token = AuthStore.accessToken ?: return ApiResult(false, 401, null, "AUTH_REQUIRED")
        return try {
            var code = attempt(token)
            if (code == 401 && AuthStore.refreshSession()) {
                val refreshed = AuthStore.accessToken
                if (refreshed != null) code = attempt(refreshed)
            }
            if (code in 200..299) ApiResult(true, code, JSONObject().put("path", path), null)
            else ApiResult(false, code, null, "HTTP_$code")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            ApiResult(false, 0, null, "NETWORK")
        }
    }

    /** Uploads one file to the private verification-docs bucket under <uid>/. Returns the storage path in data.path. */
    suspend fun uploadVerificationDoc(bytes: ByteArray, mime: String): ApiResult = withContext(Dispatchers.IO) {
        val ext = DOC_TYPES[mime] ?: return@withContext ApiResult(false, 0, null, "BAD_TYPE")
        if (bytes.isEmpty() || bytes.size > MAX_DOC_BYTES) return@withContext ApiResult(false, 0, null, "TOO_LARGE")
        val uid = userIdFromToken() ?: return@withContext ApiResult(false, 401, null, "AUTH_REQUIRED")
        val path = "$uid/${UUID.randomUUID()}.$ext"
        uploadStorageObject("verification-docs", path, bytes, mime)
    }

    // ---- Account: role/syndicate (locked once verified) and profile photo ----
    /** {role, avatar_path, syndicate_number, practice_status, verification_status: none|pending|approved|rejected...} */
    suspend fun myAccount() = rpc("my_account", JSONObject())

    /** Photos of other people, one call for a screenful: {avatars:[{id, path}]}. Only people with a photo come back. */
    suspend fun avatars(ids: org.json.JSONArray) = rpc("talk_avatars", JSONObject().put("p_ids", ids))

    /** Refused with LOCKED_VERIFIED by the server when the account is verified. */
    suspend fun updateMyProfessional(role: String, syndicate: String, practice: String) =
        rpc("update_my_professional", JSONObject().put("p_role", role).put("p_syndicate", syndicate).put("p_practice", practice))

    suspend fun setMyAvatar(path: String) = rpc("set_my_avatar", JSONObject().put("p_path", path))

    const val MAX_AVATAR_BYTES = 5 * 1024 * 1024
    val AVATAR_TYPES = mapOf("image/jpeg" to "jpg", "image/png" to "png", "image/webp" to "webp")

    /** Uploads a picked image file to the private avatars bucket under <uid>/, then records it on the profile. */
    suspend fun uploadAvatar(bytes: ByteArray, mime: String): ApiResult = withContext(Dispatchers.IO) {
        val ext = AVATAR_TYPES[mime] ?: return@withContext ApiResult(false, 0, null, "BAD_TYPE")
        if (bytes.isEmpty() || bytes.size > MAX_AVATAR_BYTES) return@withContext ApiResult(false, 0, null, "TOO_LARGE")
        val uid = userIdFromToken() ?: return@withContext ApiResult(false, 401, null, "AUTH_REQUIRED")
        val path = "$uid/${UUID.randomUUID()}.$ext"
        val uploaded = uploadStorageObject("avatars", path, bytes, mime)
        if (!uploaded.ok) return@withContext uploaded
        setMyAvatar(path).let { if (it.ok) ApiResult(true, 200, JSONObject().put("path", path), null) else it }
    }

    /** Downloads the signed-in user's avatar (private bucket, own token). Null on any failure. */
    suspend fun avatarBytes(path: String): ByteArray? = withContext(Dispatchers.IO) {
        suspend fun fetch(token: String): Pair<Int, ByteArray?> {
            val c = URL(BuildConfig.AUTH_URL.trimEnd('/') + "/storage/v1/object/authenticated/avatars/" + path).openConnection() as HttpURLConnection
            return try {
                c.connectTimeout = 10000; c.readTimeout = 20000
                c.setRequestProperty("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                c.setRequestProperty("Authorization", "Bearer $token")
                val code = c.responseCode
                code to (if (code in 200..299) c.inputStream.use { it.readBytes() } else null)
            } finally {
                c.disconnect()
            }
        }
        val token = AuthStore.accessToken ?: return@withContext null
        try {
            val (code, bytes) = fetch(token)
            if (code == 401 && AuthStore.refreshSession()) {
                val refreshed = AuthStore.accessToken ?: return@withContext null
                return@withContext fetch(refreshed).second
            }
            bytes
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
