package com.younes.pharmadex.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * What a product's price did between two pack versions, kept on the phone.
 *
 * Why it exists (owner's ask, 31 Dec 2026): the app had to be able to say a price «ارتفع» or «نزل»
 * from real history, not by comparing two pack versions it happened to hold at the same moment.
 *
 * How it is fed: at the moment a pack is replaced, DeviceDb reads the price column out of the copy
 * being replaced and out of the copy taking its place, and hands both maps here. Nothing else writes
 * this store, and nothing here ever opens a pack: the packs are SQLCipher and only DeviceDb holds the
 * passphrase.
 *
 * What it holds: the current price of every product that has one, and one row per product whose price
 * changed between two versions - the versions either side and the time. A product seen for the first
 * time gets a current price and no change row, because there is nothing to compare it with, and the
 * screen says «أول رصد» rather than inventing a direction.
 *
 * At rest it is one encrypted file in the app's own storage, AES-GCM with a key in the Android
 * Keystore, written to a temporary name and renamed, so an interrupted write cannot leave half a
 * history behind. It is catalogue data, and the catalogue is encrypted on this phone.
 */
object PriceHistory {
    /** One price move, from one pack version to the next. */
    class Change(
        val pdMed: Long,
        val fromVersion: Long,
        val toVersion: Long,
        val at: Long,
        val fromEgp: Double,
        val toEgp: Double,
    ) {
        /** 1 up, -1 down, 0 unchanged. A zero never reaches the screen: unchanged prices write no row. */
        val direction: Int get() = when {
            toEgp > fromEgp -> 1
            toEgp < fromEgp -> -1
            else -> 0
        }
        val deltaEgp: Double get() = toEgp - fromEgp
    }

    private const val TAG = "PriceHistory"
    private const val FILE = "price_history.v1.bin"
    private const val TMP = "price_history.v1.tmp"
    private const val ALIAS = "pd_price_history_v1"
    private const val MAGIC = 0x50444831 // "PDH1"
    private const val VERSION = 1
    /** A change older than the last this many is dropped; the current prices are always kept. */
    private const val KEEP_CHANGES = 5000

    private var loaded = false
    private val current = HashMap<Long, Double>(140_000)
    private val changes = ArrayDeque<Change>()
    private var firstVersion = 0L
    private var lastVersion = 0L

    // ------------------------------------------------------------------ reading

    /** The price the phone last recorded for a product, or null when it has never seen one. */
    @Synchronized
    fun currentPrice(ctx: Context, pdMed: Long): Double? {
        load(ctx)
        return current[pdMed]
    }

    /** The most recent move for a product, or null when there is none yet (first observation). */
    @Synchronized
    fun lastChange(ctx: Context, pdMed: Long): Change? {
        load(ctx)
        for (i in changes.indices.reversed()) if (changes[i].pdMed == pdMed) return changes[i]
        return null
    }

    /** The newest moves across the catalogue, for the pulse card. */
    @Synchronized
    fun recentChanges(ctx: Context, limit: Int = 50): List<Change> {
        load(ctx)
        return changes.takeLast(limit).reversed()
    }

    /** How many moves are held, and the version range they cover - for the honest day-one sentence. */
    @Synchronized
    fun stats(ctx: Context): Triple<Int, Long, Long> {
        load(ctx)
        return Triple(changes.size, firstVersion, lastVersion)
    }

    // ------------------------------------------------------------------ writing

    /**
     * Records what moved between two pack versions. Called from DeviceDb at the swap, with the price
     * column read out of each copy; a failure here is logged and never fails an install.
     */
    @Synchronized
    fun record(
        ctx: Context,
        part: DeviceDb.Part,
        fromVersion: Long,
        toVersion: Long,
        oldPrices: Map<Long, Double>,
        newPrices: Map<Long, Double>,
        at: Long = System.currentTimeMillis(),
    ) {
        if (part != DeviceDb.Part.Medicines) return
        if (newPrices.isEmpty()) return
        load(ctx)
        var moved = 0
        for ((id, now) in newPrices) {
            val before = oldPrices[id] ?: current[id]
            current[id] = now
            if (before != null && before > 0.0 && now > 0.0 && before != now) {
                changes.addLast(Change(id, fromVersion, toVersion, at, before, now))
                moved++
            }
        }
        while (changes.size > KEEP_CHANGES) changes.removeFirst()
        if (fromVersion > 0L && (firstVersion == 0L || fromVersion < firstVersion)) firstVersion = fromVersion
        if (toVersion > lastVersion) lastVersion = toVersion
        Log.i(TAG, "recorded $moved moves from $fromVersion to $toVersion over ${newPrices.size} products")
        save(ctx)
    }

    // ------------------------------------------------------------------ storage

    private fun load(ctx: Context) {
        if (loaded) return
        loaded = true
        val f = File(ctx.filesDir, FILE)
        if (!f.isFile || f.length() == 0L) return
        try {
            val bytes = decrypt(f.readBytes())
            val input = DataInputStream(ByteArrayInputStream(bytes))
            if (input.readInt() != MAGIC || input.readInt() != VERSION) return
            firstVersion = input.readLong()
            lastVersion = input.readLong()
            val n = input.readInt()
            repeat(n) { current[input.readLong()] = input.readDouble() }
            val c = input.readInt()
            repeat(c) {
                changes.addLast(
                    Change(input.readLong(), input.readLong(), input.readLong(), input.readLong(), input.readDouble(), input.readDouble())
                )
            }
            Log.i(TAG, "loaded ${current.size} prices and ${changes.size} moves")
        } catch (e: Exception) {
            // A store that cannot be read is not a reason to fail anything: the next pack update
            // starts a fresh one, and the screen says first observation until then.
            Log.i(TAG, "could not read the history: ${e.javaClass.simpleName}")
        }
    }

    private fun save(ctx: Context) {
        try {
            val out = ByteArrayOutputStream()
            val data = DataOutputStream(out)
            data.writeInt(MAGIC)
            data.writeInt(VERSION)
            data.writeLong(firstVersion)
            data.writeLong(lastVersion)
            data.writeInt(current.size)
            for ((id, price) in current) {
                data.writeLong(id); data.writeDouble(price)
            }
            data.writeInt(changes.size)
            for (c in changes) {
                data.writeLong(c.pdMed); data.writeLong(c.fromVersion); data.writeLong(c.toVersion)
                data.writeLong(c.at); data.writeDouble(c.fromEgp); data.writeDouble(c.toEgp)
            }
            data.flush()
            val blob = encrypt(out.toByteArray())
            val tmp = File(ctx.filesDir, TMP)
            tmp.writeBytes(blob)
            val target = File(ctx.filesDir, FILE)
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
        } catch (e: Exception) {
            Log.i(TAG, "could not write the history: ${e.javaClass.simpleName}")
        }
    }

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
}
