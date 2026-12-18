package com.younes.pharmadex.data.v3

import com.younes.pharmadex.data.RetiredHosts

import com.younes.pharmadex.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * The one place that talks to the new pharmadex project (catalogue, details and clinical, schema "api").
 *
 * Reads need Accept-Profile: api and RPC POSTs need Content-Profile: api. An RPC sent with only
 * Accept-Profile returns 404 PGRST202 while table reads keep working, so BOTH headers go on every call.
 * Key, base URL and leaflet base URL come from BuildConfig, never from a call site, so the key can be
 * swapped (legacy anon JWT now, sb_publishable_ later) and the leaflet host can move without code changes.
 *
 * The users/auth/community/app_versions host is NOT served through here: it stays on public with no profile.
 */
object PdApi {
    const val PROFILE = "api"
    private val JSON = "application/json".toMediaType()
    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()
    }
    private val base: String get() = RetiredHosts.BASE.trimEnd('/') + "/rest/v1/"
    val leafletBase: String get() = RetiredHosts.BASE.trimEnd('/') + "/"

    private fun builder(path: String): Request.Builder = Request.Builder().url(base + path)
        .header("apikey", RetiredHosts.KEY)
        // A legacy anon key is a JWT and also goes as Bearer; an sb_publishable_ key is not a JWT and must not.
        .apply { if (RetiredHosts.KEY.startsWith("eyJ")) header("Authorization", "Bearer ${RetiredHosts.KEY}") }
        .header("Accept-Profile", PROFILE)
        .header("Content-Profile", PROFILE)

    /** GET a view, e.g. get("home_slides?select=*&order=sort_order"). Returns the JSON array. */
    suspend fun get(path: String): JSONArray = withContext(Dispatchers.IO) {
        client.newCall(builder(path).get().build()).execute().use { r ->
            val body = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw PdApiException(r.code, body)
            JSONArray(body)
        }
    }

    /** POST an RPC. Returns the raw body text so the caller can parse an object, an array or null. */
    suspend fun rpc(name: String, args: JSONObject): String = withContext(Dispatchers.IO) {
        val req = builder("rpc/$name").post(args.toString().toRequestBody(JSON)).header("Content-Type", "application/json").build()
        client.newCall(req).execute().use { r ->
            val body = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw PdApiException(r.code, body)
            body
        }
    }

    suspend fun rpcArray(name: String, args: JSONObject): JSONArray = JSONArray(rpc(name, args))

    /** drug_page returns the JSON literal null for an unknown id. */
    suspend fun rpcObjectOrNull(name: String, args: JSONObject): JSONObject? {
        val t = rpc(name, args).trim()
        return if (t.isEmpty() || t == "null") null else JSONObject(t)
    }
}

class PdApiException(val code: Int, val body: String) : Exception("pharmadex api $code: ${body.take(200)}")
