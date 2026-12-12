package com.younes.ypharma

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpMedicineCard
import com.younes.ypharma.ui.theme.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h500dp-port-mdpi-keyshidden-nonav")
class CardDarkTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun go(name: String, dark: Boolean) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent {
            YpharmaTheme {
                Column(Modifier.background(if (dark) Color.Black else Color(0xFFF3F6F8)).padding(12.dp)) {
                    YpMedicineCard("Timoptolol", null, "drugs", null, "2- 1 g of gel contains 1.37 mg timolol maleate", null, "1- Carton box with tube", "Ophthalmic gel drops", "Ophthalmic", "15", false, {})
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("card-$name.png")
    }
    @Test fun dark() = go("dark", true)
    @Test fun light() = go("light", false)
}
