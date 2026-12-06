package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/** 06 Alternatives — frozen spec 4.06. Fixtures use the reference's placeholder brands.
 *  Wired mode: the catalog has 0 rows in v_generic_equivalents AND v_therapeutic_alternatives.
 *  Ruling (Main, 2026-10-31): honest empty state ONLY - same-ingredient candidate derivation is
 *  NOT equivalence and is not shown. "Therapeutic alternatives never labeled equivalent." */
@Composable
fun AlternativesScreen(
    wired: Boolean = false,
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    if (!wired) { FixtureAlternativesScreen(arabic); return }
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Column {
                    if (arabic) {
                        Text("البدائل", style = YpType.DrugName.ar().copy(color = androidx.compose.ui.graphics.Color.White))
                        Text("Alternatives", style = YpType.Body.copy(color = YpColor.TextOnNavyMuted))
                    } else {
                        Text("Alternatives", style = YpType.DrugName.copy(color = androidx.compose.ui.graphics.Color.White))
                        Text("البدائل", style = YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted))
                    }
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            Spacer(Modifier.height(YpSpace.S14))
            YpCard {
                Text(if (arabic) "البدائل بنفس المادة الفعالة" else "Generic equivalents",
                    style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                Spacer(Modifier.height(YpSpace.S8))
                YpVerificationStatus(VerificationKind.NoSource, "No sourced data · لا توجد بيانات موثقة")
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpCard {
                Text(if (arabic) "البدائل العلاجية" else "Therapeutic alternatives",
                    style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong).copy(fontWeight = FontWeight.W700),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
                Spacer(Modifier.height(YpSpace.S8))
                YpVerificationStatus(VerificationKind.NoSource, "No sourced data · لا توجد بيانات موثقة")
                Spacer(Modifier.height(YpSpace.S8))
                Text(if (arabic) "لا نعرض مرشحين بنفس المادة الفعالة كبدائل مؤكدة: وجود اسم مرشح لا يعني تأكيد التكافؤ."
                    else "Same-ingredient candidates are not shown as equivalents: a candidate name link is not a confirmed equivalence.",
                    style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary).copy(color = YpColor.TextMuted),
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start)
            }
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}

/** Fixture render (approved reference) — golden tests only, never wired. */
@Composable
private fun FixtureAlternativesScreen(arabic: Boolean) {
    val title15 = YpType.BodyStrong.copy(fontWeight = FontWeight.W700)
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = {})
                Spacer(Modifier.width(YpSpace.S12))
                Column {
                    if (arabic) {
                        Text("البدائل", style = YpType.DrugName.ar().copy(color = androidx.compose.ui.graphics.Color.White))
                        Text("بدائل · CRESTOR 10MG 28 TAB",
                            style = YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted))
                    } else {
                        Text("Alternatives", style = YpType.DrugName.copy(color = androidx.compose.ui.graphics.Color.White))
                        Text("Alternatives · CRESTOR 10MG 28 TAB",
                            style = YpType.Body.copy(color = YpColor.TextOnNavyMuted))
                    }
                }
            }
            Spacer(Modifier.height(YpSpace.S14))
            YpSegmented(
                listOf(if (arabic) "البدائل بنفس المادة" else "Generic equivalents",
                       if (arabic) "نفس المجموعة" else "Same class"),
                selected = 0, onSelect = {}, onNavy = true)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            Spacer(Modifier.height(YpSpace.S14))
            YpBanner(bg = YpColor.MintTint, borderColor = null, textColor = YpColor.MintDark) {
                Text("Same ingredient, same strength, same dosage form. Substitution follows local dispensing rules.",
                    style = YpType.Secondary.copy(fontWeight = FontWeight.W600, color = YpColor.MintDark))
            }
            Spacer(Modifier.height(YpSpace.S10))
            data class Eq(val name: String, val line: String, val note: String?, val noteAmber: Boolean)
            listOf(
                Eq("[Brand A] 10MG 28 TAB", "Rosuvastatin 10 mg · أقراص مغلفة", "[Company]", false),
                Eq("[Brand B] 10MG 30 TAB", "Rosuvastatin 10 mg · أقراص مغلفة", "Different pack size: 30", true),
                Eq("[Brand C] 10MG 14 TAB", "Rosuvastatin 10 mg · أقراص مغلفة", "Different pack size: 14", true),
            ).forEach { eq ->
                YpCard {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(eq.name, style = title15)
                            Spacer(Modifier.height(YpSpace.S2))
                            Text(eq.line, style = YpType.Label.ar().copy(color = YpColor.TextMuted))
                        }
                        YpChip("Equivalent", YpChipKind.Equivalent)
                    }
                    Spacer(Modifier.height(YpSpace.S6))
                    Text(eq.note!!, style = YpType.Label.copy(fontWeight = FontWeight.W600,
                        color = if (eq.noteAmber) YpColor.Warning else YpColor.TextMuted))
                }
                Spacer(Modifier.height(YpSpace.S8))
            }
            Spacer(Modifier.height(YpSpace.S6))
            Text("SAME CLASS · NOT INTERCHANGEABLE", style = YpType.SectionLabel)
            Spacer(Modifier.height(YpSpace.S8))
            YpCard(borderColor = YpColor.WarningBorder) {
                Text("Other statins can replace a missing item only with prescriber approval. Doses are not equal.",
                    style = YpType.Secondary.copy(fontWeight = FontWeight.W600, color = YpColor.Text))
                Spacer(Modifier.height(YpSpace.S10))
                Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                    listOf("Atorvastatin", "Simvastatin", "Pravastatin").forEach { ing ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(YpRadius.Chip))
                                .background(YpColor.Surface)
                                .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(YpRadius.Chip))
                                .padding(horizontal = YpSpace.S10, vertical = YpSpace.S4)
                        ) { Text(ing, style = YpType.Secondary.copy(fontWeight = FontWeight.W600)) }
                    }
                }
            }
            Spacer(Modifier.height(YpSpace.S14))
            Text("Sample content for design only · brand names are placeholders",
                style = YpType.Label.copy(color = YpColor.TextMuted),
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = {})
    }
}
