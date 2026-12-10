package com.younes.ypharma.ui.kit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpRadius
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpType

/**
 * The single component kit.
 *
 * Everything a screen draws comes from here, and every component ships its states together with its
 * default look: a control with no disabled, loading, empty or error path is a control that will be
 * hand-rolled again the first time a screen needs one. The four older kits (Components.kt,
 * RedesignedComponents.kt, NewDesignComponents.kt, YpDesign.kt) are being replaced by this file, one
 * screen at a time, and a screen that has moved reads this file only.
 *
 * Sizes are a scale, not per-screen judgement: [YpDims] holds every number a layout is allowed to use.
 */

/**
 * Brand values read from the app's own vectors, not chosen here:
 * ypharma_logo_splash.xml and ypharma_logo_brand.xml both carry these four, and nothing else coloured.
 * The tagline blue is the only one of the four the palette in Tokens.kt did not already hold.
 */
object YpBrand {
    /** #8FBCF0 in the vector: the tagline line under the wordmark. */
    val TaglineBlue = Color(0xFF8FBCF0)
    /** #D4504C in the vector: the plus beside the wordmark. */
    val PlusCoral = Color(0xFFD4504C)
    /** #F6D2AE in the vector: the sparkle at the plus's top right. */
    val SparklePeach = Color(0xFFF6D2AE)
    /** #071332, the splash background the vector sits on. */
    val SplashNavy = Color(0xFF071332)
    /** #1A274A, the launcher icon background behind the white y. */
    val IconNavy = Color(0xFF1A274A)
}

/** Every number a layout may use. If a screen needs a new one, it belongs here, not in the screen. */
object YpDims {
    // Spacing scale: 4, 8, 12, 16, 24, 32, 40. Nothing between these.
    val s1 = 4.dp
    val s2 = 8.dp
    val s3 = 12.dp
    val s4 = 16.dp
    val s5 = 24.dp
    val s6 = 32.dp
    val s7 = 40.dp

    /** Screen edge and card inner padding are the same number, so a card's content lines up with the page. */
    val inset = s4
    /** Minimum touch target. Below this a control is a defect, not a choice. */
    val touch = 48.dp
    /** Height of every button and every single-line field. */
    val control = 52.dp
    /** A multiline field never gets shorter than this. */
    val textAreaMin = 120.dp
    /** Space between a label and the control it names. */
    val labelGap = s1
    /** Space between one field group and the next. */
    val fieldGap = s3
    /** Space between a section's heading and its content. */
    val sectionGap = s2

    val radius = 14.dp
    val radiusCard = 18.dp
    val radiusSheet = 28.dp
    val hairline = 1.dp
}

enum class KitButtonStyle { Primary, Secondary, Ghost, Danger }

enum class KitTone { Neutral, Success, Warning, Danger, Info }

enum class KitState { Empty, Error, Loading }

/** A button in every state it can be in. Loading keeps the label's width so the row does not jump. */
@Composable
fun YpKitButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: KitButtonStyle = KitButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val container = when (style) {
        KitButtonStyle.Primary -> if (enabled) YpColor.MintDark else YpColor.SurfaceSubtle
        KitButtonStyle.Secondary -> Color.Transparent
        KitButtonStyle.Ghost -> Color.Transparent
        KitButtonStyle.Danger -> if (enabled) YpColor.Danger else YpColor.SurfaceSubtle
    }
    val content = when {
        !enabled -> YpColor.TextDisabled
        style == KitButtonStyle.Primary || style == KitButtonStyle.Danger -> Color.White
        style == KitButtonStyle.Secondary -> YpColor.MintText
        else -> YpColor.TextMuted
    }
    val border = when (style) {
        KitButtonStyle.Secondary -> BorderStroke(YpDims.hairline, if (enabled) YpColor.BorderOutline else YpColor.Divider)
        else -> null
    }
    val shape = RoundedCornerShape(YpDims.radius)
    Row(
        modifier = modifier
            .height(YpDims.control)
            .clip(shape)
            // A control that looks disabled must not accept a tap, and a loading button must not
            // fire twice: both are enforced here rather than at each call site.
            .clickable(enabled = enabled && !loading, onClick = onClick)
            .background(container, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .padding(horizontal = YpDims.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = content,
            )
            Spacer(Modifier.width(YpDims.s2))
        }
        Text(
            text = label,
            style = YpType.BodyStrong,
            color = content,
            maxLines = 1,
        )
    }
}

/** A labelled field with its error and disabled states, and no way to draw it unlabelled. */
@Composable
fun YpKitField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
) {
    Column(modifier) {
        Text(
            text = label,
            style = YpType.Caption.copy(fontWeight = FontWeight.Bold),
            color = if (enabled) YpColor.TextMuted else YpColor.TextDisabled,
        )
        Spacer(Modifier.height(YpDims.labelGap))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            isError = error != null,
            shape = RoundedCornerShape(YpDims.radius),
            modifier = Modifier
                .fillMaxWidth()
                .then(if (singleLine) Modifier.height(YpDims.control) else Modifier.heightIn(min = YpDims.textAreaMin)),
            placeholder = placeholder?.let { { Text(it, style = YpType.Secondary, color = YpColor.TextDisabled) } },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = YpColor.Text,
                unfocusedTextColor = if (enabled) YpColor.Text else YpColor.TextDisabled,
                disabledTextColor = YpColor.TextDisabled,
                cursorColor = YpColor.Mint,
                focusedBorderColor = YpColor.Mint,
                unfocusedBorderColor = if (enabled) YpColor.BorderOutline else YpColor.Divider,
                disabledBorderColor = YpColor.Divider,
                errorBorderColor = YpColor.Danger,
            ),
        )
        if (error != null) {
            Spacer(Modifier.height(YpDims.labelGap))
            Text(error, style = YpType.Caption, color = YpColor.Danger)
        }
    }
}

/** A chip: selectable, and when it cannot be selected it says so by looking unavailable. */
@Composable
fun YpKitChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(YpRadius.Pill)
    val bg = when {
        !enabled -> YpColor.SurfaceSubtle
        selected -> YpColor.MintTint
        else -> YpColor.Surface
    }
    val fg = when {
        !enabled -> YpColor.TextDisabled
        selected -> YpColor.MintText
        else -> YpColor.TextBody
    }
    Box(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(bg, shape)
            .border(BorderStroke(YpDims.hairline, if (selected && enabled) YpColor.Mint else YpColor.Border), shape)
            .padding(horizontal = YpDims.s3, vertical = YpDims.s2),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = YpType.Chip, color = fg, maxLines = 1)
    }
}

/** A status tag. The tone carries meaning; the label always says the meaning in words too. */
@Composable
fun YpKitBadge(label: String, tone: KitTone, modifier: Modifier = Modifier) {
    val (bg, fg) = when (tone) {
        KitTone.Neutral -> YpColor.SurfaceSubtle to YpColor.TextBody
        KitTone.Success -> YpColor.MintTint to YpColor.MintText
        KitTone.Warning -> YpColor.WarningTint to YpColor.GoldText
        KitTone.Danger -> YpColor.DangerTint to YpColor.Danger
        KitTone.Info -> YpColor.InfoTint to YpColor.Info
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(YpRadius.Pill))
            .background(bg)
            .padding(horizontal = YpDims.s2, vertical = 3.dp),
    ) {
        Text(label, style = YpType.Caption.copy(fontWeight = FontWeight.Bold), color = fg, maxLines = 1)
    }
}

/** The one card. Equal size by default: a grid of these lines up because the padding is the same. */
@Composable
fun YpKitCard(
    modifier: Modifier = Modifier,
    outlined: Boolean = false,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(YpDims.radiusCard)
    Box(
        modifier = modifier
            .clip(shape)
            .background(YpColor.Surface, shape)
            .then(
                if (outlined) Modifier.border(BorderStroke(YpDims.hairline, YpColor.Border), shape)
                else Modifier
            )
            .padding(YpDims.inset),
    ) { content() }
}

/** A tappable row: title, optional subtitle, optional trailing content. Disabled rows stay readable. */
@Composable
fun YpKitRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = YpDims.touch)
            .padding(vertical = YpDims.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = YpType.BodyStrong,
                color = if (enabled) YpColor.Text else YpColor.TextDisabled,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = YpType.Secondary,
                    color = if (enabled) YpColor.TextMuted else YpColor.TextDisabled,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(YpDims.s3))
            trailing()
        }
    }
}

/** A switch with its label, and a disabled state that reads as disabled rather than as off. */
@Composable
fun YpKitSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = YpDims.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = YpType.Body,
            color = if (enabled) YpColor.Text else YpColor.TextDisabled,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = YpColor.MintDark,
                uncheckedThumbColor = YpColor.Surface,
                uncheckedTrackColor = YpColor.BorderOutline,
                uncheckedBorderColor = YpColor.BorderOutline,
                disabledCheckedTrackColor = YpColor.Divider,
                disabledUncheckedTrackColor = YpColor.Divider,
            ),
        )
    }
}

/** A segmented control. The selected segment is the only one carrying the accent. */
@Composable
fun YpKitSegmented(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(YpDims.radius))
            .background(YpColor.SurfaceSubtle)
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        labels.forEachIndexed { i, label ->
            val active = i == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(YpDims.touch - YpDims.s1)
                    .clip(RoundedCornerShape(YpDims.radius - 2.dp))
                    .background(if (active) YpColor.Surface else Color.Transparent),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = YpType.Chip,
                    color = if (active) YpColor.Text else YpColor.TextMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

/** A section heading. One style, so every section on every screen reads at the same weight. */
@Composable
fun YpKitSectionHeader(title: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = YpDims.touch),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = YpType.SectionLabel, color = YpColor.TextMuted, modifier = Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

/**
 * The three states every list, page and panel must be able to show. A screen that has data draws its
 * content, and the same screen with no data draws [KitState.Empty] instead of an empty box.
 */
@Composable
fun YpKitState(
    state: KitState,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = YpDims.s5),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (state) {
            KitState.Loading -> CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = YpColor.Mint,
            )
            KitState.Empty -> Box(
                Modifier.size(40.dp).clip(CircleShape).background(YpColor.SurfaceSubtle)
            )
            KitState.Error -> Box(
                Modifier.size(40.dp).clip(CircleShape).background(YpColor.DangerTint)
            )
        }
        Spacer(Modifier.height(YpDims.s3))
        Text(title, style = YpType.BodyStrong16, color = YpColor.Text)
        Spacer(Modifier.height(YpDims.s1))
        Text(body, style = YpType.Secondary, color = YpColor.TextMuted)
        if (action != null) {
            Spacer(Modifier.height(YpDims.s4))
            action()
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The sheet: one cell per component and state, drawn by the same code the screens will use.
// ---------------------------------------------------------------------------------------------

enum class KitCellKind {
    PrimaryButton, SecondaryButton, GhostButton, DangerButton, LoadingButton, DisabledButton,
    Field, FieldError, FieldDisabled,
    ChipOn, ChipOff, ChipDisabled,
    BadgeNeutral, BadgeSuccess, BadgeWarning, BadgeDanger,
    Card, Row, RowDisabled,
    SwitchOn, SwitchOff, SwitchDisabled,
    Segmented, SectionHeader,
    StateEmpty, StateError, StateLoading,
}

/**
 * One cell of the design sheet. [en] and [ar] are the same content in the two languages, so a sheet
 * can be rendered in either without a second definition of what the component is.
 */
data class KitCell(val id: String, val kind: KitCellKind, val en: String, val ar: String)

object KitSheet {
    private val cells = listOf(
        KitCell("button_primary", KitCellKind.PrimaryButton, "Add to saved", "أضف إلى المحفوظ"),
        KitCell("button_secondary", KitCellKind.SecondaryButton, "Show alternatives", "اعرض البدائل"),
        KitCell("button_ghost", KitCellKind.GhostButton, "Cancel", "إلغاء"),
        KitCell("button_danger", KitCellKind.DangerButton, "Delete plan", "احذف الخطة"),
        KitCell("button_loading", KitCellKind.LoadingButton, "Saving", "جارٍ الحفظ"),
        KitCell("button_disabled", KitCellKind.DisabledButton, "Dose calculator", "حاسبة الجرعة"),
        KitCell("field_default", KitCellKind.Field, "Drug name", "اسم الدواء"),
        KitCell("field_error", KitCellKind.FieldError, "Phone number", "رقم الهاتف"),
        KitCell("field_disabled", KitCellKind.FieldDisabled, "Age", "السن"),
        KitCell("chip_selected", KitCellKind.ChipOn, "Tablets", "أقراص"),
        KitCell("chip_unselected", KitCellKind.ChipOff, "Syrup", "شراب"),
        KitCell("chip_disabled", KitCellKind.ChipDisabled, "Injections", "حقن"),
        KitCell("badge_neutral", KitCellKind.BadgeNeutral, "In dataset", "مشمولة"),
        KitCell("badge_success", KitCellKind.BadgeSuccess, "Verified", "موثّق"),
        KitCell("badge_warning", KitCellKind.BadgeWarning, "No source", "بدون مصدر"),
        KitCell("badge_danger", KitCellKind.BadgeDanger, "Not covered", "غير مشمولة"),
        KitCell("card", KitCellKind.Card, "Amoxicillin 500 mg", "أموكسيسيلين 500 مجم"),
        KitCell("row", KitCellKind.Row, "Today's doses", "جرعات اليوم"),
        KitCell("row_disabled", KitCellKind.RowDisabled, "Reminders paused", "التذكيرات متوقفة"),
        KitCell("switch_on", KitCellKind.SwitchOn, "Notifications", "الإشعارات"),
        KitCell("switch_off", KitCellKind.SwitchOff, "Sound", "الصوت"),
        KitCell("switch_disabled", KitCellKind.SwitchDisabled, "Dose calculator", "حاسبة الجرعة"),
        KitCell("segmented", KitCellKind.Segmented, "Search", "بحث"),
        KitCell("section_header", KitCellKind.SectionHeader, "Active ingredients", "المواد الفعالة"),
        KitCell("state_empty", KitCellKind.StateEmpty, "Nothing saved yet", "لا يوجد محفوظ بعد"),
        KitCell("state_error", KitCellKind.StateError, "Could not load", "تعذّر التحميل"),
        KitCell("state_loading", KitCellKind.StateLoading, "Loading", "جارٍ التحميل"),
    )

    val all: List<KitCell> = cells
}

/** Renders one cell. The sheet test calls this for every cell in every language and theme. */
@Composable
fun YpKitCell(cell: KitCell, arabic: Boolean) {
    val text = if (arabic) cell.ar else cell.en
    Column(Modifier.fillMaxWidth().padding(YpDims.inset)) {
        when (cell.kind) {
            KitCellKind.PrimaryButton -> YpKitButton(text, {}, Modifier.fillMaxWidth())
            KitCellKind.SecondaryButton -> YpKitButton(text, {}, Modifier.fillMaxWidth(), style = KitButtonStyle.Secondary)
            KitCellKind.GhostButton -> YpKitButton(text, {}, Modifier.fillMaxWidth(), style = KitButtonStyle.Ghost)
            KitCellKind.DangerButton -> YpKitButton(text, {}, Modifier.fillMaxWidth(), style = KitButtonStyle.Danger)
            KitCellKind.LoadingButton -> YpKitButton(text, {}, Modifier.fillMaxWidth(), loading = true)
            KitCellKind.DisabledButton -> YpKitButton(text, {}, Modifier.fillMaxWidth(), enabled = false)
            KitCellKind.Field -> YpKitField(text, "Amoxicillin", {})
            KitCellKind.FieldError -> YpKitField(text, "0101", {}, error = if (arabic) "الرقم غير مكتمل" else "The number is incomplete")
            KitCellKind.FieldDisabled -> YpKitField(text, "", {}, placeholder = if (arabic) "يظهر عند الحاجة" else "Shown when it applies", enabled = false)
            KitCellKind.ChipOn -> YpKitChip(text, true, {})
            KitCellKind.ChipOff -> YpKitChip(text, false, {})
            KitCellKind.ChipDisabled -> YpKitChip(text, false, {}, enabled = false)
            KitCellKind.BadgeNeutral -> YpKitBadge(text, KitTone.Neutral)
            KitCellKind.BadgeSuccess -> YpKitBadge(text, KitTone.Success)
            KitCellKind.BadgeWarning -> YpKitBadge(text, KitTone.Warning)
            KitCellKind.BadgeDanger -> YpKitBadge(text, KitTone.Danger)
            KitCellKind.Card -> YpKitCard(Modifier.fillMaxWidth()) {
                Column {
                    Text(text, style = YpType.DrugName, color = YpColor.Text)
                    Spacer(Modifier.height(YpDims.s1))
                    Text(
                        if (arabic) "26 جنيه" else "EGP 26",
                        style = YpType.Price,
                        color = YpColor.GoldText,
                    )
                }
            }
            KitCellKind.Row -> YpKitRow(text, subtitle = if (arabic) "3 جرعات" else "3 doses")
            KitCellKind.RowDisabled -> YpKitRow(text, subtitle = if (arabic) "غير متاح الآن" else "Not available now", enabled = false)
            KitCellKind.SwitchOn -> YpKitSwitch(text, true, {})
            KitCellKind.SwitchOff -> YpKitSwitch(text, false, {})
            KitCellKind.SwitchDisabled -> YpKitSwitch(text, false, {}, enabled = false)
            KitCellKind.Segmented -> YpKitSegmented(
                labels = if (arabic) listOf("بحث", "بدائل", "جرعات") else listOf("Search", "Alternatives", "Doses"),
                selectedIndex = 0,
                onSelect = {},
            )
            KitCellKind.SectionHeader -> YpKitSectionHeader(text)
            KitCellKind.StateEmpty -> YpKitState(
                KitState.Empty, text,
                if (arabic) "احفظ دواءً ليظهر هنا" else "Save a drug and it appears here",
            )
            KitCellKind.StateError -> YpKitState(
                KitState.Error, text,
                if (arabic) "تحقّق من الاتصال وحاول مرة أخرى" else "Check the connection and try again",
                action = { YpKitButton(if (arabic) "إعادة المحاولة" else "Try again", {}, style = KitButtonStyle.Secondary) },
            )
            KitCellKind.StateLoading -> YpKitState(
                KitState.Loading, text,
                if (arabic) "لحظات" else "One moment",
            )
        }
    }
}
