package com.younes.ypharma.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.younes.ypharma.R

/**
 * The approved avatar set: three sets (doctor, pharmacist, patient) with twelve
 * drawn figures each (the owner's own SVG art, rendered as 256px WebP). Dentists use the doctor set. The face is picked from
 * the person's id, so one person always shows the same one.
 */
object RoleAvatars {
    private val doctor = listOf(
        R.drawable.avatar_doctor_01,
        R.drawable.avatar_doctor_02,
        R.drawable.avatar_doctor_03,
        R.drawable.avatar_doctor_04,
        R.drawable.avatar_doctor_05,
        R.drawable.avatar_doctor_06,
        R.drawable.avatar_doctor_07,
        R.drawable.avatar_doctor_08,
        R.drawable.avatar_doctor_09,
        R.drawable.avatar_doctor_10,
        R.drawable.avatar_doctor_11,
        R.drawable.avatar_doctor_12
    )
    private val pharmacist = listOf(
        R.drawable.avatar_pharmacist_01,
        R.drawable.avatar_pharmacist_02,
        R.drawable.avatar_pharmacist_03,
        R.drawable.avatar_pharmacist_04,
        R.drawable.avatar_pharmacist_05,
        R.drawable.avatar_pharmacist_06,
        R.drawable.avatar_pharmacist_07,
        R.drawable.avatar_pharmacist_08,
        R.drawable.avatar_pharmacist_09,
        R.drawable.avatar_pharmacist_10,
        R.drawable.avatar_pharmacist_11,
        R.drawable.avatar_pharmacist_12
    )
    private val patient = listOf(
        R.drawable.avatar_user_01,
        R.drawable.avatar_user_02,
        R.drawable.avatar_user_03,
        R.drawable.avatar_user_04,
        R.drawable.avatar_user_05,
        R.drawable.avatar_user_06,
        R.drawable.avatar_user_07,
        R.drawable.avatar_user_08,
        R.drawable.avatar_user_09,
        R.drawable.avatar_user_10,
        R.drawable.avatar_user_11,
        R.drawable.avatar_user_12
    )

    fun setFor(role: String): List<Int> = when (role.trim().lowercase()) {
        "pharmacist" -> pharmacist
        "doctor", "dentist" -> doctor
        else -> patient
    }

    /**
     * Stable choice inside the set: same seed, same face. A seed ending in "|vN" carries an
     * explicit choice (the face the person picked at signup), so it wins over the hash.
     */
    fun drawableFor(role: String, seed: String): Int {
        val set = setFor(role)
        val s = seed.trim()
        if (s.isEmpty()) return set[0]
        val m = Regex("\\|v(\\d{1,2})$").find(s)
        if (m != null) return set[m.groupValues[1].toInt() % set.size]
        var h = 7
        for (c in s) h = h * 31 + c.code
        return set[(h and 0x7fffffff) % set.size]
    }

    fun variantCount(role: String): Int = setFor(role).size
}

/** Round avatar for a person: their role picks the set, their id picks the face. */
@Composable
fun RoleAvatar(role: String, seed: String, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape)) {
        Image(
            painter = painterResource(id = RoleAvatars.drawableFor(role, seed)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size)
        )
    }
}

/** The face at a specific index inside the role's set (the picker on the signup screen). */
fun drawableAt(role: String, index: Int): Int {
    val set = RoleAvatars.setFor(role)
    return set[Math.floorMod(index, set.size)]
}

/** Round avatar for a person at a chosen index rather than a seed-derived face. */
@Composable
fun RoleAvatarAt(role: String, index: Int, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).clip(CircleShape)) {
        Image(
            painter = painterResource(id = drawableAt(role, index)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size)
        )
    }
}

/** Stable avatar seed for a talk author: their id, plus the face they picked when known. */
fun authorSeed(authorId: String, variant: Int?): String =
    authorId + (variant?.let { "|v$it" } ?: "")

/**
 * The signed-in user's own avatar: their uploaded photo when one is recorded on the
 * profile, otherwise their drawn role avatar. Loaded once per app run and shared by
 * every screen that shows their identity.
 */
object MyAvatarState {
    private val bmpState = androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null)
    private var started = false

    val bmp: android.graphics.Bitmap? get() = bmpState.value

    @Synchronized
    fun ensureLoaded() {
        if (started) return
        started = true
        Thread {
            try {
                kotlinx.coroutines.runBlocking {
                    val r = com.younes.ypharma.data.CommunityApi.myAccount()
                    val path = if (r.ok) r.data?.optString("avatar_path")?.takeIf { it.isNotBlank() && it != "null" } else null
                    if (path != null) {
                        com.younes.ypharma.data.CommunityApi.avatarBytes(path)?.let {
                            bmpState.value = android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)
                        }
                    }
                }
            } catch (_: Throwable) { }
        }.start()
    }
}

/** Round avatar for the signed-in user: uploaded photo first, drawn role avatar otherwise. */
@Composable
fun MyAvatar(size: Dp, modifier: Modifier = Modifier) {
    androidx.compose.runtime.LaunchedEffect(Unit) { MyAvatarState.ensureLoaded() }
    val b = MyAvatarState.bmp
    if (b != null) {
        Box(modifier.size(size).clip(CircleShape)) {
            Image(
                bitmap = b.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        }
    } else {
        RoleAvatar(
            role = com.younes.ypharma.data.AuthStore.requestedRole(),
            seed = com.younes.ypharma.data.AuthStore.signedInId ?: "guest",
            size = size,
            modifier = modifier
        )
    }
}
