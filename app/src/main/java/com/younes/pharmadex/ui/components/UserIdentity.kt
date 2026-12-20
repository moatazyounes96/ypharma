package com.younes.pharmadex.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.PdColor
import androidx.compose.ui.text.style.TextOverflow

/**
 * The single source of truth for how a person is shown in this app.
 *
 * One avatar per person (role set + stable seed), one name format (professional title first,
 * e.g. "د. أحمد"), one verified badge (same filled circle, same tick, always immediately after
 * the name at a fixed ratio of the name size). Every screen that shows a person - feed,
 * comments, DM list, DM thread, profile, notifications, settings card - must use this instead
 * of drawing its own avatar or name, so the same person looks identical everywhere.
 */
object UserIdentity {
    /** Name with the professional title, applied exactly once. */
    fun name(raw: String?, arabic: Boolean, withTitle: Boolean = false): String {
        val base = (raw ?: "").trim()
        if (base.isEmpty()) return if (arabic) "مستخدم" else "User"
        if (!withTitle) return base
        val already = base.startsWith("د.") || base.startsWith("Dr.") || base.startsWith("د ")
        if (already) return base
        return if (arabic) "د. $base" else "Dr. $base"
    }

    /** Verified badge diameter for a given name size, so the badge always sits at the same ratio. */
    fun badgeSize(nameSize: Int): Dp = (nameSize * 0.8f).dp

    /** The one verified badge: the ring-and-check mark from ic_verified, sized to the name. */
    @Composable
    fun Badge(nameSize: Int) {
        VerifiedBadge(badgeSize(nameSize))
    }
}
