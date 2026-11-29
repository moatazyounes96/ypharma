package com.younes.ypharma.ui.gallery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpType

/** Internal debug route (spec 8.1): every shared component and variant. */
@Composable
fun ComponentGallery(scrollToPage: Int = 0) {
    Column(
        Modifier
            .fillMaxSize()
            .background(YpColor.Bg)
            .verticalScroll(rememberScrollState().also { s -> androidx.compose.runtime.LaunchedEffect(Unit) { s.scrollTo(scrollToPage * 844) } })
    ) {
        // On-navy components
        Column(Modifier.fillMaxWidth().background(YpColor.NavyFill).padding(YpSpace.S16),
            verticalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
            YpWordmark(sizeSp = 60f, onNavy = true)
            YpWordmark(sizeSp = 26f, onNavy = true)
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                YpBackButton(onClick = {})
                YpHeaderIconButton(YpIcons.Bookmark, "Save to favourites", onClick = {})
                YpLanguagePill(enActive = true, onClick = {})
            }
            YpSearchFieldHome(value = "", placeholder = "Brand, generic or Arabic name",
                onValueChange = {}, onScan = {})
            YpSearchFieldCompact(value = "crestro", onClear = {})
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S8)) {
                YpFilterChip("All", active = true, onClick = {})
                YpFilterChip("Brand", active = false, onClick = {})
                YpFilterChip("Active ingredient", active = false, onClick = {})
            }
            YpSegmented(listOf("Generic equivalents", "Same class"), selected = 0, onSelect = {}, onNavy = true)
            YpDetailTabs(listOf("Overview", "Dosing", "Safety", "Interactions"), selected = 2,
                onSelect = {}, arabic = false)
        }
        // On-light components
        Column(Modifier.fillMaxWidth().padding(YpSpace.S16),
            verticalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
            YpWordmark(sizeSp = 26f, onNavy = false)
            Text("SECTION LABEL", style = YpType.SectionLabel)
            YpSegmented(listOf("English", "العربية", "Both"), selected = 0, onSelect = {}, onNavy = false)
            YpCard {
                Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S6)) {
                    YpChip("Rx", YpChipKind.Rx)
                    YpChip("OTC", YpChipKind.Otc)
                    YpChip("Absolute", YpChipKind.Absolute)
                    YpChip("Precaution", YpChipKind.Precaution)
                }
                Spacer(Modifier.height(YpSpace.S8))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(YpSpace.S6)) {
                    YpChip("Equivalent", YpChipKind.Equivalent)
                    YpChip("MAJOR", YpChipKind.Major)
                    YpChip("MODERATE", YpChipKind.Moderate)
                    YpChip("NONE LISTED", YpChipKind.NoneListed)
                    YpChip("Tablets", YpChipKind.Neutral)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)) {
                YpToolCard(YpIcons.Calculator, ToolTint.Green, "Dose calc", "حاسبة الجرعات", {}, Modifier.weight(1f))
                YpToolCard(YpIcons.WarningTriangle, ToolTint.Amber, "LASA alerts", "تنبيه التشابه", {}, Modifier.weight(1f))
            }
            YpListRow("CRESTOR 10MG 28 TAB", "كريستور · Rosuvastatin", YpChipKind.Rx, "Rx", {})
            YpCard {
                YpVerificationStatus(VerificationKind.NoSource, "No source · hidden")
                Spacer(Modifier.height(YpSpace.S8))
                YpVerificationStatus(VerificationKind.MachineExtracted, "Machine-extracted · review pending")
                Spacer(Modifier.height(YpSpace.S8))
                YpVerificationStatus(VerificationKind.Reviewed, "Reviewed")
                Spacer(Modifier.height(YpSpace.S8))
                YpVerificationStatus(VerificationKind.VerifiedByPharmacist, "Verified by pharmacist")
            }
            YpCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Show unverified content", style = YpType.BodyStrong16, modifier = Modifier.weight(1f))
                    YpToggle(checked = false, onChange = {}, contentDescription = "Show unverified content")
                }
                Spacer(Modifier.height(YpSpace.S10))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Arabic-Indic numerals (١٢٣)", style = YpType.BodyStrong16, modifier = Modifier.weight(1f))
                    YpToggle(checked = true, onChange = {}, contentDescription = "Arabic-Indic numerals")
                }
            }
            YpBanner(YpColor.InfoTint, null, YpColor.InfoBannerText) {
                Text("Info banner text 12/600", style = YpType.Label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.W600, color = YpColor.InfoBannerText))
            }
            YpBanner(YpColor.DangerTint, YpColor.DangerBorder, YpColor.Danger, icon = YpIcons.WarningTriangle) {
                Text("STOP AND REFER", style = YpType.Body.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.W600, color = YpColor.Danger))
            }
            YpMintButton("عرض البدائل والأسعار", onClick = {})
            YpMintButton("I checked, this is the right item", onClick = {}, height = 52.dp)
            YpOutlineButton2("Compare both drugs", onClick = {})
        }
        YpBottomNav(activeId = "search", arabic = false, onSelect = {})
        YpBottomNav(activeId = "offers", arabic = true, onSelect = {})
    }
}
