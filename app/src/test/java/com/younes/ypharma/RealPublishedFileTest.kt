package com.younes.ypharma

import com.younes.ypharma.data.CatalogueSealing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.categories.Category
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Reads the bytes that are actually published, not a fixture this code made itself.
 *
 * The 1269 reader derived the per-chunk nonce differently from the packer, so chunk 0 decrypted and
 * every chunk after it failed. The old tests missed it because they sealed their own fixture with the
 * same wrong derivation: the test and the reader agreed with each other and disagreed with the release.
 * This test cannot make that mistake, because it never seals anything.
 */
@Category(NetworkTest::class)
class RealPublishedFileTest {

    private val url = "https://ypharma-leaflet.moatazyounes96.workers.dev/catalogue-static.v1.db.xz.ypenc"

    // The file key the build pins, so this reads the release exactly as the app does.
    private val key = java.util.Base64.getDecoder()
        .decode("eZ+oY8eoNoDMcyaMYzO0gNC3xEpP4UaLF2Tk7H1HH5M=")

    @Test
    fun readsPastTheFirstChunkOfThePublishedFile() {
        val head = fetchRange(0, 200_000)
        val plain = CatalogueSealing.open(ByteArrayInputStream(head), key)
        // 150000 bytes crosses two chunk boundaries (65536 and 131072). On the 1269 derivation this
        // throws at the second chunk; with the packer's derivation it reads straight through.
        val out = ByteArray(150_000)
        var read = 0
        while (read < out.size) {
            val n = plain.read(out, read, out.size - read)
            if (n < 0) break
            read += n
        }
        assertEquals("the reader stopped inside the sealed file", out.size, read)
        assertTrue("the first chunk is not the xz the version file names",
            out[0] == 0xFD.toByte() && out[1] == '7'.code.toByte() && out[2] == 'z'.code.toByte())
    }

    private fun fetchRange(from: Long, to: Long): ByteArray {
        val c = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("Range", "bytes=$from-$to")
        }
        return c.inputStream.use { it.readBytes() }
    }
}
