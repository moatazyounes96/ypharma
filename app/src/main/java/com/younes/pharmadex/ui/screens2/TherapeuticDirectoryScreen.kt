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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.younes.pharmadex.isolateNumbers
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import com.younes.pharmadex.ui.components.PdWordmark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.younes.pharmadex.ui.components.PdIcon
import com.younes.pharmadex.ui.components.PdIcons

/**
 * One therapeutic class: what it is called and the seed its card searches for. There is no count
 * here on purpose - the number on the card is measured against the catalogue at run time
 * ([com.younes.pharmadex.data.TherapeuticCounts]), because the typed figures this used to carry
 * ("1,240", "890") were invented (his word through main, 23 Dec 2026).
 */
internal data class TherapeuticClassItem(
    val ar: String,
    val en: String,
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
            TherapeuticClassItem("مضادات بكتيرية", "Antibacterials", "amoxicillin"),
            TherapeuticClassItem("مضادات الفطريات", "Antifungals", "fluconazole"),
            TherapeuticClassItem("مضادات الفيروسات", "Antivirals", "aciclovir"),
            TherapeuticClassItem("الطفيليات والديدان", "Antiparasitics", "albendazole"),
            TherapeuticClassItem("الأمصال والتطعيمات", "Vaccines & Sera", "vaccine"),
            TherapeuticClassItem("دعم المناعة", "Immune Support", "zinc"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "pain",
        ar = "الألم والالتهاب والأعصاب",
        en = "Pain, Inflammation & CNS",
        icon = PdIcons.Thermometer,
        accent = Color(0xFFF59E0B),
        items = listOf(
            TherapeuticClassItem("مسكنات وخافضات حرارة", "Analgesics & Antipyretics", "paracetamol"),
            TherapeuticClassItem("مضادات الالتهاب والتورم", "Anti-Inflammatories", "diclofenac"),
            TherapeuticClassItem("علاج الصداع النصفي", "Migraine Therapy", "sumatriptan"),
            TherapeuticClassItem("أعصاب وتركيز وانتباه", "Neurology & Focus", "piracetam"),
            TherapeuticClassItem("الصحة النفسية والمهدئات", "Psychiatry & Calming", "escitalopram"),
            TherapeuticClassItem("مخدر موضعي", "Local Anesthetics", "lidocaine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "cardio",
        ar = "القلب والأوعية والدم",
        en = "Cardiovascular & Blood",
        icon = PdIcons.HeartPulse,
        accent = Color(0xFFE11D48),
        items = listOf(
            TherapeuticClassItem("ضغط الدم المرتفع", "Antihypertensives", "bisoprolol"),
            TherapeuticClassItem("ضبط انخفاض الضغط", "Hypotension Support", "midodrine"),
            TherapeuticClassItem("سيولة الدم والتجلط", "Anticoagulants", "clopidogrel"),
            TherapeuticClassItem("الكوليسترول والدهون", "Lipid Lowering", "atorvastatin"),
            TherapeuticClassItem("مدرات البول", "Diuretics", "furosemide"),
            TherapeuticClassItem("الحديد وعلاج الأنيميا", "Iron & Anemia", "ferrous"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "resp",
        ar = "الجهاز التنفسي والحساسية",
        en = "Respiratory & Allergy",
        icon = PdIcons.Inhaler,
        accent = Color(0xFF06B6D4),
        items = listOf(
            TherapeuticClassItem("البرد والإنفلونزا", "Cold & Flu", "chlorpheniramine"),
            TherapeuticClassItem("مهدئات الكحة", "Antitussives", "dextromethorphan"),
            TherapeuticClassItem("مذيبات وطاردات البلغم", "Mucolytics", "ambroxol"),
            TherapeuticClassItem("موسعات الشعب والربو", "Bronchodilators", "salbutamol"),
            TherapeuticClassItem("مضادات الحساسية", "Antihistamines", "cetirizine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "gi",
        ar = "الجهاز الهضمي والكبد",
        en = "GI & Digestive",
        icon = PdIcons.Stethoscope,
        accent = Color(0xFF10B981),
        items = listOf(
            TherapeuticClassItem("الحموضة وقرحة المعدة", "Antacids & Ulcer", "omeprazole"),
            TherapeuticClassItem("القولون والمغص والتقلصات", "IBS & Antispasmodics", "mebeverine"),
            TherapeuticClassItem("الانتفاخ وعسر الهضم", "Bloating & Digestion", "simethicone"),
            TherapeuticClassItem("الغثيان والقيء", "Antiemetics", "domperidone"),
            TherapeuticClassItem("الإسهال ومطهرات الأمعاء", "Antidiarrheals", "nifuroxazide"),
            TherapeuticClassItem("الملينات وعلاج الإمساك", "Laxatives", "lactulose"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "msk",
        ar = "العظام والمفاصل والعضلات",
        en = "Bones & Joints",
        icon = PdIcons.ShieldCheck,
        accent = Color(0xFF6366F1),
        items = listOf(
            TherapeuticClassItem("باسطات العضلات", "Muscle Relaxants", "ketoprofen"),
            TherapeuticClassItem("الروماتيزم والتهاب المفاصل", "Rheumatology", "meloxicam"),
            TherapeuticClassItem("علاج النقرس", "Gout Therapy", "allopurinol"),
            TherapeuticClassItem("دهانات المساج والعضلات", "Topical Muscle Relief", "methyl salicylate"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "endo",
        ar = "الغدد والسكري والأيض",
        en = "Endocrine & Metabolism",
        icon = PdIcons.Drops,
        accent = Color(0xFF8B5CF6),
        items = listOf(
            TherapeuticClassItem("تنظيم سكر الدم", "Antidiabetics", "metformin"),
            TherapeuticClassItem("الغدة الدرقية والهرمونات", "Thyroid & Hormones", "levothyroxine"),
            TherapeuticClassItem("المسالك البولية والكلى", "Urology & Renal", "tamsulosin"),
            TherapeuticClassItem("الأورام والعلاجات المتخصصة", "Oncology & Specialty", "tamoxifen"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "vit",
        ar = "الفيتامينات والمعادن والتغذية",
        en = "Vitamins & Nutrition",
        icon = PdIcons.Baby,
        accent = Color(0xFFD97706),
        items = listOf(
            TherapeuticClassItem("فيتامينات متعددة ومقويات", "Multivitamins", "multivitamin"),
            TherapeuticClassItem("فيتامين B وحمض الفوليك", "Vitamin B & Folate", "folic acid"),
            TherapeuticClassItem("فيتامين D والكالسيوم", "Vitamin D & Calcium", "vitamin d"),
            TherapeuticClassItem("فيتامين C والزنك", "Vitamin C & Zinc", "vitamin c"),
            TherapeuticClassItem("مضادات الأكسدة", "Antioxidants", "selenium"),
            TherapeuticClassItem("فواتح الشهية وبدائل السكر", "Appetite & Sweeteners", "cyproheptadine"),
        ),
    ),
    TherapeuticSystemGroup(
        id = "derm",
        ar = "الجلدية والعناية والجروح",
        en = "Dermatology & Wound Care",
        icon = PdIcons.Cosmetics,
        accent = Color(0xFFEC4899),
        items = listOf(
            TherapeuticClassItem("علاج حب الشباب", "Acne Care", "adapalene"),
            TherapeuticClassItem("الصدفية وتهدئة الجلد", "Psoriasis & Soothing", "betamethasone"),
            TherapeuticClassItem("ترطيب وتفتيح البشرة", "Moisturizers & Brightening", "panthenol"),
            TherapeuticClassItem("الشعر ومضادات القشرة", "Hair & Anti-Dandruff", "ketoconazole"),
            TherapeuticClassItem("المطهرات والتئام الجروح", "Antiseptics & Wound Care", "povidone"),
        ),
    ),
)

@Composable
internal fun TherapeuticDirectoryScreen(
    arabic: Boolean,
    tokens: DdTokens,
    initialGroupId: String? = null,
    onBack: () -> Unit,
    /** A class was tapped: the host opens the class's own page, whole (24 Dec 2026). */
    onSelectClass: (TherapeuticClassItem) -> Unit,
    onSelectTab: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    // The dock floats over this page; without its height in the list's end padding the last class
    // row was drawn under the bar and its name was cut in half (QA round on 1.0.177, 26 Dec 2026).
    val dockInset = com.younes.pharmadex.ui.components.rememberDockInset()

    var selectedGroup by remember(initialGroupId) { mutableStateOf(initialGroupId ?: "all") }
    var searchText by remember { mutableStateOf("") }

    // Every number on this screen is measured, not typed: the counts come from the catalogue the app
    // searches, once, off the main thread, and a class whose count cannot be read says so instead of
    // showing a zero (his word through main, 23 Dec 2026).
    val ctx = LocalContext.current
    var classCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    // Loading and "there is nothing to read" are different states, and the card says different
    // things for them: a dot-dot-dot while the pack is being read, "no data" once it answered
    // nothing at all (a phone without the catalogue).
    var countsLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val seeds = PHARMADEX_CLINICAL_GROUPS.flatMap { g -> g.items.map { it.searchQuery } }
        classCounts = withContext(Dispatchers.IO) {
            com.younes.pharmadex.data.TherapeuticCounts.counts(ctx, seeds)
        }
        countsLoaded = true
    }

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
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp + dockInset),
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
                                            count = if (countsLoaded) classCounts[item.searchQuery] ?: -1 else null,
                                            arabic = arabic,
                                            tokens = tokens,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight(),
                                            onClick = { onSelectClass(item) },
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
            PdBottomNavOverlay(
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
    /** Products behind this class, measured from the pack. Null while it is being read. */
    count: Int?,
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
                text = when {
                    count == null -> if (arabic) "…" else "…"
                    count < 0 -> if (arabic) "لا بيانات" else "No data"
                    count == 0 -> if (arabic) "لا نتائج" else "No products"
                    else -> if (arabic) isolateNumbers("$count صنف") else "$count items"
                },
                style = ddSt(10.5f, FontWeight.Bold, tokens.textSecondary),
                maxLines = 1,
            )
        }
    }
}
