package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

// =================================================================================================
// Market pulse, from the panel's public document (contract given 30 Dec 2026):
//   GET https://cdn.pharmadex.workers.dev/pulse.json   (cached 60s, no key)
//   {"version":1,"updated_at":...,"items":[{id,kind,pd_med,name_en,name_ar,price_old,price_new,
//    currency,observed_at,source,is_hidden,created_at,updated_at}]}
// Nothing is drawn until there is at least one visible row, and every row carries its source and
// its date, which is his rule.
// =================================================================================================

private const val PULSE_URL = "https://cdn.pharmadex.workers.dev/pulse.json"

internal data class PulseItem(
    val id: String,
    /** The catalogue id the app routes on. Null means the row does not open anything. */
    val productId: String?,
    val nameAr: String?,
    val nameEn: String,
    val priceOld: Double?,
    val priceNew: Double?,
    val currency: String,
    val observedAt: String?,
    val source: String?,
)

/** Null means the read failed; an empty list means the document says there is nothing to show. */
internal suspend fun fetchPulseItems(): List<PulseItem>? = kotlinx.coroutines.withContext(
    kotlinx.coroutines.Dispatchers.IO
) {
    runCatching<List<PulseItem>?> {
        val conn = (URL(PULSE_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return@runCatching emptyList()
            buildList<PulseItem> {
                for (i in 0 until items.length()) {
                    val o = items.optJSONObject(i) ?: continue
                    if (o.optBoolean("is_hidden", false)) continue
                    val nameEn = o.optString("name_en")
                    if (nameEn.isBlank()) continue
                    add(
                        PulseItem(
                            id = o.optString("id"),
                            productId = o.optString("product_id").takeIf { it.isNotBlank() },
                            nameAr = o.optString("name_ar").takeIf { it.isNotBlank() },
                            nameEn = nameEn,
                            priceOld = if (o.isNull("price_old")) null else o.optDouble("price_old"),
                            priceNew = if (o.isNull("price_new")) null else o.optDouble("price_new"),
                            currency = o.optString("currency").ifBlank { "EGP" },
                            observedAt = o.optString("observed_at").takeIf { it.isNotBlank() },
                            source = o.optString("source").takeIf { it.isNotBlank() },
                        )
                    )
                }
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

/**
 * «أدوية بس» (his note, 31 Dec 2026), decided on the app's own catalogue rather than on a kind field
 * in the document we cannot verify: a row is kept only when the product it links to is in this
 * phone's medicines pack AND its department is a drug (the same is_drug flag every drug list in the
 * app filters on). A row with no product link, or one whose link resolves to nothing here, is left
 * out instead of guessed at. If real rows later show a case this gets wrong, it is this one predicate
 * to change.
 */
internal suspend fun filterPulseToDrugs(
    ctx: android.content.Context,
    items: List<PulseItem>,
): List<PulseItem> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    if (items.isEmpty()) return@withContext emptyList()
    val db = com.younes.pharmadex.data.DeviceDb.open(
        ctx,
        com.younes.pharmadex.data.DeviceDb.Part.Medicines,
    ) ?: return@withContext emptyList()
    items.filter { item ->
        val id = item.productId?.trim()?.toLongOrNull() ?: return@filter false
        runCatching {
            db.rawQuery(
                "SELECT 1 FROM product WHERE pd_med = ? AND department_id IN " +
                    "(SELECT department_id FROM department WHERE is_drug = 1) LIMIT 1",
                arrayOf(id.toString()),
            ).use { c -> c.moveToFirst() }
        }.getOrDefault(false)
    }
}

/** "2026-12-28T09:00:00Z" -> "2026-12-28". Anything else is drawn as it came. */
internal fun pulseDate(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val day = raw.take(10)
    return if (day.length == 10 && day[4] == '-' && day[7] == '-') day else raw
}

/**
 * The section the mock puts near the end of Home: a header, then one dark card with a LIVE badge,
 * the newest item's name, its old and new price, and its source and date underneath.
 */
@Composable
internal fun FusionPulseSection(
    items: List<PulseItem>,
    ar: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    onOpen: ((PulseItem) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    val item = items.first()
    Column(modifier.fillMaxWidth()) {
        // The header Home's other sections use, with no action: one shape, no new component.
        HomeSectionHeaderRow(
            title = if (ar) "نبض السوق الدوائي" else "Market pulse",
            actionLabel = null,
            arabic = ar,
            tokens = tokens,
            onAction = {},
        )
        Spacer(Modifier.height(10.dp))
        val shape = RoundedCornerShape(20.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF1C2029), Color(0xFF111318))))
                .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                // A row opens only when the panel sent a product id: no lookup on tap, no stall.
                .then(
                    if (onOpen != null && item.productId != null)
                        Modifier.clickable { onOpen(item) } else Modifier
                )
                .padding(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (ar) "تحديث الأسعار · مصر" else "Price updates · Egypt",
                    style = ddSt(11.5f, FontWeight.Bold, Color.White.copy(alpha = 0.86f)),
                    maxLines = 1,
                )
                Text(
                    text = "LIVE",
                    style = ddSt(9f, FontWeight.Black, Color.White),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF0EA5E9))
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = if (ar) item.nameAr ?: item.nameEn else item.nameEn,
                style = ddSt(15f, FontWeight.Black, Color.White),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val newPrice = item.priceNew
                val oldPrice = item.priceOld
                if (oldPrice != null && oldPrice > 0) {
                    Text(
                        text = formatPulsePrice(oldPrice, item.currency, ar),
                        style = ddSt(11f, FontWeight.Bold, Color.White.copy(alpha = 0.55f)),
                        maxLines = 1,
                    )
                    Text(
                        text = "  ←  ",
                        style = ddSt(11f, FontWeight.Bold, Color.White.copy(alpha = 0.55f)),
                        maxLines = 1,
                    )
                }
                if (newPrice != null && newPrice > 0) {
                    Text(
                        text = formatPulsePrice(newPrice, item.currency, ar),
                        style = ddSt(15f, FontWeight.Black, Color(0xFF2FD0A7)),
                        maxLines = 1,
                    )
                }
            }
            val date = pulseDate(item.observedAt)
            val source = item.source
            if (date != null || source != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = listOfNotNull(source, date).joinToString(" · "),
                    style = ddSt(9.5f, FontWeight.SemiBold, Color.White.copy(alpha = 0.55f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun formatPulsePrice(value: Double, currency: String, ar: Boolean): String {
    val n = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 2
    }.format(value)
    val unit = if (currency.equals("EGP", true)) (if (ar) "ج.م" else "EGP") else currency
    return "$n $unit"
}
