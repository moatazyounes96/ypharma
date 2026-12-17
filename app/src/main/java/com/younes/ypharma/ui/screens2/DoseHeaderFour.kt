package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.FourTokens
import com.younes.ypharma.ui.theme.HeaderStatusBarColor
import com.younes.ypharma.ui.theme.fourStyle

/**
 * The dose calculator's header, drawn from the four-theme token set ([FourTokens]) instead of the
 * older screen tokens, so the screen follows the appearance the person picked in Appearance:
 * LIGHT, DARK, GLASS_DARK and GLASS_LIGHT all resolve here through rememberFourThemeTokens().
 *
 * The values are the ones already in FourTheme.kt (canvas #F2F5FA / #09090B, header #141926 /
 * #1C1C20→#121215), not new colours invented for this screen.
 */
@Composable
internal fun DoseHeaderFour(
    tokens: FourTokens,
    ar: Boolean,
    title: String,
    subtitle: String?,
    step: Int,
    steps: Int = 4,
    /** The calculation methods this product's own rules offer, in the order they should read. */
    methods: List<String> = emptyList(),
    onBack: (() -> Unit)? = null,
) {
    HeaderStatusBarColor(tokens.header, tokens.headerTop)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(tokens.header),
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onBack != null) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        YpIcon(
                            if (ar) YpIcons.ArrowRight else YpIcons.ArrowLeft,
                            if (ar) "رجوع" else "Back",
                            tokens.onHeader,
                            size = 20.dp,
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = fourStyle(ar, 16.5f, FontWeight.ExtraBold, Color.White),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = fourStyle(ar, 11f, FontWeight.SemiBold, tokens.onHeaderMuted),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            DoseStepper(step = step, steps = steps, tokens = tokens, ar = ar)
            if (methods.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    methods.forEach { m ->
                        Text(
                            m,
                            style = fourStyle(ar, 10f, FontWeight.Bold, Color.White),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * The progress dashes: one per stage of the calculator, the reached ones filled in the brand
 * crimson, the rest held at a low-contrast track colour so the count never has to be read as text.
 *
 * Stages: 1 medicine, 2 patient, 3 method, 4 result. [step] is 1-based and is clamped, so a state
 * the screen cannot name yet simply leaves the last dashes empty.
 */
@Composable
internal fun DoseStepper(
    step: Int,
    steps: Int,
    tokens: FourTokens,
    ar: Boolean,
    modifier: Modifier = Modifier,
) {
    val reached = step.coerceIn(0, steps)
    Row(
        modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until steps) {
            val on = i < reached
            Box(
                Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (on) tokens.accent(Color(0xFFC81E42), Color(0xFFFB7185))
                        else Color.White.copy(alpha = if (tokens.isDark || tokens.isGlass) 0.18f else 0.28f)
                    ),
            )
        }
    }
}
