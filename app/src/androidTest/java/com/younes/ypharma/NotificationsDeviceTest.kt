package com.younes.ypharma

import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * What the notifications screen actually does on the shipped build.
 *
 * He reported at 15:10 that it does not work on 1.0.262. This test does not assert a behaviour: it
 * records one. It writes the whole semantics tree and a screenshot before and after trying to reach
 * the notifications screen, plus the app's own logcat lines, so the failure is named from evidence
 * rather than described. The first screen is recorded too, because the earlier device run could not
 * find the home screen at all and that is itself a fact worth having in the same file.
 */
@RunWith(AndroidJUnit4::class)
class NotificationsDeviceTest {

    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun outDir(): File {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        return (ctx.getExternalFilesDir(null) ?: ctx.filesDir).also { it.mkdirs() }
    }

    private fun shot(name: String) {
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        FileOutputStream(File(outDir(), "$name.png")).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tree(name: String) {
        val text = runCatching { rule.onRoot(useUnmergedTree = true).printToString(maxDepth = 40) }
            .getOrElse { "could not read the tree: ${it.message}" }
        File(outDir(), "$name.txt").writeText(text)
    }

    private fun logcat(name: String) {
        val text = runCatching {
            val p = Runtime.getRuntime().exec(arrayOf("logcat", "-d", "-v", "brief"))
            p.inputStream.bufferedReader().readText()
        }.getOrElse { "logcat failed: ${it.message}" }
        val pkg = InstrumentationRegistry.getInstrumentation().targetContext.packageName
        val keep = text.lines().filter {
            it.contains(pkg) || it.contains("FATAL") || it.contains("AndroidRuntime") ||
                it.contains("Exception") || it.contains("ypharma", ignoreCase = true)
        }
        File(outDir(), "$name.txt").writeText(keep.joinToString("\n"))
    }

    @Test
    fun recordWhatTheNotificationsScreenDoes() {
        rule.waitForIdle()
        Thread.sleep(3_000)
        shot("notif-01-first-screen")
        tree("notif-01-first-screen")
        logcat("notif-01-logcat")

        // Try the bottom-nav entry first, then the home quick tool, then anything with the word.
        val tried = StringBuilder()
        for (label in listOf("الإشعارات", "الإشعارات ", "Notifications", "تنبيهات")) {
            val hits = rule.onAllNodesWithText(label, substring = true, useUnmergedTree = true)
                .fetchSemanticsNodes()
            tried.append("'$label' -> ${hits.size} node(s)\n")
            if (hits.isNotEmpty()) {
                val click = runCatching {
                    rule.onAllNodesWithText(label, substring = true, useUnmergedTree = true)[0].performClick()
                }
                click.exceptionOrNull()?.let { tried.append("  click failed: ${it.message}\n") }
                Thread.sleep(3_000)
                break
            }
        }
        File(outDir(), "notif-02-attempts.txt").writeText(tried.toString())

        rule.waitForIdle()
        shot("notif-03-after-tap")
        tree("notif-03-after-tap")
        logcat("notif-03-logcat")
    }
}
