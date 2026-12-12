package com.younes.ypharma

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The guard for the flaky screenshot family, so the fix cannot be forgotten a third time.
 *
 * Twice now a shot class has gated its capture on an unbounded `waitForIdle()` and cost a build: 22
 * VisualReview tests on 1.0.255, then all ten VerificationFourStateShotTest cases on 9f803c0e, each
 * failing at exactly 60 seconds with AppNotIdleException. Both times the fix was the same, and both
 * times it had to be re-applied by hand to classes written after the fix. A note in a commit message
 * does not survive that; this test does.
 *
 * Two rules, both narrow on purpose:
 *  1. A test class that captures an image must gate that capture on `settleForShot()` somewhere.
 *  2. No `waitForIdle()` may sit within three lines before a capture.
 *
 * `waitForIdle()` is not banned outright: a test that carries on after its frame needs the clock
 * running, and the first blanket conversion failed nine tests for exactly that reason.
 *
 * Four older classes are listed as not yet migrated. They are named rather than ignored, so the list
 * is a visible debt and a new class cannot join it by accident: anything not on the list fails.
 */
class ShotSettleGuardTest {

    /** Classes that predate the rule and have not been migrated. Do not add to this list. */
    private val legacyUnmigrated = setOf(
        "AvailabilityCardShotTest.kt",
        "DetailMockTest.kt",
        "ScreenShotMatrixTest.kt",
        "ScreenShotTest.kt",
    )

    private val dir = File("src/test/java/com/younes/ypharma")

    @Test fun newCapturesAreGatedOnSettleForShot() {
        assertTrue("test sources not found at ${dir.absolutePath}", dir.isDirectory)

        val missingSettle = mutableListOf<String>()
        val tightWait = mutableListOf<String>()
        var scanned = 0

        dir.listFiles { f -> f.name.endsWith(".kt") && f.name != "ShotSettleGuardTest.kt" }
            ?.sortedBy { it.name }
            ?.forEach { file ->
                val text = file.readText()
                // The file that declares the helper is not a call site. Without this the guard
                // reported BoundedRootCapture.kt itself and turned the behavior lane red for nothing.
                if (Regex("""fun\s+[\w.]*captureShotFrame\s*\(""").containsMatchIn(text)) return@forEach
                if (!text.contains(".captureShotFrame(")) return@forEach
                scanned++
                if (!text.contains("settleForShot(") && file.name !in legacyUnmigrated) {
                    missingSettle += file.name
                }
                if (file.name in legacyUnmigrated) return@forEach
                val lines = text.lines()
                lines.forEachIndexed { i, line ->
                    if (!line.contains("captureShotFrame(")) return@forEachIndexed
                    for (j in (i - 1) downTo maxOf(0, i - 3)) {
                        if (lines[j].contains("waitForIdle()") && !lines[j].trimStart().startsWith("//")) {
                            tightWait += "${file.name}:${j + 1} (capture at ${i + 1})"
                            break
                        }
                    }
                }
            }

        assertTrue("no capturing classes found - the scan is looking in the wrong place", scanned > 0)
        assertTrue(
            "A shot class must gate its capture on settleForShot() (add it to ShotSettle.kt usage, " +
                "not to the legacy list): ${missingSettle.joinToString()}",
            missingSettle.isEmpty(),
        )
        assertTrue(
            "waitForIdle() within three lines of a capture - the capture can hang for 60s: " +
                tightWait.joinToString("; "),
            tightWait.isEmpty(),
        )
    }
}
