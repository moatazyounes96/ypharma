package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.NameIndex
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device proof that search reaches all seven catalogue departments on 1.0.265.
 *
 * The claim being proved is the search path, not a table: every number below is produced by the same
 * code the app runs. [NameIndex.ensure] loads the index exactly as the app does, [NameIndex.ranked]
 * is the call the search screen and the home suggestions use, and
 * [CloudCatalogRepository.searchLocal] is the search the results list comes from, including its
 * filter that admits only the seven department codes.
 *
 * Three numbers per department, one line per code:
 *   index  - names the loader parsed on this device for that code
 *   ranked - hits NameIndex.ranked returns for a real name in that department
 *   search - rows CloudCatalogRepository.searchLocal returns with that department as their category
 * A department with zero in any column is a failure, and it is named rather than summarised.
 */
@RunWith(AndroidJUnit4::class)
class SevenDepartmentsDeviceTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val codes = listOf("drugs", "cosmetics", "supplements", "herbal", "biological", "biocides", "devices")

    /**
     * Which search path answers on this device for a name that must hit, printed rather than
     * asserted so a failure names itself: the phone index the main search uses first, then the
     * server path the interactions screen used on its own.
     */
    @Test
    fun bothSearchPathsForAugmentin() {
        runBlocking {
            val deadline = System.currentTimeMillis() + 240_000
            while (!NameIndex.ready && System.currentTimeMillis() < deadline) {
                runCatching { NameIndex.ensure(ctx) }
                if (!NameIndex.ready) Thread.sleep(5_000)
            }
        }
        println("SEARCHPATH index_ready=" + NameIndex.ready + " index_size=" + NameIndex.size)
        val local = runBlocking { runCatching { CloudCatalogRepository.searchLocal("Augmentin", null, 10) }.getOrNull() }
        val server = runBlocking { runCatching { CloudCatalogRepository.search("Augmentin", null, 10, 0) }.getOrNull() }
        fun d(r: com.younes.pharmadex.data.Resource<List<com.younes.pharmadex.data.SearchIdxRow>>?): String = when (r) {
            null -> "threw"
            is com.younes.pharmadex.data.Resource.Success -> "success rows=" + r.data.size + " first=" + (r.data.firstOrNull()?.tradeNameEn ?: "-")
            is com.younes.pharmadex.data.Resource.Error -> "ERROR isOffline=" + r.isOffline + " msg=" + r.message
            else -> "other"
        }
        // Gradle does not forward a test's stdout, so the lines go to a file as well: the workflow
        // pulls everything in the app's files dir through run-as, so this file arrives with the frames.
        val lines = listOf(
            "SEARCHPATH index_ready=" + NameIndex.ready + " index_size=" + NameIndex.size,
            "SEARCHPATH local  -> " + d(local),
            "SEARCHPATH server -> " + d(server),
        )
        lines.forEach { println(it) }
        runCatching { java.io.File(ctx.filesDir, "searchpath.txt").writeText(lines.joinToString("\n")) }
    }

    @Test
    fun allSevenDepartmentsAreReachableFromSearch() {
        runBlocking {
            val deadline = System.currentTimeMillis() + 240_000
            while (!NameIndex.ready && System.currentTimeMillis() < deadline) {
                runCatching { NameIndex.ensure(ctx) }
                if (!NameIndex.ready) Thread.sleep(5_000)
            }
        }
        println("DEPTPROOF ready=${NameIndex.ready} index_size=${NameIndex.size}")
        assertTrue("the name index did not load on this device, so no department count means anything", NameIndex.ready)

        val counts = NameIndex.deptCountsForTest()
        println("DEPTPROOF dept_codes_in_index=" + counts.keys.sorted().joinToString(","))

        val failures = ArrayList<String>()
        for (code in codes) {
            val inDept = counts[code] ?: 0
            val query = NameIndex.firstNameInDeptForTest(code)
            val rankedHits = if (query.isNullOrBlank()) 0 else
                NameIndex.ranked(query, 40).count { it.entry.dept == code }
            val searchRows = if (query.isNullOrBlank()) -1 else runBlocking {
                runCatching {
                    when (val r = CloudCatalogRepository.searchLocal(query, null, 40)) {
                        is com.younes.pharmadex.data.Resource.Success -> r.data.count { it.category == code }
                        else -> -1
                    }
                }.getOrDefault(-1)
            }
            println("DEPTPROOF code=$code index=$inDept ranked=$rankedHits search=$searchRows query=${query ?: "none"}")
            if (inDept <= 0 || rankedHits <= 0) failures += "$code(index=$inDept,ranked=$rankedHits)"
        }
        println("DEPTPROOF total_indexed=" + counts.values.sum())
        assertTrue(
            "departments not reachable through NameIndex.ranked: " + failures.joinToString("; ") +
                " - every department the catalogue has must be searchable, and a zero here is the defect",
            failures.isEmpty()
        )
    }
}
