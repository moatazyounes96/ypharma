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
import com.younes.pharmadex.data.CompanyDirectory
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.components.FusionTopBar
import com.younes.pharmadex.ui.components.FusionTrailingPill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Every company the pack lists, with the number of products it makes.
 *
 * The list, its order and its numbers all come from [CompanyDirectory]: five products or more, heaviest
 * first, and a row that is a leaflet sentence or a bare number is not a company. A tap opens that
 * company's own page, which is the same page the home rail opens, so the count on the row and the
 * list behind it are one query.
 *
 * The search box filters the names already on the phone - no request, no invented result - and the
 * count on the right of each row is the company's product count, never a typed figure.
 */
@Composable
internal fun CompanyListScreen(
    arabic: Boolean,
    tokens: DdTokens,
    onBack: () -> Unit = {},
    onOpenCompany: (key: String, name: String) -> Unit = { _, _ -> },
    onSelectTab: (String) -> Unit = {},
    onCount: (Int) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var rows by remember { mutableStateOf<List<CompanyDirectory.Row>?>(null) }
    var query by remember { mutableStateOf("") }
    // A read that failed is not a pack that is missing: they are different sentences and only one of
    // them is the reader's to act on (main, 29 Dec 2026).
    var failed by remember { mutableStateOf(false) }
    var noPack by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        when (val st = withContext(Dispatchers.IO) { CompanyDirectory.rowsState(ctx.applicationContext) }) {
            is CompanyDirectory.RowsState.Ready -> { rows = st.rows; onCount(st.rows.size) }
            CompanyDirectory.RowsState.NoPack -> { rows = emptyList(); noPack = true; onCount(0) }
            is CompanyDirectory.RowsState.Failed -> { rows = null; failed = true }
        }
    }

    val all = rows
    val shown = remember(all, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) all.orEmpty() else all.orEmpty().filter {
            it.nameEn.lowercase().contains(q) || (it.nameAr ?: "").lowercase().contains(q)
        }
    }

    Box(Modifier.fillMaxSize().background(tokens.canvas)) {
        Column(Modifier.fillMaxSize()) {
            FusionTopBar(
                title = if (arabic) "شركات الأدوية" else "Pharma companies",
                onBack = onBack,
                trailing = {
                    FusionTrailingPill(
                        text = if (all == null) "…" else if (arabic) "${all.size} شركة" else "${all.size}",
                    )
                },
            )
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                DdSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = if (arabic) "ابحث باسم الشركة..." else "Search a company...",
                    tokens = tokens,
                    accent = Color(0xFF0EA5E9),
                    modifier = Modifier.testTag("company-search"),
                )
            }

            if (all == null) {
                // Loading is the shape of what is coming, not a spinner in the middle of nothing.
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    if (failed) {
                        ListStateCard(
                            tokens = tokens,
                            title = if (arabic) "تعذّر قراءة الشركات" else "The companies could not be read",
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
                        title = if (arabic) "بيانات الشركات مش على الجهاز" else "The companies data is not on this phone",
                        line = if (arabic) "نزّل بيانات الأدوية الأول." else "Download the medicines data first.",
                        tone = ListTone.NeedsDownload,
                    )
                }
            } else if (shown.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
                    ListStateCard(
                        tokens = tokens,
                        title = if (arabic) "مفيش شركة بالاسم ده" else "No company matches that name",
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
                    items(shown, key = { it.companyId }) { row ->
                        // The result card, to the numbers he approved on 29 Dec 2026: the shell at 17
                        // with 9/10 padding, the name at 15.5, the count in the trailing cell where a
                        // product card puts its price, and the Latin name in the strip underneath.
                        // A company with no product count shows no number rather than a zero.
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(22.dp))
                                .clickable { onOpenCompany(row.routeKey, row.nameEn) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // His correction, 30 Dec 2026: the company's mark is a small icon at
                                // the start of the row, the name beside it, the count after the name.
                                // Nothing is drawn for a company the logos pack has no row for.
                                // Same rule as the home strip (1 Jan 2027): the row's canonical key is
                                // a candidate the store can match, and without it a company whose
                                // company-table name is not the logo table's key draws nothing.
                                CompanyLogoMark(
                                    names = listOfNotNull(row.nameEn, row.nameAr, row.routeKey),
                                    tokens = tokens,
                                    box = 28.dp,
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    if (arabic) (row.nameAr?.takeIf { it.isNotBlank() } ?: row.nameEn) else row.nameEn,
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
                            val latin = if (arabic) row.nameEn else (row.nameAr ?: "")
                            if (latin.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    latin,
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
