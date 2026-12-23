package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.data.bustUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Every version read carries a cache buster.
 *
 * The pricing agent reported on 23 Dec 2026 that `medicines.version.txt` asked for bare answered
 * 2026122014 - three published versions behind - while the same path with a query answered
 * 2026122317. A version file naming an old build is why a phone can sit on "up to date" while the
 * packs it reads are old, so this file is the guard that keeps the buster from being dropped again:
 * one test for the rule, one that walks the live packs and checks the URL they actually request.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CacheBustTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    /** Records what was asked for and answers nothing, which is enough: the URL is the subject. */
    private class Recording : DeviceDb.Transport {
        val urls = mutableListOf<String>()
        override fun text(url: String): String? {
            urls += url
            return null
        }
        override fun open(url: String): DeviceDb.Stream? = null
    }

    @Test
    fun `a buster appends with a question mark, and with an ampersand when a query is already there`() {
        assertEquals("https://cdn.example/medicines.version.txt?v=7", bustUrl("https://cdn.example/medicines.version.txt", "7"))
        assertEquals("https://cdn.example/a?x=1&v=7", bustUrl("https://cdn.example/a?x=1", "7"))
    }

    @Test
    fun `every live pack reads its version file with a buster, and never the same one twice`() = runBlocking {
        for (part in DeviceDb.LIVE_PARTS) {
            val first = Recording()
            DeviceDb.check(ctx, part, first)
            assertTrue(
                "${part.key} asked for ${first.urls}",
                first.urls.isNotEmpty() && first.urls.all { it.contains("v=") },
            )
            // Two checks in a row must not share a URL: the tag is the clock, so a cache in front of
            // the worker cannot answer the second check with the first answer.
            delay(3)
            val second = Recording()
            DeviceDb.check(ctx, part, second)
            assertTrue(
                "two checks used the same URL for ${part.key}: ${first.urls.last()}",
                second.urls.isNotEmpty() && second.urls.last() != first.urls.last(),
            )
        }
    }
}
