package com.younes.pharmadex

import com.younes.pharmadex.ui.theme.PdColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Sampled from the user's design PDF (pharmadex App Screens, 2026-10-31).
object PdColors {
    val Navy = Color(0xFF0A2543)
    val NavySoft = Color(0xFF14395E)
    val Mint = Color(0xFF4DC9A5)
    val MintDark = Color(0xFF3C998A)
    val MintTint = Color(0xFFE2F5EF)
    val Bg = Color(0xFFF4F5F9)
    val AmberBg = Color(0xFFFEF3E7)
    val RedBg = Color(0xFFFDEBEA)
    val BlueBg = Color(0xFFE8F0FA)
    val Red = Color(0xFFC0392B)
    val Amber = Color(0xFFB9770E)
    val Green = Color(0xFF1E8449)
    val Blue = Color(0xFF2E6DA4)
    val Text = Color(0xFF10233B)
    val Sub = Color(0xFF5D6D7E)
    val Gold = Color(0xFFE8B04B)
    val GrayChip = Color(0xFFECEFF1)
    val Yellow = Color(0xFFF1C40F)
}

enum class TagKind(val bg: Color, val fg: Color) {
    MINT(PdColors.MintTint, PdColors.MintDark),
    BLUE(PdColors.BlueBg, PdColors.Blue),
    AMBER(PdColors.AmberBg, PdColors.Amber),
    RED(PdColors.RedBg, PdColors.Red),
    GRAY(PdColors.GrayChip, PdColors.Sub)
}

fun Modifier.pdCard(padding: Int = 16): Modifier =
    this.padding(0.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(PdColor.Surface)
        .padding(padding.dp)

/** Status rules: no_source -> hidden, machine_extracted -> warning, reviewed/verified -> shown. */
object Verification {
    fun kindFor(status: String): TagKind {
        val s = status.lowercase()
        if (s.contains("verified_by_pharmacist") || s == "reviewed") return TagKind.MINT
        if (s.contains("machine") || s.contains("provisional") || s.contains("candidate") || s.contains("unverified")) return TagKind.AMBER
        return TagKind.GRAY
    }
    fun dotColor(status: String): Color {
        val s = status.lowercase()
        if (s.contains("verified_by_pharmacist")) return PdColors.Navy
        if (s == "reviewed") return PdColors.Mint
        if (s == "no_source" || s.isEmpty()) return Color(0xFFCFD8DC)
        return PdColors.Yellow
    }
    fun label(status: String, lang: AppLanguage): String {
        val s = status.lowercase()
        val key = when {
            s.contains("verified_by_pharmacist") -> "vs_verified"
            s == "reviewed" -> "reviewed"
            s.contains("transliteration") -> "machine_transliteration"
            s.contains("unverified_external") -> "unverified_external"
            s.contains("machine") -> "machine_extracted"
            s.contains("candidate") -> "candidate"
            s.contains("provisional") -> "provisional"
            else -> "vs_no_source"
        }
        return L10n.t(key, lang)
    }
}
