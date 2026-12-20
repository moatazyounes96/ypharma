package com.younes.pharmadex

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.younes.pharmadex.reminders.widget.NextDoseWidgetProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

/**
 * The home-screen widget is the one surface a user sees without opening the app, and it was the one
 * surface with nothing behind it: no test anywhere referenced it, so a locale bug could live there
 * for weeks. This is the honest minimum proof - the provider's own views, inflated for both
 * languages on a device whose system locale is English, captured to files the workflow pulls.
 *
 * It calls NextDoseWidgetProvider.buildViews, the same function [render] uses, rather than
 * rebuilding the strings here. A test that re-implements the decision proves the copy.
 */
@RunWith(AndroidJUnit4::class)
class WidgetLocaleDeviceTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext

    /** 08:30 local, so both languages format the same instant and only the marker can differ. */
    private val FIXED_MILLIS: Long = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 8)
        set(java.util.Calendar.MINUTE, 30)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun hasArabic(s: String) = s.any { it in '\u0600'..'\u06FF' }
    private fun hasLatin(s: String) = s.any { it in 'a'..'z' || it in 'A'..'Z' }

    /** Inflate the widget's views at a home-screen-ish size and hand back the drawn bitmap. */
    private fun capture(name: String, arabic: Boolean): Pair<Bitmap, Map<Int, String>> {
        val views = NextDoseWidgetProvider.buildViews(
            context = ctx,
            arabic = arabic,
            // The app's own clock, not a string typed here: an Arabic marker on an English widget
            // would be a real defect and a fixture cannot prove its absence.
            timeStr = NextDoseWidgetProvider.widgetTimeText(arabic, FIXED_MILLIS),
            drugText = if (arabic) "أموكسيل 500" else "Amoxil 500",
            detailText = "500 mg",
        )
        val parent = FrameLayout(ctx)
        val view: View = views.apply(ctx, parent)
        parent.addView(view)
        val w = 320
        val h = 160
        view.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))

        val out = File(ctx.getExternalFilesDir(null), "widget").apply { mkdirs() }
        FileOutputStream(File(out, "$name.png")).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

        val texts = HashMap<Int, String>()
        for (id in intArrayOf(R.id.widget_title, R.id.widget_time, R.id.widget_drug_name, R.id.widget_details)) {
            (view.findViewById<TextView>(id))?.let { texts[id] = it.text?.toString().orEmpty() }
        }
        return bitmap to texts
    }

    @Test
    fun theDeviceSpeaksEnglishSoTheTestIsMeaningful() {
        val locale = java.util.Locale.getDefault().language
        assertFalse("the device locale must be English for this proof to mean anything, was $locale", locale == "ar")
    }

    @Test
    fun theWidgetSpeaksArabicWhenTheAppDoes() {
        val (_, texts) = capture("widget-ar", arabic = true)
        val title = texts[R.id.widget_title].orEmpty()
        assertTrue("the widget title must be Arabic, was '$title'", hasArabic(title))
        assertTrue(
            "the empty-state or drug line must be Arabic, was '${texts[R.id.widget_drug_name]}'",
            hasArabic(texts[R.id.widget_drug_name].orEmpty()),
        )
        // The strength stays a Latin run with Latin digits in both languages (Moa, 10 Dec 2026).
        assertTrue("the strength keeps Latin digits", texts[R.id.widget_details].orEmpty().contains("500"))
    }

    @Test
    fun theWidgetSpeaksEnglishWhenTheAppDoes() {
        val (_, texts) = capture("widget-en", arabic = false)
        val title = texts[R.id.widget_title].orEmpty()
        assertTrue("the widget title must be English, was '$title'", hasLatin(title))
        assertFalse("no Arabic in the English widget title", hasArabic(title))
        assertTrue("the drug name is the English one", texts[R.id.widget_drug_name].orEmpty().contains("Amoxil"))
    }
}
