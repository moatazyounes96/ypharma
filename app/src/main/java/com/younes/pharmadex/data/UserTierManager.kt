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
    private val defLimit: Int // the real ceiling of the plan's 12-hour window
) {
    // His rules, 31 Dec 2026: the window renews every 12 hours, and "Unlimited" is a plan name with a
    // real ceiling of 100 - it was never an infinite value. There is no -1 any more: a plan with no
    // number would have to be enforced somewhere else, and that is what made every account read
    // "ما لا نهاية" on the panel.
    FREE("free", "Free", "مجاني", 20),
    PRO("pro", "Pro (Pharmacist)", "احترافي (صيدلي)", 50),
    UNLIMITED("unlimited", "Unlimited (Pharmacy)", "غير محدود (صيدلية)", 100);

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
    /**
     * A limit has to be a real positive ceiling. The endpoint this reads (tiers-api.php) has been
     * answering Cloudflare 1016 for a while, so a phone that fetched it back when it worked may still
     * carry a cached -1 for "unlimited" - and a -1 read as a ceiling blocks every search at once. A
     * number that cannot be a ceiling is ignored, and the plan's own default stands (31 Dec 2026).
     */
    fun limit(id: String): Int? = row(id)?.takeIf { it.has("daily_limit") }?.optInt("daily_limit")?.takeIf { it > 0 }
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
    private const val KEY_WINDOW_START = "quota_window_start"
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

    private val todayString: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** The window the owner set on 31 Dec 2026: the allowance renews every 12 hours. */
    private val windowMs: Long = 12L * 60L * 60L * 1000L

    /**
     * Rolls the counting window when its 12 hours are up, and reads the count when they are not.
     *
     * A calendar-day reset was the old rule; it gave a person a fresh allowance at midnight whatever
     * they had used, and nothing told them when the next one came. The window now starts at the first
     * search after a reset, and [quotaResetsAtMillis] is the exact moment it comes back.
     */
    private fun checkAndResetDailyCount() {
        if (!::prefs.isInitialized) return
        val start = prefs.getLong(KEY_WINDOW_START, 0L)
        val now = System.currentTimeMillis()
        if (start <= 0L || now >= start + windowMs) {
            searchesUsedToday = 0
            prefs.edit()
                .putLong(KEY_WINDOW_START, now)
                .putString(KEY_SEARCH_DATE, todayString)
                .putInt(KEY_SEARCH_COUNT, 0)
                .apply()
        } else {
            searchesUsedToday = prefs.getInt(KEY_SEARCH_COUNT, 0)
        }
    }

    /** When the current allowance comes back, as an instant. */
    val quotaResetsAtMillis: Long
        get() {
            if (!::prefs.isInitialized) return System.currentTimeMillis() + windowMs
            val start = prefs.getLong(KEY_WINDOW_START, 0L)
            return if (start <= 0L) System.currentTimeMillis() + windowMs else start + windowMs
        }

    /** The same moment as a clock time, "2:03" - the owner asked for the hour and the minute. */
    fun quotaResetsAtClock(arabic: Boolean): String {
        val f = SimpleDateFormat("h:mm a", if (arabic) Locale("ar") else Locale.US)
        return f.format(Date(quotaResetsAtMillis))
    }

    val remainingSearchesToday: Int
        get() {
            checkAndResetDailyCount()
            val remaining = currentTier.dailyLimit - searchesUsedToday
            return if (remaining < 0) 0 else remaining
        }

    val hasSearchesRemaining: Boolean
        get() {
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
            return isEnforcementActive && searchesUsedToday >= currentTier.dailyLimit
        }

    fun consumeSearch(): Boolean {
        checkAndResetDailyCount()
        if (isEnforcementActive && searchesUsedToday >= currentTier.dailyLimit) {
            return false
        }
        searchesUsedToday++
        if (::prefs.isInitialized) prefs.edit()
            .putString(KEY_SEARCH_DATE, todayString)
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
    private fun rank(t: UserTier): Int = when (t) { UserTier.UNLIMITED -> 2; UserTier.PRO -> 1; UserTier.FREE -> 0 }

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
                    android.os.Handler(android.os.Looper.getMainLooper()).post {
                        if (rank(server) > rank(UserTierManager.currentTier)) UserTierManager.setTier(server)
                        UserTierManager.updatePlanExpiry(exp)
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
