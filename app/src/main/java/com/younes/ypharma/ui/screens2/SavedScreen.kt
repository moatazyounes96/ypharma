package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.younes.ypharma.Recents
import com.younes.ypharma.SearchHit
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/**
 * Saved drugs: the list behind the bookmark on the drug page.
 *
 * The bookmark writes into Recents.saved (device-local, SharedPreferences "yp_recents"). Until this
 * screen there was nowhere to read it back, so a saved drug was a dead end. Same rules as the rest
 * of the app: no emoji, mint/navy tokens, every string in both languages, the Arabic name when the
 * app is Arabic.
 */
@Composable
fun SavedScreen(
    arabic: Boolean,
    onBack: () -> Unit,
    onOpen: (SearchHit) -> Unit,
    onSelectTab: (String) -> Unit
) {
    val items = Recents.saved
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Text(
                    if (arabic) "الأدوية المحفوظة" else "Saved drugs",
                    style = (if (arabic) YpType.DrugName.ar() else YpType.DrugName).copy(color = Color.White)
                )
            }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding)
        ) {
            Spacer(Modifier.height(YpSpace.S14))
            if (items.isEmpty()) {
                YpCard {
                    Text(
                        if (arabic) "لا توجد أدوية محفوظة" else "No saved drugs yet",
                        style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong)
                            .copy(fontWeight = FontWeight.W700),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                    )
                    Spacer(Modifier.height(YpSpace.S6))
                    Text(
                        if (arabic) "افتح صفحة أي دواء واضغط علامة الحفظ في أعلى الصفحة."
                        else "Open any drug page and tap the bookmark at the top.",
                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary)
                            .copy(color = YpColor.TextMuted),
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                    )
                }
            } else {
                items.forEach { hit ->
                    val title = if (arabic) (hit.nameAr ?: hit.name) else hit.name
                    YpCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(
                                Modifier.weight(1f).clickable { onOpen(hit) }
                            ) {
                                Text(
                                    title,
                                    style = (if (arabic) YpType.BodyStrong.ar() else YpType.BodyStrong)
                                        .copy(fontWeight = FontWeight.W700),
                                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                                )
                                // A saved row's subtitle from a search hit is just the category ("drugs"),
                                // which says nothing the list does not already show.
                                // A saved row's subtitle from a search hit is just the category, which says
                                // nothing the list does not already show. The test asks the label table
                                // whether the string is a department, so a supplement or a device is hidden
                                // too instead of printing the raw code it used to.
                                val sub = hit.subtitle.takeIf {
                                    it.isNotBlank() && !com.younes.ypharma.CategoryLabels.isDepartmentCode(it)
                                }
                                if (sub != null) {
                                    Spacer(Modifier.height(YpSpace.S4))
                                    Text(
                                        sub,
                                        style = (if (arabic) YpType.Secondary.ar() else YpType.Secondary)
                                            .copy(color = YpColor.TextMuted),
                                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Start
                                    )
                                }
                            }
                            Spacer(Modifier.width(YpSpace.S10))
                            YpHeaderIconButton(
                                icon = YpIcons.Bookmark,
                                contentDescription = if (arabic) "إزالة من المحفوظة" else "Remove from saved",
                                onClick = { Recents.toggleSaved(hit) }
                            )
                        }
                    }
                    Spacer(Modifier.height(YpSpace.S8))
                }
            }
            Spacer(Modifier.height(YpSpace.S14))
        }
        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
