package com.younes.pharmadex

import androidx.compose.ui.graphics.Color
import com.younes.pharmadex.ui.theme.HeaderStatusBar
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.statusBarWantsDarkIcons
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The status bar takes the header's colour (15 Dec), so the icons have to be chosen by that colour.
 *
 * The case that goes wrong in the wild is the dark header: the theme says light, the band is navy,
 * and light icons were picked by the theme's own flag while the bar was a light surface. Here the
 * colour decides, and the two obvious combinations are pinned.
 */
class HeaderStatusBarTest {

    @After
    fun tearDown() {
        // The object is process-wide; a leaked colour would make the next test read a header that is
        // not on screen.
        HeaderStatusBar.pop(PdColor.NavyFill)
        HeaderStatusBar.pop(Color.White)
        HeaderStatusBar.pop(Color.Red)
    }

    @Test
    fun `a navy header gets white icons and a white one gets dark icons`() {
        assertFalse(statusBarWantsDarkIcons(PdColor.NavyFill))
        assertTrue(statusBarWantsDarkIcons(Color.White))
    }

    @Test
    fun `a header's colour is used only while that header is on screen`() {
        assertNull(HeaderStatusBar.current)
        HeaderStatusBar.push(PdColor.NavyFill)
        assertEquals(PdColor.NavyFill, HeaderStatusBar.current)
        HeaderStatusBar.pop(PdColor.NavyFill)
        assertNull(HeaderStatusBar.current)
    }

    @Test
    fun `an inner header leaving puts the outer one back`() {
        HeaderStatusBar.push(PdColor.NavyFill)
        HeaderStatusBar.push(Color.Red)
        assertEquals(Color.Red, HeaderStatusBar.current)
        HeaderStatusBar.pop(Color.Red)
        assertEquals(PdColor.NavyFill, HeaderStatusBar.current)
    }
}
