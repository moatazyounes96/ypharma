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

    LaunchedEffect(Unit) {
        val r = try { CommunityApi.hashtags() } catch (_: Exception) { null }
        val arr = r?.data?.optJSONArray("items") ?: r?.data?.optJSONArray("tags")
        val loaded = mutableListOf<String>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val t = o.optString("tag").ifBlank { o.optString("tag_en") }
            if (t.isNotBlank()) loaded.add(t)
        }
        topics = if (loaded.isNotEmpty()) loaded.take(12) else listOf("باراسيتامول", "برد", "صداع", "فيتامين_سي")
        if (topic.isBlank()) topic = topics.firstOrNull().orEmpty()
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
                    val r = CommunityApi.createPost(
                        catalog = "topic",
                        drugId = topic.ifBlank { "talk" }.take(60),
                        type = "opinion",
                        title = "",
                        body = body,
                        language = if (arabic) "ar" else "en",
                        poll = poll
                    )
                    busy = false
                    if (r.ok) onPublished() else err = (if (arabic) "تعذر النشر: " else "Could not post: ") + (r.error ?: "")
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
