package com.younes.pharmadex.data

import java.io.InputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * The sealed catalogue file: compressed first, then encrypted, so the download keeps today's size.
 *
 * Format, 28-byte header then body:
 *   "PDENC1" | version 1 | algorithm 1 (AES-256-GCM) | 12-byte base nonce | 8-byte plaintext length
 * Body: 64 KiB plaintext chunks, each sealed under nonce = base nonce XOR chunk index, tag appended.
 *
 * **The key ships inside the APK.** That is deliberate and it is the honest description of what this
 * buys: the published file cannot be opened by whoever scrapes it off the host without pulling the key
 * out of the build, so bulk copying of the catalogue is stopped. It does not protect against someone
 * who unpacks the APK - for that the data would have to be encrypted with a key the user has and the
 * app does not, which this is not.
 */
object CatalogueSealing {

    const val MAGIC = "PDENC1"
    const val HEADER = 28
    const val CHUNK = 64 * 1024
    private const val TAG = 16

    /** True when the version file names a sealed file. The old plain names keep working. */
    fun isSealed(fileName: String?): Boolean = fileName?.endsWith(".pdenc") == true

    /** The header of a sealed stream, or null when it is not one. */
    class Header(val baseNonce: ByteArray, val plainLength: Long)

    fun readHeader(first28: ByteArray): Header? {
        if (first28.size < HEADER) return null
        if (String(first28, 0, 6, Charsets.US_ASCII) != MAGIC) return null
        if (first28[6].toInt() != 1 || first28[7].toInt() != 1) return null
        val nonce = first28.copyOfRange(8, 20)
        var len = 0L
        for (i in 20 until 28) len = (len shl 8) or (first28[i].toLong() and 0xFF)
        return Header(nonce, len)
    }

    /** The plaintext of a sealed stream, decrypted chunk by chunk as it is read. */
    fun open(input: InputStream, key: ByteArray): InputStream = SealedStream(input, key)

    private class SealedStream(private val src: InputStream, key: ByteArray) : InputStream() {
        private val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        private val spec = SecretKeySpec(key, "AES")
        private var header: Header
        private var chunkIndex = 0
        private var buffer = ByteArray(0)
        private var pos = 0
        private var total = 0L

        init {
            val head = ByteArray(HEADER)
            var read = 0
            while (read < HEADER) {
                val n = src.read(head, read, HEADER - read)
                if (n < 0) throw java.io.IOException("sealed stream ended inside its header")
                read += n
            }
            header = readHeader(head) ?: throw java.io.IOException("not a sealed catalogue file")
        }

        /** The plaintext length this stream promises, from its header. */
        val plainLength: Long get() = header.plainLength

        private fun fill(): Boolean {
            if (total >= header.plainLength) return false
            val remaining = header.plainLength - total
            val plain = minOf(CHUNK.toLong(), remaining).toInt()
            val sealedSize = plain + TAG
            val body = ByteArray(sealedSize)
            var read = 0
            while (read < sealedSize) {
                val n = src.read(body, read, sealedSize - read)
                if (n < 0) throw java.io.IOException("sealed stream ended inside a chunk")
                read += n
            }
            val nonce = header.baseNonce.copyOf()
            nonce[8] = (nonce[8].toInt() xor ((chunkIndex ushr 24) and 0xFF)).toByte()
            nonce[9] = (nonce[9].toInt() xor ((chunkIndex ushr 16) and 0xFF)).toByte()
            nonce[10] = (nonce[10].toInt() xor ((chunkIndex ushr 8) and 0xFF)).toByte()
            nonce[11] = (nonce[11].toInt() xor (chunkIndex and 0xFF)).toByte()
            cipher.init(Cipher.DECRYPT_MODE, spec, GCMParameterSpec(128, nonce))
            // A wrong key or a changed byte fails here, and the caller treats it exactly like a hash
            // mismatch: the part file is deleted and the installed copy is left alone.
            buffer = cipher.doFinal(body)
            pos = 0
            chunkIndex++
            total += plain
            return true
        }

        override fun read(): Int {
            if (pos >= buffer.size && !fill()) return -1
            return buffer[pos++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            if (pos >= buffer.size && !fill()) return -1
            val n = minOf(len, buffer.size - pos)
            System.arraycopy(buffer, pos, b, off, n)
            pos += n
            return n
        }

        override fun close() = src.close()
    }
}
