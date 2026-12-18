package com.younes.ypharma

import com.younes.ypharma.ui.screens2.isRealStrength
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The search card's strength chip asks this before it draws anything. Its first version only knew
 * Latin units, so a row whose Arabic strength column holds Arabic text ("50 مجم") failed the check
 * and lost the chip on the Arabic card while the English card kept it - the asymmetry the owner
 * photographed on 18 Dec 2026.
 */
class StrengthChipTest {

    @Test
    fun latinStrengthsStillPass() {
        assertTrue(isRealStrength("50 mg"))
        assertTrue(isRealStrength("0.5%"))
        assertTrue(isRealStrength("10,000 IU"))
        assertTrue(isRealStrength("250-500 mg"))
    }

    @Test
    fun arabicStrengthsPassToo() {
        assertTrue(isRealStrength("50 مجم"))
        assertTrue(isRealStrength("2 جم"))
        assertTrue(isRealStrength("50 مل"))
        assertTrue(isRealStrength("1000 وحدة دولية"))
    }

    @Test
    fun textThatIsNotAStrengthIsRejected() {
        assertFalse(isRealStrength("Film Coated Tablets"))
        assertFalse(isRealStrength("تينوتنس"))
        assertFalse(isRealStrength("—"))
        assertFalse(isRealStrength(""))
    }
}
