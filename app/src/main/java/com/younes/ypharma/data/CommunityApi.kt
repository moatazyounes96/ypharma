package com.younes.ypharma.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Client for the live kineticegypt community and ratings API (server code already deployed and enabled).
 * Every call needs the signed-in user's Supabase access token. Nothing here is invented: errors come back as codes.
 */
object CommunityApi {
    private const val BASE = "https://ypharma.kineticegypt.com"

    /** Server time minus device time, in ms, learned from the HTTP Date header, so relative times do not depend on the phone clock. */
    @Volatile var clockSkewMs: Long = 0L
    fun nowSec(): Long = (System.currentTimeMillis() + clockSkewMs) / 1000

    class ApiResult(val ok: Boolean, val status: Int, val data: JSONObject?, val error: String?)

    private suspend fun call(path: String, method: String, body: JSONObject, idempotencyKey: String? = null): ApiResult {
        val first = callOnce(path, method, body, idempotencyKey)
        // Expired or missing access token: refresh once with the stored refresh token, then retry.
        if (!first.ok && (first.status == 401 || first.error == "AUTH_REQUIRED" || first.error == "UNAUTHORIZED" || first.error == "INVALID_TOKEN")) {
            if (AuthStore.refreshSession()) return callOnce(path, method, body, idempotencyKey)
        }
        return first
    }

    private suspend fun callOnce(path: String, method: String, body: JSONObject, idempotencyKey: String? = null): ApiResult =
        withContext(Dispatchers.IO) {
            val token = AuthStore.accessToken?.takeIf { it.isNotBlank() } ?: return@withContext ApiResult(false, 401, null, "AUTH_REQUIRED")
            try {
                val c = URL(BASE + path).openConnection() as HttpURLConnection
                c.requestMethod = method
                c.connectTimeout = 10000; c.readTimeout = 15000
                c.doOutput = true
                c.setRequestProperty("Content-Type", "application/json")
                c.setRequestProperty("Authorization", "Bearer $token")
                if (idempotencyKey != null) c.setRequestProperty("Idempotency-Key", idempotencyKey)
                c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = c.responseCode
                c.getHeaderFieldDate("Date", 0L).takeIf { it > 0 }?.let { clockSkewMs = it - System.currentTimeMillis() }
                val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = try { JSONObject(text) } catch (_: Throwable) { null }
                if (code in 200..299) ApiResult(true, code, json, null)
                else {
                    val err = json?.optJSONObject("error")?.optString("code") ?: json?.optString("error")?.takeIf { it.isNotBlank() } ?: "HTTP_$code"
                    ApiResult(false, code, json, err)
                }
            } catch (e: Throwable) {
                ApiResult(false, 0, null, "NETWORK")
            }
        }

    private suspend fun action(action: String, payload: JSONObject, key: String? = null) =
        call("/15-community-api.php", "POST", JSONObject().put("action", action).put("payload", payload), key)

    /** scope: all | drug | mine | saved | followed | combined. cursor is "" for the first page. */
    suspend fun feed(scope: String = "all", drugId: String = "", cursor: String = "") =
        action("feed", JSONObject().put("scope", scope).put("drug_id", drugId).put("cursor", cursor))

    suspend fun post(id: String) = action("post", JSONObject().put("id", id))

    /** type: "opinion" or "experience"; language: "ar" or "en"; catalog: legacy_market | legacy_ingredient | newcatalog_drug. */
    suspend fun createPost(catalog: String, drugId: String, type: String, title: String, body: String, language: String) =
        action("create", JSONObject().put("catalog", catalog).put("drug_id", drugId).put("type", type)
            .put("title", title).put("body", body).put("language", language), UUID.randomUUID().toString())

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

    /** Ratings: summary (POST) and the user's own rating (PUT 1..5). Revision is the 64-hex id registered server side. */
    suspend fun ratingSummary(drugId: String, revision: String) =
        call("/8-ratings-api.php", "POST", JSONObject().put("drug_id", drugId).put("information_revision", revision))

    suspend fun rate(drugId: String, revision: String, rating: Int) =
        call("/8-ratings-api.php", "PUT", JSONObject().put("drug_id", drugId).put("information_revision", revision).put("rating", rating))

    fun items(r: ApiResult): JSONArray = r.data?.optJSONObject("data")?.optJSONArray("items") ?: JSONArray()
}
