package com.younes.ypharma.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.KeyStore
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Drug names kept on the phone for instant search suggestions.
 * The list is stored encrypted (AES-GCM, key held in the Android Keystore) and loaded into memory at startup.
 * It is refreshed from the catalog in the background when the file is missing or older than a week.
 */
object NameIndex {
    class Entry(val en: String, val ar: String?, val category: String, val rowNo: Long, val sourceDb: String) {
        internal val enLower = en.lowercase()
        internal val arNorm = ar?.let { norm(it) }
    }

    private const val ALIAS = "yp_name_index_key"
    private const val FILE = "names.v1.enc"
    private const val MAX_AGE_MS = 7L * 24 * 3600 * 1000

    @Volatile private var entries: List<Entry> = emptyList()
    private val ensureMutex = Mutex()
    @Volatile private var lastRefreshAttemptMs = 0L
    private const val RETRY_INTERVAL_MS = 15L * 60 * 1000
    val size: Int get() = entries.size

    internal fun norm(s: String): String = s.lowercase()
        .replace(Regex("[\\u064B-\\u065F\\u0670]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .build()
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply { init(spec) }.generateKey()
    }

    private fun encrypt(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        return c.iv + c.doFinal(plain)
    }

    private fun decrypt(blob: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob, 0, 12))
        return c.doFinal(blob, 12, blob.size - 12)
    }

    private fun serialize(list: List<Entry>): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).bufferedWriter(Charsets.UTF_8).use { w ->
            for (e in list) w.append(e.sourceDb).append('\t').append(e.category).append('\t').append(e.rowNo.toString()).append('\t')
                .append(e.en.replace('\t', ' ')).append('\t').append((e.ar ?: "").replace('\t', ' ')).append('\n')
        }
        return bos.toByteArray()
    }

    private fun parse(bytes: ByteArray): List<Entry> {
        val out = ArrayList<Entry>(70000)
        GZIPInputStream(bytes.inputStream()).bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (l in lines) {
                val p = l.split('\t')
                if (p.size < 5) continue
                out += Entry(p[3], p[4].ifBlank { null }, p[1], p[2].toLongOrNull() ?: continue, p[0])
            }
        }
        return out
    }

    /** Loads the encrypted cache and refreshes it when missing/stale. Failed refreshes are retried later. */
    suspend fun ensure(ctx: Context) = withContext(Dispatchers.IO) {
        ensureMutex.lock()
        try {
            val f = File(ctx.filesDir, FILE)
            if (entries.isEmpty() && f.exists()) {
                try {
                    entries = parse(decrypt(f.readBytes()))
                } catch (_: Exception) {
                    // Keep the bad file out of the way; a successful network refresh can replace it.
                    f.delete()
                }
            }

            val now = System.currentTimeMillis()
            val cacheMissingOrStale = !f.exists() || now - f.lastModified() > MAX_AGE_MS
            val retryWindowPassed = now - lastRefreshAttemptMs >= RETRY_INTERVAL_MS
            if (cacheMissingOrStale && retryWindowPassed) {
                lastRefreshAttemptMs = now
                try {
                    val fresh = CloudCatalogRepository.fetchAllNames()
                    if (fresh.isNotEmpty()) {
                        val tmp = File(ctx.filesDir, "$FILE.tmp")
                        tmp.writeBytes(encrypt(serialize(fresh)))
                        if (tmp.renameTo(f)) {
                            entries = fresh
                        } else {
                            tmp.delete()
                        }
                    }
                } catch (_: Exception) {
                    // Preserve a previously loaded stale cache; the next ensure retries after 15 minutes.
                }
            }
        } finally {
            ensureMutex.unlock()
        }
    }

    /** Best matches first: name starts with the text, then a word starts with it, then it appears inside. */
    fun suggest(query: String, arabic: Boolean, limit: Int = 6): List<Entry> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val ql = q.lowercase()
        val qn = norm(q)
        val prefix = ArrayList<Entry>(); val word = ArrayList<Entry>(); val inside = ArrayList<Entry>()
        for (e in entries) {
            val inEn = e.enLower
            val inAr = e.arNorm
            val s = when {
                inEn.startsWith(ql) || (inAr != null && inAr.startsWith(qn)) -> 0
                (inAr != null && inAr.contains(" $qn")) || inEn.contains(" $ql") || inEn.contains("-$ql") -> 1
                q.length >= 3 && (inEn.contains(ql) || (inAr != null && inAr.contains(qn))) -> 2
                else -> 3
            }
            when (s) { 0 -> prefix.add(e); 1 -> word.add(e); 2 -> inside.add(e) }
            if (prefix.size >= 400) break
        }
        val byLen = compareBy<Entry> { it.en.length }
        return (prefix.sortedWith(byLen) + word.sortedWith(byLen) + inside.sortedWith(byLen))
            .distinctBy { (if (arabic) (it.ar ?: it.en) else it.en).lowercase() }
            .take(limit)
    }
}
