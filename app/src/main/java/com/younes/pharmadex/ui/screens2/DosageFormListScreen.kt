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
                    PdIcon(PdIcons.PillDose, null, Color.White, size = 92.dp)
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
                            if (arabic) "الأشكال الصيدلانية" else "Dosage forms",
                            style = ddSt(16f, FontWeight.ExtraBold, Color.White),
                        )
                        Text(
                            // The number is the list's own size, and it is absent until the pack answers.
                            if (all == null) (if (arabic) "جارٍ قراءة الباكدج" else "Reading the pack")
                            else if (arabic) "${all.size} شكل" else "${all.size} forms",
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
                            if (arabic) "ابحث باسم الشكل" else "Search a form",
                            style = ddSt(12f, FontWeight.Medium, Color.White.copy(alpha = 0.45f)),
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = ddSt(12f, FontWeight.Bold, Color.White),
                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                        modifier = Modifier.fillMaxWidth().testTag("form-search"),
                    )
                }
                }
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
                                .clip(RoundedCornerShape(17.dp))
                                .background(tokens.card)
                                .border(1.dp, tokens.cardBorder, RoundedCornerShape(17.dp))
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
