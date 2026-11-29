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
    val Gear = yp("M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z M19.4,13.5 a7.6,7.6 0 0 0 0,-3 l2,-1.5 -2,-3.4 -2.3,0.9 a7.6,7.6 0 0 0 -2.6,-1.5 L14,2.5 h-4 l-0.5,2.5 a7.6,7.6 0 0 0 -2.6,1.5 l-2.3,-0.9 -2,3.4 2,1.5 a7.6,7.6 0 0 0 0,3 l-2,1.5 2,3.4 2.3,-0.9 a7.6,7.6 0 0 0 2.6,1.5 L10,21.5 h4 l0.5,-2.5 a7.6,7.6 0 0 0 2.6,-1.5 l2.3,0.9 2,-3.4 Z")
    val Camera = yp("M4,8 h3 l1.5,-2.5 h7 L17,8 h3 a1,1 0 0 1 1,1 v9 a1,1 0 0 1 -1,1 H4 a1,1 0 0 1 -1,-1 V9 a1,1 0 0 1 1,-1 Z M12,17 a3.6,3.6 0 1 0 0,-7.2 a3.6,3.6 0 0 0 0,7.2 Z")
    val Eye = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 s7,2 9.5,6.5 C19,16.5 15.5,18.5 12,18.5 S5,16.5 2.5,12 Z M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z")
    val EyeOff = yp("M2.5,12 C5,7.5 8.5,5.5 12,5.5 s7,2 9.5,6.5 C19,16.5 15.5,18.5 12,18.5 S5,16.5 2.5,12 Z M12,15 a3,3 0 1 0 0,-6 a3,3 0 0 0 0,6 Z M4,4 L20,20")
    val Clipboard = yp("M9,4 h6 a1,1 0 0 1 1,1 v1 H8 V5 a1,1 0 0 1 1,-1 Z M8,6 H6 a1.5,1.5 0 0 0 -1.5,1.5 v12 A1.5,1.5 0 0 0 6,21 h12 a1.5,1.5 0 0 0 1.5,-1.5 v-12 A1.5,1.5 0 0 0 18,6 h-2 M8.5,12 h7 M8.5,16 h5")
    val Chart = yp("M4,20 V4 M4,20 H20 M8,16 v-5 M12,16 V8 M16,16 v-3")
    val Chat = yp("M4,5.5 A1.5,1.5 0 0 1 5.5,4 h13 A1.5,1.5 0 0 1 20,5.5 v9 a1.5,1.5 0 0 1 -1.5,1.5 H10 l-4.5,4 V16 H5.5 A1.5,1.5 0 0 1 4,14.5 Z")
    val ArrowOut = yp("M8,16 L17,7 M9.5,7 H17 V14.5")
    val ArrowLeft = yp("M19,12 H5 M11,6 L5,12 L11,18")
    val ArrowRight = yp("M5,12 H19 M13,6 L19,12 L13,18")
    val Thumb = yp("M7,10 V21 H4 V10 Z M7,10 L11,3 a2,2 0 0 1 2,2 V9 H19 a2,2 0 0 1 2,2.3 L19.7,19 a2,2 0 0 1 -2,1.7 H7")
    val ThumbDown = yp("M7,14 V3 H4 V14 Z M7,14 L11,21 a2,2 0 0 0 2,-2 V15 H19 a2,2 0 0 0 2,-2.3 L19.7,5 a2,2 0 0 0 -2,-1.7 H7")
    val Bell = yp("M6,16 V11 a6,6 0 0 1 12,0 V16 L20,18 H4 Z M10,21 H14")
    val Search = yp("M11,4 a7,7 0 1 0 0.01,0 Z M16.2,16.2 L20.5,20.5")
    val Calculator = yp("M7,3.5 h7.5 L19,8 v12.5 a1.5,1.5 0 0 1 -1.5,1.5 h-11 a1.5,1.5 0 0 1 -1.5,-1.5 v-15 a1.5,1.5 0 0 1 1.5,-1.5 Z M14,3.8 V8 h4.7 M8.5,11.5 h7 M8.5,14.5 h7 M8.5,17.5 h4.5")
    val Interactions = yp("M9.2,12 m-5.7,0 a5.7,5.7 0 1 0 11.4,0 a5.7,5.7 0 1 0 -11.4,0 M14.8,12 m-5.7,0 a5.7,5.7 0 1 0 11.4,0 a5.7,5.7 0 1 0 -11.4,0")
    val PriceTag = yp("M4,4 h6.2 a2,2 0 0 1 1.4,0.6 l7.8,7.8 a2.6,2.6 0 0 1 0,3.7 l-3.3,3.3 a2.6,2.6 0 0 1 -3.7,0 l-7.8,-7.8 A2,2 0 0 1 4,10.2 Z M8.4,8.4 h0.01")
    val Menu = yp("M4,6.5 h16 M4,12 h16 M4,17.5 h16")
    val Community = yp("M16,20 v-1.5 a3.5,3.5 0 0 0 -3.5,-3.5 H7 A3.5,3.5 0 0 0 3.5,18.5 V20 M10,11 a3.5,3.5 0 1 0 0,-7 a3.5,3.5 0 0 0 0,7 M16,5.5 a3,3 0 1 1 0,5.8 M18,15.3 c1.7,0.6 2.5,1.8 2.5,3.7 V20")
    val WarningTriangle = yp("M12,4.2 L21.5,20 H2.5 Z M12,10 v4.2 M12,17.3 h0.01")
    val AlertCircle = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M12,7.4 v5.4 M12,16.5 h0.01")
    val SwapArrows = yp("M7,7.5 h11 M14.5,4.5 L18,7.5 L14.5,10.5 M17,16.5 H6 M9.5,13.5 L6,16.5 L9.5,19.5")
    val Fingerprint = yp("M12,11.5 a2.5,2.5 0 0 1 2.5,2.5 c0,2 -0.4,4 -1.2,5.8 M6.6,6.9 A8.5,8.5 0 0 1 20.5,13 c0,1.9 -0.2,3.7 -0.5,5.5 M3.6,11.3 A8.5,8.5 0 0 1 5,8 M4.5,14 c0,2.5 0.5,4.9 1.4,6.8 M12,8.5 a5.5,5.5 0 0 1 5.5,5.5 c0,1.6 -0.1,3.2 -0.4,4.7 M6.5,14 a5.5,5.5 0 0 1 3,-4.9 M9.8,16.6 c0.1,1.7 0.5,3.3 1.1,4.8")
    val Padlock = yp("M6,10.8 h12 a1.8,1.8 0 0 1 1.8,1.8 v6.4 a1.8,1.8 0 0 1 -1.8,1.8 H6 a1.8,1.8 0 0 1 -1.8,-1.8 v-6.4 A1.8,1.8 0 0 1 6,10.8 Z M8.2,10.8 V7.6 a3.8,3.8 0 0 1 7.6,0 v3.2")
    val Thermometer = yp("M10.2,4 a1.9,1.9 0 0 1 3.8,0 v9.2 a4.6,4.6 0 1 1 -3.8,0 Z M12.1,9.5 v5.2")
    val Scan = yp("M4,8.5 V5.5 A1.5,1.5 0 0 1 5.5,4 H8.5 M15.5,4 H18.5 A1.5,1.5 0 0 1 20,5.5 V8.5 M20,15.5 V18.5 A1.5,1.5 0 0 1 18.5,20 H15.5 M8.5,20 H5.5 A1.5,1.5 0 0 1 4,18.5 V15.5 M6.8,12 h10.4", 1.8f)
    val ChevronLeft = yp("M14.5,5.5 L8,12 L14.5,18.5")
    val ChevronRight = yp("M9.5,5.5 L16,12 L9.5,18.5")
    val ChevronDown = yp("M5.5,9.5 L12,16 L18.5,9.5")
    val Plus = yp("M12,5.2 v13.6 M5.2,12 h13.6")
    val Minus = yp("M5.2,12 h13.6")
    val Close = yp("M6,6 L18,18 M18,6 L6,18")
    val Bookmark = yp("M7.2,4.5 h9.6 a1.6,1.6 0 0 1 1.6,1.6 V20 L12,16.4 L5.6,20 V6.1 a1.6,1.6 0 0 1 1.6,-1.6 Z")
    val Check = yp("M4.8,12.6 L9.8,17.6 L19.2,6.8")
    val Info = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M12,11 v5 M12,7.6 h0.01")
    val Globe = yp("M12,12 m-8.4,0 a8.4,8.4 0 1 0 16.8,0 a8.4,8.4 0 1 0 -16.8,0 M3.6,12 h16.8 M12,3.6 c2.5,2.3 2.5,14.5 0,16.8 M12,3.6 c-2.5,2.3 -2.5,14.5 0,16.8")

    // ==========================================
    // DYNAMIC DOSAGE FORMS (الشكل الصيدلاني)
    // ==========================================

    /** Pill / Capsule (أقراص أو كبسولات) */
    val Pill = yp("M4.5,10.5 a4.2,4.2 0 0 1 6,-6 l9,9 a4.2,4.2 0 0 1 -6,6 l-9,-9 Z M8,14 L14,8")

    /** Injection / Syringe (حقن وسرنجات) */
    val Syringe = yp("M18.5,4.5 L19.5,5.5 M16,7 L17,8 M7,16 L4,19 M3,21 L5,21 L8,18 M8,15 L16,7 L17,8 L9,16 Z M11.5,11.5 L12.5,12.5")

    /** Ampoule / Vial (أمبولات وفيالات) */
    val Ampoule = yp("M10,3 H14 V6 L16,8.5 V19 A2,2 0 0 1 14,21 H10 A2,2 0 0 1 8,19 V8.5 L10,6 Z M9,14 H15")

    /** Cream / Ointment / Gel (مرهم، كريم، جل، دهان) */
    val Tube = yp("M7,20 L17,20 L15,10 L14,4 H10 L9,10 Z M10,4 V2 H14 V4 M8,16 H16")

    /** Syrup / Liquid Bottle (شراب ومحاليل فموية) */
    val SyrupBottle = yp("M10,3 H14 V6 L17,9 V19 A2,2 0 0 1 15,21 H9 A2,2 0 0 1 7,19 V9 L10,6 Z M10,13 H14 M12,11 V15")

    /** Eye / Ear Drops (قطرات للعين أو الأذن) */
    val Drops = yp("M12,3 C12,3 7,9.5 7,14 A5,5 0 0 0 17,14 C17,9.5 12,3 12,3 Z M12,11 A2.5,2.5 0 0 1 14.5,13.5")

    /** Inhaler / Spray (بخاخات واستنشاق) */
    val Inhaler = yp("M6,4 H13 V12 L17,14 V19 A2,2 0 0 1 15,21 H8 A2,2 0 0 1 6,19 Z M8,4 V2 H11 V4")

    /** Suppository / Patch / Sachet (أكياس فوار وتحاميل) */
    val Sachet = yp("M6,4 A2,2 0 0 1 8,2 H16 A2,2 0 0 1 18,4 V20 A2,2 0 0 1 16,22 H8 A2,2 0 0 1 6,20 Z M6,7 H18 M6,17 H18")

    // ==========================================
    // EDA & PHARMA CATEGORY ICONS (أقسام وهيئات الدواء الخمسة)
    // ==========================================

    /** Human Medicines (أدوية بشرية: كبسولة مائلة وقرص دوائي مقسوم) */
    val HumanMedicines = yp("M4.5,10.5 a4.2,4.2 0 0 1 6,-6 l5,5 a4.2,4.2 0 0 1 -6,6 l-5,-5 Z M7.5,13.5 L12.5,8.5 M16,16 m-4.5,0 a4.5,4.5 0 1 0 9,0 a4.5,4.5 0 1 0 -9,0 M12,16 h8")
    val Drugs = HumanMedicines

    /** Biologicals & Vaccines (مستحضرات حيوية: لولب حمض نووي DNA مزدوج متناسق) */
    val Biological = yp("M7,3 Q12,7.5 17,12 Q12,16.5 7,21 M17,3 Q12,7.5 7,12 Q12,16.5 17,21 M9,6 h6 M10.5,9 h3 M10.5,15 h3 M9,18 h6")
    val Dna = Biological

    /** Cosmetics & Personal Care (مستحضرات تجميل: أحمر شفاه مائل مع بريق) */
    val Cosmetics = yp("M7,14 a1,1 0 0 1 1,-1 h6 a1,1 0 0 1 1,1 v6 a1,1 0 0 1 -1,1 h-6 a1,1 0 0 1 -1,-1 Z M8,13 v-3 h6 v3 M8.5,10 v-4.5 a1.5,1.5 0 0 1 1.5,-1.5 h0.5 l3.5,4 v2 Z M18.5,2 l0.7,1.5 1.5,0.7 -1.5,0.7 -0.7,1.5 -0.7,-1.5 -1.5,-0.7 1.5,-0.7 Z")

    /** Pesticides & Agrochemicals (مبيدات: عبوة بخاخ رذاذ مع خطوط رش) */
    val Pesticides = yp("M5.5,10 a1.5,1.5 0 0 1 1.5,-1.5 h5 a1.5,1.5 0 0 1 1.5,1.5 v9.5 a1.5,1.5 0 0 1 -1.5,1.5 h-5 a1.5,1.5 0 0 1 -1.5,-1.5 Z M7,8.5 v-1.5 a1,1 0 0 1 1,-1 h3 a1,1 0 0 1 1,1 v1.5 M8,6 v-2 h3 v2 M11,5 h2 M15,3.5 l3,-1.5 M15.5,5 h4 M15,6.5 l3,1.5 M9.5,13.5 c1.5,0 2,1.5 2,2.5 -1.5,0 -2,-1.5 -2,-2.5 Z")
    val Biocides = Pesticides

    /** Disinfectants & Antiseptics (مطهرات: زجاجة موزع معقم يدوي بضاغط وصليب طبي) */
    val Disinfectant = yp("M6,10 a2,2 0 0 1 2,-2 h8 a2,2 0 0 1 2,2 v8.5 a2,2 0 0 1 -2,2 h-8 a2,2 0 0 1 -2,-2 Z M9,8 v-2 h4 v2 M11,6 v-2.5 M8,3.5 h6 M8,3.5 v1.5 M11,12 v4 M9,14 h4")

    // ==========================================
    // USER ROLES & APP PERSONAS (الأدوار)
    // ==========================================

    /** Regular User / Patient (مستخدم عادي / مريض) */
    val User = yp("M12,12 a4,4 0 1 0 0,-8 a4,4 0 0 0 0,8 Z M5,20 c0,-3.8 3.1,-7 7,-7 c3.9,0 7,3.2 7,7")

    /** Doctor / Physician (طبيب / سماعة طبية) */
    val Doctor = yp("M6,4 v5 a6,6 0 0 0 12,0 v-5 M4,4 h4 M16,4 h4 M12,15 v3 a3,3 0 0 0 3,3 h1 M19,21 a2,2 0 1 0 0,-4 a2,2 0 0 0 0,4")

    /** Pharmacist (صيدلي / كبسولة وصليب صيدلي) */
    val Pharmacist = yp("M8,3 h8 M12,3 v4 M5,7 h14 a1,1 0 0 1 1,1 v10 a3,3 0 0 1 -3,3 h-10 a3,3 0 0 1 -3,-3 v-10 a1,1 0 0 1 1,-1 Z M9,13 h6 M12,10 v6")

    /** Dose Clock / Reminders (تنبيه مواعيد الجرعات) */
    val DoseClock = yp("M12,12 m-8,0 a8,8 0 1 0 16,0 a8,8 0 1 0 -16,0 M12,7 v5 l3,2")

    /** History & Adherence (سجل الالتزام الدوائي) */
    val History = yp("M12,8 v4 l3,3 M3.05,13 A9,9 0 1 0 6,5.3 L3,8 M3,3 v5 h5")

    /** PDF Document Report (تقرير طبي PDF) */
    val PdfDoc = yp("M6,3 h8 l5,5 v12 a1.5,1.5 0 0 1 -1.5,1.5 h-11.5 a1.5,1.5 0 0 1 -1.5,-1.5 v-15.5 a1.5,1.5 0 0 1 1.5,-1.5 Z M14,3 v5 h5 M8,12 h4 M8,15 h8 M8,18 h6")

    /** Medicines Catalog Category (أدوية بشرية) */
    val Medicines = yp("M4.5,10.5 a4.2,4.2 0 0 1 6,-6 l9,9 a4.2,4.2 0 0 1 -6,6 l-9,-9 Z M8,14 L14,8 M16,16 m-3,0 a3,3 0 1 0 6,0 a3,3 0 1 0 -6,0")

    // ==========================================
    // SPECIFICATIONS & PHARMA DETAIL ICONS
    // ==========================================

    /** Package / Box / Container (شكل وحجم العبوة كرتونة ثلاثية الأبعاد) */
    val Package = yp("M12,3 l8,4.5 v9 L12,21 l-8,-4.5 v-9 L12,3 Z M12,12 l8,-4.5 M12,12 v9 M12,12 L4,7.5 M7.5,5.5 l9,5")

    /** Administration Route / Oral Mouth (طريقة الاستخدام ومسار الدواء الفموي) */
    val Route = yp("M6,4 a2,2 0 1 0 0,4 a2,2 0 1 0 0,-4 M18,16 a2,2 0 1 0 0,4 a2,2 0 1 0 0,-4 M7.5,7.5 C11,10 5,13 10,15.5 S15,16 16.5,17")

    /** Dosage Form / Scored Tablet (شكل القرص الدوائي المقسم) */
    // ---- Dosage form icons (one per form) ----
    val FormFcTablet = yp("M12,3 a9,9 0 1 0 0,18 a9,9 0 1 0 0,-18 Z M12,7 a5,5 0 1 0 0,10 a5,5 0 1 0 0,-10 Z M9,12 h6")
    val FormChewable = yp("M12,3 a9,9 0 1 0 0,18 a9,9 0 1 0 0,-18 Z M6.5,12 l1.6,-2.2 l1.6,2.2 l1.6,-2.2 l1.6,2.2 l1.6,-2.2 l1.6,2.2")
    val FormOdt = yp("M12,3 a9,9 0 0 1 9,9 h-18 a9,9 0 0 1 9,-9 Z M7,16 v0.01 M12,17 v0.01 M17,16 v0.01 M9.5,19.8 v0.01 M14.5,19.8 v0.01")
    val FormExtended = yp("M5,8 h14 a4,4 0 0 1 0,8 H5 a4,4 0 0 1 0,-8 Z M8,12 h8 M13.5,9.5 L16,12 L13.5,14.5")
    val FormSuspension = yp("M10,3 H14 V6 L17,9 V19 A2,2 0 0 1 15,21 H9 A2,2 0 0 1 7,19 V9 L10,6 Z M8.5,14 c1.2,-1.5 2.4,1.5 3.5,0 s2.4,1.5 3.5,0 M10,17.5 v0.01 M14,11.8 v0.01")
    val FormSolution = yp("M9,3 h6 M10,3 v6 L5,19 a2,2 0 0 0 1.8,3 h10.4 a2,2 0 0 0 1.8,-3 L14,9 V3 M7.5,15 h9")
    val FormOintment = yp("M6,9 h12 v9 a2,2 0 0 1 -2,2 H8 a2,2 0 0 1 -2,-2 Z M5,5 h14 a1,1 0 0 1 1,1 v2 a1,1 0 0 1 -1,1 H5 a1,1 0 0 1 -1,-1 V6 a1,1 0 0 1 1,-1 Z M10,14 h4")
    val FormGel = yp("M5,5 h14 a1,1 0 0 1 1,1 v12 a1,1 0 0 1 -1,1 H5 a1,1 0 0 1 -1,-1 V6 a1,1 0 0 1 1,-1 Z M12,8 C12,8 9,11.5 9,14 a3,3 0 0 0 6,0 C15,11.5 12,8 12,8 Z")
    val FormLotion = yp("M9,10 h7 v10 a1,1 0 0 1 -1,1 h-5 a1,1 0 0 1 -1,-1 Z M12.5,10 V6 h-4 M8.5,6 V4.5 M10.5,14 h3")
    val FormSuppository = yp("M12,3 C9.5,3 8,6 8,10.5 v3 C8,18 9.5,21 12,21 C14.5,21 16,18 16,13.5 v-3 C16,6 14.5,3 12,3 Z M10.5,16.5 H13.5")
    val Blister = yp("M5,3.5 H19 A1.5,1.5 0 0 1 20.5,5 V19 A1.5,1.5 0 0 1 19,20.5 H5 A1.5,1.5 0 0 1 3.5,19 V5 A1.5,1.5 0 0 1 5,3.5 Z M8,7.5 a1,1 0 1 0 0,0.01 M12,7.5 a1,1 0 1 0 0,0.01 M16,7.5 a1,1 0 1 0 0,0.01 M8,12 a1,1 0 1 0 0,0.01 M12,12 a1,1 0 1 0 0,0.01 M16,12 a1,1 0 1 0 0,0.01 M8,16.5 a1,1 0 1 0 0,0.01 M12,16.5 a1,1 0 1 0 0,0.01 M16,16.5 a1,1 0 1 0 0,0.01")
    val FormPowder = yp("M3,19 h18 M5,19 c1,-6 4,-9 7,-9 s6,3 7,9 M9,6.5 v0.01 M12,4.5 v0.01 M15,6.5 v0.01")
    val FormPatch = yp("M4,6 h16 a1,1 0 0 1 1,1 v10 a1,1 0 0 1 -1,1 H4 a1,1 0 0 1 -1,-1 V7 a1,1 0 0 1 1,-1 Z M8,9.5 h8 v5 H8 Z")

    val Tablet = yp("M12,3 a9,9 0 1 0 0,18 a9,9 0 1 0 0,-18 Z M5.5,12 h13")

    /** Strength / Dosage Concentration (التركيز والجرعة) */
    val Strength = yp("M13,2 L3,14 h9 l-1,8 10,-12 h-9 l1,-8 Z")

    /** Pharmaceutical Manufacturer / Factory (الشركة المصنعة والمصنع الدوائي) */
    val Company = yp("M2,20 h20 M3,20 V9 l6,4 V9 l6,4 V4 h5 v16 M17,8 h0.01")

    /** Active Ingredient / Chemical Laboratory Flask (المادة الفعالة ودورق كيميائي) */
    val Molecule = yp("M8,6.5 L12,11 L17,6 M12,11 L17,17 M12,11 L6.5,17 M6.5,5 a1.5,1.5 0 1 0 3,0 a1.5,1.5 0 1 0 -3,0 M15.5,5 a1.5,1.5 0 1 0 3,0 a1.5,1.5 0 1 0 -3,0 M10.5,11 a1.5,1.5 0 1 0 3,0 a1.5,1.5 0 1 0 -3,0 M4.5,18 a1.5,1.5 0 1 0 3,0 a1.5,1.5 0 1 0 -3,0 M15.5,18 a1.5,1.5 0 1 0 3,0 a1.5,1.5 0 1 0 -3,0")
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
