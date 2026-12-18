package com.younes.pharmadex

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.ui.screens2.DoseLastUsed
import com.younes.pharmadex.ui.screens2.DoseScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The dose calculator's chip row follows the language on screen, not the language the medicine was
 * opened under.
 *
 * The chips are built from DoseLastUsed, which used to keep one name: whatever the product was called
 * when the screen was last opened. Open a drug in Arabic, switch the app to English, and the English
 * screen offered an Arabic chip - the same mixed-language failure the user has ruled out, hidden in a
 * single row. Both names are kept now and the label picks by the language on screen.
 *
 * The store test covers the round trip and the old on-disk format; the render test covers what a
 * person actually reads on an English screen.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class DoseChipLanguageTest {

    @get:Rule val rule = createComposeRule()

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun prefs() = ctx.getSharedPreferences("pd_dose", Context.MODE_PRIVATE)

    @Before @After fun clear() {
        prefs().edit().clear().commit()
    }

    @Test
    fun aNameSavedWithBothLanguagesFollowsTheScreen() {
        DoseLastUsed.save(ctx, 30259L, "drugs", "Augmentin 457 mg/5 ml", "أوجمنتين ٤٥٧ مجم/٥ مل")
        val entry = DoseLastUsed.recent(ctx).first()
        assertEquals("Augmentin 457 mg/5 ml", entry.label(arabic = false))
        assertEquals("أوجمنتين ٤٥٧ مجم/٥ مل", entry.label(arabic = true))
    }

    @Test
    fun aNameStoredInTheOldSingleNameFormatIsPlacedByItsScript() {
        // The format before this fix: id, category, one name, no second name field.
        prefs().edit().putString("recent", "30259\u0002drugs\u0002أوجمنتين ١ جم أقراص مغلفة").commit()
        val entry = DoseLastUsed.recent(ctx).first()
        assertEquals("أوجمنتين ١ جم أقراص مغلفة", entry.label(arabic = true))
        // An English screen with only an Arabic name shows the Arabic name rather than a blank chip.
        assertEquals("أوجمنتين ١ جم أقراص مغلفة", entry.label(arabic = false))
    }

    @Test
    fun anEnglishScreenDrawsTheEnglishChipAndNoArabicOne() {
        DoseLastUsed.save(ctx, 30259L, "drugs", "Augmentin 457 mg/5 ml", "أوجمنتين ٤٥٧ مجم/٥ مل")
        rule.setContent { DoseScreen(arabic = false) }
        rule.settleForShot()
        val english = rule.onAllNodesWithText("Augmentin 457 mg/5 ml", substring = true).fetchSemanticsNodes()
        val arabic = rule.onAllNodesWithText("أوجمنتين", substring = true).fetchSemanticsNodes()
        assertTrue("the English screen drew no English chip", english.isNotEmpty())
        assertTrue("the English screen still drew the Arabic chip", arabic.isEmpty())
    }

    @Test
    fun anArabicScreenDrawsTheArabicChip() {
        DoseLastUsed.save(ctx, 30259L, "drugs", "Augmentin 457 mg/5 ml", "أوجمنتين ٤٥٧ مجم/٥ مل")
        rule.setContent { DoseScreen(arabic = true) }
        rule.settleForShot()
        assertTrue(
            "the Arabic screen drew no Arabic chip",
            rule.onAllNodesWithText("أوجمنتين", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
