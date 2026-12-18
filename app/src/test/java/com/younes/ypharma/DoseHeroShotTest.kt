package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.DoseHeroCard
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-rEG-w390dp-h700dp-port-mdpi-keyshidden-nonav")
class DoseHeroShotTest {

    @get:Rule val rule = createComposeRule()

    @Test
    fun heroLight() {
        rule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFFF2F5FA))
                            .padding(16.dp),
                    ) {
                        DoseHeroCard(
                            arabic = true,
                            label = "الجرعة الواحدة الموصى بها",
                            figure = "3.1 مل",
                            mgPill = "250 mg",
                            unitLine = "مل بالسرنجة",
                            chip = "قاعدة موثّقة",
                            cells = listOf(
                                "التكرار" to "كل 12 ساعة",
                                "الأقصى يومياً" to "450 mg",
                                "الإجمالي" to null,
                            ),
                            syringeFill = 0.31f,
                            syringeCaption = "3.1 ml / 10 ml",
                        )
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.settleForShot()
        rule.onRoot().captureRoboImage("dose-hero-ar-light.png")
    }
}
