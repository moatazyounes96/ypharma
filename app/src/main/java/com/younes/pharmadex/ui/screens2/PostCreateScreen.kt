package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ltrRun
import com.younes.pharmadex.ui.components.FusionCard
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons
import com.younes.pharmadex.ui.theme.FusionColors
import com.younes.pharmadex.ui.theme.PdFont
import com.younes.pharmadex.ui.theme.fusionColors
import kotlinx.coroutines.launch

/**
 * The post composer in Talk: a topic row, the text, an optional drug, and an optional two-option
 * poll. Topic posts carry the tag instead of a drug, which the server already accepts (catalog
 * "topic", tag in drug_id, opinion only).
 *
 * Redrawn in the app's own language (31 Dec 2026). It was the last screen built out of Material
 * components: two outlined fields, a Material switch, and the one action that matters - publish -
 * at the end of a scrolling column, so a long post pushed it off the screen. Now every block is a
 * Fusion card, the text counts itself against the 1000 limit, and publish is pinned at the foot
 * above the keyboard.
 *
 * The topic row gained an add control in the same pass. A topic in this app is a hashtag in the
 * body: the client sends the whole text, the first hashtag as drug_id, and "#" + that tag as the
 * title. So adding a topic writes it into the text and removing one takes it out again, which
 * keeps the automatic-hashtag behaviour he already has and leaves the row's chips with one source
 * of truth. The field takes a single word because a topic travels as a hashtag and the pattern the
 * screen already matches is letters, digits and underscore with no spaces.
 */
@Composable
fun PostCreateScreen(
    arabic: Boolean,
    onClose: () -> Unit,
    onPublished: () -> Unit
) {
    val fc = fusionColors()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var usePoll by remember { mutableStateOf(false) }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var topics by remember { mutableStateOf(listOf<String>()) }
    // Optionally anchor the post to one specific drug from the live catalog.
    var drugPick by remember { mutableStateOf<com.younes.pharmadex.data.SearchIdxRow?>(null) }
    var showDrugPicker by remember { mutableStateOf(false) }
    // The add-topic control: closed until the + chip is tapped.
    var addingTopic by remember { mutableStateOf(false) }
    var newTopic by remember { mutableStateOf("") }
    androidx.activity.compose.BackHandler { onClose() }

    LaunchedEffect(Unit) {
        val r = try { CommunityApi.hashtags() } catch (_: Exception) { null }
        val arr = r?.data?.optJSONObject("data")?.optJSONArray("tags") ?: r?.data?.optJSONArray("items") ?: r?.data?.optJSONArray("tags")
        val loaded = mutableListOf<String>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
            val t = if (o == null) arr.optString(i) else o.optString("tag").ifBlank { o.optString("tag_en") }
            if (t.isNotBlank()) loaded.add(t)
        }
        // Only real tags from the server: an invented chip row would show tags that do not exist.
        topics = loaded.take(12)
    }

    /** The hashtags the body carries, in the order they were written. The row's chips come from here. */
    fun bodyTags(): List<String> =
        Regex("#([\\p{L}\\p{N}_]{1,40})").findAll(text).map { it.groupValues[1] }.distinct().toList()

    /** A topic is a hashtag in the body, so adding one writes it there - the same thing typing it does. */
    fun addTopicTag(raw: String) {
        val t = raw.trim().trimStart('#').take(40)
        if (t.isEmpty()) return
        if (bodyTags().any { it.equals(t, ignoreCase = true) }) return
        val sep = if (text.isEmpty() || text.last().isWhitespace()) "" else " "
        text = (text + sep + "#" + t + " ").take(1000)
    }

    fun dropTopicTag(t: String) {
        text = text.replace(Regex("#" + Regex.escape(t) + "\\s?"), "").trimEnd()
    }

    fun publish() {
        if (busy) return
        val body = text.trim()
        if (body.isEmpty()) {
            err = if (arabic) "اكتب نص المنشور." else "Write something first."
            return
        }
        if (usePoll && (opt1.trim().isEmpty() || opt2.trim().isEmpty())) {
            err = if (arabic) "اكتب خياري الاستطلاع." else "Fill in both poll options."
            return
        }
        busy = true; err = null
        scope.launch {
            val poll = if (usePoll) org.json.JSONArray().put(opt1.trim()).put(opt2.trim()) else null
            val chosen = drugPick
            val tag = Regex("#([\\p{L}\\p{N}_]{1,40})").find(body)?.groupValues?.get(1).orEmpty()
            // The server requires a non-empty title and a real catalog reference; a topic post
            // carries the tag in drug_id and needs a title, which is what made every post fail
            // with INVALID_INPUT (title was sent empty).
            val catalog = if (chosen != null) "newcatalog_drug" else "topic"
            val drugId = if (chosen != null) "DR" + (1000000L + chosen.rowNo) else tag.ifBlank { "talk" }.take(60)
            val title = when {
                chosen != null -> (chosen.tradeNameEn.ifBlank { tag }).take(120)
                tag.isNotBlank() -> ("#" + tag).take(120)
                else -> body.lineSequence().firstOrNull()?.take(80).orEmpty()
            }.ifBlank { body.take(60) }
            val r = CommunityApi.createPost(
                catalog = catalog,
                drugId = drugId,
                type = "opinion",
                title = title,
                body = body,
                language = if (arabic) "ar" else "en",
                poll = null
            )
            val newId = r.data?.optJSONObject("data")?.optString("id").orEmpty()
            var pollFailed = false
            if (r.ok && poll != null && newId.isNotBlank()) {
                pollFailed = !CommunityApi.setPoll(newId, poll).ok
            }
            busy = false
            if (r.ok && !pollFailed) onPublished()
            else if (r.ok) {
                err = if (arabic) "تم نشر المنشور لكن تعذر إضافة الاستطلاع." else "Post published, but the poll could not be attached."
                onPublished()
            } else err = when {
                (r.error ?: "").contains("INVALID_INPUT") ->
                    if (arabic) "تعذر النشر: بيانات المنشور غير مكتملة." else "Could not post: the post data was incomplete."
                (r.error ?: "").contains("QUOTA_REACHED") ->
                    if (arabic) "وصلت إلى الحد اليومي للنشر." else "You have reached today's posting limit."
                else -> if (arabic) "تعذر النشر. حاول مرة أخرى." else "Could not post. Please try again."
            }
        }
    }

    val canPost = text.isNotBlank() && !busy
    // A local val may not share its name with the local function above, so the list is inBody.
    val inBody = bodyTags()
    val navBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }

    // ddSt reads the details font, which is a Latin face by default: without this the Arabic on
    // this screen would draw in it.
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDetailFont provides if (arabic) PdFont.Cairo else PdFont.Quicksand
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(fc.canvas)
                .imePadding()
        ) {
            DdCurvedHeader(
                tokens = ddTokens(),
                ar = arabic,
                title = if (arabic) "إنشاء منشور في Talk" else "Create a post in Talk",
                onBack = onClose,
                trailing = {
                    Text(
                        if (arabic) "إلغاء" else "Cancel",
                        style = ddSt(12f, FontWeight.ExtraBold, fc.ink3),
                        modifier = Modifier.clickable { onClose() }.padding(6.dp)
                    )
                },
            )
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                ) {
                    // ---- The text -------------------------------------------------------------
                    FusionCard(colors = fc, padding = 14.dp) {
                        Text(
                            if (arabic) "المحتوى" else "Content",
                            style = ddSt(10f, FontWeight.ExtraBold, fc.ink3),
                        )
                        Spacer(Modifier.height(6.dp))
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it.take(1000) },
                            textStyle = ddSt(13.5f, FontWeight.SemiBold, fc.ink, 20f),
                            cursorBrush = SolidColor(fc.sky),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (text.isEmpty()) Text(
                                        if (arabic) "شارك فكرة، نقاش، أو استطلاع في Talk..." else "Share a thought, a discussion, or a poll in Talk...",
                                        style = ddSt(13.5f, FontWeight.SemiBold, fc.ink3, 20f),
                                    )
                                    inner()
                                }
                            },
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(fc.hairline))
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            // Latin digits in an LTR run: without the isolate the counter reads
                            // "1000 / 96" on an Arabic page.
                            Text(
                                ltrRun(text.length.toString() + " / 1000"),
                                style = ddSt(9.5f, FontWeight.Bold, fc.ink3),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // ---- The topics -----------------------------------------------------------
                    FusionCard(colors = fc, padding = 14.dp) {
                        Text(
                            if (arabic) "الموضوع" else "Topic",
                            style = ddSt(10f, FontWeight.ExtraBold, fc.ink3),
                        )
                        Spacer(Modifier.height(9.dp))
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LazyRow(
                                Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                // The server's tags first, then the ones he added that the server
                                // does not know about. A tag in the body is selected; the ones he
                                // added himself carry the × that takes them out again.
                                items(topics) { t ->
                                    val on = inBody.any { it.equals(t, true) }
                                    TopicChip(
                                        label = "#" + t,
                                        selected = on,
                                        fc = fc,
                                        onTap = { if (on) dropTopicTag(t) else addTopicTag(t) },
                                    )
                                }
                                items(inBody.filter { b -> topics.none { it.equals(b, true) } }) { t ->
                                    TopicChip(
                                        label = "#" + t,
                                        selected = true,
                                        fc = fc,
                                        onTap = { },
                                        onRemove = { dropTopicTag(t) },
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Box(
                                Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, fc.ink3, CircleShape)
                                    .clickable { addingTopic = !addingTopic },
                                contentAlignment = Alignment.Center,
                            ) {
                                PdIcon(PdIcons.Plus, if (arabic) "أضف موضوعًا" else "Add a topic", fc.sky, size = 15.dp)
                            }
                        }
                        if (addingTopic) {
                            Spacer(Modifier.height(10.dp))
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(fc.canvas2)
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    BasicTextField(
                                        value = newTopic,
                                        // One word: a topic travels as a hashtag, and the pattern
                                        // the screen matches has no spaces in it.
                                        onValueChange = { v -> newTopic = v.filterNot { it.isWhitespace() }.take(40) },
                                        singleLine = true,
                                        textStyle = ddSt(12.5f, FontWeight.Bold, fc.ink),
                                        cursorBrush = SolidColor(fc.sky),
                                        decorationBox = { inner ->
                                            Box {
                                                if (newTopic.isEmpty()) Text(
                                                    if (arabic) "أضف موضوعًا" else "Add a topic",
                                                    style = ddSt(12.5f, FontWeight.SemiBold, fc.ink3),
                                                )
                                                inner()
                                            }
                                        },
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(fc.sky)
                                        .clickable {
                                            addTopicTag(newTopic)
                                            newTopic = ""
                                            addingTopic = false
                                        }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        if (arabic) "إضافة" else "Add",
                                        style = ddSt(12f, FontWeight.ExtraBold, Color.White),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            if (arabic) "الموضوع يُضاف تلقائيًا من الوسم (#) الذي تكتبه." else "The topic is added automatically from a hashtag you type.",
                            style = ddSt(9.5f, FontWeight.SemiBold, fc.ink3, 13f),
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // ---- The drug, optional ---------------------------------------------------
                    FusionCard(colors = fc, padding = 14.dp, onClick = { showDrugPicker = true }) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(fc.canvas2),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier
                                        .size(width = 18.dp, height = 8.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .border(1.5.dp, fc.ink2, RoundedCornerShape(999.dp))
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Text(
                                drugPick?.let { if (arabic) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }
                                    ?: (if (arabic) "التحدث عن دواء محدد (اختياري)" else "Talk about a specific drug (optional)"),
                                style = ddSt(12f, FontWeight.ExtraBold, if (drugPick != null) fc.ink else fc.ink2),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            PdIcon(
                                if (rtl) PdIcons.ChevronLeft else PdIcons.ChevronRight,
                                null, fc.ink3, size = 16.dp,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // ---- The poll, optional ---------------------------------------------------
                    FusionCard(colors = fc, padding = 14.dp) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                if (arabic) "إضافة استطلاع رأي (اختياري)" else "Add a poll (optional)",
                                style = ddSt(12f, FontWeight.ExtraBold, fc.ink),
                                modifier = Modifier.weight(1f),
                            )
                            // A pill toggle in the app's own shape instead of a Material switch.
                            Box(
                                Modifier
                                    .size(width = 44.dp, height = 26.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (usePoll) fc.sky else fc.canvas2)
                                    .clickable { usePoll = !usePoll },
                                contentAlignment = if (usePoll) Alignment.CenterStart else Alignment.CenterEnd,
                            ) {
                                Box(
                                    Modifier
                                        .padding(3.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                        if (usePoll) {
                            Spacer(Modifier.height(9.dp))
                            PollOptionRow(
                                index = 1,
                                value = opt1,
                                onValueChange = { opt1 = it.take(80) },
                                placeholder = if (arabic) "أوافق" else "Agree",
                                fc = fc,
                            )
                            Spacer(Modifier.height(9.dp))
                            PollOptionRow(
                                index = 2,
                                value = opt2,
                                onValueChange = { opt2 = it.take(80) },
                                placeholder = if (arabic) "أختلف" else "Disagree",
                                fc = fc,
                            )
                        }
                    }

                    err?.let {
                        Spacer(Modifier.height(12.dp))
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(fc.roseSoft)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(it, style = ddSt(11f, FontWeight.Bold, fc.rose))
                        }
                    }

                    // Room for the pinned publish bar, so the last card is never under it.
                    Spacer(Modifier.height(104.dp))
                }

                // ---- Publish, pinned ----------------------------------------------------------
                Column(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(fc.glassSolid)
                ) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(fc.glassBorder))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp + navBottom)
                            .height(52.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (canPost) fc.sky else fc.sky.copy(alpha = 0.40f))
                            .clickable(enabled = canPost) { publish() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(
                            if (arabic) "نشر" else "Post",
                            style = ddSt(14f, FontWeight.ExtraBold, Color.White),
                        )
                    }
                }
            }
        }
    }

    if (showDrugPicker) {
        DrugPickerDialog(
            arabic = arabic,
            onDismiss = { showDrugPicker = false },
            onPick = { row -> drugPick = row; showDrugPicker = false }
        )
    }
}

/** One topic chip. Selected chips are sky; a chip he added himself carries the × that removes it. */
@Composable
private fun TopicChip(
    label: String,
    selected: Boolean,
    fc: FusionColors,
    onTap: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(999.dp)
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) fc.sky else Color.Transparent)
            .border(1.dp, if (selected) fc.sky else fc.glassBorder, shape)
            .clickable(onClick = onTap)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = ddSt(11f, FontWeight.ExtraBold, if (selected) Color.White else fc.ink2),
            maxLines = 1,
        )
        if (onRemove != null) {
            Spacer(Modifier.width(4.dp))
            Box(
                Modifier.size(14.dp).clickable(onClick = onRemove),
                contentAlignment = Alignment.Center,
            ) {
                PdIcon(PdIcons.Close, null, Color.White, size = 10.dp)
            }
        }
    }
}

/** One poll choice: a recessed row with its number and the field. */
@Composable
private fun PollOptionRow(
    index: Int,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    fc: FusionColors,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(fc.canvas2)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(CircleShape).background(fc.sky),
            contentAlignment = Alignment.Center,
        ) {
            Text(index.toString(), style = ddSt(10f, FontWeight.ExtraBold, Color.White))
        }
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = ddSt(12.5f, FontWeight.Bold, fc.ink),
            cursorBrush = SolidColor(fc.sky),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(
                        placeholder,
                        style = ddSt(12.5f, FontWeight.SemiBold, fc.ink3),
                    )
                    inner()
                }
            },
        )
    }
}

/** Search the live catalog and pick one drug to anchor a Talk post to. */
@Composable
private fun DrugPickerDialog(
    arabic: Boolean,
    onDismiss: () -> Unit,
    onPick: (com.younes.pharmadex.data.SearchIdxRow) -> Unit
) {
    val fc = fusionColors()
    val cairo = if (arabic) PdFont.Cairo else PdFont.Quicksand
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<com.younes.pharmadex.data.SearchIdxRow>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        val query = q.trim()
        if (query.length < 2) { rows = emptyList(); busy = false; return@LaunchedEffect }
        kotlinx.coroutines.delay(250)
        busy = true
        val res = try { com.younes.pharmadex.data.CloudCatalogRepository.searchLocal(query, category = null, limit = 12) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
        rows = when (res) {
            is com.younes.pharmadex.data.Resource.Success -> res.data
            else -> emptyList()
        }
        busy = false
    }
    // The picker is part of the composer, so it is drawn with the composer's own parts: a Fusion
    // card, the app's search well and its muted glyph, and rows that carry the name with its
    // strength beside it and the company under it. It used to be a Material dialog with an
    // OutlinedTextField and bare text rows, which is the one place in the window that still looked
    // like another app (his note, 31 Dec 2026: the post window is one design).
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            FusionCard(colors = fc, radius = 22.dp, padding = 14.dp) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        if (arabic) "اختر دواءً" else "Pick a drug",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = cairo, fontWeight = FontWeight.ExtraBold),
                        color = fc.ink,
                    )
                    Box(
                        Modifier.size(30.dp).clip(CircleShape).background(fc.canvas2).clickable { onDismiss() },
                        contentAlignment = Alignment.Center,
                    ) { PdIcon(PdIcons.Close, null, tint = fc.ink3, size = 14.dp) }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(fc.canvas2)
                        .border(1.dp, fc.glassBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PdIcon(PdIcons.Search, null, tint = fc.ink3, size = 16.dp)
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (q.isEmpty()) Text(
                            if (arabic) "ابحث بالاسم" else "Search by name",
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo),
                            color = fc.ink3,
                        )
                        BasicTextField(
                            value = q,
                            onValueChange = { q = it.take(40) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo, color = fc.ink),
                            cursorBrush = SolidColor(fc.sky),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    rows.forEach { row ->
                        val name = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                        val strength = (if (arabic) row.sAr ?: row.sEn else row.sEn)?.trim()?.takeIf { it.isNotEmpty() }
                        val company = (if (arabic) row.companyAr ?: row.companyEn else row.companyEn)?.trim()?.takeIf { it.isNotEmpty() }
                        Row(
                            Modifier.fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onPick(row) }
                                .padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo, fontWeight = FontWeight.ExtraBold),
                                    color = fc.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (company != null) Text(
                                    company,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = cairo),
                                    color = fc.ink3,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (strength != null) {
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    strength,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = cairo, fontWeight = FontWeight.ExtraBold),
                                    color = fc.ink2,
                                    maxLines = 1,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                        .background(fc.canvas2)
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (busy) Text(
                        "…",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo),
                        color = fc.ink3,
                        modifier = Modifier.padding(8.dp),
                    )
                    if (!busy && q.trim().length >= 2 && rows.isEmpty()) Text(
                        if (arabic) "لا نتائج" else "No results",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo),
                        color = fc.ink3,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}
