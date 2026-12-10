package com.younes.ypharma.ui.screens2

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.ypharma.Recents
import com.younes.ypharma.data.CloudCatalogRepository
import com.younes.ypharma.data.PackageDetail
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
/** Test-only: the frames draw the catalogue line without a network. Null in the app. */
internal var SavedPackOverride: Map<String, PackageDetail>? = null

@Composable
fun SavedScreen(
    arabic: Boolean,
    onBack: () -> Unit,
    onOpen: (SearchHit) -> Unit,
    onSelectTab: (String) -> Unit
) {
    val items = Recents.saved
    // The catalogue row behind each saved medicine, keyed "category:row_no". Empty when the read has
    // not answered yet or a saved row no longer resolves, and the row then draws only what it carries.
    var packs by remember { mutableStateOf<Map<String, PackageDetail>>(emptyMap()) }
    LaunchedEffect(items.size, items.joinToString("|") { it.id }) {
        SavedPackOverride?.let { packs = it; return@LaunchedEffect }
        val byCat = items.groupBy { it.subtitle.ifBlank { "drugs" } }
        val out = HashMap<String, PackageDetail>()
        byCat.forEach { (cat, hits) ->
            val rows = try {
                CloudCatalogRepository.savedPackageRows(cat, hits.map { it.entityId })
            } catch (_: Exception) {
                emptyMap()
            }
            rows.forEach { (rowNo, detail) -> out["$cat:$rowNo"] = detail }
        }
        packs = out
    }
    // The mockup's header carries a control that shows the empty card without touching what is saved.
    var showEmpty by remember { mutableStateOf(false) }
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
                else if (arabic) savedCount(items.size) else "${items.size} saved",
                onBack = onBack,
            ) {
                if (items.isNotEmpty()) {
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(tokens.recessed)
                            .border(1.dp, tokens.recessedBorder, RoundedCornerShape(10.dp))
                            .clickable { showEmpty = !showEmpty }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        Text(
                            if (showEmpty) (if (arabic) "عرض المحفوظ" else "Show saved")
                            else (if (arabic) "عرض فارغ" else "Empty view"),
                            style = ddSt(10f, FontWeight.ExtraBold, tokens.textPrimary),
                            maxLines = 1,
                        )
                    }
                }
            }
        },
        bottomBar = { YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab) },
    ) {
        if (items.isEmpty() || showEmpty) {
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
                val pack = packs["${hit.subtitle.ifBlank { "drugs" }}:${hit.entityId}"]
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    title,
                                    style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                // The saved row is a device-local hit: it carries the name, the Arabic
                                // name and this one subtitle, so the form chip is what the row can show.
                                // A price, a generic name or a manufacturer is not in the record, and
                                // the row does not invent one.
                                if (sub != null) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(tokens.recessed)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            sub,
                                            style = ddSt(10f, FontWeight.Bold, tokens.textSecondary),
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            pack?.let { p ->
                                val latin = p.activeIngredientEn?.takeIf { it.isNotBlank() }
                                // packages carries the scraped "form / company" blob. The company is the
                                // tail after the slash; the form is already on the row, and the slash
                                // itself breaks direction when it sits between Arabic and Latin text.
                                val blob = (if (arabic) p.formManufacturerAr ?: p.formManufacturerEn
                                else p.formManufacturerEn ?: p.formManufacturerAr)?.takeIf { it.isNotBlank() }
                                val maker = blob?.substringAfterLast('/')?.trim()?.takeIf { it.isNotEmpty() } ?: blob
                                latin?.let {
                                    Spacer(Modifier.height(5.dp))
                                    DdLatin(
                                        text = it,
                                        tokens = tokens,
                                        size = 11f,
                                        weight = FontWeight.Medium,
                                        color = tokens.textSecondary,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                maker?.let {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        it,
                                        style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        pack?.priceEgp?.let { price ->
                            Spacer(Modifier.width(10.dp))
                            Text(
                                priceLabel(price, arabic),
                                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                maxLines = 1,
                            )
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
        }
    }
}

/** "3 أدوية محفوظة للوصول السريع", with the agreement Arabic counts ask for. */
private fun savedCount(n: Int): String = when (n) {
    1 -> "دواء واحد محفوظ للوصول السريع"
    2 -> "دواءان محفوظان للوصول السريع"
    in 3..10 -> n.toString() + " أدوية محفوظة للوصول السريع"
    else -> n.toString() + " دواءً محفوظاً للوصول السريع"
}
