package com.younes.ypharma.ui.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * ypharma outline icon set: single-weight outline, 24 grid, stroke 1.8.
 */
private fun yp(pathData: String, stroke: Float = 1.8f): ImageVector =
    ImageVector.Builder(name = "yp", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f)
        .addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes(),
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = stroke,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
        .build()

object YpIcons {
    // Standard UI Glyphs
    val Gear = yp("M18.79,9.92 L21.16,10.39 L21.16,13.61 L18.79,14.08 L18.27,15.33 L19.62,17.33 L17.33,19.62 L15.33,18.27 L14.08,18.79 L13.61,21.16 L10.39,21.16 L9.92,18.79 L8.67,18.27 L6.67,19.62 L4.38,17.33 L5.73,15.33 L5.21,14.08 L2.84,13.61 L2.84,10.39 L5.21,9.92 L5.73,8.67 L4.38,6.67 L6.67,4.38 L8.67,5.73 L9.92,5.21 L10.39,2.84 L13.61,2.84 L14.08,5.21 L15.33,5.73 L17.33,4.38 L19.62,6.67 L18.27,8.67 Z M15,12 A3,3 0 1 0 9,12 A3,3 0 1 0 15,12 Z")
    val Camera = yp("M3.5,9.5 A2,2 0 0 1 5.5,7.5 L8,7.5 L9.5,5 L14.5,5 L16,7.5 L18.5,7.5 A2,2 0 0 1 20.5,9.5 L20.5,17.5 A2,2 0 0 1 18.5,19.5 L5.5,19.5 A2,2 0 0 1 3.5,17.5 Z M15.4,13.2 A3.4,3.4 0 1 0 8.6,13.2 A3.4,3.4 0 1 0 15.4,13.2 Z")
    val Eye = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 C15.5,5.5 19,7.5 21.5,12 C19,16.5 15.5,18.5 12,18.5 C8.5,18.5 5,16.5 2.5,12 Z M15,12 A3,3 0 1 0 9,12 A3,3 0 1 0 15,12 Z")
    val EyeOff = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 C15.5,5.5 19,7.5 21.5,12 C19,16.5 15.5,18.5 12,18.5 C8.5,18.5 5,16.5 2.5,12 Z M15,12 A3,3 0 1 0 9,12 A3,3 0 1 0 15,12 Z M4,4 L20,20")
    val Clipboard = yp("M8.8,4.6 L7,4.6 A2,2 0 0 0 5,6.6 L5,19.5 A2,2 0 0 0 7,21.5 L17,21.5 A2,2 0 0 0 19,19.5 L19,6.6 A2,2 0 0 0 17,4.6 L15.2,4.6 M10.2,2.8 L13.8,2.8 A1.2,1.2 0 0 1 15,4 L15,5.2 A1.2,1.2 0 0 1 13.8,6.4 L10.2,6.4 A1.2,1.2 0 0 1 9,5.2 L9,4 A1.2,1.2 0 0 1 10.2,2.8 Z M8,11.4 L9.1,12.5 L11,10.2 M13.2,11.4 L16,11.4 M8,16.4 L9.1,17.5 L11,15.2 M13.2,16.4 L16,16.4")
    val Chart = yp("M4,4 L4,20 L20,20 M9,16 L9,12.5 M13,16 L13,8 M17,16 L17,10.5")
    val Chat = yp("M5,4.5 L19,4.5 A2,2 0 0 1 21,6.5 L21,14.5 A2,2 0 0 1 19,16.5 L11,16.5 L6.5,20.5 L6.5,16.5 L5,16.5 A2,2 0 0 1 3,14.5 L3,6.5 A2,2 0 0 1 5,4.5 Z M8,9 L16,9 M8,12.4 L13,12.4")
    val ArrowOut = yp("M10,5 L6,5 A2,2 0 0 0 4,7 L4,18 A2,2 0 0 0 6,20 L17,20 A2,2 0 0 0 19,18 L19,14 M14,4 L20,4 L20,10 M20,4 L11,13")
    val ArrowLeft = yp("M19,12 L5,12 M11,6 L5,12 L11,18")
    val ArrowRight = yp("M5,12 L19,12 M13,6 L19,12 L13,18")
    val Thumb = yp("M4,11 L7,11 L7,20 L4,20 Z M7,11 L10.8,4.2 C12.8,3.8 14,5.2 13.6,6.8 L13,9.5 L18,9.5 A2,2 0 0 1 20,12 L19,18 A2.5,2.5 0 0 1 16.5,20.2 L7,20.2")
    val ThumbDown = yp("M4,13 L7,13 L7,4 L4,4 Z M7,13 L10.8,19.8 C12.8,20.2 14,18.8 13.6,17.2 L13,14.5 L18,14.5 A2,2 0 0 0 20,12 L19,6 A2.5,2.5 0 0 0 16.5,3.8 L7,3.8")
    val Bell = yp("M6,10 A6,6 0 0 1 18,10 L18,13.6 L19.8,17 L4.2,17 L6,13.6 Z M10,19.8 A2,2 0 0 0 14,19.8")
    val Search = yp("M17,10.5 A6.5,6.5 0 1 0 4,10.5 A6.5,6.5 0 1 0 17,10.5 Z M15.3,15.3 L20,20")
    val Calculator = yp("M7.4,2.5 L16.6,2.5 A2.4,2.4 0 0 1 19,4.9 L19,19.1 A2.4,2.4 0 0 1 16.6,21.5 L7.4,21.5 A2.4,2.4 0 0 1 5,19.1 L5,4.9 A2.4,2.4 0 0 1 7.4,2.5 Z M8.2,5.6 L15.8,5.6 L15.8,9 L8.2,9 Z M8.7,12.6 L8.71,12.6 M12,12.6 L12.01,12.6 M15.3,12.6 L15.31,12.6 M8.7,15.4 L8.71,15.4 M12,15.4 L12.01,15.4 M15.3,15.4 L15.31,15.4 M8.7,18.2 L8.71,18.2 M12,18.2 L12.01,18.2 M15.3,18.2 L15.31,18.2")
    val Interactions = yp("M3.68,6.79 L6.79,3.68 A2.5,2.5 0 0 1 10.32,7.21 L7.21,10.32 A2.5,2.5 0 0 1 3.68,6.79 Z M13.68,16.79 L16.79,13.68 A2.5,2.5 0 0 1 20.32,17.21 L17.21,20.32 A2.5,2.5 0 0 1 13.68,16.79 Z M14.2,7.2 L10.6,12 L13.4,12 L9.8,16.8")
    val PriceTag = yp("M3.5,12.5 L12,4 L20,4 L20,12 L11.5,20.5 Z M15.6,8.4 L15.61,8.4")
    val Menu = yp("M4,6.5 L20,6.5 M4,12 L20,12 M4,17.5 L20,17.5")
    val Community = yp("M12.2,8.4 A3.2,3.2 0 1 0 5.8,8.4 A3.2,3.2 0 1 0 12.2,8.4 Z M3,20 A6,6 0 0 1 15,20 M15.6,5.4 A3,3 0 0 1 15.6,11.4 M17.4,14.2 A6,6 0 0 1 21,20")
    val WarningTriangle = yp("M12,3.6 L21,19.6 L3,19.6 Z M12,10 L12,14.2 M12,16.8 L12.01,16.8")
    val AlertCircle = yp("M21,12 A9,9 0 1 0 3,12 A9,9 0 1 0 21,12 Z M12,7.2 L12,12.6 M12,16.2 L12.01,16.2")
    val SwapArrows = yp("M4.02,8.28 A8.8,8.8 0 0 1 19.98,8.28 M21.14,5.09 L19.98,8.28 M16.78,7.12 L19.98,8.28 M19.98,15.72 A8.8,8.8 0 0 1 4.02,15.72 M2.86,18.91 L4.02,15.72 M7.22,16.88 L4.02,15.72 M9.03,12 L12,9.03 A2.1,2.1 0 0 1 14.97,12 L12,14.97 A2.1,2.1 0 0 1 9.03,12 Z")
    val Fingerprint = yp("M4,12 A8,8 0 0 1 20,12 L20,13.5 M4,12 L4,16 M7,17.5 L7,12 A5,5 0 0 1 17,12 L17,16.5 M10,20 L10,12 A2,2 0 0 1 14,12 L14,18.5")
    val Padlock = yp("M7.4,10.5 L16.6,10.5 A2.4,2.4 0 0 1 19,12.9 L19,18.6 A2.4,2.4 0 0 1 16.6,21 L7.4,21 A2.4,2.4 0 0 1 5,18.6 L5,12.9 A2.4,2.4 0 0 1 7.4,10.5 Z M8,10.5 L8,7.5 A4,4 0 0 1 16,7.5 L16,10.5 M12,15.2 L12.01,15.2 M12,15.2 L12,17.4")
    val Thermometer = yp("M10,13.6 L10,5.6 A2,2 0 0 1 14,5.6 L14,13.6 A4,4 0 1 1 10,13.6 Z M12,9.5 L12,16 M16.8,5.6 L18.6,5.6 M16.8,9 L18.6,9")
    val Scan = yp("M3,8 L3,5 A2,2 0 0 1 5,3 L8,3 M16,3 L19,3 A2,2 0 0 1 21,5 L21,8 M21,16 L21,19 A2,2 0 0 1 19,21 L16,21 M8,21 L5,21 A2,2 0 0 1 3,19 L3,16 M7.5,8 L7.5,16 M10.5,8 L10.5,16 M13.5,8 L13.5,16 M16.5,8 L16.5,16", 1.8f)
    val ChevronLeft = yp("M14.5,6 L8.5,12 L14.5,18")
    val ChevronRight = yp("M9.5,6 L15.5,12 L9.5,18")
    val ChevronDown = yp("M6,9.5 L12,15.5 L18,9.5")
    val Plus = yp("M12,5 L12,19 M5,12 L19,12")
    val Minus = yp("M5,12 L19,12")
    val Close = yp("M6,6 L18,18 M18,6 L6,18")
    val Bookmark = yp("M6.5,3.5 L17.5,3.5 L17.5,20.5 L12,16.5 L6.5,20.5 Z")
    val Check = yp("M5,12.8 L10,17.5 L19,7")
    val Info = yp("M21,12 A9,9 0 1 0 3,12 A9,9 0 1 0 21,12 Z M12,11 L12,16.5 M12,7.8 L12.01,7.8")
    val Globe = yp("M21,12 A9,9 0 1 0 3,12 A9,9 0 1 0 21,12 Z M3,12 L21,12 M12,3 C8.5,6.5 8.5,17.5 12,21 M12,3 C15.5,6.5 15.5,17.5 12,21")

    // ==========================================
    // DYNAMIC DOSAGE FORMS (الشكل الصيدلاني)
    // ==========================================

    /** Pill / Capsule (أقراص أو كبسولات) */
    val Pill = yp("M5.28,12.78 L12.78,5.28 A4.2,4.2 0 0 1 18.72,11.22 L11.22,18.72 A4.2,4.2 0 0 1 5.28,12.78 Z M9.03,9.03 L14.97,14.97")

    /** Injection / Syringe (حقن وسرنجات) */
    val Syringe = yp("M5.28,18.72 L8.11,15.89 M6.41,14.19 L13.84,6.77 L17.23,10.16 L9.81,17.59 Z M12.42,5.35 L18.65,11.58 M15.54,8.46 L18.01,5.99 M16.17,4.15 L19.85,7.83 M12.28,15.11 L10.87,13.7 M14.4,12.99 L12.99,11.58")

    /** Ampoule / Vial (أمبولات وفيالات) */
    val Ampoule = yp("M12,2.4 L10.6,6.4 L10.6,9.2 C8.2,10.2 7.6,12 7.6,14 L7.6,17.2 A4.4,4.4 0 0 0 16.4,17.2 L16.4,14 C16.4,12 15.8,10.2 13.4,9.2 L13.4,6.4 Z M10.6,7.6 L13.4,7.6 M7.6,14.6 Q9.8,13 12,14.6 Q14.2,16.2 16.4,14.6")

    /** Cream / Ointment / Gel (مرهم، كريم، جل، دهان) */
    val Tube = yp("M6.98,7.88 L5.38,4.87 L9.79,2.53 L11.39,5.53 M6.98,7.88 L9.81,19.39 L19.35,14.32 L11.39,5.53 Z M9.81,19.39 L11.55,22.66 L21.09,17.59 L19.35,14.32")

    /** Syrup / Liquid Bottle (شراب ومحاليل فموية) */
    val SyrupBottle = yp("M9.5,2.6 L14.5,2.6 L14.5,5 L9.5,5 Z M10,5 L10,7.4 L7.5,10 L7.5,19 A2,2 0 0 0 9.5,21 L14.5,21 A2,2 0 0 0 16.5,19 L16.5,10 L14,7.4 L14,5 M7.5,12.4 L16.5,12.4 M7.5,18 L16.5,18 M12,14 L11,15.5 A1.2,1.2 0 1 0 13,15.5 Z")

    /** Eye / Ear Drops (قطرات للعين أو الأذن) */
    val Drops = yp("M9.8,8 L9.8,4.6 A2.2,2.2 0 0 1 14.2,4.6 L14.2,8 M8.6,8 L15.4,8 M10.6,8 L10.6,14.2 L12,17 L13.4,14.2 L13.4,8 M12,18.6 L10.5,20.6 A1.7,1.7 0 1 0 13.5,20.6 Z")

    /** Inhaler / Spray (بخاخات واستنشاق) */
    val Inhaler = yp("M5.5,8 L12.5,8 L12.5,14.4 L16.8,14.4 A1.7,1.7 0 0 1 18.5,16.1 L18.5,18.3 A1.7,1.7 0 0 1 16.8,20 L7.2,20 A1.7,1.7 0 0 1 5.5,18.3 Z M7.5,8 L7.5,3.9 A1.4,1.4 0 0 1 8.9,2.5 L9.1,2.5 A1.4,1.4 0 0 1 10.5,3.9 L10.5,8 M20.4,15.6 L21.8,14.4 M20.8,17.2 L22.2,17.2 M20.4,18.8 L21.8,20")

    /** Suppository / Patch / Sachet (أكياس فوار وتحاميل) */
    val Sachet = yp("M6,5.4 L7.5,3.6 L9,5.4 L10.5,3.6 L12,5.4 L13.5,3.6 L15,5.4 L16.5,3.6 L18,5.4 L18,18.6 L16.5,20.4 L15,18.6 L13.5,20.4 L12,18.6 L10.5,20.4 L9,18.6 L7.5,20.4 L6,18.6 Z M9.5,10.2 L14.5,10.2 M9.5,13.6 L12.6,13.6")

    // ==========================================
    // EDA & PHARMA CATEGORY ICONS (أقسام وهيئات الدواء الخمسة)
    // ==========================================

    /** Human Medicines (أدوية بشرية: كبسولة مائلة وقرص دوائي مقسوم) */
    val HumanMedicines = yp("M4.12,8.86 L8.36,4.62 A3.2,3.2 0 0 1 12.88,9.14 L8.64,13.38 A3.2,3.2 0 0 1 4.12,8.86 Z M20.8,16.4 A4.4,4.4 0 1 0 12,16.4 A4.4,4.4 0 1 0 20.8,16.4 Z M13.6,19.2 L19.2,13.6")
    val Drugs = HumanMedicines

    /** Biologicals & Vaccines (مستحضرات حيوية: لولب حمض نووي DNA مزدوج متناسق) */
    val Biological = yp("M8,3 C8,8 16,8 16,12 C16,16 8,16 8,21 M16,3 C16,8 8,8 8,12 C8,16 16,16 16,21 M8.83,5.47 L15.17,5.47 M15.01,9.84 L8.99,9.84 M15.01,14.16 L8.99,14.16 M8.83,18.53 L15.17,18.53")
    val Dna = Biological

    /** Cosmetics & Personal Care (مستحضرات تجميل: أحمر شفاه مائل مع بريق) */
    val Cosmetics = yp("M5.5,20.5 L5.5,14 L12.5,14 L12.5,20.5 Z M6.5,14 L6.5,10.5 L11.5,10.5 L11.5,14 M7,10.5 L7,7 L11,4 L11,10.5 M18,2.8 L18.9,5.1 L21.2,6 L18.9,6.9 L18,9.2 L17.1,6.9 L14.8,6 L17.1,5.1 Z")

    /** Pesticides & Agrochemicals (مبيدات: عبوة بخاخ رذاذ مع خطوط رش) */
    val Pesticides = yp("M8.2,14.5 A3.8,5.4 0 1 1 15.8,14.5 A3.8,5.4 0 1 1 8.2,14.5 Z M9.6,9.4 A2.4,2.4 0 0 1 14.4,9.4 M10.6,7.4 L9.2,4.4 M13.4,7.4 L14.8,4.4 M12,10.4 L12,19.8 M8.4,12.4 L4.6,10.8 M8.2,15.4 L4.2,15.4 M8.6,18.2 L5.2,20.2 M15.6,12.4 L19.4,10.8 M15.8,15.4 L19.8,15.4 M15.4,18.2 L18.8,20.2")
    val Biocides = Pesticides

    /** Disinfectants & Antiseptics (مطهرات: زجاجة موزع معقم يدوي بضاغط وصليب طبي) */
    val Disinfectant = yp("M8,13.8 L8,19 A2,2 0 0 0 10,21 L14,21 A2,2 0 0 0 16,19 L16,13.8 L13.6,10.8 L10.4,10.8 Z M10.4,10.8 L10.4,7.6 M13.6,10.8 L13.6,7.6 M9.2,7.6 L9.2,3.8 L15.6,3.8 L15.6,7.6 Z M9.2,5.6 L6.2,5.6 M15.6,5.4 L19,5.4 L19,8.6 M4,3.8 L4.01,3.8 M3.2,5.6 L3.21,5.6 M4,7.4 L4.01,7.4")

    // ==========================================
    // USER ROLES & APP PERSONAS (الأدوار)
    // ==========================================

    /** Regular User / Patient (مستخدم عادي / مريض) */
    val User = yp("M15.8,8 A3.8,3.8 0 1 0 8.2,8 A3.8,3.8 0 1 0 15.8,8 Z M4.5,20.5 A7.5,7.5 0 0 1 19.5,20.5")

    /** Doctor / Physician (طبيب / سماعة طبية) */
    val Doctor = yp("M4.6,3.5 L7.4,3.5 M14.6,3.5 L17.4,3.5 M6,3.5 L6,9.5 A5,5 0 0 0 16,9.5 L16,3.5 M11,14.5 L11,15.6 C11,17.2 12.4,17.8 14.7,17.8 M19.9,17.8 A2.6,2.6 0 1 0 14.7,17.8 A2.6,2.6 0 1 0 19.9,17.8 Z")

    /** Pharmacist (صيدلي / كبسولة وصليب صيدلي) */
    val Pharmacist = yp("M4,11.5 L20,11.5 C20,16.6 16.8,20 12,20 C7.2,20 4,16.6 4,11.5 Z M8.6,21.2 L15.4,21.2 M10.55,8.2 L14.37,3.31 A1.7,1.7 0 0 1 17.05,5.4 L13.23,10.29 A1.7,1.7 0 0 1 10.55,8.2 Z")

    /** Dose Clock / Reminders (تنبيه مواعيد الجرعات) */
    val DoseClock = yp("M19.5,13 A7.5,7.5 0 1 0 4.5,13 A7.5,7.5 0 1 0 19.5,13 Z M12,9 L12,13 L14.6,14.6 M3.6,6.2 L6.4,3.6 M20.4,6.2 L17.6,3.6")

    /** History & Adherence (سجل الالتزام الدوائي) */
    val History = yp("M3.92,9.06 A8.6,8.6 0 1 0 7.44,4.71 M10.76,5.47 L7.44,4.71 M8.21,1.39 L7.44,4.71 M8.6,12.4 L11,14.8 L15.6,9.8")

    /** PDF Document Report (تقرير طبي PDF) */
    val PdfDoc = yp("M14,3 L7,3 A2,2 0 0 0 5,5 L5,19 A2,2 0 0 0 7,21 L17,21 A2,2 0 0 0 19,19 L19,8 Z M14,3 L14,8 L19,8 M9,17 L9,14.6 M12,17 L12,11.8 M15,17 L15,13.4")

    /** Medicines Catalog Category (أدوية بشرية) */
    val Medicines = yp("M7.3,2.8 L16.7,2.8 A1.3,1.3 0 0 1 18,4.1 L18,5.9 A1.3,1.3 0 0 1 16.7,7.2 L7.3,7.2 A1.3,1.3 0 0 1 6,5.9 L6,4.1 A1.3,1.3 0 0 1 7.3,2.8 Z M7,7.2 L7,19 A2,2 0 0 0 9,21 L15,21 A2,2 0 0 0 17,19 L17,7.2 M7,10.8 L17,10.8 M7,17 L17,17 M10,13.9 L14,13.9")

    // ==========================================
    // SPECIFICATIONS & PHARMA DETAIL ICONS
    // ==========================================

    /** Package / Box / Container (شكل وحجم العبوة كرتونة ثلاثية الأبعاد) */
    val Package = yp("M12,3 L20,7.5 L20,16.5 L12,21 L4,16.5 L4,7.5 Z M4,7.5 L12,12 L20,7.5 M12,12 L12,21 M8,5.3 L16,9.8")

    /** Administration Route / Oral Mouth (طريقة الاستخدام ومسار الدواء الفموي) */
    val Route = yp("M4.53,7.22 L7.22,4.53 A2.3,2.3 0 0 1 10.47,7.78 L7.78,10.47 A2.3,2.3 0 0 1 4.53,7.22 Z M11.5,9.5 C16.5,9 19.5,12 19.5,17 M21.64,14.62 L19.5,17 M17.36,14.62 L19.5,17 M11.5,9.5 L11.5,9.5")

    /** Dosage Form / Scored Tablet (شكل القرص الدوائي المقسم) */
    // ---- Dosage form icons (one per form) ----
    val FormFcTablet = yp("M5.72,10.74 L11.85,5.6 A5,5 0 0 1 18.28,13.26 L12.15,18.4 A5,5 0 0 1 5.72,10.74 Z M6.66,12.95 L9.5,10.57")
    val FormChewable = yp("M20.12,10.86 A8.2,8.2 0 1 1 15.85,4.76 A1.3,1.3 0 0 0 17.27,6.79 A1.3,1.3 0 0 0 18.7,8.83 A1.3,1.3 0 0 0 20.12,10.86 M9,10 L9.01,10 M10.5,15.5 L10.51,15.5")
    val FormOdt = yp("M6.28,12.5 A6.6,6.6 0 1 1 17.72,12.5 M8.4,9.2 L15.6,9.2 M15.3,14.92 L15.31,14.92 M12,15.8 L12.01,15.8 M8.7,14.92 L8.71,14.92 M15.21,19.09 L15.22,19.09 M8.79,19.09 L8.8,19.09")
    val FormExtended = yp("M6.7,3.8 L17.3,3.8 A4.2,4.2 0 0 1 17.3,12.2 L6.7,12.2 A4.2,4.2 0 0 1 6.7,3.8 Z M8,8 L8.01,8 M12,8 L12.01,8 M16,8 L16.01,8 M4,18 L20,18 M17.55,15.94 L20,18 M17.55,20.06 L20,18")
    val FormSuspension = yp("M9.5,2.6 L14.5,2.6 L14.5,5 L9.5,5 Z M10,5 L10,7.4 L7.5,10 L7.5,19 A2,2 0 0 0 9.5,21 L14.5,21 A2,2 0 0 0 16.5,19 L16.5,10 L14,7.4 L14,5 M7.5,13 Q9.75,11.4 12,13 Q14.25,14.6 16.5,13 M10,16.4 L10.01,16.4 M13.8,16 L13.81,16 M12,19 L12.01,19")
    val FormSolution = yp("M9.5,3.5 L14.5,3.5 M10.5,3.5 L10.5,9.5 L5,18.8 A1.7,1.7 0 0 0 6.5,21 L17.5,21 A1.7,1.7 0 0 0 19,18.8 L13.5,9.5 L13.5,3.5 M7.6,15 Q9.8,13.4 12,15 Q14.2,16.6 16.4,15 M11,18.2 L11.01,18.2")
    val FormOintment = yp("M6.4,3.5 L17.6,3.5 A1.4,1.4 0 0 1 19,4.9 L19,6.6 A1.4,1.4 0 0 1 17.6,8 L6.4,8 A1.4,1.4 0 0 1 5,6.6 L5,4.9 A1.4,1.4 0 0 1 6.4,3.5 Z M6,8 L6,18 A3,3 0 0 0 9,21 L15,21 A3,3 0 0 0 18,18 L18,8 M9,14.5 Q10.5,12.6 12,14.5 Q13.5,16.4 15,14.5")
    val FormGel = yp("M12,3 L7.42,10.26 A6.4,6.4 0 1 0 16.58,10.26 Z M11,15.6 A1.2,1.2 0 1 0 8.6,15.6 A1.2,1.2 0 1 0 11,15.6 Z M14.4,17.4 L14.41,17.4 M14.2,12 Q15.6,12.8 15.9,14.4")
    val FormLotion = yp("M8.5,3.3 L14.5,3.3 L15.8,5.6 M11.5,3.3 L11.5,7 M9.5,7 L13.5,7 M9.1,10 L14.9,10 A2.6,2.6 0 0 1 17.5,12.6 L17.5,18.4 A2.6,2.6 0 0 1 14.9,21 L9.1,21 A2.6,2.6 0 0 1 6.5,18.4 L6.5,12.6 A2.6,2.6 0 0 1 9.1,10 Z M9.5,7 L9.5,10 M13.5,7 L13.5,10 M12,12.6 L10.7,14.6 A1.5,1.5 0 1 0 13.3,14.6 Z")
    val FormSuppository = yp("M3.73,13.27 L9.47,9.26 C12.74,6.96 16.06,6.47 19.13,7.01 C18.59,10.07 16.99,13.02 13.71,15.32 L7.98,19.33 A1.5,1.5 0 0 1 5.89,18.96 L3.37,15.36 A1.5,1.5 0 0 1 3.73,13.27 Z")
    val Blister = yp("M6.9,3 L17.1,3 A2.4,2.4 0 0 1 19.5,5.4 L19.5,18.6 A2.4,2.4 0 0 1 17.1,21 L6.9,21 A2.4,2.4 0 0 1 4.5,18.6 L4.5,5.4 A2.4,2.4 0 0 1 6.9,3 Z M10.55,7.4 A1.35,1.35 0 1 0 7.85,7.4 A1.35,1.35 0 1 0 10.55,7.4 Z M10.55,12 A1.35,1.35 0 1 0 7.85,12 A1.35,1.35 0 1 0 10.55,12 Z M10.55,16.6 A1.35,1.35 0 1 0 7.85,16.6 A1.35,1.35 0 1 0 10.55,16.6 Z M16.15,7.4 A1.35,1.35 0 1 0 13.45,7.4 A1.35,1.35 0 1 0 16.15,7.4 Z M16.15,12 A1.35,1.35 0 1 0 13.45,12 A1.35,1.35 0 1 0 16.15,12 Z M16.15,16.6 A1.35,1.35 0 1 0 13.45,16.6 A1.35,1.35 0 1 0 16.15,16.6 Z")
    val FormPowder = yp("M3.5,20 L20.5,20 M6,20 C7,15 10,11 12,9.4 C14,11 17,15 18,20 M12,15.5 L12.01,15.5 M9.4,18 L9.41,18 M14.8,18 L14.81,18 M12,4.4 L12.01,4.4 M9.6,5.8 L9.61,5.8 M14.4,5.8 L14.41,5.8")
    val FormPatch = yp("M6.5,3.5 L17.5,3.5 A2.5,2.5 0 0 1 20,6 L20,14 L14,20 L6.5,20 A2.5,2.5 0 0 1 4,17.5 L4,6 A2.5,2.5 0 0 1 6.5,3.5 Z M14,20 L14,16.4 A2.4,2.4 0 0 1 16.4,14 L20,14 M13,9.8 A3.2,3.2 0 1 0 6.6,9.8 A3.2,3.2 0 1 0 13,9.8 Z")

    val Tablet = yp("M20,10 A8,4 0 0 1 4,10 A8,4 0 0 1 20,10 Z M4,10 L4,14 A8,4 0 0 0 20,14 L20,10 M12,6 L12,14")

    /** Strength / Dosage Concentration (التركيز والجرعة) */
    val Strength = yp("M8.5,3.2 L8.5,19 A2,2 0 0 0 10.5,21 L13.5,21 A2,2 0 0 0 15.5,19 L15.5,3.2 M7.3,3.2 L16.7,3.2 M15.5,6.6 L13,6.6 M15.5,9.6 L12,9.6 M15.5,12.6 L13,12.6 M8.5,16 L15.5,16")

    /** Pharmaceutical Manufacturer / Factory (الشركة المصنعة والمصنع الدوائي) */
    val Company = yp("M3.5,20.5 L20.5,20.5 M5.5,20.5 L5.5,10.5 L10.5,14 L10.5,10.5 L15.5,14 L15.5,5 L19.5,5 L19.5,20.5")

    /** Active Ingredient / Chemical Laboratory Flask (المادة الفعالة ودورق كيميائي) */
    val Molecule = yp("M10.6,8.1 L15.19,10.75 L15.19,16.05 L10.6,18.7 L6.01,16.05 L6.01,10.75 Z M10.6,8.1 L10.6,6 M12.2,4.4 A1.6,1.6 0 1 0 9,4.4 A1.6,1.6 0 1 0 12.2,4.4 Z M15.19,16.05 L18.4,17.9 M21.5,18.5 A1.6,1.6 0 1 0 18.3,18.5 A1.6,1.6 0 1 0 21.5,18.5 Z")
}

@Composable
fun YpIcon(icon: ImageVector, contentDescription: String?, tint: Color, modifier: Modifier = Modifier, size: Dp = 24.dp) {
    Icon(imageVector = icon, contentDescription = contentDescription, tint = tint,
        modifier = modifier.then(Modifier.size(size)))
}

/**
 * Intelligent icon resolver based on dosage form / pharmaceutical description
 */
object DosageFormVisualizer {

    /** Route-of-administration icon chosen from the actual text. */
    fun routeIcon(text: String?): ImageVector {
        val t = (text ?: "").lowercase()
        return when {
            t.contains("i.v") || t.contains("i.m") || t.contains("intraven") || t.contains("intramus") || t.contains("subcut") || t.contains("inject") || t.contains("وريد") || t.contains("عضل") || t.contains("حقن") || t.contains("تحت الجلد") -> YpIcons.Syringe
            t.contains("ophth") || t.contains("eye") || t.contains("عين") -> YpIcons.Eye
            t.contains("inhal") || t.contains("nasal") || t.contains("استنشاق") || t.contains("أنف") || t.contains("انف") -> YpIcons.Inhaler
            t.contains("topical") || t.contains("derm") || t.contains("cutan") || t.contains("extern") || t.contains("موضع") || t.contains("جلد") -> YpIcons.Tube
            t.contains("otic") || t.contains("ear") || t.contains("أذن") || t.contains("اذن") -> YpIcons.Drops
            t.contains("rectal") || t.contains("vagin") || t.contains("شرج") || t.contains("مهبل") -> YpIcons.FormSuppository
            else -> YpIcons.Route
        }
    }

    /** Pack-type icon chosen from the actual pack text. */
    fun packIcon(text: String?): ImageVector {
        val t = (text ?: "").lowercase()
        return when {
            t.contains("vial") || t.contains("amp") || t.contains("فيال") || t.contains("امبول") || t.contains("أمبول") -> YpIcons.Ampoule
            t.contains("bottle") || t.contains("syrup") || t.contains("زجاج") || t.contains("عبوة بلاستيك") || t.contains("زجاجة") -> YpIcons.SyrupBottle
            t.contains("tube") || t.contains("أنبوب") || t.contains("انبوب") -> YpIcons.Tube
            t.contains("sachet") || t.contains("كيس") || t.contains("أكياس") -> YpIcons.Sachet
            t.contains("syringe") || t.contains("سرنج") || t.contains("محقن") -> YpIcons.Syringe
            t.contains("inhaler") || t.contains("spray") || t.contains("بخاخ") -> YpIcons.Inhaler
            t.contains("blister") || t.contains("strip") || t.contains("شريط") || t.contains("بليستر") -> YpIcons.Blister
            else -> YpIcons.Package
        }
    }


    data class FormVisual(
        val icon: ImageVector,
        val labelEn: String,
        val labelAr: String,
        val badgeBg: Color,
        val iconTint: Color
    )

    fun resolve(text: String?, category: String? = null): FormVisual {
        val t = (text ?: "").lowercase()
        val cat = (category ?: "").lowercase()

        // 1. Check Category First if relevant
        if (cat == "cosmetics") {
            return FormVisual(YpIcons.Cosmetics, "Cosmetic", "مستحضرات تجميل", Color(0xFFFCE4EC), Color(0xFFC2185B))
        }
        if (cat == "biocides" || cat == "pesticides") {
            return FormVisual(YpIcons.Pesticides, "Pesticides", "مبيدات", Color(0xFFE8F5E9), Color(0xFF2E7D32))
        }
        if (cat == "disinfectants") {
            return FormVisual(YpIcons.Disinfectant, "Disinfectant", "مطهرات", Color(0xFFE0F2F1), Color(0xFF00796B))
        }
        if (cat == "biological") {
            return FormVisual(YpIcons.Biological, "Biological", "مستحضر حيوي", Color(0xFFEDE7F6), Color(0xFF512DA8))
        }

        // 2. Resolve by Pharmaceutical Form Keywords
        val byKeyword: FormVisual? = when {
            // Ampoules / Vials (أمبولات وفيالات)
            t.contains("amp") || t.contains("vial") || t.contains("فيال") || t.contains("امبول") || t.contains("أمبول") -> {
                FormVisual(YpIcons.Ampoule, "Ampoule / Vial", "أمبول / فيال", Color(0xFFFFF3E0), Color(0xFFE65100))
            }

            // Injections / Infusions (حقن ومحاليل وريدية)
            t.contains("inject") || t.contains("i.v") || t.contains("i.m") || t.contains("infusion") || t.contains("حقن") || t.contains("تسريب") -> {
                FormVisual(YpIcons.Syringe, "Injection", "حقن", Color(0xFFEDE7F6), Color(0xFF5E35B1))
            }

            // Creams / Ointments / Gels (كريم، مرهم، جل، دهان)
            t.contains("cream") || t.contains("ointment") || t.contains("gel") || t.contains("كريم") || t.contains("مرهم") || t.contains("جل") || t.contains("دهان") || t.contains("topical") -> {
                FormVisual(YpIcons.Tube, "Cream / Gel", "كريم / جل", Color(0xFFE0F2F1), Color(0xFF00796B))
            }

            // Syrups / Suspensions / Oral Liquids (شراب، معلق)
            t.contains("syrup") || t.contains("suspension") || t.contains("solution") || t.contains("شراب") || t.contains("معلق") || t.contains("محلول") -> {
                FormVisual(YpIcons.SyrupBottle, "Syrup / Liquid", "شراب / معلق", Color(0xFFFFF8E1), Color(0xFFF57F17))
            }

            // Drops (قطرات للعين أو الأذن أو الأنف)
            t.contains("drop") || t.contains("eye") || t.contains("ear") || t.contains("قطر") -> {
                FormVisual(YpIcons.Drops, "Drops", "قطرة", Color(0xFFE1F5FE), Color(0xFF0288D1))
            }

            // Inhalers / Sprays (بخاخ واستنشاق)
            t.contains("inhal") || t.contains("spray") || t.contains("aerosol") || t.contains("بخاخ") || t.contains("استنشاق") -> {
                FormVisual(YpIcons.Inhaler, "Inhaler / Spray", "بخاخ", Color(0xFFF3E5F5), Color(0xFF7B1FA2))
            }

            // Sachets / Effervescent Powders (أكياس فوار)
            t.contains("sachet") || t.contains("powder") || t.contains("effervescent") || t.contains("كيس") || t.contains("فوار") || t.contains("بودرة") -> {
                FormVisual(YpIcons.Sachet, "Sachet / Powder", "كيس / بودرة", Color(0xFFFBE9E7), Color(0xFFD84315))
            }

            // Capsules (كبسولات)
            t.contains("cap") || t.contains("كبسول") -> {
                FormVisual(YpIcons.Pill, "Capsule", "كبسولة", Color(0xFFEFF8F3), Color(0xFF0E9F66))
            }

            // Tablets (أقراص) & Default
            else -> null
        }
        if (byKeyword != null) return byKeyword

        // 3. Fall back to the shared dosage-form rules (after the keyword chain, so per-form colours win)
        DosageForms.kindOf(text)?.let { k -> return FormVisual(k.icon, k.en, k.ar, Color(0xFFE0F2F1), Color(0xFF00796B)) }

        // 4. Default: tablet
        return FormVisual(YpIcons.Pill, "Tablet", "قرص", Color(0xFFEFF8F3), Color(0xFF0E9F66))
    }
}

@Composable
fun YpGlyph(icon: ImageVector, size: Dp, tint: Color = Color.Unspecified, modifier: Modifier = Modifier) {
    YpIcon(icon, null, if (tint == Color.Unspecified) androidx.compose.material3.LocalContentColor.current else tint, modifier, size)
}
