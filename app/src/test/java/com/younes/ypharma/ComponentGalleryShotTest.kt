package com.younes.ypharma

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.gallery.ComponentGallery
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-port-mdpi-keyshidden-nonav")
class ComponentGalleryShotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test fun gallery_390x844_p0() = shot(0)
    @Test fun gallery_390x844_p1() = shot(1)

    private fun shot(page: Int) {
        composeRule.setContent { ComponentGallery(scrollToPage = page) }
        composeRule.onRoot().captureRoboImage("gallery-390x844-page$page.png")
    }
}
