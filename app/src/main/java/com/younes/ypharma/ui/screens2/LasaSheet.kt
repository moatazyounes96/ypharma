package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.LasaHit
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/** Tall-man lettering: shared lowercase, differing letters danger (data-driven in production). */
private fun tallMan(normal: String, diff: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    for (seg in diff.split("|")) {
        val danger = seg.startsWith("!")
        val text = if (danger) seg.substring(1) else seg
        if (danger) withStyle(SpanStyle(color = YpColor.Danger)) { append(text) }
        else append(text)
        i++
    }
}

@Composable
private fun LasaTile(title: String, name: AnnotatedString, strength: String, clazz: String, arClass: String,
                     dashed: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(if (dashed) YpColor.WarningSoft else YpColor.Surface)
            .then(if (dashed) Modifier.ypDashedBorder(YpColor.WarningAmber, YpRadius.Card)
                  else Modifier.border(2.dp, YpColor.Navy, RoundedCornerShape(YpRadius.Card)))
            .padding(YpSpace.S12)
    ) {
        Text(title, style = YpType.SectionLabel.copy(fontSize = 10.sp,
            color = if (dashed) YpColor.Warning else YpColor.TextMuted))
        Spacer(Modifier.height(YpSpace.S6))
        Text(name, style = YpType.BodyStrong.copy(fontWeight = FontWeight.W700, fontSize = 17.sp))
        Text(strength, style = YpType.Label.copy(color = YpColor.TextMuted))
        Spacer(Modifier.height(YpSpace.S8))
        Text(clazz, style = YpType.Secondary.copy(fontWeight = FontWeight.W600))
        Text(arClass, style = YpType.Label.ar().copy(color = YpColor.TextMuted))
    }
}

/** 09 LASA alert — fixture composition for shot tests (scrim + dimmed search context). */
@Composable
private fun FixtureLasaSheet() {
    Box(Modifier.fillMaxSize().background(YpColor.Bg)) {
        // dimmed search context behind (fixture rows, mirroring the reference's underlying screen)
        Column(Modifier.fillMaxSize().padding(horizontal = YpSpace.ScreenPadding).padding(top = YpStroke.LasaFixtureTop)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(YpRadius.Pill))
                    .background(YpColor.Surface)
                    .padding(horizontal = YpSpace.S16),
                contentAlignment = Alignment.CenterStart
            ) { Text("hydroxyzine 25", style = YpType.Body.copy(color = YpColor.Text)) }
            Spacer(Modifier.height(YpSpace.S14))
            listOf(
                "Hydroxyzine 25 mg tablets" to "هيدروكسيزين 25 مجم",
                "Hydroxyzine 10 mg tablets" to "هيدروكسيزين 10 مجم",
            ).forEach { (en, ar) ->
                YpCard {
                    Text(en, style = YpType.BodyStrong)
                    Spacer(Modifier.height(YpSpace.S2))
                    Text(ar, style = YpType.Label.ar().copy(color = YpColor.TextMuted))
                }
                Spacer(Modifier.height(YpSpace.S8))
            }
        }
        Column(Modifier.fillMaxSize().background(YpColor.Scrim)) {}
        Box(Modifier.fillMaxWidth().height(YpStroke.LasaNavyBand).background(YpColor.NavyFill))
        Column(
            Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(topStart = YpRadius.SheetTop, topEnd = YpRadius.SheetTop))
                .background(YpColor.Surface)
                .padding(start = YpSpace.S20, end = YpSpace.S20, top = YpSpace.S10, bottom = 28.dp)
        ) {
            Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp)
                .clip(RoundedCornerShape(2.dp)).background(YpColor.BorderStrong))
            Spacer(Modifier.height(YpStroke.LasaAfterGrabber))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(YpStroke.TouchMin)
                        .clip(RoundedCornerShape(YpRadius.Card))
                        .background(YpColor.WarningTint),
                    contentAlignment = Alignment.Center
                ) { YpIcon(YpIcons.WarningTriangle, contentDescription = null, tint = YpColor.Warning) }
                Spacer(Modifier.width(YpSpace.S12))
                Column {
                    Text("Look-alike, sound-alike", style = YpType.SheetTitle)
                    Text("تنبيه: دواءان متشابهان في الاسم",
                        style = YpType.Label.ar().copy(color = YpColor.TextMuted))
                }
            }
            Spacer(Modifier.height(YpSpace.S18))
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                LasaTile("YOU SEARCHED", tallMan("", "hydr|!OXY|zine"), "25 mg",
                    "Antihistamine", "مضاد للهيستامين", dashed = false, modifier = Modifier.weight(1f))
                LasaTile("EASILY CONFUSED WITH", tallMan("", "hydr|!ALAZ|ine"), "25 mg",
                    "Antihypertensive", "خافض للضغط", dashed = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(YpSpace.S12))
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                listOf("Similar spelling", "Same strength", "Same form").forEach { r ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(YpRadius.Chip))
                            .background(YpColor.Bg)
                            .padding(horizontal = YpSpace.S10, vertical = YpSpace.S6)
                    ) { Text(r, style = YpType.Label.copy(color = YpColor.TextMuted)) }
                }
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpVerificationStatus(VerificationKind.Reviewed, "Source: safe-practice LASA list · reviewed")
            Spacer(Modifier.height(YpSpace.S18))
            YpMintButton("I checked, this is the right item", onClick = {}, height = 52.dp)
            Spacer(Modifier.height(YpSpace.S10))
            YpOutlineButton2("Compare both drugs", onClick = {})
        }
    }
}

/** 09 LASA alert — frozen spec 4.09.
 *  Wired mode: renders a REAL LasaHit (candidate name-similarity pair). The candidate
 *  banner is always shown; nothing here is presented as a reviewed safe-practice alert.
 *  Tall-man lettering needs per-pair segment data the DB does not carry, so wired tiles
 *  show plain names rather than invented emphasis. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LasaSheet(
    wired: Boolean = false,
    pair: LasaHit? = null,
    arabic: Boolean = false,
    onConfirm: () -> Unit = {},
) {
    if (!wired || pair == null) { FixtureLasaSheet(); return }
    var showCompare by remember { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onConfirm) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = YpSpace.S20, end = YpSpace.S20, bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(YpStroke.TouchMin)
                        .clip(RoundedCornerShape(YpRadius.Card))
                        .background(YpColor.WarningTint),
                    contentAlignment = Alignment.Center
                ) { YpIcon(YpIcons.WarningTriangle, contentDescription = null, tint = YpColor.Warning) }
                Spacer(Modifier.width(YpSpace.S12))
                Column {
                    Text("Look-alike, sound-alike", style = YpType.SheetTitle)
                    Text("تنبيه: دواءان متشابهان في الاسم",
                        style = YpType.Label.ar().copy(color = YpColor.TextMuted))
                }
            }
            Spacer(Modifier.height(YpSpace.S18))
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                LasaTile("YOU SEARCHED", AnnotatedString(pair.nameA), "", "", "", dashed = false, modifier = Modifier.weight(1f))
                LasaTile("EASILY CONFUSED WITH", AnnotatedString(pair.nameB), "", "", "", dashed = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(YpSpace.S12))
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                listOf("Similar spelling", "Similarity ${(pair.similarity * 100).toInt()}%").forEach { r ->
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(YpRadius.Chip))
                            .background(YpColor.Bg)
                            .padding(horizontal = YpSpace.S10, vertical = YpSpace.S6)
                    ) { Text(r, style = YpType.Label.copy(color = YpColor.TextMuted)) }
                }
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpVerificationStatus(VerificationKind.MachineExtracted,
                if (pair.notice.isEmpty()) "Candidate pair from name similarity only. Not confirmed against any safe-practice list. Not a clinical judgement." else pair.notice)
            Spacer(Modifier.height(YpSpace.S18))
            YpMintButton("I checked, this is the right item", onClick = onConfirm, height = 52.dp)
            Spacer(Modifier.height(YpSpace.S10))
            YpOutlineButton2("Compare both drugs", onClick = { showCompare = true })
        }
    }
    if (showCompare) {
        ModalBottomSheet(onDismissRequest = { showCompare = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = YpSpace.S20, end = YpSpace.S20, bottom = 28.dp)
            ) {
                listOf(pair.nameA, pair.nameB).forEach { name ->
                    YpCard {
                        Text(name, style = YpType.BodyStrong.copy(fontWeight = FontWeight.W700, fontSize = 17.sp))
                        Spacer(Modifier.height(YpSpace.S6))
                        Text("CANDIDATE (unconfirmed match)", style = YpType.SectionLabel.copy(color = YpColor.Warning))
                    }
                    Spacer(Modifier.height(YpSpace.S10))
                }
                YpCard {
                    Text("WHY THIS PAIR", style = YpType.SectionLabel)
                    Spacer(Modifier.height(YpSpace.S6))
                    Text(pair.reason.ifEmpty { "Flagged by name-similarity scan." }, style = YpType.Body)
                    Spacer(Modifier.height(YpSpace.S8))
                    YpVerificationStatus(VerificationKind.MachineExtracted,
                        if (pair.notice.isEmpty()) "Candidate pair, not reviewed." else pair.notice)
                }
            }
        }
    }
}
