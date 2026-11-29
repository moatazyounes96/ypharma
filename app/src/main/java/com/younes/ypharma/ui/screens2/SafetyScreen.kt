package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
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

/** Common-effects chip: #F4F6FA, r10, padding 5x10, 13/600 (spec 4.05). */
@Composable
private fun EffectChip(text: String) {
    Box(
        Modifier
            .clip(RoundedCornerShape(YpRadius.Tile))
            .background(YpColor.Bg)
            .padding(horizontal = YpSpace.S10, vertical = YpSpace.S6)
    ) { Text(text, style = YpType.Secondary.copy(fontWeight = FontWeight.W600)) }
}

/** 05 Safety — frozen spec 4.05. Fixtures from approved reference (LTR variant). */
@Composable
fun SafetyScreen() {
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                YpBackButton(onClick = {})
            }
            Spacer(Modifier.height(YpSpace.S8))
            Text("CRESTOR 10MG 28 TAB", style = YpType.DrugName.copy(color = androidx.compose.ui.graphics.Color.White))
            Spacer(Modifier.height(YpSpace.S4))
            Text("كريستور 10 مجم · Rosuvastatin",
                style = YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted))
            Spacer(Modifier.height(YpSpace.S8))
            YpDetailTabs(listOf("Overview", "Dosing", "Safety", "Interactions", "Storage"),
                selected = 2, onSelect = {}, arabic = false)
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            Spacer(Modifier.height(YpSpace.S14))
            YpBanner(bg = YpColor.DangerTint, borderColor = YpColor.DangerBorder, textColor = YpColor.Danger) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    YpIcon(YpIcons.WarningTriangle, contentDescription = null, tint = YpColor.Danger, size = YpSpace.S20)
                    Spacer(Modifier.width(YpSpace.S10))
                    Text("STOP AND REFER", style = YpType.Body.copy(fontWeight = FontWeight.W700, color = YpColor.Danger))
                }
                Spacer(Modifier.height(YpSpace.S6))
                Text("Unexplained muscle pain, tenderness or weakness, or dark urine.",
                    style = YpType.Body.copy(fontWeight = FontWeight.W600, color = YpColor.Text))
                Spacer(Modifier.height(YpSpace.S4))
                Text("ألم أو ضعف عضلي غير مبرر، أو بول داكن.",
                    style = YpType.Secondary.ar().copy(color = YpColor.TextMuted))
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpCard {
                Text("CONTRAINDICATIONS", style = YpType.SectionLabel)
                Spacer(Modifier.height(YpSpace.S10))
                Row(verticalAlignment = Alignment.Top) {
                    YpChip("Absolute", YpChipKind.Absolute)
                    Spacer(Modifier.width(YpSpace.S10))
                    Text("Active liver disease", style = YpType.BodyStrong)
                }
                Spacer(Modifier.height(YpSpace.S10))
                Row(verticalAlignment = Alignment.Top) {
                    YpChip("Absolute", YpChipKind.Absolute)
                    Spacer(Modifier.width(YpSpace.S10))
                    Text("Pregnancy and breastfeeding", style = YpType.BodyStrong)
                }
                Spacer(Modifier.height(YpSpace.S10))
                Row(verticalAlignment = Alignment.Top) {
                    YpChip("Precaution", YpChipKind.Precaution)
                    Spacer(Modifier.width(YpSpace.S10))
                    Text("Kidney impairment: dose limits apply", style = YpType.BodyStrong)
                }
                Spacer(Modifier.height(YpSpace.S12))
                YpVerificationStatus(VerificationKind.MachineExtracted,
                    "Machine-extracted from label · pharmacist review pending")
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpCard {
                Text("PREGNANCY AND LACTATION", style = YpType.SectionLabel)
                Spacer(Modifier.height(YpSpace.S10))
                Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                    listOf("Pregnancy", "Lactation").forEach { t ->
                        Column(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(YpRadius.Tile))
                                .background(YpColor.Bg)
                                .padding(YpSpace.S10)
                        ) {
                            Text(t, style = YpType.Label.copy(color = YpColor.TextMuted))
                            Spacer(Modifier.height(YpSpace.S4))
                            Text("Avoid", style = YpType.Body.copy(fontWeight = FontWeight.W700, color = YpColor.Danger))
                        }
                    }
                }
            }
            Spacer(Modifier.height(YpSpace.S10))
            YpCard {
                Text("COMMON EFFECTS", style = YpType.SectionLabel)
                Spacer(Modifier.height(YpSpace.S10))
                Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                    EffectChip("Headache"); EffectChip("Muscle pain"); EffectChip("Abdominal pain")
                }
                Spacer(Modifier.height(YpSpace.S8))
                Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) { EffectChip("Nausea") }
            }
            Spacer(Modifier.height(YpSpace.S14))
            Text("Sample content for design only", style = YpType.Label.copy(color = YpColor.TextMuted),
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = false, onSelect = {})
    }
}
