package com.younes.pharmadex.data

import android.content.Context
import android.content.SharedPreferences
import com.younes.pharmadex.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Real accounts through the project's Supabase Auth (the same identity system the community API and the
 * admin portal already validate). Passwords never touch the device store; only the session tokens do.
 * A professional role chosen at sign-up is only a REQUEST (stored as metadata); the verified role is set
 * server-side by an admin, so isVerified() reflects user.app_metadata and never the client's own wish.
 *
 * The access and refresh tokens are held in a Keystore-encrypted store (SecureStore); the remaining
 * fields are not secrets and stay in plain preferences.
 */
object AuthStore {
    enum class Result { OK, CONFIRM_EMAIL, EMPTY_ID, BAD_ID, SHORT_PASSWORD, MISMATCH, EXISTS, NOT_FOUND, WRONG_PASSWORD, UNCONFIRMED, VALIDATION, SESSION_EXPIRED, NETWORK, RATE_LIMIT, RESET_SENT, NOT_REGISTERED, SAME_PASSWORD }

    /** Transport seam so tests can run without a network. */
    interface Backend {
        /** returns HTTP status and JSON body */
        fun post(path: String, json: JSONObject, bearer: String? = null): Pair<Int, JSONObject>
    }

    private val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()
    private val refreshMutex = Mutex()

    var backend: Backend = object : Backend {
        override fun post(path: String, json: JSONObject, bearer: String?): Pair<Int, JSONObject> {
            val req = Request.Builder().url(BuildConfig.AUTH_URL + path)
                .header("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                .header("Authorization", "Bearer " + (bearer ?: BuildConfig.AUTH_PUBLISHABLE_KEY))
                .post(json.toString().toRequestBody("application/json".toMediaType())).build()
            client.newCall(req).execute().use { r ->
                val txt = r.body?.string().orEmpty()
                val obj = try { JSONObject(if (txt.isBlank()) "{}" else txt) } catch (e: Exception) { JSONObject() }
                return r.code to obj
            }
        }
    }

    private const val PREFS = "pd_auth"
    private lateinit var prefs: SharedPreferences
    private lateinit var tokens: SecureStore
    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        tokens = SecureStore(context, PREFS)
        // "Remember me" off means this session does not survive a restart. The clear happens here,
        // before any screen can read signedInId, so the UI and the token store cannot disagree.
        // The marker is read straight from pd_settings rather than through AppSettings, so this does
        // not depend on which init runs first.
        val settings = context.applicationContext.getSharedPreferences("pd_settings", Context.MODE_PRIVATE)
        val remembered = if (settings.contains("pd_remember_me")) settings.getBoolean("pd_remember_me", true) else true
        if (!remembered && tokens.getString("access") != null) {
            tokens.clear()
            prefs.edit().clear().apply()
        }
        // Guest mode and biometric sign-in are gone. Wipe what earlier builds left behind: the
        // pd_guest flag, and the pd_bio blob plus its keystore key that held an unlocked refresh
        // token. Clearing them here means an upgraded device carries none of it forward.
        context.applicationContext.getSharedPreferences("pd_guest", Context.MODE_PRIVATE).edit().clear().apply()
        try {
            context.applicationContext.getSharedPreferences("pd_bio", Context.MODE_PRIVATE).edit().clear().apply()
            val ks = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            if (ks.containsAlias("pd_bio_key")) ks.deleteEntry("pd_bio_key")
        } catch (_: Throwable) {}
    }
    private fun ready() = ::prefs.isInitialized && ::tokens.isInitialized

    fun normalize(id: String): String = id.trim().lowercase()

    fun idError(id: String): Result? {
        val n = normalize(id)
        if (n.isEmpty()) return Result.EMPTY_ID
        return if (Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$").matches(n)) null else Result.BAD_ID
    }

    fun passwordOk(p: String) = p.length >= 8 && p.any { it.isDigit() } && p.any { it.isLetter() }

    /** Signed-in email, or null. */
    val signedInId: String? get() = if (ready() && tokens.getString("access") != null) prefs.getString("email", null) else null
    val accessToken: String? get() = if (ready()) tokens.getString("access") else null
    fun requestedRole(): String = if (ready()) prefs.getString("role", "patient") ?: "patient" else "patient"

    /**
     * F8: this used to be `= false`, hardcoded, while the profile and settings screens drew a
     * "verified" badge from it. It now reports what the server actually put in user.app_metadata
     * (captured at sign-in / refresh). An account the server has not marked verified is not verified,
     * and a signed-out device is not verified either.
     */
    fun isVerified(): Boolean = ready() && signedInId != null && prefs.getBoolean("verified", false)

    /** The server's own claim, from user.app_metadata (verified flag or a verified/admin role). */
    private fun verifiedFrom(body: JSONObject): Boolean {
        val meta = body.optJSONObject("user")?.optJSONObject("app_metadata") ?: return false
        if (meta.optBoolean("verified", false)) return true
        val role = meta.optString("role").lowercase()
        return role == "verified" || role == "admin"
    }

    private fun saveNames(ar: String?, en: String?) {
        if (!ready()) return
        prefs.edit().putString("name_ar", ar.orEmpty()).putString("name_en", en.orEmpty()).apply()
    }
    /** Name in the app language, falling back to the other one when empty; null if neither is stored. */
    fun displayName(arabic: Boolean): String? {
        if (!ready()) return null
        val ar = prefs.getString("name_ar", "").orEmpty(); val en = prefs.getString("name_en", "").orEmpty()
        return (if (arabic) ar.ifBlank { en } else en.ifBlank { ar }).ifBlank { null }
    }
    private fun persistUserSession(
        email: String,
        body: JSONObject,
        fallbackRole: String? = null,
        extra: Map<String, String> = emptyMap()
    ) {
        fun JSONObject?.cleanStr(k: String): String? =
            if (this == null || isNull(k)) null else optString(k).takeIf { it.isNotBlank() && it != "null" }
        val um = body.optJSONObject("user")?.optJSONObject("user_metadata")
        val role = um.cleanStr("requested_role") ?: fallbackRole
        saveSession(email, body, role)
        val nameAr = um.cleanStr("name_ar") ?: extra["name_ar"]
        val nameEn = um.cleanStr("name_en") ?: extra["name_en"]
        if (nameAr != null || nameEn != null || extra.containsKey("name_ar") || extra.containsKey("name_en")) {
            saveNames(nameAr, nameEn)
        }
        savePhone(um.cleanStr("phone") ?: extra["phone"])
    }

    private fun saveSession(email: String, body: JSONObject, role: String?) {
        if (!ready()) return
        val acc = if (body.isNull("access_token")) "" else body.optString("access_token").takeIf { it != "null" }.orEmpty()
        val ref = if (body.isNull("refresh_token")) "" else body.optString("refresh_token").takeIf { it != "null" }.orEmpty()
        tokens.putString("access", acc)
        tokens.putString("refresh", ref)
        // Every session this app saves comes through here: a fresh sign-in, a restored session and a
        // refreshed token. The plan lives on the account, so it is fetched now that a token exists.
        // Without this the only refresh ran at startup before a new install had signed in, and a code
        // redeemed on the panel left the phone saying "free" until the next cold start (frames run
        // 53069381486: the Settings screen showed Free, and the API log for that minute had no
        // my_tier call at all).
        if (acc.isNotBlank()) runCatching { TierServer.refresh() }
        prefs.edit().putString("email", email).apply()
        if (role != null) prefs.edit().putString("role", role).apply()
        // F8: the verification state comes from the server's app_metadata, never from the client.
        prefs.edit().putBoolean("verified", verifiedFrom(body)).apply()
    }

    /**
     * F8: this used to collapse every 400/401/422 into WRONG_PASSWORD, so a validation error, an
     * expired session and a wrong password all told the user "wrong password". Each condition is
     * now mapped to its own result, and NOT_FOUND is actually reachable.
     */
    private fun mapError(code: Int, body: JSONObject): Result {
        val errorCode = body.optString("error_code").lowercase()
        val msg = (body.optString("msg") + " " + body.optString("error_description") + " " + errorCode + " " + body.optString("message")).lowercase()
        return when {
            code == 429 || "rate" in msg && "limit" in msg -> Result.RATE_LIMIT
            "not confirmed" in msg || "email_not_confirmed" in msg -> Result.UNCONFIRMED
            "already" in msg || "user_already_exists" in msg -> Result.EXISTS
            // Same-as-old must come first: its message ("New password should be different from the old password")
            // also matches the weak-password wording below and was misreported as SHORT_PASSWORD.
            errorCode == "same_password" || "same_password" in msg || "different from the old" in msg -> Result.SAME_PASSWORD
            "weak" in msg || "password" in msg && "should be" in msg -> Result.SHORT_PASSWORD
            // Only a real credential rejection is a wrong password.
            errorCode == "invalid_credentials" || "invalid_credentials" in msg || "invalid login credentials" in msg -> Result.WRONG_PASSWORD
            errorCode == "user_not_found" || "user not found" in msg || "no user" in msg -> Result.NOT_FOUND
            // An expired session or JWT is not an expired one-time code.
            errorCode == "session_expired" || "jwt expired" in msg -> Result.SESSION_EXPIRED
            errorCode == "otp_expired" || "expired" in msg || "token has" in msg || code == 403 -> Result.VALIDATION
            code == 422 -> Result.VALIDATION
            code == 401 -> Result.SESSION_EXPIRED
            code == 400 -> Result.VALIDATION
            else -> Result.NETWORK
        }
    }

    suspend fun register(id: String, password: String, confirm: String, role: String, extra: Map<String, String> = emptyMap()): Result {
        idError(id)?.let { return it }
        if (!passwordOk(password)) return Result.SHORT_PASSWORD
        // The same rule the screen uses, so the two cannot disagree about what "the same password"
        // means: an invisible trailing character is not a mismatch.
        if (!SignupCheck.matches(password, confirm)) return Result.MISMATCH
        val email = normalize(id)
        return try {
            withContext(Dispatchers.IO) {
                val data = JSONObject().put("requested_role", role)
                extra.forEach { (k, v) -> if (v.isNotEmpty()) data.put(k, v) }
                val (code, body) = backend.post("/auth/v1/signup", JSONObject().put("email", email).put("password", password).put("data", data))
                if (code in 200..299) {
                    // Existing confirmed address: Supabase answers 200 with an empty identities list.
                    val ids = body.optJSONArray("identities") ?: body.optJSONObject("user")?.optJSONArray("identities")
                    if (ids != null && ids.length() == 0) return@withContext Result.EXISTS
                    if ((!body.isNull("access_token") && body.optString("access_token").let { it.isNotBlank() && it != "null" })) { persistUserSession(email, body, role, extra); Result.OK }
                    else Result.CONFIRM_EMAIL
                } else mapError(code, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    suspend fun login(id: String, password: String): Result {
        idError(id)?.let { return it }
        if (password.isEmpty()) return Result.SHORT_PASSWORD
        val email = normalize(id)
        return try {
            withContext(Dispatchers.IO) {
                val (code, body) = backend.post("/auth/v1/token?grant_type=password", JSONObject().put("email", email).put("password", password))
                if (code in 200..299 && (!body.isNull("access_token") && body.optString("access_token").let { it.isNotBlank() && it != "null" })) {
                    persistUserSession(email, body); Result.OK
                } else mapError(code, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    val refreshToken: String? get() = if (ready()) tokens.getString("refresh") else null

    /** Exchange a stored refresh token for a fresh session (biometric quick sign-in). */
    suspend fun loginWithRefresh(email: String, refresh: String): Result {
        return try {
            withContext(Dispatchers.IO) {
                val (code, body) = backend.post("/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh))
                if (code in 200..299 && (!body.isNull("access_token") && body.optString("access_token").let { it.isNotBlank() && it != "null" })) {
                    persistUserSession(email, body); Result.OK
                } else mapError(code, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    /** Silent refresh of an expired access token using the stored refresh token. */
    suspend fun refreshSession(): Boolean {
        val tokenAtEntry = accessToken
        return refreshMutex.withLock {
            val currentToken = accessToken
            if (currentToken != null && currentToken != tokenAtEntry) return@withLock true
            val r = refreshToken ?: return@withLock false
            val email = if (ready()) prefs.getString("email", null) else null
            if (email == null || r.isBlank()) return@withLock false
            loginWithRefresh(email, r) == Result.OK
        }
    }

    /**
     * Verifies the code from the email (POST /auth/v1/verify). type = "signup" confirms a new account and
     * stores the session it returns; type = "recovery" keeps the returned session as the pending
     * recovery session so the new password can be set with it (see completeRecovery).
     */
    suspend fun verifyOtp(id: String, code: String, type: String): Result {
        idError(id)?.let { return it }
        val token = code.trim()
        if (token.length < 6) return Result.VALIDATION
        val email = normalize(id)
        return try {
            withContext(Dispatchers.IO) {
                val (status, body) = backend.post("/auth/v1/verify", JSONObject().put("type", type).put("email", email).put("token", token))
                if (status in 200..299 && (!body.isNull("access_token") && body.optString("access_token").let { it.isNotBlank() && it != "null" })) {
                    if (type == "recovery") {
                        startRecovery(body.optString("access_token"), body.optString("refresh_token"))
                    } else {
                        persistUserSession(email, body)
                    }
                    Result.OK
                } else if (status in 200..299) Result.VALIDATION else mapError(status, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    /** Sends a fresh sign-up confirmation code (POST /auth/v1/resend). */
    suspend fun resendSignupCode(id: String): Result {
        idError(id)?.let { return it }
        return try {
            withContext(Dispatchers.IO) {
                val (status, body) = backend.post("/auth/v1/resend", JSONObject().put("type", "signup").put("email", normalize(id)))
                if (status in 200..299) Result.OK else mapError(status, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    /**
     * One-time code to the account email, for sensitive changes such as the password.
     * create_user = false: this must never create an account, only prove the mailbox is the holder's.
     */
    suspend fun sendEmailCode(id: String): Result {
        idError(id)?.let { return it }
        return try {
            withContext(Dispatchers.IO) {
                val (status, body) = backend.post("/auth/v1/otp",
                    JSONObject().put("email", normalize(id)).put("create_user", false))
                if (status in 200..299) Result.OK else mapError(status, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    suspend fun recover(id: String): Result {
        idError(id)?.let { return it }
        return try {
            withContext(Dispatchers.IO) {
                val payload = JSONObject().put("email", normalize(id))
                // Without redirect_to, Supabase sends the user to the project's Site URL (its default
                // is localhost), which is the broken link the reset email used to carry.
                if (RECOVERY_REDIRECT.isNotBlank()) payload.put("redirect_to", RECOVERY_REDIRECT)
                val (code, body) = backend.post("/auth/v1/recover", payload)
                if (code in 200..299) Result.RESET_SENT else mapError(code, body)
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    /** Deep link the recovery email comes back to. It must also be listed in Supabase > URL Configuration. */
    const val RECOVERY_REDIRECT = "pharmadex://auth/reset"
    private const val PENDING_RECOVERY = "recovery_pending"

    /** True while a recovery link has been opened and the new password has not been set yet. */
    fun hasPendingRecovery(): Boolean = ready() && prefs.getBoolean(PENDING_RECOVERY, false)

    /** Keeps the session the recovery link carried, so the new password can be set with it. */
    fun startRecovery(access: String?, refresh: String?) {
        if (!ready() || access.isNullOrBlank()) return
        tokens.putString("recovery_access", access)
        tokens.putString("recovery_refresh", refresh.orEmpty())
        prefs.edit().putBoolean(PENDING_RECOVERY, true).apply()
    }

    fun cancelRecovery() {
        if (!ready()) return
        tokens.putString("recovery_access", "")
        tokens.putString("recovery_refresh", "")
        prefs.edit().putBoolean(PENDING_RECOVERY, false).apply()
    }

    /** Sets the new password with the recovery token (PUT /auth/v1/user), then clears the pending state. */
    suspend fun completeRecovery(newPassword: String): Result {
        if (!ready()) return Result.NETWORK
        if (!passwordOk(newPassword)) return Result.SHORT_PASSWORD
        val token = tokens.getString("recovery_access").orEmpty()
        if (token.isBlank()) return Result.SESSION_EXPIRED
        return try {
            withContext(Dispatchers.IO) {
                val req = Request.Builder().url(BuildConfig.AUTH_URL.trimEnd('/') + "/auth/v1/user")
                    .header("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer " + token)
                    .put(JSONObject().put("password", newPassword).toString().toRequestBody("application/json".toMediaType()))
                    .build()
                client.newCall(req).execute().use { r ->
                    val txt = r.body?.string().orEmpty()
                    val body = try { JSONObject(if (txt.isBlank()) "{}" else txt) } catch (e: Exception) { JSONObject() }
                    if (r.code in 200..299) { cancelRecovery(); Result.OK } else mapError(r.code, body)
                }
            }
        } catch (e: Exception) { Result.NETWORK }
    }


    // ---- Account editing (Moa, msg 43692632) ----
    private fun savePhone(ph: String?) { if (ready() && !ph.isNullOrBlank()) prefs.edit().putString("phone", ph).apply() }
    fun saveRole(r: String) { if (ready()) prefs.edit().putString("role", r).apply() }
    fun savedPhone(): String = if (ready()) prefs.getString("phone", "").orEmpty() else ""
    fun savedNameAr(): String = if (ready()) prefs.getString("name_ar", "").orEmpty() else ""
    fun savedNameEn(): String = if (ready()) prefs.getString("name_en", "").orEmpty() else ""

    /** Asks the server whether an account exists for this email (anon RPC email_registered). OK = registered. */
    suspend fun emailRegistered(id: String): Result {
        idError(id)?.let { return it }
        return try {
            withContext(Dispatchers.IO) {
                val req = Request.Builder().url(BuildConfig.AUTH_URL.trimEnd('/') + "/rest/v1/rpc/email_registered")
                    .header("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY)
                    .header("Authorization", "Bearer " + BuildConfig.AUTH_PUBLISHABLE_KEY)
                    .post(JSONObject().put("p_email", normalize(id)).toString().toRequestBody("application/json".toMediaType())).build()
                client.newCall(req).execute().use { r ->
                    val txt = r.body?.string().orEmpty().trim()
                    when {
                        r.code == 429 -> Result.RATE_LIMIT
                        r.code !in 200..299 -> Result.NETWORK
                        txt == "true" -> Result.OK
                        txt == "false" -> Result.NOT_REGISTERED
                        else -> Result.NETWORK
                    }
                }
            }
        } catch (e: Exception) { Result.NETWORK }
    }

    /** Authenticated call that retries once after a silent token refresh. Returns HTTP code and body. */
    private suspend fun authed(method: String, path: String, json: JSONObject): Pair<Int, JSONObject> {
        suspend fun once(): Pair<Int, JSONObject> = withContext(Dispatchers.IO) {
            val token = accessToken.orEmpty()
            val b = json.toString().toRequestBody("application/json".toMediaType())
            val rb = Request.Builder().url(BuildConfig.AUTH_URL.trimEnd('/') + path)
                .header("apikey", BuildConfig.AUTH_PUBLISHABLE_KEY).header("Authorization", "Bearer $token")
            val req = if (method == "PUT") rb.put(b).build() else rb.post(b).build()
            client.newCall(req).execute().use { r ->
                val txt = r.body?.string().orEmpty()
                r.code to (try { JSONObject(if (txt.isBlank() || !txt.trimStart().startsWith("{")) "{}" else txt) } catch (e: Exception) { JSONObject() })
            }
        }
        var res = once()
        if (res.first == 401 && refreshSession()) res = once()
        return res
    }

    /** Names (Arabic / English) and phone, through the update_my_account RPC (also updates the profile row). */
    suspend fun updateAccount(nameAr: String, nameEn: String, phone: String): Result {
        if (signedInId == null) return Result.SESSION_EXPIRED
        if (nameAr.isBlank() && nameEn.isBlank()) return Result.VALIDATION
        return try {
            val ar = NameTitle.strip(nameAr).trim(); val en = NameTitle.strip(nameEn).trim()
            val (code, body) = authed("POST", "/rest/v1/rpc/update_my_account",
                JSONObject().put("p_name_ar", ar).put("p_name_en", en).put("p_phone", phone.trim()))
            if (code in 200..299) { saveNames(ar, en); savePhone(phone.trim()); Result.OK }
            else if (code == 400) Result.VALIDATION else mapError(code, body)
        } catch (e: Exception) { Result.NETWORK }
    }

    /** Email change goes through Supabase, which sends a confirmation link to the new address. OK = request accepted. */
    suspend fun changeEmail(newEmail: String): Result {
        idError(newEmail)?.let { return it }
        if (signedInId == null) return Result.SESSION_EXPIRED
        return try {
            val (code, body) = authed("PUT", "/auth/v1/user", JSONObject().put("email", normalize(newEmail)))
            if (code in 200..299) Result.OK else mapError(code, body)
        } catch (e: Exception) { Result.NETWORK }
    }

    suspend fun changePassword(newPassword: String): Result {
        if (!passwordOk(newPassword)) return Result.SHORT_PASSWORD
        if (signedInId == null) return Result.SESSION_EXPIRED
        return try {
            val (code, body) = authed("PUT", "/auth/v1/user", JSONObject().put("password", newPassword))
            if (code in 200..299) Result.OK else mapError(code, body)
        } catch (e: Exception) { Result.NETWORK }
    }

    /**
     * Clears the local session and asks the server to invalidate the refresh token.
     * The revoke is best-effort: a network failure must never block sign-out on the device.
     */
    fun signOut() {
        if (!ready()) return
        val refresh = tokens.getString("refresh")
        val access = tokens.getString("access")
        tokens.clear()
        prefs.edit().clear().apply()
        com.younes.pharmadex.ui.components.MyAvatarState.invalidate()
        com.younes.pharmadex.ui.components.AuthorAvatarCache.invalidate()
        com.younes.pharmadex.ui.components.NotifBadge.count = null
        if (!refresh.isNullOrBlank()) {
            Thread {
                try {
                    backend.post("/auth/v1/logout", JSONObject().put("refresh_token", refresh), bearer = access)
                } catch (e: Exception) {
                    // Offline or already-invalidated: the device session is gone either way.
                }
            }.start()
        }
    }
}

