package com.younes.pharmadex.reminders.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.R
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.Resource
import com.younes.pharmadex.reminders.data.*
import com.younes.pharmadex.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.younes.pharmadex.ui.screens2.DdCard

@Composable
fun AddEditPlanScreen(
    arabic: Boolean = false,
    // Non-null means edit an existing plan (loaded from Room on first composition).
    editingPlanId: Long? = null,
    // F1: real DDInter ingredient ids of the chosen package (never the cloud row_no).
    initialIngredientIds: List<Long>? = null,
    initialDrugName: String? = null,
    onBack: () -> Unit = {},
    onPlanSaved: () -> Unit = {}
) {
    val context = LocalContext.current
    // Asked where a reminder is created, not behind a Settings button: an alarm whose notification
    // the system drops is a dose that never reaches him, and the drop used to be silent (main, 21
    // Dec 2026). The save goes ahead either way; the reminders screen says so if it is still off.
    val notifPermLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    val repository = remember { RemindersRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    val isEditing = editingPlanId != null && editingPlanId > 0L

    var customName by remember { mutableStateOf(initialDrugName ?: "") }
    var nameSearchJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var lastNameQuery by remember { mutableStateOf("") }
    var selectedIngredientIds by remember { mutableStateOf(initialIngredientIds) }
    var strengthText by remember { mutableStateOf("") }
    var selectedForm by remember { mutableStateOf(DosageForm.TABLET) }
    // No default: an empty field is the only honest starting state for a dose. A pre-filled 1.0
    // would be saved by a user who never looked at it, and the reminder would then tell them to
    // take one of something they never chose.
    var doseAmount by remember { mutableStateOf("") }
    var showDoseError by remember { mutableStateOf(false) }
    var showNameError by remember { mutableStateOf(false) }
    var doseUnit by remember { mutableStateOf(if (arabic) "قرص" else "Tablet") }
    var mealInstruction by remember { mutableStateOf(MealInstruction.IRRELEVANT) }
    var scheduleType by remember { mutableStateOf(ScheduleType.FIXED_TIMES) }

    // Times for fixed schedule
    var scheduledTimes by remember { mutableStateOf(listOf("08:00", "20:00")) }
    var intervalHours by remember { mutableStateOf("8") }
    var weekdaysMask by remember { mutableStateOf(127) } // All days by default (binary 1111111)

    // Stock tracking
    var enableStock by remember { mutableStateOf(false) }
    var remainingStock by remember { mutableStateOf("20") }
    var refillThreshold by remember { mutableStateOf("5") }

    // Preserve identity / metadata when editing so we do not reset startDate or createdAt.
    var loadedStartDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var loadedCreatedAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var loadedIsActive by remember { mutableStateOf(true) }
    var loadedProfileId by remember { mutableStateOf(1L) }
    var loadedNotes by remember { mutableStateOf<String?>(null) }
    var loadedEndDate by remember { mutableStateOf<Long?>(null) }
    var loadedDurationDays by remember { mutableStateOf<Int?>(null) }
    var planLoaded by remember { mutableStateOf(!isEditing) }
    var saving by remember { mutableStateOf(false) }

    // Search autocomplete (cloud catalog only — offline Db removed)
    var isSearching by remember { mutableStateOf(false) }
    var cloudHits by remember { mutableStateOf<List<com.younes.pharmadex.data.SearchIdxRow>>(emptyList()) }
    var resolvingHit by remember { mutableStateOf(false) }

    // DDInter Drug-Drug interaction warnings. F1: a failed check is a state of its own, not an empty list.
    var interactionCheck by remember { mutableStateOf<InteractionCheck?>(null) }

    // Load existing plan when editing.
    LaunchedEffect(editingPlanId) {
        val id = editingPlanId ?: return@LaunchedEffect
        if (id <= 0L) return@LaunchedEffect
        val details = withContext(Dispatchers.IO) { repository.getPlanWithDetails(id) }
        if (details != null) {
            val plan = details.plan
            customName = plan.customName
            selectedIngredientIds = plan.ingredientIds
            strengthText = plan.strengthText.orEmpty()
            selectedForm = plan.form
            doseAmount = plan.doseAmount.toString()
            doseUnit = plan.doseUnit
            mealInstruction = plan.instructions
            scheduleType = plan.scheduleType
            scheduledTimes = details.times.map { it.timeOfDay }.ifEmpty { listOf("08:00", "20:00") }
            intervalHours = (plan.intervalHours ?: 8).toString()
            weekdaysMask = plan.weekdaysMask ?: 127
            loadedStartDate = plan.startDate
            loadedCreatedAt = plan.createdAt
            loadedIsActive = plan.isActive
            loadedProfileId = plan.profileId
            loadedNotes = plan.notes
            loadedEndDate = plan.endDate
            loadedDurationDays = plan.durationDays
            val stock = details.stock
            if (stock != null) {
                enableStock = true
                remainingStock = stock.remainingUnits.toString()
                refillThreshold = stock.refillThreshold.toString()
            }
            planLoaded = true
        } else {
            planLoaded = true
        }
    }

    // Auto check interactions when drug is selected
    LaunchedEffect(selectedIngredientIds) {
        interactionCheck = if (selectedIngredientIds != null) {
            repository.checkPotentialInteractions(selectedIngredientIds)
        } else {
            null
        }
    }

    // A half-filled form is work, and the second back press used to throw it away without a word
    // (user crawl, 21 Dec 2026): the keyboard closes on the first press, so the second one leaves the
    // screen and the typed name is gone. Anything typed counts as work, and the screen asks first.
    var confirmDiscard by remember { mutableStateOf(false) }
    val dirty = !isEditing && (
        customName.isNotBlank() || strengthText.isNotBlank() || doseAmount.isNotBlank() ||
            !selectedIngredientIds.isNullOrEmpty()
        )
    fun requestBack() {
        if (dirty) confirmDiscard = true else onBack()
    }
    androidx.activity.compose.BackHandler { requestBack() }

    if (confirmDiscard) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text(if (arabic) "تجاهل هذا الدواء؟" else "Discard this medication?") },
            text = {
                Text(
                    if (arabic) "الاسم والجرعة اللذان أدخلتهما سيضيعان."
                    else "The name and dose you entered will be lost.",
                )
            },
            confirmButton = {
                Text(
                    if (arabic) "تجاهل" else "Discard",
                    modifier = Modifier
                        .clickable { confirmDiscard = false; onBack() }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    color = com.younes.pharmadex.ui.screens2.ddTokens().accentLookalike,
                )
            },
            dismissButton = {
                Text(
                    if (arabic) "متابعة التعديل" else "Keep editing",
                    modifier = Modifier
                        .clickable { confirmDiscard = false }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            },
        )
    }

    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            com.younes.pharmadex.ui.screens2.DdCurvedHeader(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                ar = arabic,
                title = stringResource(if (isEditing) R.string.title_edit_plan else R.string.title_add_plan),
                onBack = { requestBack() },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. NON-NEGOTIABLE MEDICAL DISCLAIMER BANNER
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(com.younes.pharmadex.ui.screens2.ddTokens().accentRemind.copy(alpha = 0.12f))
                    .border(1.dp, com.younes.pharmadex.ui.screens2.ddTokens().accentRemind, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.WarningTriangle, 20.dp, androidx.compose.ui.graphics.Color(0xFFD98A00))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.medical_disclaimer_title),
                            style = androidx.compose.ui.text.TextStyle(textDirection = if (arabic) androidx.compose.ui.text.style.TextDirection.Rtl else androidx.compose.ui.text.style.TextDirection.Ltr),

                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.medical_disclaimer),
                            style = androidx.compose.ui.text.TextStyle(textDirection = if (arabic) androidx.compose.ui.text.style.TextDirection.Rtl else androidx.compose.ui.text.style.TextDirection.Ltr),

                            fontSize = 11.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // 2. MEDICINE NAME & SEARCH FROM CORE DB
            DdCard(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                modifier = Modifier.fillMaxWidth(),
                radius = 16.dp,
                padding = 16.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.label_medicine_name),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = customName,
                        onValueChange = { query ->
                            customName = query
                            if (query.isNotBlank()) showNameError = false
                            selectedIngredientIds = null
                            nameSearchJob?.cancel()
                            if (query.trim().length >= 2) {
                                nameSearchJob = scope.launch {
                                    kotlinx.coroutines.delay(300)
                                    if (query != customName) return@launch
                                    if (query.trim() == lastNameQuery) return@launch
                                    lastNameQuery = query.trim()
                                    // The phone's index answers first (names and active ingredients,
                                    // offline); the server search stays as the fallback.
                                    // Privacy-first: keep reminder medication searches 100% on-device (never leak to Supabase).
                                    val res = try {
                                        com.younes.pharmadex.data.CloudCatalogRepository.searchLocal(query.trim(), limit = 8)
                                    } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { null }
                                    if (query != customName) return@launch
                                    val hits = (res as? com.younes.pharmadex.data.Resource.Success)?.data.orEmpty()
                                    cloudHits = hits
                                    isSearching = hits.isNotEmpty()
                                }
                            } else {
                                lastNameQuery = ""
                                cloudHits = emptyList()
                                isSearching = false
                            }
                        },
                        placeholder = { Text(stringResource(R.string.hint_search_medicine), fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )

                    if (showNameError) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (arabic) "أدخل اسم الدواء أولاً" else "Please enter a medicine name",
                            color = com.younes.pharmadex.ui.screens2.ddTokens().accentDanger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    // Autocomplete drop results from Core DB
                    if (isSearching && cloudHits.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                .padding(4.dp)
                        ) {
                            cloudHits.forEach { hit ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            customName = if (arabic) (hit.tradeNameAr ?: hit.tradeNameEn) else hit.tradeNameEn
                                            isSearching = false
                                            cloudHits = emptyList()
                                            // Resolve real DDInter ingredient ids from the package row
                                            // (search_idx does not carry ingredient_ids).
                                            scope.launch {
                                                resolvingHit = true
                                                try {
                                                    // Resolve ingredient IDs locally from Part.Medicines so personal reminders stay offline.
                                                    val localIds = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                        com.younes.pharmadex.data.LocalInteractions.localIngredientIdsForRow(context, hit.rowNo)
                                                    }
                                                    selectedIngredientIds = localIds?.map { it.toLong() }
                                                } catch (_: Exception) {
                                                    selectedIngredientIds = null
                                                } finally {
                                                    resolvingHit = false
                                                }
                                            }
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.Pill, 16.dp, androidx.compose.ui.graphics.Color.Unspecified)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            (if (arabic) (hit.tradeNameAr ?: hit.tradeNameEn) else hit.tradeNameEn) +
                                                if (hit.nearMatch) (if (arabic) "  (قريب إملائياً)" else "  (near match)") else "",
                                            fontWeight = FontWeight.Bold, fontSize = 12.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                                        )
                                        Text(
                                            if (arabic) hit.sAr?.lineSequence()?.map { it.trim() }?.firstOrNull { l -> l.any { it in '\u0600'..'\u06FF' } } ?: ""
                                            else hit.subtitle ?: hit.sEn ?: "",
                                            fontSize = 10.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.label_strength),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = strengthText,
                        onValueChange = { strengthText = it },
                        placeholder = { Text(stringResource(R.string.hint_strength), fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true
                    )
                }
            }

            // 3. DDInter DRUG-DRUG INTERACTION WARNING (IF FOUND)
            val foundInteractions = (interactionCheck as? InteractionCheck.Ok)?.rows.orEmpty()
            if (foundInteractions.isNotEmpty()) {
                DdCard(
                    tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                    modifier = Modifier.fillMaxWidth(),
                    radius = 16.dp,
                    padding = 0.dp,
                    tint = com.younes.pharmadex.ui.screens2.ddTokens().brand.copy(alpha = 0.12f),
                    borderColor = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFEF4444),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.WarningTriangle, 20.dp, androidx.compose.ui.graphics.Color(0xFFD98A00))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.ddinter_warning_title),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ddinter_source_tag),
                            fontSize = 10.sp,
                            color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFB91C1C),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        foundInteractions.forEach { interaction ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${interaction.ingredientA} ↔ ${interaction.ingredientB}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                                        )
                                        Text(
                                            text = if (interaction.severity.equals("Unknown", true))
                                                (if (arabic) "الخطورة غير معروفة" else "SEVERITY UNKNOWN")
                                            else interaction.severity.uppercase(),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            color = if (com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626)
                                        )
                                    }
                                    if (interaction.notice.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = interaction.notice,
                                            fontSize = 11.sp,
                                            color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3b. F1: the check itself failed - say so instead of showing nothing.
            val failedCheck = interactionCheck as? InteractionCheck.Failed
            if (failedCheck != null) {
                DdCard(
                    tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                    modifier = Modifier.fillMaxWidth(),
                    radius = 16.dp,
                    padding = 0.dp,
                    tint = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind.copy(alpha = 0.12f),
                    borderColor = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind,
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            com.younes.pharmadex.ui.components.PdGlyph(com.younes.pharmadex.ui.components.PdIcons.WarningTriangle, 20.dp, androidx.compose.ui.graphics.Color(0xFFD98A00))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (arabic) "تعذر فحص التداخلات الدوائية" else "Interaction check unavailable",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (arabic) "لم يتم التحقق من تداخلات هذا الدواء مع أدويتك الحالية. راجع الصيدلي قبل الاستخدام."
                            else "This medicine was not checked against your current medicines. Ask your pharmacist before use.",
                            fontSize = 11.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().accentRemind,
                            lineHeight = 15.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // The reason is the raw exception text, in English, and it was printed under an
                        // Arabic warning on an Arabic screen (review H-09). The state is the message:
                        // the check could not run, and the leaflet stays the reference. The throw itself
                        // is deliberate (RemindersRepository documents failing loudly over returning an
                        // empty list), so only its presentation changes.
                        Text(
                            text = if (arabic) "تعذّر تشغيل الفحص الآن. النشرة الداخلية للدواء هي المرجع."
                            else "The check could not run just now. The medicine's leaflet is the reference.",
                            fontSize = 11.sp,
                            color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }
            }

            // 4. DOSAGE FORM & INSTRUCTIONS
            DdCard(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                modifier = Modifier.fillMaxWidth(),
                radius = 16.dp,
                padding = 16.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.label_dosage_form),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Form Chips
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DosageForm.values().forEach { form ->
                            val isSelected = selectedForm == form
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                    .clickable { selectedForm = form }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = form.label(arabic),
                                    color = if (isSelected) Color.White else com.younes.pharmadex.ui.screens2.ddTokens().textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Dose Amount & Unit Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_dose_amount), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = doseAmount,
                                onValueChange = {
                                    doseAmount = it
                                    if (showDoseError && (normalizeNumericInput(it).toDoubleOrNull() ?: 0.0) > 0.0) {
                                        showDoseError = false
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                isError = showDoseError,
                            )
                            if (showDoseError) {
                                Text(
                                    text = if (arabic) "اكتب الجرعة بالأرقام" else "Enter the dose as a number",
                                    fontSize = 11.sp,
                                    color = com.younes.pharmadex.ui.screens2.ddTokens().brand,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_dose_unit), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = doseUnit,
                                onValueChange = { doseUnit = it },
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Meal Instructions
                    Text(
                        text = stringResource(R.string.label_instructions),
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            MealInstruction.BEFORE_MEAL to stringResource(R.string.instruction_before_meal),
                            MealInstruction.AFTER_MEAL to stringResource(R.string.instruction_after_meal),
                            MealInstruction.WITH_MEAL to stringResource(R.string.instruction_with_meal),
                            MealInstruction.IRRELEVANT to stringResource(R.string.instruction_irrelevant)
                        ).chunked(2).forEach { pair -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { pair.forEach { (inst, label) ->
                            val active = mealInstruction == inst
                            val mealTokens = com.younes.pharmadex.ui.screens2.ddTokens()
                            val onBrand = if (0.2126f * mealTokens.brand.red + 0.7152f * mealTokens.brand.green + 0.0722f * mealTokens.brand.blue > 0.48f) Color(0xFF06281F) else Color.White
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) mealTokens.brand else mealTokens.recessed)
                                    .border(1.dp, if (active) mealTokens.brand else mealTokens.cardBorder, RoundedCornerShape(10.dp))
                                    .clickable { mealInstruction = inst }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    color = if (active) onBrand else mealTokens.textPrimary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        } } }
                    }
                }
            }

            // 5. SCHEDULE TYPE & TIMES
            DdCard(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                modifier = Modifier.fillMaxWidth(),
                radius = 16.dp,
                padding = 16.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.label_schedule_type),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ScheduleType.FIXED_TIMES to (if (arabic) "يومياً" else "Daily"),
                            ScheduleType.EVERY_N_HOURS to (if (arabic) "كل X ساعة" else "Every N h"),
                            ScheduleType.SPECIFIC_WEEKDAYS to (if (arabic) "أيام محددة" else "Weekdays"),
                            ScheduleType.AS_NEEDED to (if (arabic) "عند اللزوم" else "PRN")
                        ).forEach { (st, label) ->
                            val active = scheduleType == st
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (active) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                    .clickable { scheduleType = st }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    color = if (active) Color.White else com.younes.pharmadex.ui.screens2.ddTokens().textPrimary,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Detailed schedule config based on type
                    when (scheduleType) {
                        ScheduleType.FIXED_TIMES -> {
                            PlanDoseTimesEditor(
                                arabic = arabic,
                                scheduledTimes = scheduledTimes,
                                onTimesChanged = { scheduledTimes = it }
                            )
                        }
                        ScheduleType.EVERY_N_HOURS -> {
                            Text(stringResource(R.string.label_interval_hours), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = intervalHours,
                                onValueChange = { intervalHours = it },
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                        }
                        ScheduleType.SPECIFIC_WEEKDAYS -> {
                            Text(if (arabic) "أيام الأسبوع النشطة" else "Active Days of Week", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            // Bit indices match RemindersRepository: 0=Mon .. 6=Sun.
                            val days = remember(arabic) {
                                if (arabic) listOf(
                                    5 to "السبت", 6 to "الأحد", 0 to "الإثنين", 1 to "الثلاثاء",
                                    2 to "الأربعاء", 3 to "الخميس", 4 to "الجمعة"
                                ) else listOf(
                                    0 to "Mon", 1 to "Tue", 2 to "Wed", 3 to "Thu", 4 to "Fri", 5 to "Sat", 6 to "Sun"
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(days) { (bitIdx, label) ->
                                    val bit = 1 shl bitIdx
                                    val selected = (weekdaysMask and bit) != 0
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().recessed)
                                            .border(
                                                1.dp,
                                                if (selected) com.younes.pharmadex.ui.screens2.ddTokens().brand else com.younes.pharmadex.ui.screens2.ddTokens().cardBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                val next = if (selected) weekdaysMask and bit.inv() else weekdaysMask or bit
                                                if (next != 0) weekdaysMask = next
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (selected) Color.White else com.younes.pharmadex.ui.screens2.ddTokens().textPrimary,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            PlanDoseTimesEditor(
                                arabic = arabic,
                                scheduledTimes = scheduledTimes,
                                onTimesChanged = { scheduledTimes = it }
                            )
                        }
                        ScheduleType.AS_NEEDED -> {
                            Text(
                                text = if (arabic) "تُسجل الجرعة يدوياً فور أخذها ولا تُجدول مواعيد تنبيه مسبقة."
                                else "Doses are logged manually when taken with no pre-scheduled alarms.",
                                fontSize = 11.sp,
                                color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary
                            )
                        }
                    }
                }
            }

            // 6. STOCK TRACKER TOGGLE
            DdCard(
                tokens = com.younes.pharmadex.ui.screens2.ddTokens(),
                modifier = Modifier.fillMaxWidth(),
                radius = 16.dp,
                padding = 16.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(stringResource(R.string.label_stock_tracking), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textPrimary)
                            Text(stringResource(R.string.channel_refill_desc), fontSize = 11.sp, color = com.younes.pharmadex.ui.screens2.ddTokens().textSecondary)
                        }
                        Switch(
                            checked = enableStock,
                            onCheckedChange = { enableStock = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = com.younes.pharmadex.ui.screens2.ddTokens().brand)
                        )
                    }

                    if (enableStock) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_remaining_stock), fontSize = 11.sp)
                                OutlinedTextField(value = remainingStock, onValueChange = { remainingStock = it }, singleLine = true)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.label_refill_threshold), fontSize = 11.sp)
                                OutlinedTextField(value = refillThreshold, onValueChange = { refillThreshold = it }, singleLine = true)
                            }
                        }
                    }
                }
            }

            // 7. SAVE BUTTON
            Button(
                enabled = !saving && (!isEditing || planLoaded),
                onClick = {
                    if (saving) return@Button
                    if (customName.isBlank()) { showNameError = true; return@Button }
                    showNameError = false
                    if (isEditing && !planLoaded) return@Button
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        androidx.core.content.ContextCompat.checkSelfPermission(
                            context, android.Manifest.permission.POST_NOTIFICATIONS
                        ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    // Exact alarms are their own permission from Android 12, and without it the
                    // alarm is only a window that the system may delay: his 15:00 dose never fired
                    // (device check, 21 Dec 2026). Asked here, where the reminder is created.
                    if (android.os.Build.VERSION.SDK_INT >= 31) {
                        val am = context.getSystemService(android.content.Context.ALARM_SERVICE) as android.app.AlarmManager
                        if (!am.canScheduleExactAlarms()) {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                        android.net.Uri.parse("package:" + context.packageName),
                                    )
                                )
                            }
                        }
                    }
                    val doseValue = normalizeNumericInput(doseAmount).toDoubleOrNull()
                    if (doseValue == null || doseValue <= 0.0) {
                        showDoseError = true
                        return@Button
                    }
                    saving = true
                    scope.launch {
                        try {
                            val amount = doseValue
                            val interval = (normalizeNumericInput(intervalHours).toIntOrNull() ?: 8).coerceAtLeast(1)
                            val plan = MedicationPlan(
                                id = editingPlanId?.takeIf { it > 0L } ?: 0L,
                                ingredientIds = selectedIngredientIds,
                                customName = customName.trim(),
                                strengthText = strengthText.takeIf { it.isNotBlank() },
                                form = selectedForm,
                                doseAmount = amount,
                                doseUnit = doseUnit.trim(),
                                instructions = mealInstruction,
                                startDate = if (isEditing) loadedStartDate else System.currentTimeMillis(),
                                endDate = loadedEndDate,
                                durationDays = loadedDurationDays,
                                scheduleType = scheduleType,
                                intervalHours = interval,
                                weekdaysMask = weekdaysMask,
                                notes = loadedNotes,
                                profileId = loadedProfileId,
                                isActive = loadedIsActive,
                                createdAt = if (isEditing) loadedCreatedAt else System.currentTimeMillis()
                            )

                            val stock = if (enableStock) {
                                StockTracker(
                                    planId = plan.id,
                                    remainingUnits = normalizeNumericInput(remainingStock).toDoubleOrNull()?.coerceAtLeast(0.0) ?: 20.0,
                                    refillThreshold = normalizeNumericInput(refillThreshold).toDoubleOrNull()?.coerceAtLeast(0.0) ?: 5.0,
                                    unitName = doseUnit.trim()
                                )
                            } else null

                            repository.savePlan(plan, scheduledTimes, stock)
                            onPlanSaved()
                        } finally {
                            saving = false
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = com.younes.pharmadex.ui.screens2.ddTokens().brand)
            ) {
                Text(
                    text = stringResource(R.string.btn_save),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PlanDoseTimesEditor(
    arabic: Boolean,
    scheduledTimes: List<String>,
    onTimesChanged: (List<String>) -> Unit
) {
    val context = LocalContext.current
    Text(
        text = if (arabic) "مواعيد الجرعات (اضغط للتعديل)" else "Dose Times (tap to edit)",
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
    Spacer(modifier = Modifier.height(6.dp))
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(scheduledTimes) { index, timeStr ->
            val parts = timeStr.split(':')
            val initH = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 8
            val initM = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(com.younes.pharmadex.ui.screens2.ddTokens().emeraldSurface)
                    .clickable {
                        showTimePicker(context, initH, initM) { picked ->
                            onTimesChanged(
                                scheduledTimes
                                    .mapIndexed { i, old -> if (i == index) picked else old }
                                    .distinct()
                                    .sorted()
                            )
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(timeStr, color = com.younes.pharmadex.ui.screens2.ddTokens().brand, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                if (scheduledTimes.size > 1) {
                    Text(
                        text = "×",
                        color = com.younes.pharmadex.ui.screens2.ddTokens().brand,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        modifier = Modifier
                            .clickable {
                                onTimesChanged(scheduledTimes.filterIndexed { i, _ -> i != index })
                            }
                            .padding(horizontal = 4.dp)
                    )
                }
            }
        }
        if (scheduledTimes.size < 8) {
            item {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, com.younes.pharmadex.ui.screens2.ddTokens().brand, RoundedCornerShape(8.dp))
                        .clickable {
                            showTimePicker(context, 12, 0) { picked ->
                                if (picked !in scheduledTimes) {
                                    onTimesChanged((scheduledTimes + picked).sorted())
                                }
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (arabic) "+ وقت" else "+ Add",
                        color = com.younes.pharmadex.ui.screens2.ddTokens().brand,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

private fun showTimePicker(
    context: android.content.Context,
    initHour: Int,
    initMinute: Int,
    onPicked: (String) -> Unit
) {
    android.app.TimePickerDialog(
        context,
        { _, h, m -> onPicked(String.format(java.util.Locale.US, "%02d:%02d", h, m)) },
        initHour,
        initMinute,
        true
    ).show()
}

private fun normalizeNumericInput(raw: String): String = com.younes.pharmadex.Digits.ascii(raw)
