package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.Recents
import com.younes.ypharma.SearchHit
import com.younes.ypharma.ui.components.YpBottomNav
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons

/**
 * Saved drugs: the list behind the bookmark on the drug page.
 *
 * The bookmark writes into Recents.saved (device-local, SharedPreferences "yp_recents"). Until this
 * screen there was nowhere to read it back, so a saved drug was a dead end.
 *
 * Redrawn on 10 Dec 2026 to Moa's spec: the unified curved header, the four-theme tokens, and the two
 * states the spec names - an empty card with the -12 degree bookmark watermark, and one card per saved
 * medicine with its remove control. The list itself, the toggle and the open callback are unchanged.
 */
@Composable
fun SavedScreen(
    arabic: Boolean,
    onBack: () -> Unit,
    onOpen: (SearchHit) -> Unit,
    onSelectTab: (String) -> Unit
) {
    val items = Recents.saved
    val tokens = ddTokens()
    val accent = tokens.brandInk

    DdScreenFrame(
        tokens = tokens,
        header = {
            DdCurvedHeader(
                tokens = tokens,
                ar = arabic,
                title = if (arabic) "الأدوية المحفوظة" else "Saved medicines",
                subtitle = if (items.isEmpty()) null
                else if (arabic) "${items.size} دواء محفوظ" else "${items.size} saved",
                onBack = onBack,
            )
        },
        bottomBar = { YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab) },
    ) {
        if (items.isEmpty()) {
            DdCard(
                tokens = tokens,
                radius = 24.dp,
                padding = 20.dp,
                watermark = { DdWatermark(YpIcons.Bookmark, accent.copy(alpha = 0.16f)) },
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        YpIcon(YpIcons.Bookmark, null, accent, size = 22.dp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    if (arabic) "لا توجد أدوية محفوظة" else "No saved medicines yet",
                    style = ddSt(14f, FontWeight.ExtraBold, tokens.textPrimary),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (arabic) "افتح صفحة أي دواء واضغط علامة الحفظ في أعلى الصفحة."
                    else "Open any medicine's page and tap the bookmark at the top.",
                    style = ddSt(11.5f, FontWeight.Medium, tokens.textSecondary, lh = 18f),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            items.forEach { hit ->
                val title = if (arabic) (hit.nameAr ?: hit.name) else hit.name
                // A saved row's subtitle from a search hit is just the category ("drugs"), which says
                // nothing the list does not already show. The label table decides, so a supplement or
                // a device is hidden too instead of printing the raw code it used to.
                val sub = hit.subtitle.takeIf {
                    it.isNotBlank() && !com.younes.ypharma.CategoryLabels.isDepartmentCode(it)
                }
                DdCard(tokens = tokens, radius = 16.dp, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier.weight(1f).clickable { onOpen(hit) },
                        ) {
                            Text(
                                title,
                                style = ddSt(13.5f, FontWeight.Bold, tokens.textPrimary),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (sub != null) {
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.recessed)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text(
                                        sub,
                                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .clickable { Recents.toggleSaved(hit) },
                            contentAlignment = Alignment.Center,
                        ) {
                            YpIcon(
                                YpIcons.BookmarkRemove,
                                if (arabic) "إزالة من المحفوظة" else "Remove from saved",
                                accent,
                                size = 15.dp,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                if (arabic) "الحفظ على هذا الجهاز وحده." else "Saving stays on this device.",
                style = ddSt(11f, FontWeight.Medium, tokens.textSecondary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
