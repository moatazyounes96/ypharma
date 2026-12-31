package com.younes.pharmadex.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * User subscription tiers determining daily search quota
 */
enum class UserTier(
    val id: String,
    private val defNameEn: String,
    private val defNameAr: String,
    private val defLimit: Int // searches in one 12-hour window; there is no unlimited tier any more
) {
    // His ladder, four levels (owner through main, 31 Dec 2026): 20 / 50 / 100 / 200. FREE stays at
    // 20, PRO moves from 150 to 100, the new `plus` id takes 50, and the old `unlimited` id keeps its
    // name on the wire but is a finite 200 - nothing in the app is unlimited now, so the -1 arms
    // below can no longer be reached.
    FREE("free", "Free", "مجاني", 20),
    PLUS("plus", "Plus", "بلس", 50),
    PRO("pro", "Pro (Pharmacist)", "احترافي (صيدلي)", 100),
    UNLIMITED("unlimited", "Pharmacy (200)", "صيدلية (٢٠٠)", 200);

    /** Name / limit come from the admin dashboard (tiers-api.php) when available, else the defaults above. */
    val nameEn: String get() = TierRemote.nameEn(id) ?: defNameEn
    val nameAr: String get() = TierRemote.nameAr(id) ?: defNameAr
    val dailyLimit: Int get() = TierRemote.limit(id) ?: defLimit
    val enabled: Boolean get() = TierRemote.enabled(id)

    companion object {
        fun fromId(id: String?): UserTier = entries.firstOrNull { it.id == id } ?: FREE
    }
}

/** Tier settings managed from the admin dashboard. Cached locally; refreshed on app start. */
object TierRemote {
    private const val URL = "https://cdn.pharmadex.workers.dev/tiers-api.php"
    private var prefs: SharedPreferences? = null
    @Volatile private var json: org.json.JSONObject? = null
    var version by mutableIntStateOf(0)
        private set

    fun init(ctx: Context) {
        prefs = ctx.getSharedPreferences("pd_tier_remote", Context.MODE_PRIVATE)
        json = try { prefs?.getString("cfg", null)?.let { org.json.JSONObject(it) } } catch (_: Exception) { null }
        Thread {
            try {
                val c = okhttp3.OkHttpClient.Builder().callTimeout(10, java.util.concurrent.TimeUnit.SECONDS).build()
                val r = c.newCall(okhttp3.Request.Builder().url(URL).build()).execute()
                r.use { if (it.isSuccessful) {
                    val body = it.body?.string().orEmpty()
                    val j = org.json.JSONObject(body)
                    if (j.has("tiers")) { json = j; prefs?.edit()?.putString("cfg", body)?.apply(); version++ }
                } }
            } catch (_: Exception) { /* offline: keep cached/default */ }
        }.start()
    }

    private fun row(id: String): org.json.JSONObject? {
        val a = json?.optJSONArray("tiers") ?: return null
        for (i in 0 until a.length()) { val o = a.optJSONObject(i); if (o != null && o.optString("id") == id) return o }
        return null
    }
    fun nameEn(id: String): String? = row(id)?.optString("name_en")?.takeIf { it.isNotBlank() }
    fun nameAr(id: String): String? = row(id)?.optString("name_ar")?.takeIf { it.isNotBlank() }
    fun limit(id: String): Int? = row(id)?.takeIf { it.has("daily_limit") }?.optInt("daily_limit")
    /**
     * F9: this used to end in `?: (id == "free" || true)`, a tautology that made the whole expression
     * always true and hid the real default. The default is now stated once: a tier the admin
     * dashboard has not disabled is enabled.
     */
    fun enabled(id: String): Boolean = row(id)?.optBoolean("enabled", true) ?: true
    /** Admin switch for enforcing the daily cap; null = not set remotely. */
    fun enforce(): Boolean? = json?.takeIf { it.has("enforce") }?.optBoolean("enforce")
}

/**
 * Client-side daily search quota tracker.
 * - Enforces daily limits based on user tier (Default: Free = 20 searches/day).
 * - Resets automatically every day (calendar day based on device date).
 * - No remote user accounts or tracking required.
 */
object UserTierManager {
    private const val PREFS_NAME = "pd_user_tier_prefs"
    private const val KEY_TIER = "user_tier"
    private const val KEY_SEARCH_DATE = "last_search_date"
    private const val KEY_SEARCH_COUNT = "daily_search_count"

    private lateinit var prefs: SharedPreferences

    var currentTier by mutableStateOf(UserTier.FREE)
        private set

    /** Expiry (ISO) of the server-side plan, when it has one. Null means free or never expires. */
    var planExpiresIso by mutableStateOf<String?>(null)
        private set

    /** Server refresh (TierServer) records the plan expiry through here. */
    fun updatePlanExpiry(iso: String?) { planExpiresIso = iso }

    var searchesUsedToday by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTierId = prefs.getString(KEY_TIER, UserTier.FREE.id)
        currentTier = UserTier.fromId(savedTierId)
        TierRemote.init(context)
        TierServer.refresh()
        checkAndResetDailyCount()
    }

    // ------------------------------------------------------------ the 12-hour window
    // His rule (31 Dec 2026): the allowance comes back in full every 12 hours, nothing carries over,
    // and the 12 hours are counted from the account's own creation time rather than from midnight.
    // The app keeps no account creation time today, and tiers-api.php does not send one, so the anchor
    // is the moment this phone first saw the signed-in account; setAccountCreatedAt() hands the anchor
    // to the server's own field the day that field exists. A window is 12 hours wide, index 0 at the
    // anchor, and the counter belongs to the window index - a new index is a full allowance again.
    private const val KEY_ANCHOR = "account_seen_at"
    private const val KEY_WINDOW = "quota_window_index"
    private const val WINDOW_MS = 12L * 60L * 60L * 1000L

    private fun anchorMs(): Long {
        val saved = prefs.getLong(KEY_ANCHOR, 0L)
        if (saved > 0L) return saved
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_ANCHOR, now).apply()
        return now
    }

    /** The account's real creation time, when the server starts sending one. */
    fun setAccountCreatedAt(epochMs: Long?) {
        if (!::prefs.isInitialized || epochMs == null || epochMs <= 0L) return
        prefs.edit().putLong(KEY_ANCHOR, epochMs).apply()
        checkAndResetDailyCount()
    }

    private fun windowIndex(): Long {
        val anchor = anchorMs()
        val now = System.currentTimeMillis()
        return if (now <= anchor) 0L else (now - anchor) / WINDOW_MS
    }

    /** When the current window ends and the whole allowance comes back. */
    val nextRenewalAt: Long
        get() = if (!::prefs.isInitialized) 0L else anchorMs() + (windowIndex() + 1) * WINDOW_MS

    private fun checkAndResetDailyCount() {
        if (!::prefs.isInitialized) return
        val idx = windowIndex()
        val last = prefs.getLong(KEY_WINDOW, -1L)
        if (last != idx) {
            searchesUsedToday = 0
            prefs.edit()
                .putLong(KEY_WINDOW, idx)
                .putInt(KEY_SEARCH_COUNT, 0)
                .apply()
        } else {
            searchesUsedToday = prefs.getInt(KEY_SEARCH_COUNT, 0)
        }
    }

    val remainingSearchesToday: Int
        get() {
            checkAndResetDailyCount()
            if (currentTier.dailyLimit == -1) return -1 // Unlimited
            val remaining = currentTier.dailyLimit - searchesUsedToday
            return if (remaining < 0) 0 else remaining
        }

    val hasSearchesRemaining: Boolean
        get() {
            if (currentTier.dailyLimit == -1) return true
            return remainingSearchesToday > 0
        }

    /**
     * Consumes one search query if allowed.
     * Returns true if allowed, false if daily quota exceeded.
     */
    /**
     * TEMPORARY (owner request): the daily search cap is lifted so the app can be tested freely.
     * Searches and drug-detail opens are still COUNTED. Set to true to re-enable the cap.
     *
     * F9: this is a deliberate owner decision, not a bug - it is left at false on purpose and is
     * documented in CHANGES.md. The remote `enforce` flag from the admin dashboard still wins when
     * it is present, so the cap can be switched on server-side without shipping a new build.
     */
    /**
     * Daily quota enforcement: active by default so every drug-detail view counts as 1 search and
     * blocks once the tier's daily cap is reached. Remote admin `enforce` flag can still override.
     */
    const val ENFORCE_DAILY_LIMIT = true

    val isEnforcementActive: Boolean
        get() = TierRemote.enforce() ?: ENFORCE_DAILY_LIMIT

    val isQuotaBlocked: Boolean
        get() {
            checkAndResetDailyCount()
            return isEnforcementActive && currentTier.dailyLimit != -1 && searchesUsedToday >= currentTier.dailyLimit
        }

    fun consumeSearch(): Boolean {
        checkAndResetDailyCount()
        if (isEnforcementActive && currentTier.dailyLimit != -1 && searchesUsedToday >= currentTier.dailyLimit) {
            return false
        }
        searchesUsedToday++
        if (::prefs.isInitialized) prefs.edit()
            .putLong(KEY_WINDOW, windowIndex())
            .putInt(KEY_SEARCH_COUNT, searchesUsedToday)
            .apply()
        return true
    }

    /**
     * Upgrade / change tier (e.g., from settings or subscription sheet)
     */
    fun setTier(tier: UserTier) {
        currentTier = tier
        if (::prefs.isInitialized) prefs.edit().putString(KEY_TIER, tier.id).apply()
        checkAndResetDailyCount()
    }
}


// ---- Server-side plans (invite codes) ----
/** Result of a redeem attempt: ok carries the new tier + expiry (ISO); error carries the server code. */
class RedeemResult(val ok: Boolean, val tier: UserTier?, val expiresAtIso: String?, val error: String?)

/**
 * Plan stored on the account (invite-code redemptions), enforced in the database.
 * A higher server plan is applied to the local tier; the server never DOWNGRADES a
 * locally held plan, so nothing here changes any existing local tier behavior.
 */
object TierServer {
    private fun rank(t: UserTier): Int = when (t) {
        UserTier.UNLIMITED -> 3
        UserTier.PRO -> 2
        UserTier.PLUS -> 1
        UserTier.FREE -> 0
    }

    /**
     * The account's own creation time, when the API sends it (owner through main, 31 Dec 2026): the
     * 12-hour quota window is anchored on it. Several shapes are accepted because the field is new;
     * anything unparseable is null and the app keeps its own first-seen anchor rather than guessing.
     */
    private fun epochOf(iso: String?): Long? {
        val t = iso?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
        )
        for (pat in patterns) {
            try {
                val f = SimpleDateFormat(pat, Locale.US)
                if (!pat.contains("XXX")) f.timeZone = java.util.TimeZone.getTimeZone("UTC")
                f.parse(t)?.let { return it.time }
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun post(name: String, body: org.json.JSONObject): Pair<Int, org.json.JSONObject?> {
        val token = AuthStore.accessToken?.takeIf { it.isNotBlank() } ?: return 401 to null
        return try {
            val c = java.net.URL(com.younes.pharmadex.BuildConfig.AUTH_URL.trimEnd('/') + "/rest/v1/rpc/" + name).openConnection() as java.net.HttpURLConnection
            c.requestMethod = "POST"; c.connectTimeout = 10000; c.readTimeout = 15000; c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.setRequestProperty("apikey", com.younes.pharmadex.BuildConfig.AUTH_PUBLISHABLE_KEY)
            c.setRequestProperty("Authorization", "Bearer $token")
            c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
            val j = try { org.json.JSONObject(text) } catch (_: Throwable) { null }
            code to j
        } catch (e: Throwable) { 0 to null }
    }

    /** App start / settings open: adopt a higher account plan from the server. Never lowers the current tier. */
    fun refresh() {
        Thread {
            try {
                val (code, j) = post("my_tier", org.json.JSONObject())
                if (code in 200..299 && j != null) {
                    val server = UserTier.fromId(j.optString("tier", "free"))
                    val exp = if (j.isNull("expires_at")) null else j.optString("expires_at")
                    val created = if (j.isNull("created_at")) null else j.optString("created_at")
                    val createdMs = epochOf(created)
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (rank(server) > rank(UserTierManager.currentTier)) UserTierManager.setTier(server)
                        UserTierManager.updatePlanExpiry(exp)
                        // The real account creation time, so the 12-hour window counts from the day
                        // the account was made and not the day this phone signed in.
                        UserTierManager.setAccountCreatedAt(createdMs)
                    }
                }
            } catch (_: Exception) { /* offline or signed out: keep local tier */ }
        }.start()
    }

    /** Redeem an invite code. Server codes: INVALID | EXPIRED | LOWER_PLAN | RATE_LIMIT | AUTH. Callback runs on the main thread. */
    fun redeem(code: String, cb: (RedeemResult) -> Unit) {
        Thread {
            val r = try {
                val (st, j) = post("redeem_invite_code", org.json.JSONObject().put("p_code", code))
                when {
                    st == 401 -> RedeemResult(false, null, null, "AUTH")
                    j == null -> RedeemResult(false, null, null, "NETWORK")
                    j.optBoolean("ok") -> {
                        val t = UserTier.fromId(j.optString("tier"))
                        val exp = if (j.isNull("expires_at")) null else j.optString("expires_at")
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            UserTierManager.setTier(t)
                            UserTierManager.updatePlanExpiry(exp)
                        }
                        RedeemResult(true, t, exp, null)
                    }
                    else -> RedeemResult(false, null, null, j.optString("error", "INVALID"))
                }
            } catch (e: Throwable) { RedeemResult(false, null, null, "NETWORK") }
            android.os.Handler(android.os.Looper.getMainLooper()).post { cb(r) }
        }.start()
    }

    /** "2027-01-30T22:00:00+00:00" -> "30 يناير 2027" (ar) or "30 Jan 2027" (en). Falls back to the date part. */
    fun fmtPlanDate(iso: String?, arabic: Boolean): String {
        if (iso.isNullOrBlank()) return ""
        return try {
            val clean = iso.replace('T', ' ').take(16)
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
            val d = sdf.parse(clean) ?: return iso.take(10)
            com.younes.pharmadex.DateText.format(d.time, if (arabic) "d MMMM yyyy" else "d MMM yyyy", arabic)
        } catch (_: Exception) { iso.take(10) }
    }
}
