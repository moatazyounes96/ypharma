package com.younes.ypharma

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Release guard for the detail-page and banner behaviour Moa approved on 10 Dec 2026.
 *
 * A green build says nothing about whether the code it built is still the code he approved: a branch
 * can be force-pushed over a line of work and every test still passes, because the tests came with
 * the work that vanished. This guard reads the source and the shipped asset instead, and fails the
 * build when an approved behaviour is not in the tree.
 *
 * Approved that night: the header on the original ypharma_logo_brand.xml at 30dp on navy, the maker
 * card with the bundled mark (dark theme tinted, no halo, no tile), and the banner that keeps the
 * last known good slides when the platform read fails.
 */
class ApprovedBehaviourGuardTest {

    private val root: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null && !File(dir, "app/src/main/java").isDirectory) dir = dir.parentFile
        requireNotNull(dir) { "could not find the repository root above ${System.getProperty("user.dir")}" }
    }

    private fun source(path: String): String {
        val f = File(root, path)
        assertTrue("missing source file $path (root ${root.path})", f.isFile)
        return f.readText()
    }

    /** The body of one top-level function, from its `fun name(` line to the line that closes it. */
    private fun functionBody(text: String, name: String): String {
        val start = text.indexOf("fun $name(")
        assertTrue("function $name not found", start >= 0)
        var depth = 0
        var i = text.indexOf('{', start)
        assertTrue("function $name has no body", i >= 0)
        val from = i
        while (i < text.length) {
            when (text[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return text.substring(from, i + 1)
                }
            }
            i++
        }
        error("function $name does not close")
    }

    @Test
    fun `the header draws the original brand drawable and not a text wordmark`() {
        val drawable = File(root, "app/src/main/res/drawable/ypharma_logo_brand.xml")
        assertTrue("the original logo asset is missing", drawable.isFile)
        val bytes = drawable.readBytes()
        val md5 = MessageDigest.getInstance("MD5").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        assertEquals(
            "ypharma_logo_brand.xml is no longer the original vector Moa supplied",
            "38350da62c8a33328b5aa0a480ea7e48",
            md5,
        )
        val xml = drawable.readText()
        assertTrue("the logo viewport changed", xml.contains("1101") && xml.contains("263"))

        val home = source("app/src/main/java/com/younes/ypharma/ui/screens2/HomeRedesign.kt")
        val wordmark = functionBody(home, "HomeWordmark")
        assertTrue(
            "HomeWordmark no longer draws R.drawable.ypharma_logo_brand; the approved header is gone",
            wordmark.contains("R.drawable.ypharma_logo_brand"),
        )
        assertFalse(
            "HomeWordmark draws a text wordmark again; the approved header is gone",
            wordmark.contains("text = \"ypharma\""),
        )
    }

    @Test
    fun `a failed slide read is null so the last known good list survives`() {
        val repo = source("app/src/main/java/com/younes/ypharma/data/CloudCatalogRepository.kt")
        assertTrue(
            "fetchHomeSlides must stay nullable: null means the read failed and the cache must win",
            repo.contains("suspend fun fetchHomeSlides(): List<HomeSlide>?"),
        )
        assertTrue(
            "the last known good slides are no longer consulted",
            repo.contains("fresh ?: cached ?: emptyList()"),
        )
        val home = source("app/src/main/java/com/younes/ypharma/ui/screens2/HomeScreen.kt")
        assertTrue(
            "the home screen no longer loads the slides through loadHomeSlides",
            home.contains("loadHomeSlides("),
        )
    }

    @Test
    fun `the maker card draws the bundled mark with a tint and no halo`() {
        val detail = source("app/src/main/java/com/younes/ypharma/ui/screens2/DetailRedesign.kt")
        val card = functionBody(detail, "DdMakerCard")
        assertTrue(
            "the dark maker mark is no longer tinted to the theme's text colour",
            card.contains("BlendMode.SrcIn"),
        )
        assertTrue("the maker mark lost its 0.35 dark / 0.07 light alpha", card.contains("markAlpha"))
        assertFalse(
            "a glow came back behind the maker mark",
            card.contains("radialGradient"),
        )
        val screen = source("app/src/main/java/com/younes/ypharma/ui/screens2/DetailScreen.kt")
        assertTrue(
            // The stored logo_url precedence stays parked exactly as he asked for Kahira. What is on
            // is the hosted name lookup, because switching it off on 10 Dec took the logo off every
            // company the app does not bundle, Amoun among them.
            "the maker logo call site must keep the stored logo_url precedence parked",
            screen.contains("hostedUrl = null"),
        )
        assertTrue(
            "the hosted name lookup must stay on, or every unbundled company loses its logo again",
            screen.contains("allowNameLookup = true"),
        )
    }

    @Test
    fun `no sample slide fixtures ship`() {
        // The file may explain in a comment why the sample rows went; what must not come back is a
        // value row that inserts one, or a placeholder image URL.
        val sql = source("docs/home-slides/home-slides.sql")
        val values = sql.lineSequence()
            .map { it.trim() }
            .filter { it.startsWith("(") || it.startsWith("insert into", ignoreCase = true) }
            .joinToString("\n")
        assertFalse(
            "sample rows with placeholder images are back in the seed file; they must never ship:\n$values",
            values.contains("[SAMPLE]") || values.contains("picsum.photos"),
        )
    }
}
