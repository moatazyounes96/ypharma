package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The mockup's hero card, drawn as the mockup draws it (owner, 18 Dec 2026: every stage must match
 * the mockup, not the variant on the branch).
 *
 * Its own colours are the mockup's, not the theme's: the card is a dark 145-degree gradient from
 * the navy header colour through a near-black plum to the crimson, the figure is white, and the
 * glow under it is crimson. That is deliberate: the mockup keeps this one card dark in the light
 * theme, because it is the answer and nothing else on the page looks like it.
 *
 * Everything shown here comes from the caller. Nothing is computed in this file, and a null in a
 * cell draws the cell's label with an empty value rather than a made-up number.
 */

/** A number-and-unit run keeps its Latin order inside an Arabic line, as the mockup's ltr spans do. */
@Composable
private fun HeroRun(text: String, style: androidx.compose.ui.text.TextStyle, maxLines: Int = 1) {
    // A figure that carries its own unit, "250 - 450 <unit>", is two things: a numeric run and a
    // unit word. As one string in a right-to-left paragraph the range splits at its spaces and lays
    // out from the right, which can put the high number first - a dose range read backwards. The
    // number is isolated and left-to-right; the unit is its own run, and the row places the unit on
    // the left of the number the way the mockup draws it.
    val cut = text.lastIndexOf(' ')
    val unitWord = if (cut > 0) text.substring(cut + 1) else ""
    val numberRun = if (cut > 0) text.substring(0, cut) else text
    if (unitWord.isNotEmpty() && com.younes.pharmadex.hasArabicLetters(unitWord)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The number keeps the card's own direction: in an Arabic line the reader meets the
            // rightmost number first, so the low bound belongs on the right and the high bound to
            // its left. Two runs in a row make that order fixed by the layout instead of by the
            // paragraph, which is what let the same string read one way at 100% and the other at
            // 200% (main, 18 Dec 2026). Verified with coloured markers at 100%, 150% and 200%: the
            // high bound sits at x 202-279 and the low at x 297-356 in all three frames.
            Text(numberRun, style = style, maxLines = maxLines)
            Text(" " + unitWord, style = style, maxLines = maxLines)
        }
    } else if (!text.any { it in 'a'..'z' || it in 'A'..'Z' }) {
        // A bare figure keeps the card's direction: in an Arabic line the reader meets the
        // rightmost number first, so a range reads low-to-high from the right. Isolating it as
        // left-to-right would put the low bound on the left and reverse the reading (main, 18 Dec
        // 2026). Only a run carrying Latin letters - a unit like "mg" - needs the isolate, because
        // that is the case where "250 mg" became "mg 250".
        Text(text, style = style, maxLines = maxLines)
    } else {
        // ddSt takes its direction from the layout at the call site, so the style is re-stated as
        // LTR here and the run is isolated: without both, an Arabic paragraph reorders "250 mg"
        // into "mg 250" on the answer card.
        DdLtr {
            Text(
                "\u2066" + text + "\u2069",
                style = style.copy(textDirection = androidx.compose.ui.text.style.TextDirection.Ltr),
                maxLines = maxLines,
            )
        }
    }
}

@Composable
internal fun DoseHeroCard(
    arabic: Boolean,
    label: String,
    figure: String?,
    /** The same amount in milligrams, drawn in the pill beside the figure. Null when there is none. */
    mgPill: String? = null,
    /** The unit-type line under the figure, e.g. "مل بالسرنجة". */
    unitLine: String? = null,
    /**
     * A warning that belongs to the answer itself, drawn inside the card under the figure.
     *
     * It is not a chip and it is not collapsible: a renal or hepatic caution a reader can tap past is
     * a caution that was not given, and the chip slot already means provenance (main, 18 Dec 2026).
     */
    alert: String? = null,
    /** The trust chip in the card's corner: sourced rule, capped, undocumented, no rule. */
    chip: String? = null,
    chipInk: Color = Color(0xFF6EE7B7),
    /** Frequency, maximum daily, daily total, in the mockup's order. A null value stays empty. */
    cells: List<Pair<String, String?>> = emptyList(),
    /** How full the oral syringe is drawn, 0f to 1f. Null draws no syringe. */
    syringeFill: Float? = null,
    syringeCaption: String? = null,
    modifier: Modifier = Modifier,
    /** A source passage used instead of a standalone figure, shown without clipping. */
    figureText: String? = null,
    /** Source cells are full recorded phrases, not compact formatted calculation results. */
    sourceCells: Boolean = false,
) {
    val shape = RoundedCornerShape(22.dp)
    val cardBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.0f to Color(0xFF171B24),
            0.55f to Color(0xFF111622),
            1.0f to Color(0xFF0D1F2D),
        ),
    )
    Column(
        modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                spotColor = Color(0xFF0284C7).copy(alpha = 0.22f),
                ambientColor = Color(0xFF0284C7).copy(alpha = 0.22f),
            )
            .clip(shape)
            .background(cardBrush)
            .border(1.dp, Color.White.copy(alpha = 0.10f), shape)
            .padding(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(
                    label,
                    style = ddSt(11f, FontWeight.Bold, Color.White.copy(alpha = 0.75f)),
                    maxLines = 2,
                )
                Spacer(Modifier.height(4.dp))
                if (figureText == null) Row(verticalAlignment = Alignment.CenterVertically) {
                    HeroRun(
                        figure ?: "—",
                        style = ddSt(30f, FontWeight.Black, Color.White),
                    )
                    if (!mgPill.isNullOrBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White.copy(alpha = 0.15f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            HeroRun(
                                mgPill,
                                style = ddSt(12f, FontWeight.Bold, Color.White.copy(alpha = 0.95f)),
                            )
                        }
                    }
                }
                if (!unitLine.isNullOrBlank()) {
                    Text(
                        unitLine,
                        style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.80f)),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (figureText == null && !figure.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    com.younes.pharmadex.ui.components.FusionHeroEcgWave(
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.fillMaxWidth(0.72f).height(20.dp),
                    )
                }
                if (!alert.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFC24B).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFFFFC24B).copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            alert,
                            style = ddSt(11f, FontWeight.ExtraBold, Color(0xFFFFD27A)),
                            maxLines = 3,
                        )
                    }
                }
            }
            if (!chip.isNullOrBlank()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(chipInk.copy(alpha = 0.20f))
                        .border(1.dp, chipInk.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(chip, style = ddSt(10f, FontWeight.ExtraBold, chipInk), maxLines = 1)
                }
            }
        }

        if (figureText != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                figureText,
                style = ddSt(18f, FontWeight.Bold, Color.White).copy(textDirection = androidx.compose.ui.text.style.TextDirection.Content),
            )
        }

        if (syringeFill != null) {
            Spacer(Modifier.height(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (arabic) "مؤشر السرنجة الفموية" else "Oral syringe gauge",
                        style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.80f)),
                    )
                    if (!syringeCaption.isNullOrBlank()) {
                        HeroRun(
                            syringeCaption,
                            style = ddSt(11f, FontWeight.ExtraBold, Color.White),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Canvas(Modifier.fillMaxWidth().height(44.dp)) {
                    val w = size.width
                    val h = size.height
                    val barrelLeft = w * 0.12f
                    val barrelRight = w * 0.94f
                    val barrelTop = h * 0.18f
                    val barrelBottom = h * 0.82f
                    // Plunger tail
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.65f),
                        topLeft = Offset(w * 0.03f, h * 0.42f),
                        size = Size(w * 0.08f, h * 0.16f),
                        cornerRadius = CornerRadius(h * 0.06f),
                    )
                    // Barrel
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.12f),
                        topLeft = Offset(barrelLeft, barrelTop),
                        size = Size(barrelRight - barrelLeft, barrelBottom - barrelTop),
                        cornerRadius = CornerRadius(h * 0.12f),
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.55f),
                        topLeft = Offset(barrelLeft, barrelTop),
                        size = Size(barrelRight - barrelLeft, barrelBottom - barrelTop),
                        cornerRadius = CornerRadius(h * 0.12f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f),
                    )
                    // The drawn volume, from the plunger towards the tip.
                    val fillW = (barrelRight - barrelLeft) * syringeFill.coerceIn(0f, 1f)
                    drawRoundRect(
                        color = Color(0xFF0EA5E9).copy(alpha = 0.88f),
                        topLeft = Offset(barrelLeft, barrelTop),
                        size = Size(fillW, barrelBottom - barrelTop),
                        cornerRadius = CornerRadius(h * 0.10f),
                    )
                    // Plunger face
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(barrelLeft + fillW, barrelTop - 2f),
                        size = Size(6f, barrelBottom - barrelTop + 4f),
                        cornerRadius = CornerRadius(2f),
                    )
                    // Needle
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.75f),
                        topLeft = Offset(barrelRight, h * 0.44f),
                        size = Size(w * 0.03f, h * 0.12f),
                        cornerRadius = CornerRadius(2f),
                    )
                }
            }
        }

        if (cells.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            if (sourceCells || figureText != null) {
                SourceHeroCells(cells, arabic)
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                cells.forEach { (cellLabel, cellValue) ->
                    HeroCell(cellLabel, cellValue, Modifier.weight(1f), source = false)
                }
            }
        }
    }
}

@Composable
private fun SourceHeroCells(cells: List<Pair<String, String?>>, arabic: Boolean) {
    val valueStyle = ddSt(12f, FontWeight.ExtraBold, Color.White)
    val measure = rememberTextMeasurer()
    val density = LocalDensity.current
    val protected = cells.map { (label, value) -> label to value?.let { sourceDoseCellDisplay(it, arabic) } }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val available = (maxWidth - 8.dp * (cells.size - 1)) / cells.size.toFloat() - 16.dp
        val widthPx = with(density) { available.roundToPx() }
        val stack = protected.any { (_, value) ->
            value.orEmpty().split(' ', '\n', '\t').any { token ->
                token.isNotBlank() && measure.measure(AnnotatedString(token), valueStyle, softWrap = false).size.width > widthPx
            }
        }
        if (stack) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                protected.forEach { (label, value) -> HeroCell(label, value, Modifier.fillMaxWidth(), source = true) }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                protected.forEach { (label, value) -> HeroCell(label, value, Modifier.weight(1f), source = true) }
            }
        }
    }
}

@Composable
private fun HeroCell(label: String, value: String?, modifier: Modifier, source: Boolean) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.10f)).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = ddSt(10f, FontWeight.Medium, Color.White.copy(alpha = 0.70f)), maxLines = 2)
        Spacer(Modifier.height(2.dp))
        val style = ddSt(12f, FontWeight.ExtraBold, Color.White)
        if (source) Text(value ?: "—", style = style) else HeroRun(value ?: "", style = style)
    }
}
