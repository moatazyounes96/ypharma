package com.younes.pharmadex

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The dock's five destinations, guarded at the source, because the bug they caused is invisible.
 *
 * He reported that the search icon in the dock opened the tools page. Nothing was wrong with the five
 * id mappings: every dock dispatch did `popUpTo("home") { saveState = true }` and then navigated with
 * `restoreState = true`, so standing on Home with tools opened on top, tapping a tab restored the
 * saved stack and put tools back on top of it. The screen that arrived was correct and the screen he
 * saw was the previous one.
 *
 * The fix is one word per site - `restoreState = r != "home"` - and it has to be at every site, not
 * the ones a reviewer happened to open. So this reads MainActivity and fails when any dispatch that
 * pops back to home restores state unconditionally. It also counts the sites, so a new dispatch
 * cannot be added outside the rule.
 */
class DockDispatchRestoreTest {

    private val root: File by lazy {
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (dir != null && !File(dir, "app/src/main/java").isDirectory) dir = dir.parentFile
        requireNotNull(dir) { "could not find the repository root above ${System.getProperty("user.dir")}" }
    }

    private fun mainActivity(): List<String> {
        val f = File(root, "app/src/main/java/com/younes/pharmadex/MainActivity.kt")
        assertTrue("missing MainActivity.kt under ${root.path}", f.isFile)
        return f.readLines()
    }

    @Test
    fun noHomeDispatchRestoresStateUnconditionally() {
        val offenders = mainActivity().withIndex().filter { (_, line) ->
            line.contains("popUpTo(\"home\")") &&
                line.contains("restoreState = true") &&
                !line.contains("restoreState = r != \"home\"")
        }
        assertEquals(
            "these dispatches restore state on the way back to home, which is the bug that made the " +
                "search icon open the tools page:\n" +
                offenders.joinToString("\n") { "  line ${it.index + 1}: ${it.value.trim()}" },
            0,
            offenders.size,
        )
    }

    @Test
    fun everyHomeDispatchIsAccountedFor() {
        val sites = mainActivity().count { it.contains("popUpTo(\"home\")") }
        println("dock dispatches that pop back to home: $sites")
        assertTrue("the dock dispatches are gone; this guard would pass on an empty file", sites >= 20)
    }

    @Test
    fun theSearchTabStillMeansHome() {
        val text = mainActivity().joinToString("\n")
        assertTrue(
            "the search tab must resolve to home, not to whatever screen it was last on",
            text.contains("\"search\" -> \"home\""),
        )
        assertTrue(
            "the interactions tab must keep resolving to interactions",
            text.contains("\"interact\" -> \"interactions\""),
        )
    }
}
