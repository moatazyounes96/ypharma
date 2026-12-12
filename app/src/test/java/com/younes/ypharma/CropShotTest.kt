package com.younes.ypharma

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.screens2.*
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-xxhdpi-keyshidden-nonav")
class CropVisualReviewTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun testBitmap(): android.graphics.Bitmap {
        val w = 1200; val h = 800
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(bmp)
        val p = android.graphics.Paint()
        p.color = 0xFF2E7D32.toInt(); c.drawRect(0f, 0f, w / 2f, h / 2f, p)
        p.color = 0xFF1565C0.toInt(); c.drawRect(w / 2f, 0f, w.toFloat(), h / 2f, p)
        p.color = 0xFFEF6C00.toInt(); c.drawRect(0f, h / 2f, w / 2f, h.toFloat(), p)
        p.color = 0xFF6A1B9A.toInt(); c.drawRect(w / 2f, h / 2f, w.toFloat(), h.toFloat(), p)
        p.color = 0xFFFFD54F.toInt(); c.drawCircle(w / 2f, h / 2f, 140f, p)
        return bmp
    }

    @Test fun cropEn() {
        rule.setShotContent { YpharmaTheme { SignupCropScreen(arabic = false, src = testBitmap(), onCancel = {}, onDone = { _, _ -> }) } }
        rule.settleForShot()
        rule.captureShotFrame("vr-crop-en.png")
    }

    @Test fun cropAr() {
        rule.setShotContent { YpharmaTheme { SignupCropScreen(arabic = true, src = testBitmap(), onCancel = {}, onDone = { _, _ -> }) } }
        rule.settleForShot()
        rule.captureShotFrame("vr-crop-ar.png")
    }
}
