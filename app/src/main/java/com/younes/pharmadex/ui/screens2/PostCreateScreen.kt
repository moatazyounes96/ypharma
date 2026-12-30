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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.younes.pharmadex.data.CommunityApi
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.PdFont

/**
 * The post composer, built from Moa's mockup: a topic chip row, the text, and an optional
 * two-option poll. Topic posts carry the tag instead of a drug, which the server already
 * accepts (catalog "topic", tag in drug_id, opinion only).
 */
@Composable
fun PostCreateScreen(
    arabic: Boolean,
    onClose: () -> Unit,
    onPublished: () -> Unit
) {
    val theme = LocalAppTheme.current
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

    val cairo = if (arabic) PdFont.Cairo else PdFont.Quicksand
    // The identity's band, the same header every page draws (30 Dec 2026). Cancel stays where it
    // was, in the header's trailing slot, and the composer below it is untouched.
    Column(Modifier.fillMaxSize()) {
        DdCurvedHeader(
            tokens = ddTokens(),
            ar = arabic,
            title = if (arabic) "إنشاء منشور في Talk" else "Create a post in Talk",
            onBack = onClose,
            trailing = {
                Text(
                    if (arabic) "إلغاء" else "Cancel",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo),
                    color = ddTokens().headerInk.copy(alpha = 0.80f),
                    modifier = Modifier.clickable { onClose() }.padding(6.dp)
                )
            },
        )
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = PdDs.Inset, vertical = 14.dp)
        ) {
        Text(
            if (arabic) "الموضوع" else "Topic",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
            color = theme.textMuted
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(topics) { t ->
                val on = Regex("(^|\\s)#" + Regex.escape(t) + "(?=\\s|$)").containsMatchIn(text)
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp))
                        .background(if (on) theme.accent else theme.bgSurface)
                        .border(1.dp, if (on) theme.accent else theme.borderCard, RoundedCornerShape(20.dp))
                        .clickable { if (!on) { val sep = if (text.isEmpty() || text.endsWith(" ") || text.endsWith("\n")) "" else " "; text = (text + sep + "#" + t + " ").take(1000) } }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        "#" + t,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = cairo
                        ),
                        color = if (on) (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White) else theme.textMain,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (arabic) "الموضوع يُضاف تلقائيًا من الوسم (#) الذي تكتبه." else "The topic is added automatically from a hashtag you type.",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo),
            color = theme.textMuted
        )
        Spacer(Modifier.height(10.dp))
        // Anchor the post to one drug from the live catalog (optional).
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(theme.bgSurface).border(1.dp, theme.borderCard, RoundedCornerShape(14.dp))
                .clickable { showDrugPicker = true }.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                drugPick?.let { if (arabic) (it.tradeNameAr ?: it.tradeNameEn) else it.tradeNameEn }
                    ?: (if (arabic) "التحدث عن دواء محدد (اختياري)" else "Talk about a specific drug (optional)"),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold, fontFamily = cairo),
                color = if (drugPick != null) theme.textMain else theme.textMuted,
                modifier = Modifier.weight(1f), maxLines = 1
            )
            if (drugPick != null) Text(
                if (arabic) "تغيير" else "Change",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
                color = theme.accent, modifier = Modifier.clickable { showDrugPicker = true }
            )
        }
        if (showDrugPicker) {
            DrugPickerDialog(
                arabic = arabic,
                onDismiss = { showDrugPicker = false },
                onPick = { row -> drugPick = row; showDrugPicker = false }
            )
        }
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it.take(1000) },
            modifier = Modifier.fillMaxWidth().heightIn(min = PdDs.TextAreaMin),
            placeholder = {
                Text(
                    if (arabic) "شارك فكرة، نقاش، أو استطلاع في Talk..." else "Share a thought, a discussion, or a poll in Talk...",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo)
                )
            },
            shape = PdDs.Shape
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (arabic) "إضافة استطلاع رأي (اختياري)" else "Add a poll (optional)",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo),
                color = theme.textMain, modifier = Modifier.weight(1f)
            )
            Switch(checked = usePoll, onCheckedChange = { usePoll = it })
        }
        if (usePoll) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = opt1,
                onValueChange = { opt1 = it.take(80) },
                modifier = Modifier.fillMaxWidth().height(PdDs.ControlHeight),
                label = { Text(if (arabic) "الخيار الأول" else "First option", style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)) },
                placeholder = { Text(if (arabic) "أوافق" else "Agree") },
                singleLine = true,
                shape = PdDs.Shape
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = opt2,
                onValueChange = { opt2 = it.take(80) },
                modifier = Modifier.fillMaxWidth().height(PdDs.ControlHeight),
                label = { Text(if (arabic) "الخيار الثاني" else "Second option", style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)) },
                placeholder = { Text(if (arabic) "أختلف" else "Disagree") },
                singleLine = true,
                shape = PdDs.Shape
            )
        }
        err?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = if (theme.isDark) Color(0xFFF87171) else Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo))
        }
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                if (busy) return@Button
                val body = text.trim()
                if (body.isEmpty()) {
                    err = if (arabic) "اكتب نص المنشور." else "Write something first."
                    return@Button
                }
                if (usePoll && (opt1.trim().isEmpty() || opt2.trim().isEmpty())) {
                    err = if (arabic) "اكتب خياري الاستطلاع." else "Fill in both poll options."
                    return@Button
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
            },
            modifier = Modifier.fillMaxWidth().height(PdDs.ControlHeight),
            shape = PdDs.Shape,
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White), strokeWidth = 2.dp)
            else Text(
                if (arabic) "نشر" else "Post",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
                color = (if (0.2126f * theme.accent.red + 0.7152f * theme.accent.green + 0.0722f * theme.accent.blue > 0.48f) Color(0xFF06281F) else Color.White)
            )
        }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** Search the live catalog and pick one drug to anchor a Talk post to. */
@Composable
private fun DrugPickerDialog(
    arabic: Boolean,
    onDismiss: () -> Unit,
    onPick: (com.younes.pharmadex.data.SearchIdxRow) -> Unit
) {
    val theme = LocalAppTheme.current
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
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (arabic) "اختر دواءً" else "Pick a drug", style = MaterialTheme.typography.titleSmall.copy(fontFamily = cairo, fontWeight = FontWeight.Bold)) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = q,
                    onValueChange = { q = it.take(40) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(if (arabic) "ابحث بالاسم" else "Search by name", style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)) },
                    shape = RoundedCornerShape(12.dp)
                )
                Spacer(Modifier.height(8.dp))
                if (busy) Text("…", color = theme.textMuted)
                Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                    rows.forEach { row ->
                        val label = if (arabic) (row.tradeNameAr ?: row.tradeNameEn) else row.tradeNameEn
                        Text(
                            label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo),
                            color = theme.textMain,
                            modifier = Modifier.fillMaxWidth().clickable { onPick(row) }.padding(vertical = 10.dp),
                            maxLines = 1
                        )
                    }
                    if (!busy && q.trim().length >= 2 && rows.isEmpty()) Text(
                        if (arabic) "لا نتائج" else "No results",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo),
                        color = theme.textMuted
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (arabic) "إغلاق" else "Close", fontFamily = cairo) }
        }
    )
}
