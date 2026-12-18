package com.younes.pharmadex

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.AuthStore
import com.younes.pharmadex.data.AuthStore.Result
import com.younes.pharmadex.ui.screens2.LoginScreen
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi")
class AuthFlowTest {
    @get:Rule val rule = createComposeRule()
    val calls = mutableListOf<String>()
    var responder: (String, JSONObject) -> Pair<Int, JSONObject> = { _, _ -> 500 to JSONObject() }

    @Before fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("pd_auth", Context.MODE_PRIVATE).edit().clear().commit()
        AuthStore.init(ctx)
        calls.clear()
        AuthStore.backend = object : AuthStore.Backend {
            override fun post(path: String, json: JSONObject, bearer: String?): Pair<Int, JSONObject> { calls += path; return responder(path, json) }
        }
    }

    @Test fun validationNeverReachesServer() = runBlocking {
        assertEquals(Result.EMPTY_ID, AuthStore.login("", "x"))
        assertEquals(Result.BAD_ID, AuthStore.login("01012345678", "x"))
        assertEquals(Result.BAD_ID, AuthStore.register("nope", "abcd1234", "abcd1234", "patient"))
        assertEquals(Result.SHORT_PASSWORD, AuthStore.register("a@b.com", "short", "short", "patient"))
        assertEquals(Result.SHORT_PASSWORD, AuthStore.register("a@b.com", "onlyletters", "onlyletters", "patient"))
        assertEquals(Result.MISMATCH, AuthStore.register("a@b.com", "abcd1234", "abcd1235", "patient"))
        assertEquals(Result.SHORT_PASSWORD, AuthStore.login("a@b.com", ""))
        assertTrue(calls.isEmpty())
    }

    @Test fun registerFlows() = runBlocking {
        responder = { _, _ -> 200 to JSONObject().put("id", "u1").put("identities", JSONArray()) }
        assertEquals(Result.EXISTS, AuthStore.register("a@b.com", "abcd1234", "abcd1234", "doctor"))
        responder = { _, j -> assertEquals("doctor", j.getJSONObject("data").getString("requested_role")); 200 to JSONObject().put("id", "u1").put("identities", JSONArray().put(1)) }
        assertEquals(Result.CONFIRM_EMAIL, AuthStore.register("A@B.com", "abcd1234", "abcd1234", "doctor"))
        assertNull(AuthStore.signedInId)
        responder = { _, _ -> 422 to JSONObject().put("error_code", "weak_password").put("msg", "Password should be at least 6 characters") }
        assertEquals(Result.SHORT_PASSWORD, AuthStore.register("a@b.com", "abcd1234", "abcd1234", "patient"))
        responder = { _, _ -> 429 to JSONObject().put("msg", "email rate limit exceeded") }
        assertEquals(Result.RATE_LIMIT, AuthStore.register("a@b.com", "abcd1234", "abcd1234", "patient"))
    }

    @Test fun loginFlows() = runBlocking {
        responder = { _, _ -> 400 to JSONObject().put("error_code", "invalid_credentials").put("msg", "Invalid login credentials") }
        assertEquals(Result.WRONG_PASSWORD, AuthStore.login("a@b.com", "nope"))
        assertNull(AuthStore.signedInId)
        responder = { _, _ -> 400 to JSONObject().put("error_code", "email_not_confirmed").put("msg", "Email not confirmed") }
        assertEquals(Result.UNCONFIRMED, AuthStore.login("a@b.com", "abcd1234"))
        responder = { _, _ -> 200 to JSONObject().put("access_token", "AT").put("refresh_token", "RT").put("user", JSONObject().put("user_metadata", JSONObject().put("requested_role", "pharmacist"))) }
        assertEquals(Result.OK, AuthStore.login(" A@b.com ", "abcd1234"))
        assertEquals("a@b.com", AuthStore.signedInId)
        assertEquals("pharmacist", AuthStore.requestedRole())
        // F8: no app_metadata in this response, so the server has not verified the account.
        assertFalse(AuthStore.isVerified())
        AuthStore.signOut()
        assertNull(AuthStore.signedInId)
        responder = { _, _ -> throw java.io.IOException("offline") }
        assertEquals(Result.NETWORK, AuthStore.login("a@b.com", "abcd1234"))
    }

    /**
     * F8: mapError used to answer WRONG_PASSWORD for every 400/401/422. Each condition now has its
     * own result, and only a real credential rejection is a wrong password.
     */
    @Test fun errorMappingIsSplit() = runBlocking {
        responder = { _, _ -> 422 to JSONObject().put("error_code", "validation_failed").put("msg", "Unable to validate email address: invalid format") }
        assertEquals(Result.VALIDATION, AuthStore.login("a@b.com", "abcd1234"))
        responder = { _, _ -> 401 to JSONObject().put("error_code", "session_expired").put("msg", "JWT expired") }
        assertEquals(Result.SESSION_EXPIRED, AuthStore.login("a@b.com", "abcd1234"))
        responder = { _, _ -> 404 to JSONObject().put("error_code", "user_not_found").put("msg", "User not found") }
        assertEquals(Result.NOT_FOUND, AuthStore.login("a@b.com", "abcd1234"))
        responder = { _, _ -> 400 to JSONObject().put("error_code", "invalid_credentials").put("msg", "Invalid login credentials") }
        assertEquals(Result.WRONG_PASSWORD, AuthStore.login("a@b.com", "abcd1234"))
        assertNull(AuthStore.signedInId)
    }

    /**
     * F8: isVerified() used to be a hardcoded `false` while the UI drew a verified badge from it.
     * It now reports the server's user.app_metadata, and nothing else.
     */
    @Test fun verifiedComesFromServerMetadata() = runBlocking {
        responder = { _, _ -> 200 to JSONObject().put("access_token", "AT").put("refresh_token", "RT")
            .put("user", JSONObject().put("app_metadata", JSONObject().put("verified", true))) }
        assertEquals(Result.OK, AuthStore.login("a@b.com", "abcd1234"))
        assertTrue(AuthStore.isVerified())
        AuthStore.signOut()
        assertFalse(AuthStore.isVerified())

        responder = { _, _ -> 200 to JSONObject().put("access_token", "AT").put("refresh_token", "RT")
            .put("user", JSONObject().put("app_metadata", JSONObject().put("role", "verified"))) }
        assertEquals(Result.OK, AuthStore.login("a@b.com", "abcd1234"))
        assertTrue(AuthStore.isVerified())
        AuthStore.signOut()

        responder = { _, _ -> 200 to JSONObject().put("access_token", "AT").put("refresh_token", "RT")
            .put("user", JSONObject().put("app_metadata", JSONObject().put("verified", false))) }
        assertEquals(Result.OK, AuthStore.login("a@b.com", "abcd1234"))
        assertFalse(AuthStore.isVerified())
        AuthStore.signOut()
    }

    @Test fun recover() = runBlocking {
        assertEquals(Result.BAD_ID, AuthStore.recover("x"))
        responder = { p, _ -> assertEquals("/auth/v1/recover", p); 200 to JSONObject() }
        assertEquals(Result.RESET_SENT, AuthStore.recover("a@b.com"))
    }

    @Test fun emptySignInIsRejectedAndNotLoggedIn() {
        var ok = false
        rule.setContent { LoginScreen(arabic = false, onLoginSuccess = { ok = true }) }
        rule.onNodeWithText("Sign In to pharmadex").performScrollTo().performClick()
        rule.onNodeWithText("Enter your email.").assertExists()
        assertFalse(ok); assertTrue(calls.isEmpty())
    }

    @Test fun biometricButtonDoesNotLogIn() {
        var ok = false
        rule.setContent { LoginScreen(arabic = false, onLoginSuccess = { ok = true }) }
        rule.onNodeWithText("Biometric Quick Sign In").performScrollTo().performClick()
        assertFalse(ok)
    }

    @Test fun registerMismatchShowsMessage() {
        var ok = 0
        rule.setContent { LoginScreen(arabic = false, onLoginSuccess = { ok++ }) }
        rule.onAllNodesWithText("Create Account")[0].performClick()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("tester@example.com")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("pass1234")
        rule.onAllNodes(hasSetTextAction())[2].performTextInput("pass9999")
        rule.onAllNodesWithText("Create Account").onLast().performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("The two passwords don't match.").assertExists()
        assertEquals(0, ok); assertTrue(calls.isEmpty())
    }
}
