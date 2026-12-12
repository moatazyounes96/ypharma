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
import com.younes.ypharma.ui.screens2.CommunityPost
import com.younes.ypharma.ui.screens2.CommunityPostCard
import com.younes.ypharma.ui.theme.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h520dp-port-mdpi-keyshidden-nonav")
class CommCardTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val p = CommunityPost("1", "", null, "Moataz", "معتز", "pharmacist", "pharmacist", true, "2h ago", "منذ ٢ س", "PUBLISHED", "", "DR1006467", "إيكالتا",
        "t", "t", "Test text only to check the card layout and wrapping of long lines.", "نص اختبار فقط لفحص ترتيب البطاقة والتفاف الأسطر الطويلة داخل الشاشة.", 3, 0, 2, emptyList())
    private fun go(name: String, dark: Boolean, ar: Boolean) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent {
            YpharmaTheme {
                Column(Modifier.background(if (dark) Color.Black else Color(0xFFF3F6F8)).padding(12.dp)) {
                    CommunityPostCard(p, ar, {}, myVote = 1, saved = true)
                }
            }
        }
        rule.settleForShot()
        rule.captureShotFrame("comm-$name.png")
    }
    @Test fun darkAr() = go("dark-ar", true, true)
    @Test fun lightEn() = go("light-en", false, false)
}

