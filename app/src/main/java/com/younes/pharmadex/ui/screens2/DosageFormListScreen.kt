package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.DosageFormDirectory
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.components.FusionTrailingPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The dosage forms as the app classifies them, with the number of products in each.
 *
 * [DosageFormDirectory] groups the pack's raw form spellings by the app's own [FormKind], keeps the
 * categories that carry enough products to be a row of their own, and folds the rest into "أخرى".
 * A tap opens that form's own list, which is the same set the number was counted from.
 */
@Composable
internal fun DosageFormListScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit = {},
    onOpenForm: (formEn: String, nameEn: String, nameAr: String) -> Unit = { _, _, _ -> },
    onSelectTab: (String) -> Unit = {},
    onCount: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var rows by remember { mutableStateOf<List<DosageFormDirectory.Row>?>(null) }
    var query by remember { mutableStateOf("") }
    // A read that failed is not a pack that is missing (main, 29 Dec 2026).
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        when (val st = withContext(Dispatchers.IO) { DosageFormDirectory.rowsState(ctx.applicationContext) }) {
            is DosageFormDirectory.RowsState.Ready -> { rows = st.rows; onCount(st.rows.size) }
            DosageFormDirectory.RowsState.NoPack -> { rows = emptyList(); onCount(0) }
            is DosageFormDirectory.RowsState.Failed -> { rows = null; failed = true }
        }
    }

    val all = rows
    val shown = remember(all, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all.orEmpty() else all.orEmpty().filter {
            it.nameEn.lowercase().contains(q) || it.nameAr.lowercase().contains(q)
        }
    }

    Box(Modifier.fillMaxSize().background(tokens.canvas)) {
        Column(Modifier.fillMaxSize()) {
            FusionTopBar(
                title = if (arabic) "الأشكال الصيدلانية" else "Dosage forms",
                onBack = onBack,
                trailing = {
                    FusionTrailingPill(
                        text = if (all == null) "…" else if (arabic) "${all.size} شكل" else "${all.size}",
                    )
                },
            )
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "ابحث باسم الشكل..." else "Search a form...",
                    tokens = tokens,
                    accent = Color(0xFF0EA5E9),
                    modifier = Modifier.testTag("form-search"),
                )
            }

            if (all == null) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (failed) {
                        ListStateCard(
                            tokens = tokens,
                            title = if (arabic) "تعذّر قراءة الأشكال" else "The forms could not be read",
                            line = if (arabic) "الملف موجود على الجهاز لكن القراءة فشلت. جرّب تاني."
                            else "The file is on this phone but the read failed. Try again.",
                            tone = ListTone.Failed,
                        )
                    } else {
                        ListSkeleton(tokens)
                    }
                }
            } else if (all.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    ListStateCard(
                        tokens = tokens,
                        title = if (arabic) "بيانات الأدوية مش على الجهاز" else "The medicines data is not on this phone",
                        line = if (arabic) "نزّلها الأول عشان نقدر نجمّع الأشكال." else "Download it so the forms can be grouped.",
                        tone = ListTone.NeedsDownload,
                    )
                }
            } else if (shown.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    ListStateCard(
                        tokens = tokens,
                        title = if (arabic) "مفيش شكل بالاسم ده" else "No dosage form matches that name",
                        line = if (arabic) "جرّب أول حروف الاسم أو امسح البحث."
                        else "Try the first letters of the name, or clear the search.",
                        tone = ListTone.Empty,
                    )
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shown, key = { it.nameEn }) { row ->
                        // The result card at his approved numbers (29 Dec 2026): shell 17, padding
                        // 9/10, name 15.5, the other language in the strip, the count in the trailing
                        // cell. A form with no count shows no number.
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                .clickable { onOpenForm(row.nameEn, row.nameEn, row.nameAr ?: "") }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    if (arabic) (row.nameAr.takeIf { it.isNotBlank() } ?: row.nameEn) else row.nameEn,
                                    style = ddSt(15.5f, FontWeight.ExtraBold, tokens.textPrimary),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (row.products > 0) {
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        ArNum.digits("${row.products}", arabic),
                                        style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                                    )
                                }
                            }
                            val other = if (arabic) row.nameEn else row.nameAr
                            if (!other.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    other,
                                    style = ddSt(10.5f, FontWeight.Medium, tokens.textSecondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            PdBottomNavOverlay(activeId = "tools", arabic = arabic, onSelect = onSelectTab)
        }
    }
}
