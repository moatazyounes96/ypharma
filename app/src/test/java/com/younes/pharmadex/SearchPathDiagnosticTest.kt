package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.NameIndex
import com.younes.pharmadex.data.Resource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Which of the two search paths answers on this build, for a name that must hit.
 *
 * Moa reported that the interactions screen's search field returns nothing. That screen calls
 * [CloudCatalogRepository.search] directly, which is the server path; the main search screen answers
 * from the phone's own index first ([CloudCatalogRepository.searchLocal]) and only falls back to the
 * server. So one name, both paths, one line of output: if the server path is the broken one, the
 * main search still looks healthy and this is the only place the difference shows.
 *
 * The interaction screen also swallows a failure: it maps any non-Success to an empty list, so an
 * error and a genuine miss look identical on screen. This test prints which one it is.
 */
@RunWith(AndroidJUnit4::class)
class SearchPathDiagnosticTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun describe(r: Resource<List<com.younes.pharmadex.data.SearchIdxRow>>): String = when (r) {
        is Resource.Success -> "success rows=${r.data.size} first=${r.data.firstOrNull()?.tradeNameEn ?: "-"} cats=${r.data.map { it.category }.distinct()}"
        is Resource.Error -> "ERROR isOffline=${r.isOffline} msg=${r.message}"
        else -> "other=$r"
    }

    @Test
    fun bothSearchPathsForAugmentin() = runBlocking {
        runCatching { NameIndex.ensure(ctx) }
        val deadline = System.currentTimeMillis() + 180_000
        while (!NameIndex.ready && System.currentTimeMillis() < deadline) {
            runCatching { NameIndex.ensure(ctx) }
            if (!NameIndex.ready) Thread.sleep(5_000)
        }
        val local = runCatching { CloudCatalogRepository.searchLocal("Augmentin", null, 10) }
            .getOrElse { return@runBlocking println("SEARCHPATH local threw: $it") }
        val server = runCatching { CloudCatalogRepository.search("Augmentin", null, 10, 0) }
            .getOrElse { return@runBlocking println("SEARCHPATH server threw: $it") }
        println("SEARCHPATH index_ready=${NameIndex.ready} index_size=${NameIndex.size}")
        println("SEARCHPATH local  -> ${describe(local)}")
        println("SEARCHPATH server -> ${describe(server)}")
        assertTrue(
            "the server search path that the interactions screen uses returned nothing for Augmentin: ${describe(server)}",
            server is Resource.Success && server.data.isNotEmpty(),
        )
    }
}
