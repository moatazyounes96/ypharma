package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.PdWordmark
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.components.FusionTrailingPill
import com.younes.pharmadex.ui.theme.fusionColors
import com.younes.pharmadex.ui.theme.FourTokens
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.fourStyle

/**
 * The dose calculator's unified curved header: centred pharmadex PNG wordmark on row 1,
 * page title / subtitle / available calculation methods on row 2.
 *
 * The compact 4-step progress dashes live in the page body via [DoseStepper], not in the header.
 */
@Composable
internal fun DoseHeaderFour(
    tokens: FourTokens,
    ar: Boolean,
    title: String,
    subtitle: String?,
    step: Int = 1,
    steps: Int = 4,
    /** The calculation methods this product's own rules offer, in the order they should read. */
    methods: List<String> = emptyList(),
    /**
     * The method key behind each label in [methods], so a chip can switch the method.
     *
     * The chips looked like tabs and did nothing when tapped: on 1.0.119 the only way to change the
     * method was the card below, and the header read as broken (QA round, 24 Dec 2026).
     */
    methodKeys: List<String> = emptyList(),
    selectedMethodKey: String? = null,
    onMethodClick: ((String) -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    /** Retained for source compatibility; handled by in-page [DoseStepper]. */
    onStepClick: ((Int) -> Unit)? = null,
) {
    val fc = fusionColors()
    Column(
        Modifier
            .fillMaxWidth()
            .background(fc.canvas),
    ) {
        FusionTopBar(
            title = title,
            onBack = onBack,
            trailing = if (!subtitle.isNullOrBlank() && subtitle.length <= 24) {
                {
                    FusionTrailingPill(text = subtitle)
                }
            } else null,
        )
        if (!subtitle.isNullOrBlank() && subtitle.length > 24) {
            Text(
                subtitle,
                style = fourStyle(ar, 11.5f, FontWeight.SemiBold, tokens.textSecondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp),
            )
        }
        if (methods.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(fc.canvas2)
                    .border(1.dp, fc.glassBorder, RoundedCornerShape(999.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                methods.forEachIndexed { idx, m ->
                    val key = methodKeys.getOrNull(idx)
                    val active = key != null && key == selectedMethodKey
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) fc.obsidian else Color.Transparent)
                            .then(
                                if (key != null && onMethodClick != null) {
                                    Modifier.clickable { onMethodClick(key) }
                                } else Modifier
                            )
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            m,
                            style = fourStyle(
                                ar,
                                11f,
                                if (active) FontWeight.ExtraBold else FontWeight.Bold,
                                if (active) Color.White else fc.ink2,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact in-page progress dashes: lives inside the page body (below the curved header),
 * with slim 3dp visual dashes paired against a concise step label. Each dash keeps a 48dp
 * vertical touch target so completed stages remain easy to tap back to.
 */
private const val STEP_TARGET_DP = 48

@Composable
internal fun DoseStepper(
    step: Int,
    steps: Int,
    tokens: FourTokens,
    ar: Boolean,
    modifier: Modifier = Modifier,
    stageLabel: String? = null,
    onStepClick: ((Int) -> Unit)? = null,
) {
    val reached = step.coerceIn(0, steps)
    val accent = tokens.accent(Color(0xFF0EA5E9), Color(0xFF23B3BE))
    val doneTint = accent.copy(alpha = if (tokens.isDark || tokens.isGlass) 0.50f else 0.42f)
    val trackTint = if (tokens.isDark || tokens.isGlass) Color.White.copy(alpha = 0.14f) else Color(0xFFCBD5E1)
    val labelText = if (ar) {
        if (!stageLabel.isNullOrBlank()) "الخطوة $reached من $steps · $stageLabel"
        else "الخطوة $reached من $steps"
    } else {
        if (!stageLabel.isNullOrBlank()) "Step $reached of $steps · $stageLabel"
        else "Step $reached of $steps"
    }

    Row(
        modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = labelText,
            style = fourStyle(ar, 11.5f, FontWeight.Bold, tokens.textSecondary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(Modifier.width(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (i in 0 until steps) {
                val target = i + 1
                val active = target == reached
                val done = target < reached
                val tappable = done && onStepClick != null
                Box(
                    Modifier
                        .width(if (active) 24.dp else 18.dp)
                        .height(STEP_TARGET_DP.dp)
                        .then(if (tappable) Modifier.clickable { onStepClick!!(target) } else Modifier)
                        .testTag("dose-step-$target"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    active -> accent
                                    done -> doneTint
                                    else -> trackTint
                                }
                            ),
                    )
                }
            }
        }
    }
}
