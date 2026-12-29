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
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF12151D), Color(0xFF111318))))
                    .statusBarsPadding(),
            ) {
                // The section's own mark as a header watermark: 16 percent, -12 degrees, on the side
                // the title is not (his 29 Dec 2026 approval). CenterEnd follows the layout direction,
                // so it sits left of the title in English and right of it in Arabic - the frame's
                // arrangement, which is the one to follow.
                Box(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 22.dp)
                        .size(92.dp)
                        .rotate(-12f)
                        .alpha(0.16f),
                ) {
                    PdIcon(PdIcons.Factory, null, Color.White, size = 92.dp)
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(if (arabic) "→" else "←", color = Color.White, style = ddSt(16f, FontWeight.Bold, Color.White))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (arabic) "شركات الأدوية" else "Pharma companies",
                            style = ddSt(16f, FontWeight.ExtraBold, Color.White),
                        )
                        Text(
                            // The number is the list's own size, and it is absent until the pack answers.
                            if (all == null) (if (arabic) "جارٍ قراءة الباكدج" else "Reading the pack")
                            else if (arabic) "${all.size} شركة" else "${all.size} companies",
                            style = ddSt(11f, FontWeight.Medium, Color.White.copy(alpha = 0.66f)),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        // Every search field in the app is one shape (his 29 Dec 2026 approval).
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    if (query.isEmpty()) {
                        Text(
                            if (arabic) "ابحث باسم الشركة" else "Search a company",
                            style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.45f)),
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = ddSt(12f, FontWeight.Bold, Color.White),
                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth().testTag("company-search"),
                    )
                }
                }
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
                                .clip(RoundedCornerShape(17.dp))
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(17.dp))
                                .clickable { onOpenCompany(row.routeKey, row.nameEn) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
