package com.younes.ypharma.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.younes.ypharma.R

/**
 * The approved avatar set: three sets (doctor, pharmacist, patient) with four
 * gradient figures each. Dentists use the doctor set. The face is picked from
 * the person's id, so one person always shows the same one.
 */
object RoleAvatars {
    private val doctor = listOf(
        R.drawable.avatar_doctor_male,
        R.drawable.avatar_doctor_female,
        R.drawable.avatar_doctor_male_bald,
        R.drawable.avatar_doctor_female_hijab
    )
    private val pharmacist = listOf(
        R.drawable.avatar_pharmacist_male,
        R.drawable.avatar_pharmacist_female,
        R.drawable.avatar_pharmacist_male_bald,
        R.drawable.avatar_pharmacist_female_hijab
    )
    private val patient = listOf(
        R.drawable.avatar_user_male,
        R.drawable.avatar_user_female,
        R.drawable.avatar_user_male_bald,
        R.drawable.avatar_user_female_hijab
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
            painter = painterResource(id = RoleAvatars.drawableAt(role, index)),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size)
        )
    }
}
