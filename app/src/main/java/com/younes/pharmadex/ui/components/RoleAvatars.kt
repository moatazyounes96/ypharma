package com.younes.pharmadex.ui.components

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
import com.younes.pharmadex.R
import kotlinx.coroutines.launch

/**
 * The approved avatar set: three sets (doctor, pharmacist, patient) with eight
 * clean character illustrations each, rendered as 256px WebP. Dentists use the doctor set. The face is picked from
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
        R.drawable.avatar_doctor_08
    )
    private val pharmacist = listOf(
        R.drawable.avatar_pharmacist_01,
        R.drawable.avatar_pharmacist_02,
        R.drawable.avatar_pharmacist_03,
        R.drawable.avatar_pharmacist_04,
        R.drawable.avatar_pharmacist_05,
        R.drawable.avatar_pharmacist_06,
        R.drawable.avatar_pharmacist_07,
        R.drawable.avatar_pharmacist_08
    )
    private val patient = listOf(
        R.drawable.avatar_user_01,
        R.drawable.avatar_user_02,
        R.drawable.avatar_user_03,
        R.drawable.avatar_user_04,
        R.drawable.avatar_user_05,
        R.drawable.avatar_user_06,
        R.drawable.avatar_user_07,
        R.drawable.avatar_user_08
    )

    fun setFor(role: String): List<Int> = when (role.trim().lowercase()) {
        "pharmacist" -> pharmacist
        "doctor", "dentist" -> doctor
        else -> patient
    }

    /** The avatar for a person: his drawable, or the face a legacy profile already chose. */
    fun drawableFor(role: String, seed: String): Int {
        // One avatar for everyone: his own drawable. A seed that carries an explicit "|vN" is a face
        // somebody picked before the picker was removed, and it stays on that profile - deleting a
        // choice a person made is not ours to do. Nobody new can make that choice.
        val m = Regex("\\|v(\\d{1,2})$").find(seed.trim())
        if (m != null) {
            val set = setFor(role)
            return set[m.groupValues[1].toInt() % set.size]
        }
        return DEFAULT
    }

    /**
     * The single default, the owner's own vector (120dp, navy-to-emerald, leaf and silhouette).
     * It is the avatar for everybody: the picker is gone, so no new face can be chosen. The 24
     * rasters stay because a profile that chose one before still reads its own face.
     */
    val DEFAULT: Int = R.drawable.avatar_default_pd

}

/** Round avatar for a person: his drawable, or a face a legacy profile already chose. */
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

/** Stable avatar seed for a talk author: their id, plus the face they picked when known. */
fun authorSeed(authorId: String, variant: Int?): String =
    authorId + (variant?.let { "|v$it" } ?: "")

/**
 * The signed-in user's own avatar: their uploaded photo when one is recorded on the
 * profile, otherwise their drawn role avatar. Loaded once per app run and shared by
 * every screen that shows their identity.
 */
object MyAvatarState {
    private val scope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO
    )
    private val bmpState = androidx.compose.runtime.mutableStateOf<android.graphics.Bitmap?>(null)
    @Volatile private var started = false

    val bmp: android.graphics.Bitmap? get() = bmpState.value

    @Synchronized
    fun invalidate() {
        started = false
        bmpState.value = null
    }

    @Synchronized
    fun ensureLoaded() {
        if (started) return
        started = true
        scope.launch {
            try {
                val r = com.younes.pharmadex.data.CommunityApi.myAccount()
                if (!r.ok) {
                    started = false
                    return@launch
                }
                val path = r.data?.optString("avatar_path")?.takeIf { it.isNotBlank() && it != "null" }
                if (path != null) {
                    com.younes.pharmadex.data.CommunityApi.avatarBytes(path)?.let {
                        bmpState.value = android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size)
                    }
                }
            } catch (_: Throwable) {
                started = false
            }
        }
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
            role = com.younes.pharmadex.data.AuthStore.requestedRole(),
            seed = com.younes.pharmadex.data.AuthStore.signedInId ?: "guest",
            size = size,
            modifier = modifier
        )
    }
}
