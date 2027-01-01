package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A company's own mark as a small icon beside its name.
 *
 * His correction, 30 Dec 2026: the logo is a small mark in the row, never a large tile above the name
 * or a box the name sits under. One fixed square box, the artwork fitted inside it with
 * ContentScale.Fit so a wordmark and a square symbol both sit correctly, and no tint on the colour
 * artwork. It still comes only from the logos data inside the medicines pack: a company the pack has
 * no row for draws its short code instead, and a caller that passes no code draws nothing at all.
 */
@Composable
internal fun CompanyLogoMark(
    names: List<String?>,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    box: Dp = 28.dp,
    /** Drawn when the pack has no logo for this company, exactly as the rail did before. */
    code: String? = null,
    codeInk: Color = tokens.textSecondary,
) {
    val context = LocalContext.current
    val wanted = names.filterNotNull().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    val logo by produceState<android.graphics.Bitmap?>(initialValue = null, wanted) {
        value = if (wanted.isEmpty()) null else withContext(Dispatchers.IO) {
            runCatching {
                wanted.firstNotNullOfOrNull { n ->
                    com.younes.pharmadex.data.CompanyLogoStore.forManufacturer(
                        context.applicationContext, n, monochrome = false,
                    )
                }
            }.getOrNull()
        }
    }
    val bitmap = logo
    // His note, 1 Jan 2027: a company the pack has no logo for shows its initials as text. The code
    // chip used to stand in that box, and a two- or three-letter mark reads as a logo the pack does
    // not have - which is half of "فيه شركات ليها لوجو ظاهر ان ملهاش". The code is kept only as the
    // last resort, for a caller that passes one and no name at all.
    val initials = wanted.firstOrNull()?.let { initialsOf(it) }
    if (bitmap == null && initials.isNullOrBlank() && code.isNullOrBlank()) return
    Box(
        modifier
            .size(box)
            .clip(RoundedCornerShape(box / 5))
            .background(if (tokens.isDark) Color(0xFF1A1D24) else Color(0xFFF1F4F7)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(box / 8),
            )
        } else {
            Text(
                text = initials?.takeIf { it.isNotBlank() } ?: code.orEmpty(),
                style = ddSt(box.value * 0.42f, FontWeight.Black, codeInk),
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** "Eva Pharma" -> "EP", "Amoun" -> "A", "إيفا فارما" -> "إف": the first letter of up to two words. */
private fun initialsOf(name: String): String =
    name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
        .map { it.first().uppercaseChar().toString() }.joinToString("")
