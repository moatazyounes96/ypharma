package com.younes.pharmadex

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guard against pages that no longer have an entry point.
 *
 * A screen can be deleted and its route left behind, or a route can survive a redesign that moved the
 * button which used to reach it. Neither shows up in a green build: the route still compiles and the
 * screen behind it still renders if something calls it directly.
 *
 * This test reads the navigation graph out of MainActivity.kt and every navigate() call in the module.
 * A route passes when it is the start destination, when some code navigates to it, when a bottom-nav
 * item carries its id, or when it is listed in ALLOWED with the reason it is deliberately kept.
 *
 * Adding a route without wiring it fails this test on purpose. If the route is meant for a deep link
 * from outside the app, add it to ALLOWED with that reason.
 */
class RouteReachabilityTest {

    private val main = File("src/main/java/com/younes/pharmadex")

    /** Routes with no in-app caller that are kept on purpose. */
    private val allowed = mapOf(
        "splash" to "start destination",
        "offers" to "redirect stub kept for old deep links; the offers screen itself is gone",
        "dm" to "reached from the community header through a callback, kept for deep links",
        "search" to "deep link search?q= from the site; the app navigates to search/{q}"
    )

    @Test
    fun everyRouteHasAnEntryPoint() {
        val activity = File(main, "MainActivity.kt")
        assertTrue("MainActivity.kt not found at ${activity.absolutePath}", activity.exists())
        val activityText = activity.readText()

        val routes = Regex("""composable\(\s*"([^"]+)"""")
            .findAll(activityText)
            .map { it.groupValues[1] }
            .toList()
        assertTrue("no routes parsed out of MainActivity.kt", routes.size > 5)

        val moduleText = buildString {
            main.walkTopDown().filter { it.isFile && it.name.endsWith(".kt") }.forEach {
                append(it.readText()).append('\n')
            }
        }

        val startDestination = Regex("""startDestination\s*=\s*"([^"]+)"""")
            .find(activityText)?.groupValues?.get(1)

        val navItemIds = Regex("""PdNavItem\([^)]*?"([a-z_]+)"\s*\)""")
            .findAll(moduleText)
            .map { it.groupValues[1] }
            .toSet()

        val unreachable = routes.filter { route ->
            val base = route.substringBefore('/').substringBefore('?')
            if (base == startDestination) return@filter false
            if (base in allowed) return@filter false
            if (base in navItemIds) return@filter false
            val navigated = Regex("""navigate\(\s*"${Regex.escape(base)}(?:[/?")])""")
                .containsMatchIn(moduleText)
            !navigated
        }

        assertTrue(
            "routes with no entry point: $unreachable. Wire them, delete them, or add them to " +
                "RouteReachabilityTest.allowed with the reason they are kept.",
            unreachable.isEmpty()
        )
    }
}
