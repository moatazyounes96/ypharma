package com.younes.pharmadex.ui.screens2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.ui.components.PdBottomNav
import com.younes.pharmadex.ui.components.PdWordmark
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

internal data class TherapeuticClassItem(
    val ar: String,
    val en: String,
    val count: String,
    val searchQuery: String,
)

internal data class TherapeuticSystemGroup(
    val id: String,
    val ar: String,
    val en: String,
    val icon: ImageVector,
    val accent: Color,
    val items: List<TherapeuticClassItem>,
)

internal val PHARMADEX_CLINICAL_GROUPS: List<TherapeuticSystemGroup> = listOf(
    TherapeuticSystemGroup(
        id = "infect",
        ar = "العدوى والمناعة",
        en = "Anti-Infectives & Immunity",
        icon = PdIcons.Pill,
        accent = Color(0xFF0EA5E9),
        items = listOf(
            TherapeuticClassItem("مضادات بكتيرية", "Antibacterials", "1,240", "amoxicillin"),
            TherapeuticClassItem("مضادات الفطريات", "Antifungals", "310", "fluconazole"),
            TherapeuticClassItem("مضادات الفيروسات", "Antivirals", "185", "acyclovir"),
            TherapeuticClassItem("الطفيليات والديدان", "Antiparasitics", "140", "albendazole"),
            TherapeuticClassItem("الأمصال والتطعيمات", "Vaccines & Sera", "95", "vaccine"),
            TherapeuticClassItem("دعم المناعة", "Immune Support", "260", "zinc"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "pain",
        ar = "الألم والالتهاب والأعصاب",
        en = "Pain, Inflammation & CNS",
        icon = PdIcons.Thermometer,
        accent = Color(0xFFF59E0B),
        items = listOf(
            TherapeuticClassItem("مسكنات وخافضات حرارة", "Analgesics & Antipyretics", "890", "paracetamol"),
            TherapeuticClassItem("مضادات الالتهاب والتورم", "Anti-Inflammatories", "520", "diclofenac"),
            TherapeuticClassItem("علاج الصداع النصفي", "Migraine Therapy", "145", "sumatriptan"),
            TherapeuticClassItem("أعصاب وتركيز وانتباه", "Neurology & Focus", "320", "piracetam"),
            TherapeuticClassItem("الصحة النفسية والمهدئات", "Psychiatry & Calming", "275", "escitalopram"),
            TherapeuticClassItem("مخدر موضعي", "Local Anesthetics", "110", "lidocaine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "cardio",
        ar = "القلب والأوعية والدم",
        en = "Cardiovascular & Blood",
        icon = PdIcons.HeartPulse,
        accent = Color(0xFFE11D48),
        items = listOf(
            TherapeuticClassItem("ضغط الدم المرتفع", "Antihypertensives", "640", "bisoprolol"),
            TherapeuticClassItem("ضبط انخفاض الضغط", "Hypotension Support", "75", "midodrine"),
            TherapeuticClassItem("سيولة الدم والتجلط", "Anticoagulants", "210", "aspirin"),
            TherapeuticClassItem("الكوليسترول والدهون", "Lipid Lowering", "290", "atorvastatin"),
            TherapeuticClassItem("مدرات البول", "Diuretics", "165", "furosemide"),
            TherapeuticClassItem("الحديد وعلاج الأنيميا", "Iron & Anemia", "340", "ferrous"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "resp",
        ar = "الجهاز التنفسي والحساسية",
        en = "Respiratory & Allergy",
        icon = PdIcons.Inhaler,
        accent = Color(0xFF06B6D4),
        items = listOf(
            TherapeuticClassItem("البرد والإنفلونزا", "Cold & Flu", "480", "congestal"),
            TherapeuticClassItem("مهدئات الكحة", "Antitussives", "360", "dextromethorphan"),
            TherapeuticClassItem("مذيبات وطاردات البلغم", "Mucolytics", "295", "ambroxol"),
            TherapeuticClassItem("موسعات الشعب والربو", "Bronchodilators", "240", "salbutamol"),
            TherapeuticClassItem("مضادات الحساسية", "Antihistamines", "415", "cetirizine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "gi",
        ar = "الجهاز الهضمي والكبد",
        en = "GI & Digestive",
        icon = PdIcons.Stethoscope,
        accent = Color(0xFF10B981),
        items = listOf(
            TherapeuticClassItem("الحموضة وقرحة المعدة", "Antacids & Ulcer", "430", "omeprazole"),
            TherapeuticClassItem("القولون والمغص والتقلصات", "IBS & Antispasmodics", "385", "mebeverine"),
            TherapeuticClassItem("الانتفاخ وعسر الهضم", "Bloating & Digestion", "310", "simethicone"),
            TherapeuticClassItem("الغثيان والقيء", "Antiemetics", "195", "domperidone"),
            TherapeuticClassItem("الإسهال ومطهرات الأمعاء", "Antidiarrheals", "220", "nifuroxazide"),
            TherapeuticClassItem("الملينات وعلاج الإمساك", "Laxatives", "180", "lactulose"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "msk",
        ar = "العظام والمفاصل والعضلات",
        en = "Bones & Joints",
        icon = PdIcons.ShieldCheck,
        accent = Color(0xFF6366F1),
        items = listOf(
            TherapeuticClassItem("باسطات العضلات", "Muscle Relaxants", "230", "orphenadrine"),
            TherapeuticClassItem("الروماتيزم والتهاب المفاصل", "Rheumatology", "315", "meloxicam"),
            TherapeuticClassItem("علاج النقرس", "Gout Therapy", "115", "allopurinol"),
            TherapeuticClassItem("دهانات المساج والعضلات", "Topical Muscle Relief", "265", "diclofenac gel"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "endo",
        ar = "الغدد والسكري والأيض",
        en = "Endocrine & Metabolism",
        icon = PdIcons.Drops,
        accent = Color(0xFF8B5CF6),
        items = listOf(
            TherapeuticClassItem("تنظيم سكر الدم", "Antidiabetics", "410", "metformin"),
            TherapeuticClassItem("الغدة الدرقية والهرمونات", "Thyroid & Hormones", "190", "levothyroxine"),
            TherapeuticClassItem("المسالك البولية والكلى", "Urology & Renal", "170", "tamsulosin"),
            TherapeuticClassItem("الأورام والعلاجات المتخصصة", "Oncology & Specialty", "125", "tamoxifen"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "vit",
        ar = "الفيتامينات والمعادن والتغذية",
        en = "Vitamins & Nutrition",
        icon = PdIcons.Baby,
        accent = Color(0xFFD97706),
        items = listOf(
            TherapeuticClassItem("فيتامينات متعددة ومقويات", "Multivitamins", "560", "multivitamin"),
            TherapeuticClassItem("فيتامين B وحمض الفوليك", "Vitamin B & Folate", "380", "folic acid"),
            TherapeuticClassItem("فيتامين D والكالسيوم", "Vitamin D & Calcium", "445", "vitamin d"),
            TherapeuticClassItem("فيتامين C والزنك", "Vitamin C & Zinc", "330", "vitamin c"),
            TherapeuticClassItem("مضادات الأكسدة", "Antioxidants", "210", "selenium"),
            TherapeuticClassItem("فواتح الشهية وبدائل السكر", "Appetite & Sweeteners", "185", "cyproheptadine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "derm",
        ar = "الجلدية والعناية والجروح",
        en = "Dermatology & Wound Care",
        icon = PdIcons.Cosmetics,
        accent = Color(0xFFEC4899),
        items = listOf(
            TherapeuticClassItem("علاج حب الشباب", "Acne Care", "245", "adapalene"),
            TherapeuticClassItem("الصدفية وتهدئة الجلد", "Psoriasis & Soothing", "175", "betamethasone"),
            TherapeuticClassItem("ترطيب وتفتيح البشرة", "Moisturizers & Brightening", "390", "panthenol"),
            TherapeuticClassItem("الشعر ومضادات القشرة", "Hair & Anti-Dandruff", "280", "ketoconazole"),
            TherapeuticClassItem("المطهرات والتئام الجروح", "Antiseptics & Wound Care", "230", "povidone"),
        ),
    ),
)

@Composable
internal fun TherapeuticDirectoryScreen(
    arabic: Boolean,
    tokens: DdTokens,
    initialGroupId: String? = null,
    onBack: () -> Unit,
    onSelectClass: (String) -> Unit,
    onSelectTab: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedGroup by remember(initialGroupId) { mutableStateOf(initialGroupId ?: "all") }
    var searchText by remember { mutableStateOf("") }

    val totalCount = remember { PHARMADEX_CLINICAL_GROUPS.sumOf { it.items.size } }
    val query = searchText.trim().lowercase()

    val visibleGroups = remember(selectedGroup, query) {
        PHARMADEX_CLINICAL_GROUPS
            .filter { selectedGroup == "all" || it.id == selectedGroup }
            .map { group ->
                val matchesGroup = query.isNotEmpty() &&
                    (group.ar.lowercase().contains(query) || group.en.lowercase().contains(query))
                val filteredItems = if (query.isEmpty() || matchesGroup) {
                    group.items
                } else {
                    group.items.filter {
                        it.ar.lowercase().contains(query) ||
                            it.en.lowercase().contains(query) ||
                            it.searchQuery.lowercase().contains(query)
                    }
                }
                group.copy(items = filteredItems)
            }
            .filter { it.items.isNotEmpty() }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(tokens.canvas)
    ) {
        Column(Modifier.fillMaxSize()) {
            // Unified Curved Obsidian Header
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF12151D), Color(0xFF111318))
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(13.dp))
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        PdIcon(
                            if (arabic) PdIcons.ChevronRight else PdIcons.ChevronLeft,
                            contentDescription = if (arabic) "رجوع" else "Back",
                            tint = Color.White,
                            size = 20.dp,
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PdWordmark(sizeSp = 22f, onDark = true)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (arabic) "دليل التصنيفات العلاجية" else "Therapeutic Directory",
                            style = ddSt(13f, FontWeight.ExtraBold, Color.White.copy(alpha = 0.9f)),
                        )
                    }

                    Spacer(Modifier.size(38.dp))
                }

                Spacer(Modifier.height(12.dp))

                // Rounded search input inside Obsidian Header
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (tokens.isDark) Color(0xFF1C202B) else Color.White)
                        .border(
                            1.dp,
                            if (tokens.isDark) Color.White.copy(alpha = 0.1f) else Color.Transparent,
                            RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PdIcon(PdIcons.Search, null, Color(0xFF0EA5E9), size = 18.dp)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchText.isEmpty()) {
                            Text(
                                text = if (arabic) "ابحث في ${PHARMADEX_CLINICAL_GROUPS.size} مجموعات و$totalCount تصنيفًا..."
                                else "Search ${PHARMADEX_CLINICAL_GROUPS.size} systems & $totalCount classes...",
                                style = ddSt(12.5f, FontWeight.SemiBold, tokens.textSecondary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            singleLine = true,
                            textStyle = ddSt(13f, FontWeight.Bold, tokens.textPrimary),
                            cursorBrush = SolidColor(Color(0xFF0EA5E9)),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (searchText.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(tokens.recessed)
                                .clickable { searchText = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            PdIcon(PdIcons.Close, null, tokens.textSecondary, size = 13.dp)
                        }
                    }
                }
            }

            // System Group Filter Chips
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val allActive = selectedGroup == "all"
                DirectoryFilterChip(
                    label = if (arabic) "الكل (${PHARMADEX_CLINICAL_GROUPS.size})" else "All (${PHARMADEX_CLINICAL_GROUPS.size})",
                    dotColor = null,
                    active = allActive,
                    tokens = tokens,
                    onClick = { selectedGroup = "all" },
                )
                PHARMADEX_CLINICAL_GROUPS.forEach { group ->
                    DirectoryFilterChip(
                        label = if (arabic) group.ar else group.en,
                        dotColor = group.accent,
                        active = selectedGroup == group.id,
                        tokens = tokens,
                        onClick = { selectedGroup = group.id },
                    )
                }
            }

            // Grouped 2-column sub-category blocks
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                if (visibleGroups.isEmpty()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (arabic) "لا توجد تصنيفات مطابقة لبحثك" else "No matching classes found",
                            style = ddSt(13.5f, FontWeight.Bold, tokens.textSecondary),
                        )
                    }
                } else {
                    visibleGroups.forEach { group ->
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(group.accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PdIcon(group.icon, null, group.accent, size = 16.dp)
                                    }
                                    Text(
                                        text = if (arabic) group.ar else group.en,
                                        style = ddSt(14f, FontWeight.Black, tokens.textPrimary),
                                    )
                                }
                                Box(
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(tokens.recessed)
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (arabic) "${group.items.size} أقسام" else "${group.items.size} classes",
                                        style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                                    )
                                }
                            }

                            group.items.chunked(2).forEach { pair ->
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                                ) {
                                    pair.forEach { item ->
                                        DirectoryClassCard(
                                            item = item,
                                            icon = group.icon,
                                            accent = group.accent,
                                            arabic = arabic,
                                            tokens = tokens,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            onClick = { onSelectClass(item.searchQuery) },
                                        )
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(104.dp))
            }
        }

        // Unified Floating Obsidian Dock Footer
        Box(Modifier.align(Alignment.BottomCenter)) {
            PdBottomNav(
                activeId = "search",
                arabic = arabic,
                onSelect = { tab ->
                    onBack()
                    if (tab != "search") onSelectTab(tab)
                },
            )
        }
    }
}

@Composable
private fun DirectoryFilterChip(
    label: String,
    dotColor: Color?,
    active: Boolean,
    tokens: DdTokens,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(999.dp)
    val bg: Brush = when {
        active && tokens.isDark -> SolidColor(Color(0xFF0EA5E9))
        active -> SolidColor(Color(0xFF111318))
        else -> tokens.card
    }
    val fg = when {
        active && tokens.isDark -> Color(0xFF07131B)
        active -> Color.White
        else -> tokens.textPrimary
    }
    Row(
        Modifier
            .height(34.dp)
            .clip(shape)
            .background(bg)
            .border(1.dp, if (active) bg else SolidColor(tokens.cardBorder), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active && tokens.isDark) Color(0xFF07131B) else dotColor)
            )
        }
        Text(label, style = ddSt(11.5f, FontWeight.ExtraBold, fg), maxLines = 1)
    }
}

@Composable
private fun DirectoryClassCard(
    item: TherapeuticClassItem,
    icon: ImageVector,
    accent: Color,
    arabic: Boolean,
    tokens: DdTokens,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .then(if (tokens.cardShadow > 0.dp) Modifier.shadow(tokens.cardShadow, shape, clip = false) else Modifier)
            .clip(shape)
            .background(tokens.card)
            .border(1.dp, tokens.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accent.copy(alpha = 0.13f))
                .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            PdIcon(icon, null, accent, size = 18.dp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = if (arabic) item.ar else item.en,
                style = ddSt(12f, FontWeight.ExtraBold, tokens.textPrimary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (arabic) "${item.count} صنف" else "${item.count} items",
                style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                maxLines = 1,
            )
        }
    }
}
