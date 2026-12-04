package com.younes.ypharma.ui.screens2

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
import com.younes.ypharma.data.CommunityApi
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.YpFont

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
    var topic by remember { mutableStateOf("") }
    var usePoll by remember { mutableStateOf(false) }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var topics by remember { mutableStateOf(listOf<String>()) }
    // A topic can be typed here instead of only picked from the existing chips.
    var newTopicMode by remember { mutableStateOf(false) }
    var newTopic by remember { mutableStateOf("") }
    // Optionally anchor the post to one specific drug from the live catalog.
    var drugPick by remember { mutableStateOf<com.younes.ypharma.data.SearchIdxRow?>(null) }
    var showDrugPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val r = try { CommunityApi.hashtags() } catch (_: Exception) { null }
        val arr = r?.data?.optJSONArray("items") ?: r?.data?.optJSONArray("tags")
        val loaded = mutableListOf<String>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
            val t = if (o == null) arr.optString(i) else o.optString("tag").ifBlank { o.optString("tag_en") }
            if (t.isNotBlank()) loaded.add(t)
        }
        // Only real tags from the server: an invented chip row would show tags that do not exist.
        topics = loaded.take(12)
        if (topic.isBlank() && loaded.isNotEmpty()) topic = loaded.first()
    }

    val cairo = if (arabic) YpFont.Cairo else YpFont.Quicksand
    Column(
        Modifier.fillMaxSize().background(theme.bgPage).verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (arabic) "إنشاء منشور في Talk" else "Create a post in Talk",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
                color = theme.textMain, modifier = Modifier.weight(1f)
            )
            Text(
                if (arabic) "إلغاء" else "Cancel",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo),
                color = theme.textMuted, modifier = Modifier.clickable { onClose() }.padding(6.dp)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (arabic) "الموضوع" else "Topic",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
            color = theme.textMuted
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(topics) { t ->
                val on = t == topic
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp))
                        .background(if (on) theme.accent else theme.bgSurface)
                        .border(1.dp, if (on) theme.accent else theme.borderCard, RoundedCornerShape(20.dp))
                        .clickable { topic = t }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        "#" + t,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = cairo
                        ),
                        color = if (on) Color.White else theme.textMain,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
            item {
                val on = newTopicMode && newTopic.isNotBlank()
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp))
                        .background(if (on) theme.accent else theme.bgSurface)
                        .border(1.dp, if (on) theme.accent else theme.borderCard, RoundedCornerShape(20.dp))
                        .clickable { newTopicMode = !newTopicMode }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        if (newTopicMode) (if (arabic) "#موضوع جديد" else "#New topic") else (if (arabic) "+ موضوع جديد" else "+ New topic"),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
                        color = if (on) Color.White else theme.textMain,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        if (newTopicMode) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = newTopic,
                onValueChange = { newTopic = it.replace("#", "").take(40) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = {
                    Text(
                        if (arabic) "اكتب اسم الموضوع" else "Type a topic name",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)
                    )
                },
                shape = RoundedCornerShape(14.dp)
            )
        }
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
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            placeholder = {
                Text(
                    if (arabic) "شارك فكرة، نقاش، أو استطلاع في Talk..." else "Share a thought, a discussion, or a poll in Talk...",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = cairo)
                )
            },
            shape = RoundedCornerShape(16.dp)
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
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (arabic) "الخيار الأول" else "First option", style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)) },
                placeholder = { Text(if (arabic) "أوافق" else "Agree") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = opt2,
                onValueChange = { opt2 = it.take(80) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (arabic) "الخيار الثاني" else "Second option", style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo)) },
                placeholder = { Text(if (arabic) "أختلف" else "Disagree") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }
        err?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Color(0xFFB3261E), style = MaterialTheme.typography.bodySmall.copy(fontFamily = cairo))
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
                    val tag = (if (newTopicMode) newTopic else topic).trim().replace("#", "")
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
                    if (r.ok && poll != null && newId.isNotBlank()) {
                        CommunityApi.setPoll(newId, poll)
                    }
                    busy = false
                    if (r.ok) onPublished() else err = when {
                        (r.error ?: "").contains("INVALID_INPUT") ->
                            if (arabic) "تعذر النشر: بيانات المنشور غير مكتملة." else "Could not post: the post data was incomplete."
                        (r.error ?: "").contains("QUOTA_REACHED") ->
                            if (arabic) "وصلت للحد اليومي للنشر." else "You have reached today's posting limit."
                        else -> (if (arabic) "تعذر النشر: " else "Could not post: ") + (r.error ?: "")
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = theme.accent)
        ) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Text(
                if (arabic) "نشر" else "Post",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontFamily = cairo),
                color = Color.White
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** Search the live catalog and pick one drug to anchor a Talk post to. */
@Composable
private fun DrugPickerDialog(
    arabic: Boolean,
    onDismiss: () -> Unit,
    onPick: (com.younes.ypharma.data.SearchIdxRow) -> Unit
) {
    val theme = LocalAppTheme.current
    val cairo = if (arabic) YpFont.Cairo else YpFont.Quicksand
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<com.younes.ypharma.data.SearchIdxRow>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        val query = q.trim()
        if (query.length < 2) { rows = emptyList(); return@LaunchedEffect }
        busy = true
        val res = try { com.younes.ypharma.data.CloudCatalogRepository.search(query, category = "drugs", limit = 12) } catch (_: Exception) { null }
        rows = when (res) {
            is com.younes.ypharma.data.Resource.Success -> res.data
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
