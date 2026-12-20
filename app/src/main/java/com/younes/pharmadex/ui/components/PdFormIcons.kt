package com.younes.pharmadex.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Moa's dosage-form icon sheet v3 (pharmadex-dosage-form-icons-v3, 18 Dec 2026): 53 glyphs, one per
 * canonical form code the medicines pack stores. It replaces the twelve hand-drawn form icons the app
 * carried before, and it is finer than them: a soft capsule, a mouthwash, an ear drop and a nasal
 * spray each get their own drawing instead of sharing the capsule, the bottle or the generic drop.
 *
 * Every path is the sheet's own path data, re-emitted with explicit separators so no parser has to
 * guess where a number ends. Grid 24, the sheet's thin 1.35 stroke, round caps and joins, and the
 * sheet's own marks: [wash] is its 11% duotone fill, [mark] its solid accent, [outline] a stroke.
 *
 * Colour is the caller's: every path is black, so [PdIcon] tints the glyph with the dosage-form family
 * colour from [FormStyles], as the previous set did. The sheet's accent per icon is kept in the comment
 * above each one for reference; the app keeps its approved family palette rather than the sheet's eight
 * hues, so a card and a chip cannot disagree about what a family looks like.
 */
object PdFormIcons {

    /** Cream · كريم - code `cream`, 19,835 products. Sheet accent #DB2777. */
    val FormCream: ImageVector = form("FormCream") {
        wash("M 5 14.2 h 14 v 4.8 a 2.2 2.2 0 0 1 -2.2 2.2 H 7.2 A 2.2 2.2 0 0 1 5 19 Z", 0.11f)
        outline("M 5 14.2 h 14 v 4.8 a 2.2 2.2 0 0 1 -2.2 2.2 H 7.2 A 2.2 2.2 0 0 1 5 19 Z")
        outline("M 5.8 14.2 v -1.6 c 0 -0.7 0.5 -1.2 1.2 -1.2 h 10 c 0.7 0 1.2 0.5 1.2 1.2 v 1.6")
        outline("M 12 11.4 c -3 0 -4.4 -1.2 -4.4 -2.3 c 0 -0.9 0.8 -1.5 1.7 -1.6 c -0.4 -0.5 -0.3 -1.4 0.5 -1.7 c 0.2 -1.4 1.5 -1.8 2.5 -1.3 c 1 -0.5 2.2 -0.3 2.6 1 c 0.9 0.1 1.4 1 0.9 1.8 c 0.6 0.2 1 0.7 1 1.4 c 0 1.5 -2.2 2.7 -4.8 2.7 Z")
        outline("M 8.8 17.2 c 1 -0.9 2 -0.9 3.1 0 s 2.1 0.9 3.2 0")
    }

    /** Viscous liquid · سائل كثيف / سيروم - code `viscous liquid`, 9,923 products. Sheet accent #0E8A5F. Sheet note: يُفضل تقسيمه مستقبلاً (سيروم/غسول/شاور جل) */
    val FormViscousLiquid: ImageVector = form("FormViscousLiquid") {
        wash("M 7 12.5 a 2 2 0 0 1 2 -2 h 6 a 2 2 0 0 1 2 2 V 20 a 2 2 0 0 1 -2 2 H 9 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 7 12.5 a 2 2 0 0 1 2 -2 h 6 a 2 2 0 0 1 2 2 V 20 a 2 2 0 0 1 -2 2 H 9 a 2 2 0 0 1 -2 -2 Z")
        outline("M 9.5 10.5 V 8.5 h 5 v 2")
        wash("M 8.7 8.5 h 6.6 v -1.6 H 8.7 Z", 0.11f)
        outline("M 8.7 8.5 h 6.6 v -1.6 H 8.7 Z")
        wash("M 10.2 6.9 V 3.6 a 1.8 1.8 0 0 1 3.6 0 v 3.3", 0.11f)
        outline("M 10.2 6.9 V 3.6 a 1.8 1.8 0 0 1 3.6 0 v 3.3")
        mark("M 12 13.2 c -1.3 1.7 -2 2.6 -2 3.5 a 2 2 0 0 0 4 0 c 0 -0.9 -0.7 -1.8 -2 -3.5 Z")
    }

    /** Liquid · سائل - code `liquid`, 5,423 products. Sheet accent #0E8A5F. */
    val FormLiquid: ImageVector = form("FormLiquid") {
        wash("M 7.5 14 h 9 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 7.5 14 h 9 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z")
        outline("M 9.8 5.8 v 2.2 L 7.5 10.8 V 20 a 2 2 0 0 0 2 2 h 5 a 2 2 0 0 0 2 -2 v -9.2 L 14.2 8 V 5.8")
        wash("M 9 2.5 h 6 v 3.3 H 9 Z", 0.11f)
        outline("M 9 2.5 h 6 v 3.3 H 9 Z")
        outline("M 7.5 14 c 1.5 -1.3 3 -1.3 4.5 0 s 3 1.3 4.5 0")
        outline("M 10.4 5.8 h 3.2")
    }

    /** Film-coated tablet · أقراص مغلفة - code `film coated tablet`, 4,580 products. Sheet accent #0284C7. */
    val FormFilmCoatedTablet: ImageVector = form("FormFilmCoatedTablet") {
        rotated(-40f, 12f, 12f) {
            wash("M 7.5 7.5 h 9 a 4.5 4.5 0 0 1 0 9 h -9 a 4.5 4.5 0 0 1 0 -9 Z", 0.11f)
            outline("M 7.5 7.5 h 9 a 4.5 4.5 0 0 1 0 9 h -9 a 4.5 4.5 0 0 1 0 -9 Z")
            outline("M 7.4 10.3 h 5")
        }
        mark("M 19.3 2.8 l 0.8 2.3 l 2.3 0.8 l -2.3 0.8 l -0.8 2.3 l -0.8 -2.3 l -2.3 -0.8 l 2.3 -0.8 Z")
        mark("M 4.6 16.8 l 0.5 1.4 l 1.4 0.5 l -1.4 0.5 l -0.5 1.4 l -0.5 -1.4 l -1.4 -0.5 l 1.4 -0.5 Z")
    }

    /** Tablet · أقراص - code `tablet`, 4,487 products. Sheet accent #0284C7. */
    val FormTablet: ImageVector = form("FormTablet") {
        wash("M 3.5 10 v 3.2 c 0 2.6 3.8 4.8 8.5 4.8 s 8.5 -2.2 8.5 -4.8 V 10", 0.11f)
        outline("M 3.5 10 v 3.2 c 0 2.6 3.8 4.8 8.5 4.8 s 8.5 -2.2 8.5 -4.8 V 10")
        wash("M 3.5 10 c 0 -2.6 3.8 -4.8 8.5 -4.8 s 8.5 2.2 8.5 4.8 s -3.8 4.8 -8.5 4.8 s -8.5 -2.2 -8.5 -4.8 Z", 0.11f)
        outline("M 3.5 10 c 0 -2.6 3.8 -4.8 8.5 -4.8 s 8.5 2.2 8.5 4.8 s -3.8 4.8 -8.5 4.8 s -8.5 -2.2 -8.5 -4.8 Z")
        outline("M 7.2 12.6 l 9.6 -5.2")
    }

    /** Gel · جل - code `gel`, 3,542 products. Sheet accent #DB2777. */
    val FormGel: ImageVector = form("FormGel") {
        wash("M 4.5 19.5 c -0.5 -4.6 2.1 -7 4.9 -8.7 c 2 -1.2 2.7 -3.2 2.4 -6.3 c 2.3 1 3.5 3 3.5 5.3 c 3 1.5 4.7 4.6 4.2 9.7 Z", 0.11f)
        outline("M 4.5 19.5 c -0.5 -4.6 2.1 -7 4.9 -8.7 c 2 -1.2 2.7 -3.2 2.4 -6.3 c 2.3 1 3.5 3 3.5 5.3 c 3 1.5 4.7 4.6 4.2 9.7 Z")
        outline("M 7.6 16.8 c 0 -1.6 0.8 -2.9 2.1 -3.8")
        outline("M 13.8 16.2 a 1.2 1.2 0 1 0 2.4 0 a 1.2 1.2 0 1 0 -2.4 0 Z")
        mark("M 13 12.4 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
        outline("M 3 19.5 h 18")
    }

    /** Lotion · لوشن - code `lotion`, 3,526 products. Sheet accent #DB2777. */
    val FormLotion: ImageVector = form("FormLotion") {
        wash("M 7 11.5 h 10 V 20 a 2 2 0 0 1 -2 2 H 9 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 7 11.5 h 10 V 20 a 2 2 0 0 1 -2 2 H 9 a 2 2 0 0 1 -2 -2 Z")
        outline("M 10 11.5 V 9.6 h 4 v 1.9")
        outline("M 12 9.6 V 6.4")
        outline("M 8.6 6.4 h 6.8")
        outline("M 9.2 4.2 h 4.6 l 1.7 2.2")
        outline("M 7 15.8 c 1.7 -1.3 3.3 -1.3 5 0 s 3.3 1.3 5 0")
    }

    /** Capsule · كبسولات - code `capsule`, 3,055 products. Sheet accent #0284C7. */
    val FormCapsule: ImageVector = form("FormCapsule") {
        rotated(-45f, 12f, 12f) {
            wash("M 6.5 7.5 H 12 v 9 H 6.5 a 4.5 4.5 0 0 1 0 -9 Z", 0.11f)
            outline("M 6.5 7.5 h 11 a 4.5 4.5 0 0 1 0 9 h -11 a 4.5 4.5 0 0 1 0 -9 Z")
            outline("M 12 7.5 v 9")
            outline("M 15.3 10.1 h 1.4")
            outline("M 5 10.2 c 0.4 -0.6 1 -0.9 1.6 -0.9")
        }
    }

    /** Powder · بودرة - code `powder`, 2,026 products. Sheet accent #D97706. */
    val FormPowder: ImageVector = form("FormPowder") {
        wash("M 2.8 19.5 c 1.7 -0.2 3.1 -4.4 5.2 -6.8 c 1.4 -1.6 2.5 -3.2 4 -3.2 s 2.6 1.6 4 3.2 c 2.1 2.4 3.5 6.6 5.2 6.8 Z", 0.11f)
        outline("M 2.8 19.5 c 1.7 -0.2 3.1 -4.4 5.2 -6.8 c 1.4 -1.6 2.5 -3.2 4 -3.2 s 2.6 1.6 4 3.2 c 2.1 2.4 3.5 6.6 5.2 6.8 Z")
        outline("M 2.5 19.5 h 19")
        mark("M 7 6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 11.6 3.6 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 15.4 5.6 a 1.1 1.1 0 1 0 2.2 0 a 1.1 1.1 0 1 0 -2.2 0 Z")
        outline("M 9.6 16.2 c 1 0.6 2.4 0.6 3.4 0")
    }

    /** Injection/infusion solution · أمبولات / محاليل وريدية - code `injection infusion solution`, 1,669 products. Sheet accent #7C3AED. */
    val FormInjectionInfusionSolution: ImageVector = form("FormInjectionInfusionSolution") {
        wash("M 3.5 5.5 a 1.5 1.5 0 0 1 1.5 -1.5 h 6 a 1.5 1.5 0 0 1 1.5 1.5 v 8.5 c 0 1.7 -1.5 3 -4.5 3 s -4.5 -1.3 -4.5 -3 Z", 0.11f)
        outline("M 3.5 5.5 a 1.5 1.5 0 0 1 1.5 -1.5 h 6 a 1.5 1.5 0 0 1 1.5 1.5 v 8.5 c 0 1.7 -1.5 3 -4.5 3 s -4.5 -1.3 -4.5 -3 Z")
        outline("M 6.5 4 V 2.6 M 9.5 4 V 2.6")
        outline("M 8 17 v 2.6")
        wash("M 6.8 19.6 h 2.4 v 2.4 H 6.8 Z", 0.11f)
        outline("M 6.8 19.6 h 2.4 v 2.4 H 6.8 Z")
        outline("M 3.5 9.5 c 1.3 -1 2.6 -1 4 0 s 2.7 1 4.5 0")
        wash("M 18 9 v 3 l -1.8 2.2 V 19.5 a 1.8 1.8 0 0 0 3.6 0 V 14.2 Z", 0.11f)
        outline("M 18 9 v 3 l -1.8 2.2 V 19.5 a 1.8 1.8 0 0 0 3.6 0 V 14.2 Z")
        outline("M 18 9 V 6.8")
    }

    /** Oil · زيت - code `oil`, 1,492 products. Sheet accent #0E8A5F. */
    val FormOil: ImageVector = form("FormOil") {
        wash("M 11 3 c -3.3 4.1 -6 7.1 -6 10.6 a 6 6 0 0 0 12 0 C 17 10.1 14.3 7.1 11 3 Z", 0.11f)
        outline("M 11 3 c -3.3 4.1 -6 7.1 -6 10.6 a 6 6 0 0 0 12 0 C 17 10.1 14.3 7.1 11 3 Z")
        outline("M 11 9 c -1.4 1.7 -2.6 3 -2.6 4.4 a 2.6 2.6 0 0 0 5.2 0 C 13.6 12 12.4 10.7 11 9 Z")
        mark("M 19.6 4.8 c -0.9 1.1 -1.5 1.8 -1.5 2.5 a 1.5 1.5 0 0 0 3 0 c 0 -0.7 -0.6 -1.4 -1.5 -2.5 Z")
        outline("M 6 21.5 h 10")
    }

    /** Powder for injection/infusion · فيال للحقن - code `powder for injection infusion`, 1,436 products. Sheet accent #7C3AED. */
    val FormPowderForInjectionInfusion: ImageVector = form("FormPowderForInjectionInfusion") {
        wash("M 7.5 11 V 20 a 2 2 0 0 0 2 2 h 5 a 2 2 0 0 0 2 -2 V 11 l -1.6 -1.6 H 9.1 Z", 0.11f)
        outline("M 7.5 11 V 20 a 2 2 0 0 0 2 2 h 5 a 2 2 0 0 0 2 -2 V 11 l -1.6 -1.6 H 9.1 Z")
        wash("M 8.2 4.2 h 7.6 v 2.8 H 8.2 Z", 0.11f)
        outline("M 8.2 4.2 h 7.6 v 2.8 H 8.2 Z")
        outline("M 9 7 v 2.4 M 15 7 v 2.4")
        outline("M 9.8 4.2 V 2.8 h 4.4 v 1.4")
        wash("M 7.5 17.4 c 1.4 -0.9 3 -1.5 4.5 -1.5 s 3.1 0.6 4.5 1.5 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        mark("M 9.6 18.8 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 12.8 19.4 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 11.3 17.5 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
    }

    /** Syrup · شراب - code `syrup`, 1,410 products. Sheet accent #0E8A5F. */
    val FormSyrup: ImageVector = form("FormSyrup") {
        wash("M 3.5 13.5 h 9.5 V 20 a 2 2 0 0 1 -2 2 H 5.5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 3.5 13.5 h 9.5 V 20 a 2 2 0 0 1 -2 2 H 5.5 a 2 2 0 0 1 -2 -2 Z")
        outline("M 6 6 v 2 l -2.5 2.5 V 20 a 2 2 0 0 0 2 2 h 5 a 2 2 0 0 0 2 -2 v -9.5 L 10 8 V 6")
        wash("M 5.5 2.8 h 5 V 6 h -5 Z", 0.11f)
        outline("M 5.5 2.8 h 5 V 6 h -5 Z")
        outline("M 3.5 16.5 c 1.2 -1 2.4 -1 3.7 0 s 2.5 1 3.8 0")
        wash("M 18.5 12.5 c -2.2 0 -3.2 1.6 -3.2 3.2 s 1 3.4 3.2 3.4 s 3.2 -1.8 3.2 -3.4 s -1 -3.2 -3.2 -3.2 Z", 0.11f)
        outline("M 18.5 12.5 c -2.2 0 -3.2 1.6 -3.2 3.2 s 1 3.4 3.2 3.4 s 3.2 -1.8 3.2 -3.4 s -1 -3.2 -3.2 -3.2 Z")
        outline("M 18.5 12.5 V 4.5")
    }

    /** Solution · محلول - code `solution`, 974 products. Sheet accent #0E8A5F. */
    val FormSolution: ImageVector = form("FormSolution") {
        wash("M 9.5 10.5 l -5.2 8.7 a 1.8 1.8 0 0 0 1.6 2.8 h 12.2 a 1.8 1.8 0 0 0 1.6 -2.8 l -5.2 -8.7 Z", 0.11f)
        outline("M 9.5 10.5 l -5.2 8.7 a 1.8 1.8 0 0 0 1.6 2.8 h 12.2 a 1.8 1.8 0 0 0 1.6 -2.8 l -5.2 -8.7 Z")
        outline("M 9.5 10.5 V 3.5 M 14.5 10.5 V 3.5 M 8.5 3.5 h 7")
        outline("M 7.2 16.5 c 1.6 -1.2 3.2 -1.2 4.8 0 s 3.2 1.2 4.8 0")
        mark("M 9.7 19.2 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 13.1 18.6 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
    }

    /** Sachet · أكياس - code `sachet`, 753 products. Sheet accent #D97706. */
    val FormSachet: ImageVector = form("FormSachet") {
        wash("M 5.5 5.3 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 V 18.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 Z", 0.11f)
        outline("M 5.5 5.3 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 l 1.3 -1.7 l 1.3 1.7 V 18.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 l -1.3 1.7 l -1.3 -1.7 Z")
        outline("M 8.5 10 h 7")
        outline("M 8.5 13 h 4.5")
        mark("M 14.2 15.8 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 12.3 16.8 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 15.7 17.2 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
    }

    /** Eye drops/ophthalmic · قطرة عين - code `eye drops ophthalmic`, 726 products. Sheet accent #0284C7. */
    val FormEyeDropsOphthalmic: ImageVector = form("FormEyeDropsOphthalmic") {
        wash("M 2.5 11 c 2.3 -4 5.7 -6 9.5 -6 s 7.2 2 9.5 6 c -2.3 4 -5.7 6 -9.5 6 s -7.2 -2 -9.5 -6 Z", 0.11f)
        outline("M 2.5 11 c 2.3 -4 5.7 -6 9.5 -6 s 7.2 2 9.5 6 c -2.3 4 -5.7 6 -9.5 6 s -7.2 -2 -9.5 -6 Z")
        outline("M 12 8.2 a 2.8 2.8 0 1 0 0 5.6 a 2.8 2.8 0 0 0 0 -5.6 Z")
        mark("M 11 11 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        outline("M 12 1.8 v 1.4 M 7 3 l 0.9 1.1 M 17 3 l -0.9 1.1")
        mark("M 12 18.3 c 1.1 1.5 1.8 2.3 1.8 3 a 1.8 1.8 0 0 1 -3.6 0 c 0 -0.7 0.7 -1.5 1.8 -3 Z")
    }

    /** Spray · بخاخ (سبراي) - code `spray`, 636 products. Sheet accent #0891B2. */
    val FormSpray: ImageVector = form("FormSpray") {
        wash("M 9.5 12.5 h 9 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 9.5 12.5 h 9 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z")
        outline("M 11.2 12.5 v -2 h 5.6 v 2")
        wash("M 10.5 10.5 V 6.5 h 7 v 4 Z", 0.11f)
        outline("M 10.5 10.5 V 6.5 h 7 v 4 Z")
        outline("M 10.5 7.8 H 8.2 V 5.8 h 2.3")
        outline("M 5.6 4.8 L 3.4 3.6 M 5.6 7 H 2.8 M 5.6 9.2 L 3.4 10.4")
        outline("M 9.5 16.6 c 1.5 -1 3 -1 4.5 0 s 3 1 4.5 0")
    }

    /** Suspension · شراب معلق - code `suspension`, 476 products. Sheet accent #0E8A5F. */
    val FormSuspension: ImageVector = form("FormSuspension") {
        wash("M 6.5 12 h 11 V 20 a 2 2 0 0 1 -2 2 h -7 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 6.5 12 h 11 V 20 a 2 2 0 0 1 -2 2 h -7 a 2 2 0 0 1 -2 -2 Z")
        outline("M 9 5.6 v 2.2 L 6.5 10.5 V 20 a 2 2 0 0 0 2 2 h 7 a 2 2 0 0 0 2 -2 v -9.5 L 15 7.8 V 5.6")
        wash("M 8.3 2.5 h 7.4 v 3.1 H 8.3 Z", 0.11f)
        outline("M 8.3 2.5 h 7.4 v 3.1 H 8.3 Z")
        mark("M 9.2 15 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 12.6 14.4 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 11 17.6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 14.1 18.3 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 9 19.2 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        outline("M 3.6 10 c -1 2.2 -1 5.2 0 7.4")
        outline("M 20.4 10 c 1 2.2 1 5.2 0 7.4")
    }

    /** Shampoo · شامبو - code `shampoo`, 461 products. Sheet accent #DB2777. */
    val FormShampoo: ImageVector = form("FormShampoo") {
        wash("M 7.5 9.5 a 2 2 0 0 1 2 -2 h 5 a 2 2 0 0 1 2 2 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 7.5 9.5 a 2 2 0 0 1 2 -2 h 5 a 2 2 0 0 1 2 2 V 20 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z")
        wash("M 9.8 7.5 V 4.8 a 1 1 0 0 1 1 -1 h 2.4 a 1 1 0 0 1 1 1 v 2.7 Z", 0.11f)
        outline("M 9.8 7.5 V 4.8 a 1 1 0 0 1 1 -1 h 2.4 a 1 1 0 0 1 1 1 v 2.7 Z")
        outline("M 13.2 4.2 h 2.3")
        outline("M 9.8 14.6 c 1.2 -1 2.4 -1 3.6 0 s 1.7 1 1.8 0")
        outline("M 17.3 6 a 1.7 1.7 0 1 0 3.4 0 a 1.7 1.7 0 1 0 -3.4 0 Z")
        outline("M 19.2 10.6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 16.6 2.8 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
    }

    /** Paste · معجون - code `paste`, 458 products. Sheet accent #DB2777. */
    val FormPaste: ImageVector = form("FormPaste") {
        rotated(-35f, 12f, 12f) {
            wash("M 2.5 10.8 h 9.6 c 0.6 0 1 0.4 1 1 v 0.2 c 0 0.6 -0.4 1 -1 1 H 2.5 a 1.2 1.2 0 0 1 0 -2.2 Z", 0.11f)
            outline("M 2.5 10.8 h 9.6 c 0.6 0 1 0.4 1 1 v 0.2 c 0 0.6 -0.4 1 -1 1 H 2.5 a 1.2 1.2 0 0 1 0 -2.2 Z")
            wash("M 12.8 10 h 8.4 c 0.5 0 0.8 0.3 0.8 0.8 v 2.4 c 0 0.5 -0.3 0.8 -0.8 0.8 h -8.4 Z", 0.11f)
            outline("M 12.8 10 h 8.4 c 0.5 0 0.8 0.3 0.8 0.8 v 2.4 c 0 0.5 -0.3 0.8 -0.8 0.8 h -8.4 Z")
            outline("M 14.8 10 V 7.8 M 17 10 V 7.8 M 19.2 10 V 7.8")
            outline("M 13.8 6.2 c 1.5 -1.4 3 -1.4 4.4 0 s 2.4 1.2 3.6 0")
        }
    }

    /** Drops · نقط - code `drops`, 440 products. Sheet accent #0284C7. */
    val FormDrops: ImageVector = form("FormDrops") {
        wash("M 10 8.2 v 7.6 l 2 2.4 l 2 -2.4 V 8.2 Z", 0.11f)
        outline("M 10 8.2 v 7.6 l 2 2.4 l 2 -2.4 V 8.2 Z")
        wash("M 8.2 6.3 h 7.6 v 1.9 H 8.2 Z", 0.11f)
        outline("M 8.2 6.3 h 7.6 v 1.9 H 8.2 Z")
        wash("M 10.2 6.3 V 3.2 a 1.8 1.8 0 0 1 3.6 0 v 3.1 Z", 0.11f)
        outline("M 10.2 6.3 V 3.2 a 1.8 1.8 0 0 1 3.6 0 v 3.1 Z")
        wash("M 10 12.5 h 4 v 3.3 l -2 2.4 l -2 -2.4 Z", 0.11f)
        mark("M 12 19.2 c 1 1.2 1.6 1.9 1.6 2.5 a 1.6 1.6 0 0 1 -3.2 0 c 0 -0.6 0.6 -1.3 1.6 -2.5 Z")
    }

    /** Stick/balm · ستيك / بلسم مرطب - code `stick balm`, 439 products. Sheet accent #DB2777. */
    val FormStickBalm: ImageVector = form("FormStickBalm") {
        wash("M 6.5 14.5 h 11 v 5.5 a 2 2 0 0 1 -2 2 h -7 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 6.5 14.5 h 11 v 5.5 a 2 2 0 0 1 -2 2 h -7 a 2 2 0 0 1 -2 -2 Z")
        wash("M 8.5 14.5 V 8.5 L 14 3.4 l 1.5 1.5 v 9.6 Z", 0.11f)
        outline("M 8.5 14.5 V 8.5 L 14 3.4 l 1.5 1.5 v 9.6 Z")
        outline("M 8.5 8.5 L 14 3.4")
        wash("M 7.8 14.5 h 8.4 v -1.2 H 7.8 Z", 0.11f)
        outline("M 7.8 14.5 h 8.4 v -1.2 H 7.8 Z")
        outline("M 9.5 18.2 h 5")
    }

    /** Ointment · مرهم - code `ointment`, 397 products. Sheet accent #DB2777. */
    val FormOintment: ImageVector = form("FormOintment") {
        rotated(-35f, 12f, 12f) {
            wash("M 4.8 7.2 l 10.4 2.8 v 4 L 4.8 16.8 Z", 0.11f)
            outline("M 4.8 7.2 l 10.4 2.8 v 4 L 4.8 16.8 Z")
            wash("M 15.2 10.4 h 3.4 v 3.2 h -3.4 Z", 0.11f)
            outline("M 15.2 10.4 h 3.4 v 3.2 h -3.4 Z")
            wash("M 2.6 6.6 h 2.2 v 10.8 H 2.6 Z", 0.11f)
            outline("M 2.6 6.6 h 2.2 v 10.8 H 2.6 Z")
            outline("M 7.5 10.2 v 3.8")
            outline("M 18.6 12 c 1.2 -1.9 2.4 1.9 3.6 0")
        }
    }

    /** Wash/soap · غسول / صابون - code `wash soap`, 383 products. Sheet accent #DB2777. */
    val FormWashSoap: ImageVector = form("FormWashSoap") {
        wash("M 4.5 11.5 a 2.5 2.5 0 0 1 2.5 -2.5 h 10 a 2.5 2.5 0 0 1 2.5 2.5 v 6 a 2.5 2.5 0 0 1 -2.5 2.5 H 7 a 2.5 2.5 0 0 1 -2.5 -2.5 Z", 0.11f)
        outline("M 4.5 11.5 a 2.5 2.5 0 0 1 2.5 -2.5 h 10 a 2.5 2.5 0 0 1 2.5 2.5 v 6 a 2.5 2.5 0 0 1 -2.5 2.5 H 7 a 2.5 2.5 0 0 1 -2.5 -2.5 Z")
        outline("M 8.5 14.5 h 7")
        outline("M 7 5 a 2 2 0 1 0 4 0 a 2 2 0 1 0 -4 0 Z")
        outline("M 13.1 4.6 a 1.4 1.4 0 1 0 2.8 0 a 1.4 1.4 0 1 0 -2.8 0 Z")
        outline("M 17.2 6.8 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 5.4 7.5 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
    }

    /** Inhalation · مستحضر استنشاق - code `inhalation`, 238 products. Sheet accent #0891B2. */
    val FormInhalation: ImageVector = form("FormInhalation") {
        wash("M 10.2 9.4 C 10.2 7.6 8.4 6.8 7 8.4 C 5 10.6 3.4 15 3.5 18 c 0.1 1.6 1.2 2.6 2.7 2.4 c 2.2 -0.3 4 -1.8 4 -4.2 Z", 0.11f)
        outline("M 10.2 9.4 C 10.2 7.6 8.4 6.8 7 8.4 C 5 10.6 3.4 15 3.5 18 c 0.1 1.6 1.2 2.6 2.7 2.4 c 2.2 -0.3 4 -1.8 4 -4.2 Z")
        wash("M 13.8 9.4 c 0 -1.8 1.8 -2.6 3.2 -1 c 2 2.2 3.6 6.6 3.5 9.6 c -0.1 1.6 -1.2 2.6 -2.7 2.4 c -2.2 -0.3 -4 -1.8 -4 -4.2 Z", 0.11f)
        outline("M 13.8 9.4 c 0 -1.8 1.8 -2.6 3.2 -1 c 2 2.2 3.6 6.6 3.5 9.6 c -0.1 1.6 -1.2 2.6 -2.7 2.4 c -2.2 -0.3 -4 -1.8 -4 -4.2 Z")
        outline("M 12 2.8 v 8")
        outline("M 12 10.8 l -1.7 1.7 M 12 10.8 l 1.7 1.7")
    }

    /** Extended-release capsule · كبسولات ممتدة المفعول - code `extended release capsule`, 234 products. Sheet accent #0284C7. */
    val FormExtendedReleaseCapsule: ImageVector = form("FormExtendedReleaseCapsule") {
        rotated(-45f, 9.5f, 9.5f) {
            wash("M 5 6.5 h 5 v 6 H 5 a 3 3 0 0 1 0 -6 Z", 0.11f)
            outline("M 5 6.5 h 9 a 3 3 0 0 1 0 6 H 5 a 3 3 0 0 1 0 -6 Z")
            outline("M 10 6.5 v 6")
        }
        mark("M 6.1 8.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 7.7 10.4 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        wash("M 18 13.8 a 4.2 4.2 0 1 0 0 8.4 a 4.2 4.2 0 0 0 0 -8.4 Z", 0.11f)
        outline("M 18 13.8 a 4.2 4.2 0 1 0 0 8.4 a 4.2 4.2 0 0 0 0 -8.4 Z")
        outline("M 18 16 v 2.2 l 1.4 0.9")
    }

    /** Emulsion · مستحلب - code `emulsion`, 225 products. Sheet accent #0E8A5F. */
    val FormEmulsion: ImageVector = form("FormEmulsion") {
        wash("M 12 8.6 a 6.4 6.4 0 1 0 0 12.8 a 6.4 6.4 0 0 0 0 -12.8 Z", 0.11f)
        outline("M 12 8.6 a 6.4 6.4 0 1 0 0 12.8 a 6.4 6.4 0 0 0 0 -12.8 Z")
        outline("M 9.8 9.3 V 3.2 M 14.2 9.3 V 3.2 M 8.8 3.2 h 6.4")
        outline("M 6.2 15.2 c 1.5 -1 3 -1 4.4 0 s 3 1 4.4 0 s 2.2 -0.4 2.8 0")
        outline("M 8.2 18 a 1.4 1.4 0 1 0 2.8 0 a 1.4 1.4 0 1 0 -2.8 0 Z")
        outline("M 13.5 18.4 a 1.1 1.1 0 1 0 2.2 0 a 1.1 1.1 0 1 0 -2.2 0 Z")
        mark("M 11.4 16.9 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Granules · حبيبات - code `granules`, 215 products. Sheet accent #D97706. */
    val FormGranules: ImageVector = form("FormGranules") {
        wash("M 3.2 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 3.2 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        wash("M 9.4 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 9.4 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        wash("M 15.6 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 15.6 18.2 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        wash("M 6.3 12.9 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 6.3 12.9 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        wash("M 12.5 12.9 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 12.5 12.9 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        wash("M 9.4 7.6 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z", 0.11f)
        outline("M 9.4 7.6 a 2.6 2.6 0 1 0 5.2 0 a 2.6 2.6 0 1 0 -5.2 0 Z")
        mark("M 2.1 8 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 20 8.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 5.6 4.4 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Nasal preparation · بخاخ / نقط أنف - code `nasal preparation`, 209 products. Sheet accent #0284C7. */
    val FormNasalPreparation: ImageVector = form("FormNasalPreparation") {
        wash("M 8 12.5 h 8 V 20 a 2 2 0 0 1 -2 2 h -4 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 8 12.5 h 8 V 20 a 2 2 0 0 1 -2 2 h -4 a 2 2 0 0 1 -2 -2 Z")
        outline("M 5.5 10.2 h 13")
        outline("M 12 10.2 V 6.6")
        outline("M 10.8 6.6 V 4.2 h 2.4 v 2.4")
        outline("M 7.8 3.2 L 6.4 2 M 16.2 3.2 L 17.6 2 M 12 2 v 0.01")
        outline("M 8 16.6 c 1.3 -0.9 2.6 -0.9 4 0 s 2.6 0.9 4 0")
    }

    /** Extended-release tablet · أقراص ممتدة المفعول - code `extended release tablet`, 204 products. Sheet accent #0284C7. */
    val FormExtendedReleaseTablet: ImageVector = form("FormExtendedReleaseTablet") {
        wash("M 3 8 v 2.4 c 0 2 3.2 3.6 7 3.6 s 7 -1.6 7 -3.6 V 8", 0.11f)
        outline("M 3 8 v 2.4 c 0 2 3.2 3.6 7 3.6 s 7 -1.6 7 -3.6 V 8")
        wash("M 3 8 c 0 -2 3.2 -3.6 7 -3.6 s 7 1.6 7 3.6 s -3.2 3.6 -7 3.6 S 3 10 3 8 Z", 0.11f)
        outline("M 3 8 c 0 -2 3.2 -3.6 7 -3.6 s 7 1.6 7 3.6 s -3.2 3.6 -7 3.6 S 3 10 3 8 Z")
        outline("M 6 9.8 l 8 -3.6")
        wash("M 18 13.8 a 4.2 4.2 0 1 0 0 8.4 a 4.2 4.2 0 0 0 0 -8.4 Z", 0.11f)
        outline("M 18 13.8 a 4.2 4.2 0 1 0 0 8.4 a 4.2 4.2 0 0 0 0 -8.4 Z")
        outline("M 18 16 v 2.2 l 1.4 0.9")
    }

    /** Soft capsule · كبسولات جيلاتينية - code `soft capsule`, 187 products. Sheet accent #0284C7. */
    val FormSoftCapsule: ImageVector = form("FormSoftCapsule") {
        rotated(-35f, 12f, 12f) {
            wash("M 12 6.4 c 5 0 9 2.4 9 5.6 s -4 5.6 -9 5.6 s -9 -2.4 -9 -5.6 s 4 -5.6 9 -5.6 Z", 0.11f)
            outline("M 12 6.4 c 5 0 9 2.4 9 5.6 s -4 5.6 -9 5.6 s -9 -2.4 -9 -5.6 s 4 -5.6 9 -5.6 Z")
            outline("M 6.6 9.6 c 1.4 -1 3 -1.5 4.7 -1.6")
        }
        mark("M 12.6 11.2 c -1.1 1.4 -1.7 2.2 -1.7 2.9 a 1.7 1.7 0 0 0 3.4 0 c 0 -0.7 -0.6 -1.5 -1.7 -2.9 Z")
    }

    /** Wipes · مناديل مبللة - code `wipes`, 182 products. Sheet accent #DB2777. */
    val FormWipes: ImageVector = form("FormWipes") {
        wash("M 5 11.5 h 14 V 19 a 2 2 0 0 1 -2 2 H 7 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 5 11.5 h 14 V 19 a 2 2 0 0 1 -2 2 H 7 a 2 2 0 0 1 -2 -2 Z")
        wash("M 4 8.7 h 16 v 2.8 H 4 Z", 0.11f)
        outline("M 4 8.7 h 16 v 2.8 H 4 Z")
        wash("M 8.5 8.7 V 4.3 c 1.1 0.9 2.2 0.9 3.3 0 s 2.2 -0.9 3.7 0 V 8.7 Z", 0.11f)
        outline("M 8.5 8.7 V 4.3 c 1.1 0.9 2.2 0.9 3.3 0 s 2.2 -0.9 3.7 0 V 8.7 Z")
        outline("M 8.5 16 h 7")
    }

    /** Ear drops · قطرة أذن - code `ear drops`, 152 products. Sheet accent #0284C7. */
    val FormEarDrops: ImageVector = form("FormEarDrops") {
        wash("M 9.5 16.5 c 0 2.1 1.4 3.5 3 3.5 c 1.8 0 3.2 -1.4 3.2 -3.2 c 0 -1.6 -1 -2.5 -1.5 -3.6 c -0.5 -1.1 -0.1 -2.2 0.8 -3.4 a 5.2 5.2 0 1 0 -9.2 -3.4", 0.11f)
        outline("M 9.5 16.5 c 0 2.1 1.4 3.5 3 3.5 c 1.8 0 3.2 -1.4 3.2 -3.2 c 0 -1.6 -1 -2.5 -1.5 -3.6 c -0.5 -1.1 -0.1 -2.2 0.8 -3.4 a 5.2 5.2 0 1 0 -9.2 -3.4")
        outline("M 8.5 9.2 a 2.4 2.4 0 0 1 3.6 2.1")
        mark("M 19 11.6 c 1.1 1.4 1.8 2.3 1.8 3.1 a 1.8 1.8 0 1 1 -3.6 0 c 0 -0.8 0.7 -1.7 1.8 -3.1 Z")
    }

    /** Suppository · لبوس - code `suppository`, 148 products. Sheet accent #4F46E5. */
    val FormSuppository: ImageVector = form("FormSuppository") {
        rotated(30f, 12f, 12f) {
            wash("M 12 2.5 c 2.8 2.4 4.5 5.4 4.5 9 V 19 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 v -7.5 c 0 -3.6 1.7 -6.6 4.5 -9 Z", 0.11f)
            outline("M 12 2.5 c 2.8 2.4 4.5 5.4 4.5 9 V 19 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 v -7.5 c 0 -3.6 1.7 -6.6 4.5 -9 Z")
            outline("M 9.7 12 v 5")
            outline("M 7.5 17.6 h 9")
        }
    }

    /** Orodispersible/dispersible tablet · أقراص سريعة الذوبان بالفم - code `orodispersible dispersible tablet`, 112 products. Sheet accent #0284C7. */
    val FormOrodispersibleDispersibleTablet: ImageVector = form("FormOrodispersibleDispersibleTablet") {
        wash("M 3.5 8 c 0 -2.4 3.8 -4.2 8.5 -4.2 s 8.5 1.8 8.5 4.2 s -3.8 4.2 -8.5 4.2 S 3.5 10.4 3.5 8 Z", 0.11f)
        outline("M 3.5 8 c 0 -2.4 3.8 -4.2 8.5 -4.2 s 8.5 1.8 8.5 4.2 s -3.8 4.2 -8.5 4.2 S 3.5 10.4 3.5 8 Z")
        outline("M 7 9.6 l 9 -3.2")
        mark("M 7.6 15 c 0.9 1.2 1.4 1.9 1.4 2.5 a 1.4 1.4 0 0 1 -2.8 0 c 0 -0.6 0.5 -1.3 1.4 -2.5 Z")
        mark("M 12.2 16.2 c 0.7 0.9 1 1.4 1 1.9 a 1 1 0 0 1 -2 0 c 0 -0.5 0.3 -1 1 -1.9 Z")
        mark("M 16.6 15 c 0.9 1.2 1.4 1.9 1.4 2.5 a 1.4 1.4 0 0 1 -2.8 0 c 0 -0.6 0.5 -1.3 1.4 -2.5 Z")
        mark("M 9.1 20.6 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 13.5 21 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
    }

    /** Chewable tablet · أقراص للمضغ - code `chewable tablet`, 110 products. Sheet accent #0284C7. */
    val FormChewableTablet: ImageVector = form("FormChewableTablet") {
        wash("M 12 3.5 a 8.5 8.5 0 1 0 8.5 8.5 a 3.5 3.5 0 0 1 -3.2 -3.2 A 3.5 3.5 0 0 1 12 3.5 Z", 0.11f)
        outline("M 12 3.5 a 8.5 8.5 0 1 0 8.5 8.5 a 3.5 3.5 0 0 1 -3.2 -3.2 A 3.5 3.5 0 0 1 12 3.5 Z")
        outline("M 6.8 12.6 h 6.6")
        mark("M 18.2 4.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 20.3 7 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 15.4 3 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Foam · فوم - code `foam`, 109 products. Sheet accent #DB2777. */
    val FormFoam: ImageVector = form("FormFoam") {
        wash("M 8.5 14.5 h 7 V 20 a 1.5 1.5 0 0 1 -1.5 1.5 h -4 A 1.5 1.5 0 0 1 8.5 20 Z", 0.11f)
        outline("M 8.5 14.5 h 7 V 20 a 1.5 1.5 0 0 1 -1.5 1.5 h -4 A 1.5 1.5 0 0 1 8.5 20 Z")
        wash("M 6.2 11.2 a 3.2 3.2 0 0 1 0.6 -6.2 a 4.2 4.2 0 0 1 7.6 -0.8 a 3.6 3.6 0 0 1 3.6 3.3 a 3.1 3.1 0 0 1 0.3 5.7 Z", 0.11f)
        outline("M 6.2 11.2 a 3.2 3.2 0 0 1 0.6 -6.2 a 4.2 4.2 0 0 1 7.6 -0.8 a 3.6 3.6 0 0 1 3.6 3.3 a 3.1 3.1 0 0 1 0.3 5.7 Z")
        outline("M 9.5 14.5 v -1.2 h 5 v 1.2")
        outline("M 8.5 18 c 1.2 -0.9 2.3 -0.9 3.5 0 s 2.3 0.9 3.5 0")
    }

    /** Semisolid · مستحضر شبه صلب - code `semisolid`, 87 products. Sheet accent #DB2777. Sheet note: يُفضل إعادة تصنيفه إلى كريم/جل/مرهم */
    val FormSemisolid: ImageVector = form("FormSemisolid") {
        wash("M 3.5 15.5 h 17 V 19 a 2.2 2.2 0 0 1 -2.2 2.2 H 5.7 A 2.2 2.2 0 0 1 3.5 19 Z", 0.11f)
        outline("M 3.5 15.5 h 17 V 19 a 2.2 2.2 0 0 1 -2.2 2.2 H 5.7 A 2.2 2.2 0 0 1 3.5 19 Z")
        wash("M 6 15.5 c 0.6 -3 3 -4.8 6 -4.8 s 5.4 1.8 6 4.8 Z", 0.11f)
        outline("M 6 15.5 c 0.6 -3 3 -4.8 6 -4.8 s 5.4 1.8 6 4.8")
        wash("M 9.8 11.2 l 1.6 -3.4 l 3 1.6 l -1.6 3.4 Z", 0.11f)
        outline("M 9.8 11.2 l 1.6 -3.4 l 3 1.6 l -1.6 3.4 Z")
        outline("M 13.5 9.2 l 5.6 -5.4")
        outline("M 7.6 18.3 h 8.8")
    }

    /** Patch · لصقة طبية - code `patch`, 72 products. Sheet accent #4F46E5. */
    val FormPatch: ImageVector = form("FormPatch") {
        wash("M 5 4 h 10.5 l 5 5 v 10 a 1.5 1.5 0 0 1 -1.5 1.5 H 5 A 1.5 1.5 0 0 1 3.5 19 V 5.5 A 1.5 1.5 0 0 1 5 4 Z", 0.11f)
        outline("M 5 4 h 10.5 l 5 5 v 10 a 1.5 1.5 0 0 1 -1.5 1.5 H 5 A 1.5 1.5 0 0 1 3.5 19 V 5.5 A 1.5 1.5 0 0 1 5 4 Z")
        outline("M 15.5 4 v 3.5 A 1.5 1.5 0 0 0 17 9 h 3.5")
        wash("M 7.8 14 a 4 4 0 1 0 8 0 a 4 4 0 1 0 -8 0 Z", 0.11f)
        outline("M 7.8 14 a 4 4 0 1 0 8 0 a 4 4 0 1 0 -8 0 Z")
        outline("M 9.6 14 c 0.9 -0.8 1.7 -0.8 2.4 0 s 1.5 0.8 2.4 0")
    }

    /** Aerosol · بخاخ (إيروسول) - code `aerosol`, 48 products. Sheet accent #0891B2. */
    val FormAerosol: ImageVector = form("FormAerosol") {
        wash("M 7.5 10 h 9 V 20 a 1.5 1.5 0 0 1 -1.5 1.5 H 9 A 1.5 1.5 0 0 1 7.5 20 Z", 0.11f)
        outline("M 7.5 10 h 9 V 20 a 1.5 1.5 0 0 1 -1.5 1.5 H 9 A 1.5 1.5 0 0 1 7.5 20 Z")
        wash("M 7.5 10 c 0 -1.6 1.7 -2.5 4.5 -2.5 s 4.5 0.9 4.5 2.5 Z", 0.11f)
        outline("M 7.5 10 c 0 -1.6 1.7 -2.5 4.5 -2.5 s 4.5 0.9 4.5 2.5 Z")
        outline("M 10.5 7.5 V 5 h 3 v 2.5")
        outline("M 10.5 5 h -2.2")
        outline("M 8.2 14.5 h 7.6")
        mark("M 4.1 3.5 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 2.4 5.8 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 5.1 6.6 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 3 2.4 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Lozenge · أقراص استحلاب - code `lozenge`, 39 products. Sheet accent #0284C7. */
    val FormLozenge: ImageVector = form("FormLozenge") {
        wash("M 7 12 c 0 -2.6 2.2 -4.6 5 -4.6 s 5 2 5 4.6 s -2.2 4.6 -5 4.6 s -5 -2 -5 -4.6 Z", 0.11f)
        outline("M 7 12 c 0 -2.6 2.2 -4.6 5 -4.6 s 5 2 5 4.6 s -2.2 4.6 -5 4.6 s -5 -2 -5 -4.6 Z")
        wash("M 7 12 l -4.5 -3.2 v 6.4 Z", 0.11f)
        outline("M 7 12 l -4.5 -3.2 v 6.4 Z")
        wash("M 17 12 l 4.5 -3.2 v 6.4 Z", 0.11f)
        outline("M 17 12 l 4.5 -3.2 v 6.4 Z")
        outline("M 9.6 12.6 c 0.9 -1.7 3.9 -1.7 4.8 0")
    }

    /** Sublingual tablet · أقراص تحت اللسان - code `sublingual tablet`, 33 products. Sheet accent #0284C7. */
    val FormSublingualTablet: ImageVector = form("FormSublingualTablet") {
        wash("M 2.8 10.5 c 4.3 -3.6 14.1 -3.6 18.4 0 c -1.1 5.5 -5 8.5 -9.2 8.5 s -8.1 -3 -9.2 -8.5 Z", 0.11f)
        outline("M 2.8 10.5 c 4.3 -3.6 14.1 -3.6 18.4 0 c -1.1 5.5 -5 8.5 -9.2 8.5 s -8.1 -3 -9.2 -8.5 Z")
        wash("M 6.5 13 c 1.4 2 3.2 3 5.5 3 s 4.1 -1 5.5 -3 c -1.8 -1.3 -3.6 -1.9 -5.5 -1.9 s -3.7 0.6 -5.5 1.9 Z", 0.11f)
        wash("M 10.5 13.9 a 1.5 1.5 0 1 0 3 0 a 1.5 1.5 0 1 0 -3 0 Z", 0.11f)
        outline("M 10.5 13.9 a 1.5 1.5 0 1 0 3 0 a 1.5 1.5 0 1 0 -3 0 Z")
        outline("M 12 8.8 V 4.3 M 10.2 6 l 1.8 -1.8 L 13.8 6")
    }

    /** Vaginal tablet/pessary · لبوس / أقراص مهبلية - code `vaginal tablet pessary`, 26 products. Sheet accent #4F46E5. */
    val FormVaginalTabletPessary: ImageVector = form("FormVaginalTabletPessary") {
        wash("M 2 12 a 2.8 2.1 0 1 0 5.6 0 a 2.8 2.1 0 1 0 -5.6 0 Z", 0.11f)
        outline("M 2 12 a 2.8 2.1 0 1 0 5.6 0 a 2.8 2.1 0 1 0 -5.6 0 Z")
        outline("M 3.4 12 h 2.8")
        wash("M 8 9.5 h 8 v 5 H 8 Z", 0.11f)
        outline("M 8 9.5 h 8 v 5 H 8 Z")
        outline("M 16 12 h 4.2")
        outline("M 20.2 9.6 v 4.8")
        outline("M 16 8.5 v 7")
        outline("M 10 9.5 v 5")
    }

    /** Nebuliser solution · محلول / أمبولات جلسات استنشاق - code `nebuliser solution`, 24 products. Sheet accent #0891B2. */
    val FormNebuliserSolution: ImageVector = form("FormNebuliserSolution") {
        wash("M 7.5 11.5 h 9 V 19 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 7.5 11.5 h 9 V 19 a 2 2 0 0 1 -2 2 h -5 a 2 2 0 0 1 -2 -2 Z")
        outline("M 7.5 15.5 c 1.5 -1 3 -1 4.5 0 s 3 1 4.5 0")
        outline("M 9.8 11.5 V 8.2 h 8.2 a 2 2 0 0 1 2 2 v 1.3")
        outline("M 18 8.2 V 6.2")
        outline("M 4 5.5 c -1 -1.3 -1 -2.7 0 -4 M 7 6.5 c -1 -1.3 -1 -2.7 0 -4 M 10 5.5 c -1 -1.3 -1 -2.7 0 -4")
    }

    /** Effervescent tablet · أقراص فوارة - code `effervescent tablet`, 12 products. Sheet accent #0284C7. */
    val FormEffervescentTablet: ImageVector = form("FormEffervescentTablet") {
        wash("M 6 7.5 h 12 l -1.5 12 a 2 2 0 0 1 -2 1.7 h -5 A 2 2 0 0 1 7.5 19.5 Z", 0.11f)
        outline("M 6 7.5 h 12 l -1.5 12 a 2 2 0 0 1 -2 1.7 h -5 A 2 2 0 0 1 7.5 19.5 Z")
        outline("M 6.6 12.2 c 1.6 -1.1 3.2 -1.1 5.4 0 s 3.8 1.1 5.4 0")
        wash("M 9.5 18.2 a 2.5 1.4 0 1 0 5 0 a 2.5 1.4 0 1 0 -5 0 Z", 0.11f)
        outline("M 9.5 18.2 a 2.5 1.4 0 1 0 5 0 a 2.5 1.4 0 1 0 -5 0 Z")
        outline("M 9.8 15 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
        outline("M 12.9 15.6 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 11.1 3.6 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 14.9 2.8 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 8.1 2.4 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 11 6 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Mouthwash · غسول فم / مضمضة - code `mouthwash`, 4 products. Sheet accent #0E8A5F. */
    val FormMouthwash: ImageVector = form("FormMouthwash") {
        wash("M 7.6 3.6 c 1.8 -0.5 3 0.4 4.4 0.4 s 2.6 -0.9 4.4 -0.4 c 2.3 0.6 3.1 2.9 2.6 5.6 c -0.4 2.4 -1 3.5 -1.3 6 c -0.3 2.3 -0.7 4.2 -2 4.2 c -1.6 0 -1.3 -3.6 -3.7 -3.6 S 9.8 20.4 8.2 20.4 c -1.3 0 -1.7 -1.9 -2 -4.2 c -0.3 -2.5 -0.9 -3.6 -1.3 -6 c -0.5 -2.7 0.3 -5 2.7 -5.6 Z", 0.11f)
        outline("M 7.6 3.6 c 1.8 -0.5 3 0.4 4.4 0.4 s 2.6 -0.9 4.4 -0.4 c 2.3 0.6 3.1 2.9 2.6 5.6 c -0.4 2.4 -1 3.5 -1.3 6 c -0.3 2.3 -0.7 4.2 -2 4.2 c -1.6 0 -1.3 -3.6 -3.7 -3.6 S 9.8 20.4 8.2 20.4 c -1.3 0 -1.7 -1.9 -2 -4.2 c -0.3 -2.5 -0.9 -3.6 -1.3 -6 c -0.5 -2.7 0.3 -5 2.7 -5.6 Z")
        outline("M 8 10.5 c 1.4 -1 2.7 -1 4 0 s 2.6 1 4 0")
        mark("M 20 2.4 l 0.5 1.5 l 1.5 0.5 l -1.5 0.5 l -0.5 1.5 l -0.5 -1.5 l -1.5 -0.5 l 1.5 -0.5 Z")
    }

    /** Chewing gum · لبان طبي - code `chewing gum`, 3 products. Sheet accent #4F46E5. */
    val FormChewingGum: ImageVector = form("FormChewingGum") {
        wash("M 10.5 8.2 a 5 5 0 1 0 10 0 a 5 5 0 1 0 -10 0 Z", 0.11f)
        outline("M 10.5 8.2 a 5 5 0 1 0 10 0 a 5 5 0 1 0 -10 0 Z")
        outline("M 12.8 6.6 c 0.5 -0.9 1.3 -1.5 2.3 -1.7")
        rotated(-18f, 8.5f, 17f) {
            wash("M 3 13.8 h 11 a 1.5 1.5 0 0 1 1.5 1.5 v 3.4 a 1.5 1.5 0 0 1 -1.5 1.5 H 3 a 1.5 1.5 0 0 1 -1.5 -1.5 v -3.4 A 1.5 1.5 0 0 1 3 13.8 Z", 0.11f)
            outline("M 3 13.8 h 11 a 1.5 1.5 0 0 1 1.5 1.5 v 3.4 a 1.5 1.5 0 0 1 -1.5 1.5 H 3 a 1.5 1.5 0 0 1 -1.5 -1.5 v -3.4 A 1.5 1.5 0 0 1 3 13.8 Z")
            outline("M 6 13.8 l -1 6.4 M 9 13.8 l -1 6.4 M 12 13.8 l -1 6.4")
        }
        mark("M 19.8 15.2 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 21 12.6 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Metered-dose inhaler · بخاخة استنشاق - code `metered dose inhaler`, 1 products. Sheet accent #0891B2. */
    val FormMeteredDoseInhaler: ImageVector = form("FormMeteredDoseInhaler") {
        wash("M 4.5 9.5 h 9.5 v 5.5 h 4.5 a 1 1 0 0 1 1 1 V 19 a 1 1 0 0 1 -1 1 H 5.5 a 1 1 0 0 1 -1 -1 Z", 0.11f)
        outline("M 4.5 9.5 h 9.5 v 5.5 h 4.5 a 1 1 0 0 1 1 1 V 19 a 1 1 0 0 1 -1 1 H 5.5 a 1 1 0 0 1 -1 -1 Z")
        wash("M 6.2 2.8 h 6.1 V 9.5 H 6.2 Z", 0.11f)
        outline("M 6.2 2.8 h 6.1 V 9.5 H 6.2 Z")
        outline("M 6.2 5.6 h 6.1")
        mark("M 20.7 13 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 20.5 16.4 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 21.5 14.6 a 0.5 0.5 0 1 0 1 0 a 0.5 0.5 0 1 0 -1 0 Z")
    }

    /** Powder for oral suspension · بودرة لعمل شراب - code `powder for oral suspension`, 2 products. Sheet accent #D97706. Sheet note: تم توحيد الكود ودمج صف الـ free text */
    val FormPowderForOralSuspension: ImageVector = form("FormPowderForOralSuspension") {
        wash("M 3 12.8 h 10 V 20 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 3 12.8 h 10 V 20 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z")
        outline("M 5.6 5.8 v 2.2 L 3 10.8 V 20 a 2 2 0 0 0 2 2 h 6 a 2 2 0 0 0 2 -2 v -9.2 L 10.4 8 V 5.8")
        wash("M 4.6 2.8 h 7.8 v 3 H 4.6 Z", 0.11f)
        outline("M 4.6 2.8 h 7.8 v 3 H 4.6 Z")
        wash("M 3 17 c 2 -1.2 3.5 -1.8 5 -1.8 s 3 0.6 5 1.8 V 20 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        mark("M 5.2 18.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 8.8 19.4 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 7.4 17.4 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
        mark("M 18.3 4.5 c 1.1 1.4 1.8 2.3 1.8 3.1 a 1.8 1.8 0 1 1 -3.6 0 c 0 -0.8 0.7 -1.7 1.8 -3.1 Z")
        outline("M 18.3 11.2 v 3.6 M 16.6 13.3 l 1.7 1.7 l 1.7 -1.7")
    }

    /** Oral solution · محلول للفم - code `oral solution`, no products today. Sheet accent #0E8A5F. Sheet note: تم توحيد الكود - بدون منتجات */
    val FormOralSolution: ImageVector = form("FormOralSolution") {
        wash("M 6 5 h 12 l -1.5 14.5 a 2 2 0 0 1 -2 1.8 h -5 a 2 2 0 0 1 -2 -1.8 Z", 0.11f)
        outline("M 6 5 h 12 l -1.5 14.5 a 2 2 0 0 1 -2 1.8 h -5 a 2 2 0 0 1 -2 -1.8 Z")
        outline("M 5 5 h 14")
        outline("M 7.2 10.5 c 1.7 -1.2 3.4 -1.2 4.8 0 s 3.2 1.2 4.8 0")
        outline("M 7.3 13.5 h 2 M 7.5 16.5 h 2 M 7.7 19.3 h 1.4")
        mark("M 13.1 16 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
    }

    /** Oral suspension · شراب معلق - code `oral suspension`, no products today. Sheet accent #0E8A5F. Sheet note: مكرر مع suspension - يُفضل حذفه */
    val FormOralSuspension: ImageVector = form("FormOralSuspension") {
        rotated(-35f, 12f, 12f) {
            wash("M 6.5 9 h 10.5 a 1 1 0 0 1 1 1 v 4 a 1 1 0 0 1 -1 1 H 6.5 Z", 0.11f)
            outline("M 6.5 9 h 10.5 a 1 1 0 0 1 1 1 v 4 a 1 1 0 0 1 -1 1 H 6.5 Z")
            outline("M 18 11.2 h 3.2 v 1.6 H 18")
            outline("M 6.5 7.4 v 7.2")
            outline("M 6.5 12 H 3 M 3 10.2 v 3.6")
            outline("M 10 9 v 1.2 M 13 9 v 1.2 M 16 9 v 1.2")
            mark("M 8.8 12.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
            mark("M 11.8 11.9 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
            mark("M 13.9 13 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        }
    }

    /** Ophthalmic · مستحضر للعين - code `ophthalmic`, no products today. Sheet accent #0284C7. Sheet note: تم تصحيح Capitalization - بدون منتجات */
    val FormOphthalmic: ImageVector = form("FormOphthalmic") {
        wash("M 9 9.5 c 0 -1.7 1.2 -2.5 3 -2.5 s 3 0.8 3 2.5 V 19 a 2 2 0 0 1 -2 2 h -2 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 9 9.5 c 0 -1.7 1.2 -2.5 3 -2.5 s 3 0.8 3 2.5 V 19 a 2 2 0 0 1 -2 2 h -2 a 2 2 0 0 1 -2 -2 Z")
        outline("M 10.6 7 V 4.6 L 12 2.4 l 1.4 2.2 V 7")
        outline("M 9.8 14 c 0.6 -1 1.4 -1.5 2.2 -1.5 s 1.6 0.5 2.2 1.5 c -0.6 1 -1.4 1.5 -2.2 1.5 s -1.6 -0.5 -2.2 -1.5 Z")
        mark("M 11.3 14 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 18.6 7.6 c 1 1.3 1.6 2.1 1.6 2.8 a 1.6 1.6 0 0 1 -3.2 0 c 0 -0.7 0.6 -1.5 1.6 -2.8 Z")
    }

    /** Solid · مستحضر صلب - code `solid`, no products today. Sheet accent #0284C7. Sheet note: تم تصحيح Capitalization - يُفضل حذفه */
    val FormSolid: ImageVector = form("FormSolid") {
        wash("M 3 6.5 a 2 2 0 0 1 2 -2 h 14 a 2 2 0 0 1 2 2 v 11 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z", 0.11f)
        outline("M 3 6.5 a 2 2 0 0 1 2 -2 h 14 a 2 2 0 0 1 2 2 v 11 a 2 2 0 0 1 -2 2 H 5 a 2 2 0 0 1 -2 -2 Z")
        wash("M 5.2 9.6 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z", 0.11f)
        outline("M 5.2 9.6 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z")
        wash("M 12.8 9.6 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z", 0.11f)
        outline("M 12.8 9.6 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z")
        wash("M 5.2 14.8 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z", 0.11f)
        outline("M 5.2 14.8 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z")
        wash("M 12.8 14.8 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z", 0.11f)
        outline("M 12.8 14.8 a 3 2.1 0 1 0 6 0 a 3 2.1 0 1 0 -6 0 Z")
        outline("M 6.8 9.6 h 2.8")
        outline("M 14.4 14.8 h 2.8")
    }

    /** Ball / piece · كرة / قطعة - code `ball`. */
    val FormBall: ImageVector = form("FormBall") {
        wash("M 6.4 12.4 a 5.6 5.6 0 1 0 11.2 0 a 5.6 5.6 0 1 0 -11.2 0 Z")
        outline("M 6.4 12.4 a 5.6 5.6 0 1 0 11.2 0 a 5.6 5.6 0 1 0 -11.2 0 Z")
        outline("M 8.8 9.8 a 4.2 4.2 0 0 1 3 -1.4")
        outline("M 7 19.6 c 2.6 1.4 7.4 1.4 10 0")
    }

    /** Gummy / candy · جيلي / حلوى - code `gummy`. */
    val FormGummy: ImageVector = form("FormGummy") {
        wash("M 9 8.4 h 6 a 3.6 3.6 0 0 1 0 7.2 h -6 a 3.6 3.6 0 0 1 0 -7.2 Z")
        outline("M 9 8.4 h 6 a 3.6 3.6 0 0 1 0 7.2 h -6 a 3.6 3.6 0 0 1 0 -7.2 Z")
        outline("M 9 8.4 L 5.4 6.6 V 17.4 L 9 15.6")
        outline("M 15 8.4 L 18.6 6.6 V 17.4 L 15 15.6")
        mark("M 10.6 11 h 2.8")
    }

    /** Oral film · فيلم فموي - code `oral film`. */
    val FormOralFilm: ImageVector = form("FormOralFilm") {
        wash("M 5.4 9.4 h 9 a 1.2 1.2 0 0 1 1.2 1.2 v 3.6 a 1.2 1.2 0 0 1 -1.2 1.2 h -9 a 1.2 1.2 0 0 1 -1.2 -1.2 v -3.6 a 1.2 1.2 0 0 1 1.2 -1.2 Z")
        outline("M 5.4 9.4 h 9 a 1.2 1.2 0 0 1 1.2 1.2 v 3.6 a 1.2 1.2 0 0 1 -1.2 1.2 h -9 a 1.2 1.2 0 0 1 -1.2 -1.2 v -3.6 a 1.2 1.2 0 0 1 1.2 -1.2 Z")
        outline("M 15.6 12.4 c 2.2 -0.6 3.4 -1.8 3.4 -3.6 v 4.2 a 1.8 1.8 0 0 1 -1.8 1.8 h -1.4")
        mark("M 7.4 11.8 h 3.6")
    }

    /** Elixir · إكسير - code `elixir`. */
    val FormElixir: ImageVector = form("FormElixir") {
        wash("M 8.6 10.6 h 6.8 v 7.4 a 2.4 2.4 0 0 1 -2.4 2.4 h -2 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 8.6 10.6 h 6.8 v 7.4 a 2.4 2.4 0 0 1 -2.4 2.4 h -2 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 10.6 10.6 v -2.6 h 2.8 v 2.6")
        outline("M 9.8 6.2 h 4.4 a 1.2 1.2 0 0 1 1.2 1.2 v 0.6 h -6.8 v -0.6 a 1.2 1.2 0 0 1 1.2 -1.2 Z")
        mark("M 12 14.2 l 0.55 1.35 1.35 0.55 -1.35 0.55 -0.55 1.35 -0.55 -1.35 -1.35 -0.55 1.35 -0.55 Z")
    }

    /** Vaginal ring · حلقة مهبلية - code `vaginal ring`. */
    val FormVaginalRing: ImageVector = form("FormVaginalRing") {
        wash("M 6 12 a 6 6 0 1 0 12 0 a 6 6 0 1 0 -12 0 Z")
        outline("M 6 12 a 6 6 0 1 0 12 0 a 6 6 0 1 0 -12 0 Z")
        outline("M 9.4 12 a 2.6 2.6 0 1 1 5.2 0 a 2.6 2.6 0 1 1 -5.2 0 Z")
        outline("M 7.4 9.2 a 5.2 5.2 0 0 1 2.4 -1.6")
    }

    /** Intrauterine device · جهاز داخل الرحم - code `intrauterine device`. */
    val FormIntrauterineDevice: ImageVector = form("FormIntrauterineDevice") {
        outline("M 7 6.4 H 17")
        outline("M 12 6.4 V 14.2")
        outline("M 12 14.2 c 0 2.6 -2 2.6 -2 4.4")
        outline("M 12 14.2 c 0 2.6 2 2.6 2 4.4")
        mark("M 10.8 5.2 h 2.4 v 2.4 h -2.4 Z")
    }

    /** Medicated nail lacquer · طلاء أظافر طبي - code `nail lacquer`. */
    val FormNailLacquer: ImageVector = form("FormNailLacquer") {
        wash("M 7.4 13.4 h 9.2 a 1.4 1.4 0 0 1 1.4 1.4 v 3 a 2.4 2.4 0 0 1 -2.4 2.4 h -7.2 a 2.4 2.4 0 0 1 -2.4 -2.4 v -3 a 1.4 1.4 0 0 1 1.4 -1.4 Z")
        outline("M 7.4 13.4 h 9.2 a 1.4 1.4 0 0 1 1.4 1.4 v 3 a 2.4 2.4 0 0 1 -2.4 2.4 h -7.2 a 2.4 2.4 0 0 1 -2.4 -2.4 v -3 a 1.4 1.4 0 0 1 1.4 -1.4 Z")
        outline("M 10.4 13.4 v -1.6 h 3.2 v 1.6")
        outline("M 9.8 4.2 h 4.4 a 1 1 0 0 1 1 1 v 6.6 h -6.4 v -6.6 a 1 1 0 0 1 1 -1 Z")
        mark("M 9.4 17.2 c 1.4 -1 2.8 -1 4.2 0")
    }

    /** Implant · غرسة - code `implant`. */
    val FormImplant: ImageVector = form("FormImplant") {
        wash("M 12 3.4 a 1.9 1.9 0 0 1 1.9 1.9 v 13.4 a 1.9 1.9 0 0 1 -3.8 0 V 5.3 A 1.9 1.9 0 0 1 12 3.4 Z")
        outline("M 12 3.4 a 1.9 1.9 0 0 1 1.9 1.9 v 13.4 a 1.9 1.9 0 0 1 -3.8 0 V 5.3 A 1.9 1.9 0 0 1 12 3.4 Z")
        outline("M 10.1 7.6 h 3.8")
        outline("M 10.1 15.4 h 3.8")
        mark("M 10.1 11.5 h 3.8")
    }

    /** Enema · حقنة شرجية - code `enema`. */
    val FormEnema: ImageVector = form("FormEnema") {
        wash("M 7.6 16 a 4.4 4.4 0 1 1 8.8 0 a 4.4 4.4 0 1 1 -8.8 0 Z")
        outline("M 7.6 16 a 4.4 4.4 0 1 1 8.8 0 a 4.4 4.4 0 1 1 -8.8 0 Z")
        outline("M 12 11.6 V 7.4 a 1.6 1.6 0 0 1 1.6 -1.6 h 1.2")
        mark("M 12 15 c -0.9 1.2 -1.4 1.9 -1.4 2.4 a 1.4 1.4 0 0 0 2.8 0 c 0 -0.5 -0.5 -1.2 -1.4 -2.4 Z")
    }

    /** Paint · دهان - code `paint`. */
    val FormPaint: ImageVector = form("FormPaint") {
        wash("M 6.6 14.6 h 10.8 v 3.4 a 2.4 2.4 0 0 1 -2.4 2.4 h -6 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 6.6 14.6 h 10.8 v 3.4 a 2.4 2.4 0 0 1 -2.4 2.4 h -6 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 12 14.6 V 9.4")
        outline("M 10.6 9.4 h 2.8 v -2.2 h -2.8 Z")
        mark("M 10.2 4.2 h 3.6 a 1.4 1.4 0 0 1 1.4 1.4 v 1.6 h -6.4 v -1.6 a 1.4 1.4 0 0 1 1.4 -1.4 Z")
    }

    /** Vaginal douche · غسول مهبلي - code `douche`. */
    val FormDouche: ImageVector = form("FormDouche") {
        wash("M 5.4 16.8 a 4.2 4.2 0 1 1 8.4 0 a 4.2 4.2 0 1 1 -8.4 0 Z")
        outline("M 5.4 16.8 a 4.2 4.2 0 1 1 8.4 0 a 4.2 4.2 0 1 1 -8.4 0 Z")
        outline("M 9.6 12.8 V 8.2 a 1.4 1.4 0 0 1 1.4 -1.4 h 0.6 a 1.4 1.4 0 0 1 1.4 1.4 v 4.6")
        mark("M 16.4 9.4 h 2.6")
        mark("M 16.8 6.6 h 3.2")
        mark("M 16.4 12.2 h 2.6")
    }

    /** Peel-off mask · ماسك - code `mask`. */
    val FormMask: ImageVector = form("FormMask") {
        wash("M 7.4 5.4 h 9.2 a 2.2 2.2 0 0 1 2.2 2.2 v 5.6 a 2.2 2.2 0 0 1 -2.2 2.2 h -9.2 a 2.2 2.2 0 0 1 -2.2 -2.2 v -5.6 a 2.2 2.2 0 0 1 2.2 -2.2 Z")
        outline("M 7.4 5.4 h 9.2 a 2.2 2.2 0 0 1 2.2 2.2 v 5.6 a 2.2 2.2 0 0 1 -2.2 2.2 h -9.2 a 2.2 2.2 0 0 1 -2.2 -2.2 v -5.6 a 2.2 2.2 0 0 1 2.2 -2.2 Z")
        outline("M 12.2 15.4 c 0 2.4 0.6 3.4 2.4 3.4 h 2.6 a 2.2 2.2 0 0 0 2.2 -2.2 v -1.2")
        mark("M 8.4 9.6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 13.6 9.6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
    }

    /** Nutritional drink · مشروب / تغذية أنبوبية - code `nutritional drink`. */
    val FormNutritionalDrink: ImageVector = form("FormNutritionalDrink") {
        wash("M 6.4 7.6 h 11.2 l -1.3 11.4 a 1.8 1.8 0 0 1 -1.8 1.6 h -5 a 1.8 1.8 0 0 1 -1.8 -1.6 Z")
        outline("M 6.4 7.6 h 11.2 l -1.3 11.4 a 1.8 1.8 0 0 1 -1.8 1.6 h -5 a 1.8 1.8 0 0 1 -1.8 -1.6 Z")
        outline("M 7.1 12.4 h 9.8")
        outline("M 13.6 7.6 L 16.2 2.8")
    }

    /** Liniment · مرهم سائل - code `liniment`. */
    val FormLiniment: ImageVector = form("FormLiniment") {
        wash("M 9.2 11.6 h 5.6 v 6.8 a 2.4 2.4 0 0 1 -2.4 2.4 h -0.8 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 9.2 11.6 h 5.6 v 6.8 a 2.4 2.4 0 0 1 -2.4 2.4 h -0.8 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 10.4 11.6 v -2.4 h 3.2 v 2.4")
        outline("M 9.8 7.2 h 4.4 a 1 1 0 0 1 1 1 v 1 h -6.4 v -1 a 1 1 0 0 1 1 -1 Z")
        mark("M 2.8 12.8 c 1.6 -1.8 3.2 -1.8 4.8 0")
        mark("M 2.8 17.2 c 1.6 -1.8 3.2 -1.8 4.8 0")
    }
    /** Pesticide · مبيد - code `pesticide`. */
    val FormPesticide: ImageVector = form("FormPesticide") {
        wash("M 7.6 12.6 h 6.6 a 1.4 1.4 0 0 1 1.4 1.4 v 5 a 2.4 2.4 0 0 1 -2.4 2.4 h -4.6 a 2.4 2.4 0 0 1 -2.4 -2.4 v -5 a 1.4 1.4 0 0 1 1.4 -1.4 Z")
        outline("M 7.6 12.6 h 6.6 a 1.4 1.4 0 0 1 1.4 1.4 v 5 a 2.4 2.4 0 0 1 -2.4 2.4 h -4.6 a 2.4 2.4 0 0 1 -2.4 -2.4 v -5 a 1.4 1.4 0 0 1 1.4 -1.4 Z")
        outline("M 9.6 12.6 v -2.2 h 2.6 v 2.2")
        outline("M 12.2 10.4 h 2.4 a 1.2 1.2 0 0 1 1.2 1.2 v 1")
        outline("M 9.6 10.4 l -2.2 1.4")
        mark("M 17.4 6.6 h 2.6")
        mark("M 18 4 h 2.8")
        mark("M 17.4 9.2 h 2.6")
    }

    /** Kit / set · طقم / مجموعة - code `kit`. */
    val FormKit: ImageVector = form("FormKit") {
        wash("M 4.4 13.2 h 15.2 a 1.6 1.6 0 0 1 1.6 1.6 v 3.8 a 1.6 1.6 0 0 1 -1.6 1.6 h -15.2 a 1.6 1.6 0 0 1 -1.6 -1.6 v -3.8 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 4.4 13.2 h 15.2 a 1.6 1.6 0 0 1 1.6 1.6 v 3.8 a 1.6 1.6 0 0 1 -1.6 1.6 h -15.2 a 1.6 1.6 0 0 1 -1.6 -1.6 v -3.8 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 6.6 13.2 v -2.4 a 1.2 1.2 0 0 1 1.2 -1.2 h 1.4 a 1.2 1.2 0 0 1 1.2 1.2 v 2.4")
        outline("M 6.8 9.6 h 3.4")
        outline("M 12.8 13.2 v -4 a 1.2 1.2 0 0 1 1.2 -1.2 h 2.2 a 1.2 1.2 0 0 1 1.2 1.2 v 4")
        mark("M 13.6 7.2 h 3 v 0.8 h -3 Z")
    }

    /** Device accessory · جهاز / مستلزم - code `device accessory`. */
    val FormDeviceAccessory: ImageVector = form("FormDeviceAccessory") {
        wash("M 4.6 6.6 h 9.6 a 1.6 1.6 0 0 1 1.6 1.6 v 6 a 1.6 1.6 0 0 1 -1.6 1.6 h -9.6 a 1.6 1.6 0 0 1 -1.6 -1.6 v -6 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 4.6 6.6 h 9.6 a 1.6 1.6 0 0 1 1.6 1.6 v 6 a 1.6 1.6 0 0 1 -1.6 1.6 h -9.6 a 1.6 1.6 0 0 1 -1.6 -1.6 v -6 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 6 9.4 h 6.8")
        outline("M 15.8 11.2 h 1 a 1.6 1.6 0 0 1 1.6 1.6 v 1.6")
        outline("M 16.2 14.6 h 4.6 a 1 1 0 0 1 1 1 v 2 a 1 1 0 0 1 -1 1 h -4.6 a 1 1 0 0 1 -1 -1 v -2 a 1 1 0 0 1 1 -1 Z")
        mark("M 17 18.6 v 1.8")
        mark("M 20 18.6 v 1.8")
    }

    /** Dressing · ضمادة / شاش طبي - code `dressing`. */
    val FormDressing: ImageVector = form("FormDressing") {
        wash("M 5 8.4 h 14 a 1.6 1.6 0 0 1 1.6 1.6 v 4.4 a 1.6 1.6 0 0 1 -1.6 1.6 h -14 a 1.6 1.6 0 0 1 -1.6 -1.6 v -4.4 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 5 8.4 h 14 a 1.6 1.6 0 0 1 1.6 1.6 v 4.4 a 1.6 1.6 0 0 1 -1.6 1.6 h -14 a 1.6 1.6 0 0 1 -1.6 -1.6 v -4.4 a 1.6 1.6 0 0 1 1.6 -1.6 Z")
        outline("M 7.6 14 l 2.6 -4")
        outline("M 10.8 14 l 2.6 -4")
        outline("M 14 14 l 2.6 -4")
        outline("M 17.2 14 l 1.4 -2.2")
    }

    /** Wax · شمع - code `wax`. */
    val FormWax: ImageVector = form("FormWax") {
        wash("M 5.8 11.4 c 0 -1.4 1.1 -2.2 2.4 -2.2 h 7.6 c 1.3 0 2.4 0.8 2.4 2.2 v 5.6 a 2.2 2.2 0 0 1 -2.2 2.2 h -8 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 5.8 11.4 c 0 -1.4 1.1 -2.2 2.4 -2.2 h 7.6 c 1.3 0 2.4 0.8 2.4 2.2 v 5.6 a 2.2 2.2 0 0 1 -2.2 2.2 h -8 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 9.4 9.2 c 0 -2.2 3.2 -2.2 3.2 0")
        outline("M 15.2 9.6 v 2.4 a 1.3 1.3 0 0 0 2.6 0 v -2.4")
    }

    /** Milk powder · مسحوق لبن - code `milk powder`. */
    val FormMilkPowder: ImageVector = form("FormMilkPowder") {
        wash("M 6.6 10 h 10.8 v 8.2 a 2.2 2.2 0 0 1 -2.2 2.2 h -6.4 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 6.6 10 h 10.8 v 8.2 a 2.2 2.2 0 0 1 -2.2 2.2 h -6.4 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 6.6 12.4 h 10.8")
        mark("M 9.4 7.6 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 12.6 6.6 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
        mark("M 14.4 8.6 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
    }

    /** Surgical scrub · غسول جراحي - code `surgical scrub`. */
    val FormSurgicalScrub: ImageVector = form("FormSurgicalScrub") {
        wash("M 7.4 12.4 h 7 v 6.4 a 2.2 2.2 0 0 1 -2.2 2.2 h -2.6 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 7.4 12.4 h 7 v 6.4 a 2.2 2.2 0 0 1 -2.2 2.2 h -2.6 a 2.2 2.2 0 0 1 -2.2 -2.2 Z")
        outline("M 10.2 12.4 v -2.6 h 2.2 v 2.6")
        outline("M 10.2 9.8 h -2 a 1.2 1.2 0 0 1 -1.2 -1.2 v -0.8")
        outline("M 12.4 9.8 h 1.6 a 1.2 1.2 0 0 0 1.2 -1.2 v -0.6")
        mark("M 17.4 6.6 a 0.9 0.9 0 1 0 1.8 0 a 0.9 0.9 0 1 0 -1.8 0 Z")
        mark("M 18.8 10 a 0.7 0.7 0 1 0 1.4 0 a 0.7 0.7 0 1 0 -1.4 0 Z")
    }

    /** Bath fizzy · فوّارة حمام - code `bath fizzy`. */
    val FormBathFizzy: ImageVector = form("FormBathFizzy") {
        wash("M 4.4 14.6 a 5.4 5.4 0 1 0 10.8 0 a 5.4 5.4 0 1 0 -10.8 0 Z")
        outline("M 4.4 14.6 a 5.4 5.4 0 1 0 10.8 0 a 5.4 5.4 0 1 0 -10.8 0 Z")
        outline("M 6.6 11.8 a 4 4 0 0 1 2.8 -1.4")
        mark("M 16.6 8.6 a 1 1 0 1 0 2 0 a 1 1 0 1 0 -2 0 Z")
        mark("M 15.4 5.2 a 0.8 0.8 0 1 0 1.6 0 a 0.8 0.8 0 1 0 -1.6 0 Z")
        mark("M 19.2 4.4 a 0.6 0.6 0 1 0 1.2 0 a 0.6 0.6 0 1 0 -1.2 0 Z")
    }

    /** Filter bag · كيس شاي / فلتر - code `filter bag`. */
    val FormFilterBag: ImageVector = form("FormFilterBag") {
        wash("M 6.6 9.6 h 9 l -0.9 8.4 a 1.6 1.6 0 0 1 -1.6 1.4 h -4.4 a 1.6 1.6 0 0 1 -1.6 -1.4 Z")
        outline("M 6.6 9.6 h 9 l -0.9 8.4 a 1.6 1.6 0 0 1 -1.6 1.4 h -4.4 a 1.6 1.6 0 0 1 -1.6 -1.4 Z")
        outline("M 11.1 9.6 v -3")
        outline("M 11.1 6.6 h 3.4 v 2.4 h -3.4 Z")
        mark("M 8 13.4 h 6")
    }

    /** Personal care · مستحضر عناية - code `personal care`. */
    val FormPersonalCare: ImageVector = form("FormPersonalCare") {
        wash("M 6.6 12.4 h 10.8 v 5.6 a 2.4 2.4 0 0 1 -2.4 2.4 h -6 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 6.6 12.4 h 10.8 v 5.6 a 2.4 2.4 0 0 1 -2.4 2.4 h -6 a 2.4 2.4 0 0 1 -2.4 -2.4 Z")
        outline("M 7.4 12.4 v -1.8 a 1.2 1.2 0 0 1 1.2 -1.2 h 6.8 a 1.2 1.2 0 0 1 1.2 1.2 v 1.8")
        mark("M 16.8 5 l 0.6 1.5 1.5 0.6 -1.5 0.6 -0.6 1.5 -0.6 -1.5 -1.5 -0.6 1.5 -0.6 Z")
    }
    /** Every glyph keyed by the canonical form code the pack stores, so a row can draw its own. */
    val byCode: Map<String, ImageVector> = mapOf(
        "cream" to FormCream,
        "viscous liquid" to FormViscousLiquid,
        "liquid" to FormLiquid,
        "film coated tablet" to FormFilmCoatedTablet,
        "tablet" to FormTablet,
        "gel" to FormGel,
        "lotion" to FormLotion,
        "capsule" to FormCapsule,
        "powder" to FormPowder,
        "injection infusion solution" to FormInjectionInfusionSolution,
        "oil" to FormOil,
        "powder for injection infusion" to FormPowderForInjectionInfusion,
        "syrup" to FormSyrup,
        "solution" to FormSolution,
        "sachet" to FormSachet,
        "eye drops ophthalmic" to FormEyeDropsOphthalmic,
        "spray" to FormSpray,
        "suspension" to FormSuspension,
        "shampoo" to FormShampoo,
        "paste" to FormPaste,
        "drops" to FormDrops,
        "stick balm" to FormStickBalm,
        "ointment" to FormOintment,
        "wash soap" to FormWashSoap,
        "inhalation" to FormInhalation,
        "extended release capsule" to FormExtendedReleaseCapsule,
        "emulsion" to FormEmulsion,
        "granules" to FormGranules,
        "nasal preparation" to FormNasalPreparation,
        "extended release tablet" to FormExtendedReleaseTablet,
        "soft capsule" to FormSoftCapsule,
        "wipes" to FormWipes,
        "ear drops" to FormEarDrops,
        "suppository" to FormSuppository,
        "orodispersible dispersible tablet" to FormOrodispersibleDispersibleTablet,
        "chewable tablet" to FormChewableTablet,
        "foam" to FormFoam,
        "semisolid" to FormSemisolid,
        "patch" to FormPatch,
        "aerosol" to FormAerosol,
        "lozenge" to FormLozenge,
        "sublingual tablet" to FormSublingualTablet,
        "vaginal tablet pessary" to FormVaginalTabletPessary,
        "nebuliser solution" to FormNebuliserSolution,
        "effervescent tablet" to FormEffervescentTablet,
        "mouthwash" to FormMouthwash,
        "chewing gum" to FormChewingGum,
        "metered dose inhaler" to FormMeteredDoseInhaler,
        "powder for oral suspension" to FormPowderForOralSuspension,
        "oral solution" to FormOralSolution,
        "oral suspension" to FormOralSuspension,
        "ophthalmic" to FormOphthalmic,
        "solid" to FormSolid,
        "ball" to FormBall,
        "gummy" to FormGummy,
        "oral film" to FormOralFilm,
        "elixir" to FormElixir,
        "vaginal ring" to FormVaginalRing,
        "intrauterine device" to FormIntrauterineDevice,
        "nail lacquer" to FormNailLacquer,
        "implant" to FormImplant,
        "enema" to FormEnema,
        "paint" to FormPaint,
        "douche" to FormDouche,
        "mask" to FormMask,
        "nutritional drink" to FormNutritionalDrink,
        "liniment" to FormLiniment,
        "pesticide" to FormPesticide,
        "kit" to FormKit,
        "device accessory" to FormDeviceAccessory,
        "dressing" to FormDressing,
        "wax" to FormWax,
        "milk powder" to FormMilkPowder,
        "surgical scrub" to FormSurgicalScrub,
        "bath fizzy" to FormBathFizzy,
        "filter bag" to FormFilterBag,
        "personal care" to FormPersonalCare,
    )
}

/** Builds one sheet glyph: 24 grid, 24dp box, no mirroring. */
private fun form(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f).apply(block).build()

/** A plain stroke: the sheet's thin 1.35 weight, round caps and joins. */
private fun ImageVector.Builder.outline(d: String) = addPath(
    pathData = PathParser().parsePathString(d).toNodes(),
    fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 1.35f,
    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)

/** The sheet's duotone wash: a fill with no outline of its own; the outline path that follows
 *  in the same icon draws the edge, exactly as the sheet does it. */
private fun ImageVector.Builder.wash(d: String, alpha: Float = 0.11f) = addPath(
    pathData = PathParser().parsePathString(d).toNodes(),
    fill = SolidColor(Color.Black.copy(alpha = alpha)), stroke = null)

/** A solid accent mark, drawn without an outline. */
private fun ImageVector.Builder.mark(d: String) = addPath(
    pathData = PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black))

/** A sub-group the sheet rotates (the tilted tablet, the falling drop). */
private fun ImageVector.Builder.rotated(degrees: Float, pivotX: Float, pivotY: Float,
    block: ImageVector.Builder.() -> Unit): ImageVector.Builder {
    // This Compose's addGroup has no block parameter: the group is opened, the paths are added, and
    // clearGroup() closes it. Same shape as PdRouteIcons.kt, which is the pattern already in the tree.
    addGroup(rotate = degrees, pivotX = pivotX, pivotY = pivotY)
    block()
    clearGroup()
    return this
}
