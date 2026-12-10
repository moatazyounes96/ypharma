package com.younes.ypharma.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.AppLanguage
import com.younes.ypharma.AppSettings
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpFont
import com.younes.ypharma.ui.theme.YpRadius
import com.younes.ypharma.ui.theme.YpSpace
import com.younes.ypharma.ui.theme.YpStroke
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.LocalAppTheme
import com.younes.ypharma.ui.theme.ar
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role

private val NoIndication = null

/** Brand wordmark: delegates to the approved gradient wordmark in YpLogo.kt
 *  (navy 'y' + emerald 'pharma' + underline bar with bandage end-mark). */
@Composable
fun YpWordmark(sizeSp: Float, onNavy: Boolean, modifier: Modifier = Modifier) {
    YpWordmark(sizeSp = sizeSp, onNavy = onNavy, onDark = false,
        showTagline = false, arabic = false, modifier = modifier)
}

/** Navy header. Home variant: padding 28/20/26, bottom radius 28. Standard: 24/16. */
/** Shot-test hook: when set, replaces the zero status-bar inset of Robolectric with the design inset. */
val YpTestStatusBarInset = androidx.compose.runtime.compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

@Composable
fun YpHeader(home: Boolean = false, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = if (home) YpRadius.HomeHeaderBottom else 0.dp,
                bottomEnd = if (home) YpRadius.HomeHeaderBottom else 0.dp))
            .background(YpColor.NavyFill)
            .then(YpTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
            .padding(
                start = if (home) YpSpace.S20 else YpSpace.S16,
                end = if (home) YpSpace.S20 else YpSpace.S16,
                top = if (home) 28.dp else 24.dp,
                bottom = if (home) 26.dp else YpSpace.S16,
            ),
        content = content
    )
}

/**
 * The one back chevron. Points right in RTL and left in LTR, decided here and nowhere
 * else, so an RTL fix cannot land in one header and miss another.
 */
@Composable
fun YpBackChevron(tint: Color = Color.White, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    // The label follows the same direction the chevron does, so a screen reader in Arabic does not
    // announce an English word for a control that already points the other way.
    YpIcon(if (rtl) YpIcons.ChevronRight else YpIcons.ChevronLeft,
        contentDescription = if (rtl) "رجوع" else "Back", tint = tint, size = size)
}

/** 44x44 radius 12 navy-2 back button with white chevron (points right in RTL via auto-mirror). */
@Composable
fun YpBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(YpStroke.TouchMin)
            .clip(RoundedCornerShape(YpRadius.SmallButton))
            .background(YpColor.Navy2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        YpBackChevron()
    }
}

/** Header icon button (bookmark etc.) same chrome as back button. */
@Composable
fun YpHeaderIconButton(icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(YpStroke.TouchMin)
            .clip(RoundedCornerShape(YpRadius.SmallButton))
            .background(YpColor.Navy2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        YpIcon(icon, contentDescription = contentDescription, tint = Color.White, size = 22.dp)
    }
}

/** Language pill (Home header): single language option toggle pill (not both side-by-side) */
@Composable
fun YpLanguagePill(enActive: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(YpRadius.Pill))
            .background(Color.White.copy(alpha = 0.18f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(YpRadius.Pill))
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (enActive) "ع" else "EN",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (enActive) YpFont.Cairo else YpFont.Quicksand
        )
    }
}

/** SearchField home variant: h54 r16 white + scan button 54x54 r16 mint. */
@Composable
fun YpSearchFieldHome(value: String, placeholder: String, onValueChange: (String) -> Unit,
                      modifier: Modifier = Modifier, onActivate: () -> Unit = {}) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    Row(
        modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(YpRadius.SearchHome))
            .background(if (theme.isDark) theme.bgCard else YpColor.Surface)
            .clickable(onClick = onActivate)
            .padding(horizontal = YpSpace.S16),
        verticalAlignment = Alignment.CenterVertically
    ) {
        YpIcon(YpIcons.Search, contentDescription = null, tint = theme.accent, size = 22.dp)
        Spacer(Modifier.width(YpSpace.S10))
        Text(if (value.isEmpty()) placeholder else value,
            style = YpType.BodyStrong.copy(color = if (value.isEmpty()) theme.textMuted else theme.textMain),
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Compact SearchField (Search screen): h48 r14, text 16/600, clear icon 18 muted. */
@Composable
fun YpSearchFieldCompact(value: String, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .padding(horizontal = YpSpace.S14),
        verticalAlignment = Alignment.CenterVertically
    ) {
        YpIcon(YpIcons.Search, contentDescription = null, tint = YpColor.Navy, size = 22.dp)
        Spacer(Modifier.width(YpSpace.S10))
        Text(value, style = YpType.BodyStrong16.copy(color = YpColor.Text),
            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Box(Modifier.size(YpStroke.TouchMin).clickable(onClick = onClear), contentAlignment = Alignment.Center) {
            YpIcon(YpIcons.Close, contentDescription = "Clear", tint = YpColor.TextMuted, size = 18.dp)
        }
    }
}

/** FilterChip on navy (spec 3). */
@Composable
fun YpFilterChip(label: String, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(YpRadius.Pill)
    Box(
        modifier
            .defaultMinSize(minHeight = YpStroke.TouchMin)
            .clip(shape)
            .background(if (active) YpColor.Mint else YpColor.Navy2)
            .then(if (active) Modifier else Modifier.border(1.dp, YpColor.NavyBorder, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = YpSpace.S16, vertical = YpSpace.S10),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = YpType.Secondary.copy(
            fontWeight = if (active) FontWeight.W700 else FontWeight.W600,
            color = if (active) YpColor.Navy else Color.White))
    }
}

/** SegmentedControl (spec 3): container r14 h48 pad4 gap4, selected r11 14px 700. */
@Composable
fun YpSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit,
                onNavy: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(if (onNavy) YpColor.Navy2 else YpColor.Bg)
            .padding(YpSpace.S4),
        horizontalArrangement = Arrangement.spacedBy(YpSpace.S4)
    ) {
        options.forEachIndexed { i, opt ->
            val sel = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(YpRadius.SegmentInner))
                    .background(if (sel) (if (onNavy) YpColor.Mint else YpColor.NavyFill) else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center
            ) {
                Text(opt, style = YpType.Body.copy(fontWeight = FontWeight.W700,
                    color = when {
                        sel && onNavy -> YpColor.Navy
                        sel -> Color.White
                        onNavy -> Color.White
                        else -> YpColor.TextMuted
                    }), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Drug-detail tabs on navy (spec 3). */
@Composable
fun YpDetailTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit,
                 arabic: Boolean, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.Bottom) {
        tabs.forEachIndexed { i, t ->
            val sel = i == selected
            Column(
                Modifier
                    .defaultMinSize(minHeight = YpStroke.TouchMin)
                    .clickable { onSelect(i) }
                    .padding(horizontal = if (arabic) YpSpace.S14 else YpSpace.S12),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(t, style = YpType.Body.copy(
                    fontFamily = if (arabic) YpFont.Arabic else YpFont.Quicksand,
                    fontWeight = if (sel) FontWeight.W700 else FontWeight.W600,
                    color = if (sel) Color.White else YpColor.TextOnNavyMuted))
                Spacer(Modifier.height(YpSpace.S6))
                Box(Modifier.width(24.dp).height(3.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(if (sel) YpColor.Mint else Color.Transparent))
            }
        }
    }
}

/**
 * The app's card, in two materials from one definition. The standard style draws a 1px border and no
 * shadow; the glass style draws a translucent sheet, a shadow in light only, and a 1dp specular line
 * along its top edge.
 *
 * The caller's modifier goes on the Column, so a card asked for a height still fills it. The specular
 * line is drawn inside the clip instead of being a rounded 1dp Box, which collapsed to a 1dp radius at
 * the corners and ran the line out past them.
 */
@Composable
fun YpCard(modifier: Modifier = Modifier, borderColor: Color = YpColor.Border, content: @Composable ColumnScope.() -> Unit) {
    val glass = com.younes.ypharma.ui.theme.LocalAppTheme.current.isGlass
    val dark = com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark
    val shape = RoundedCornerShape(YpRadius.Card)
    val specular = if (dark) Color(0x33FFFFFF) else Color(0xE6FFFFFF)
    Column(
        modifier
            .fillMaxWidth()
            // Depth in the glass style comes from a shadow only where a shadow can be seen: on a near-black
            // page a black shadow is draw cost with no effect. Kept at 10dp because ambientColor and
            // spotColor are ignored below API 28, where the same value draws as a plain grey shadow.
            .then(
                if (glass && !dark) Modifier.shadow(
                    10.dp, shape,
                    ambientColor = Color(0x1F132A4E),
                    spotColor = Color(0x1F132A4E),
                ) else Modifier
            )
            .clip(shape)
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .then(
                if (glass) Modifier.drawBehind {
                    drawRect(specular, size = Size(size.width, 1.dp.toPx()))
                } else Modifier.border(YpStroke.CardBorder, borderColor, shape)
            )
            // A card that asks for a semantic border - a warning, a red interaction - keeps it in the glass
            // style too: dropping it would silently remove the only signal that card carries.
            .then(
                if (glass && borderColor != YpColor.Border) Modifier.border(YpStroke.CardBorder, borderColor, shape)
                else Modifier
            )
            .padding(vertical = YpSpace.S12, horizontal = YpSpace.S14),
        content = content
    )
}

enum class YpChipKind {
    Rx, Otc, Absolute, Precaution, Equivalent, Major, Moderate, NoneListed, Neutral, Verified;

    val bg: Color
        get() = when (this) {
            Rx, Equivalent, NoneListed, Verified -> YpColor.MintTint
            Otc -> YpColor.InfoTint
            Absolute, Major -> YpColor.DangerTint
            Precaution, Moderate -> YpColor.WarningTint
            Neutral -> YpColor.Bg
        }

    val fg: Color
        get() = when (this) {
            Rx, Equivalent, NoneListed, Verified -> YpColor.MintText
            Otc -> YpColor.Info
            Absolute, Major -> YpColor.Danger
            Precaution, Moderate -> YpColor.Warning
            Neutral -> YpColor.TextMuted
        }
}

/** Chip: r8, padding 3x8 small, 11px 700 (spec 3). */
@Composable
fun YpChip(text: String, kind: YpChipKind, modifier: Modifier = Modifier) {
    Text(text, style = YpType.Chip.copy(color = kind.fg),
        modifier = modifier
            .clip(RoundedCornerShape(YpRadius.Chip))
            .background(kind.bg)
            .padding(horizontal = YpSpace.S8, vertical = 3.dp))
}

/** ToolCard (home): min-h64 r14 pad 10/12, icon tile 36x36 r10, EN 14/600 + AR Cairo 12 muted. */
enum class ToolTint {
    Green, Amber, Red, Blue;

    val bg: Color
        get() = when (this) {
            Green -> YpColor.MintTint
            Amber -> YpColor.WarningTint
            Red -> YpColor.DangerTint
            Blue -> YpColor.InfoTint
        }

    val fg: Color
        get() = when (this) {
            Green -> YpColor.MintText
            Amber -> YpColor.Warning
            Red -> YpColor.Danger
            Blue -> YpColor.Info
        }
}

@Composable
fun YpToolCard(icon: androidx.compose.ui.graphics.vector.ImageVector, tint: ToolTint,
               titleEn: String, titleAr: String, onClick: () -> Unit, modifier: Modifier = Modifier,
               arabic: Boolean = false) {
    Row(
        modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(YpRadius.Card))
            .clickable(onClick = onClick)
            .padding(vertical = YpSpace.S10, horizontal = YpSpace.S12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YpSpace.S10)
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(YpRadius.Tile)).background(tint.bg),
            contentAlignment = Alignment.Center) {
            YpIcon(icon, contentDescription = null, tint = tint.fg, size = 20.dp)
        }
        Column {
            if (arabic) {
                // Arabic mode: the Arabic title, but never an empty card if a caller only has one string.
                Text(if (titleAr.isNotBlank()) titleAr else titleEn, style = YpType.Body.ar().copy(fontWeight = FontWeight.W600, color = YpColor.Text),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Text(titleEn, style = YpType.Body.copy(fontWeight = FontWeight.W600, color = YpColor.Text),
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                // One language per mode: the Arabic second line belongs to BOTH mode only, never to English mode.
                if (AppSettings.language == AppLanguage.BOTH && titleAr.isNotBlank()) {
                    Text(titleAr, style = YpType.Label.ar().copy(color = YpColor.TextMuted),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** ListRow (recent): min-h56 r14 pad 8/14, name 14/600, AR+ingredient 12 muted Cairo, trailing chip. */
@Composable
fun YpListRow(name: String, subLine: String, chip: YpChipKind?, chipText: String?,
              onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(YpRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .border(YpStroke.CardBorder, YpColor.Border, RoundedCornerShape(YpRadius.Card))
            .clickable(onClick = onClick)
            .padding(vertical = YpSpace.S8, horizontal = YpSpace.S14),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = YpType.Body.copy(fontWeight = FontWeight.W600, color = YpColor.Text),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subLine, style = YpType.Label.ar().copy(color = YpColor.TextMuted),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (chip != null && chipText != null) {
            Spacer(Modifier.width(YpSpace.S10))
            YpChip(chipText, chip)
        }
    }
}

/** BottomNav (spec 3): h68 white, 1px top border, 5 items, icon 22, label 11/600,
 *  active mint-text + 3px mint inset indicator on TOP edge. */
data class YpNavItem(val icon: androidx.compose.ui.graphics.vector.ImageVector, val labelEn: String, val labelAr: String, val id: String)

val YpNavItems = listOf(
    YpNavItem(YpIcons.Search, "Medicines", "الأدوية", "search"),
    YpNavItem(YpIcons.Bell, "Notifications", "الإشعارات", "notifications"),
    YpNavItem(YpIcons.Community, "Talk", "توك", "community"),
    YpNavItem(YpIcons.Tools, "Tools", "أدوات", "tools"),
    YpNavItem(YpIcons.Gear, "Settings", "الإعدادات", "more")
)

/** Unread notification count shared by the bottom bar on every tab; filled from my_notifications. */
object NotifBadge {
    var count by androidx.compose.runtime.mutableIntStateOf(0)
}

/** The Talk wordmark used in the community header. Colour comes from the theme so it works in light and dark. */
/** The real Talk wordmark from Moa's Drive file (talk-logo.svg): the letters are drawn from the artwork paths. */
private val TALK_LETTER_PATHS = listOf(
    "M 50 233 L 91 223 V 270 H 119 V 306 H 91 V 388 C 91 400 98 406 110 406 H 120 V 442 H 102 C 68 442 50 422 50 388 V 306 H 30 V 270 H 50 Z",
    "M 263 268 H 304 V 442 H 263 V 430 A 89 89 0 1 1 263 280 V 268 Z M 215 307 A 48 48 0 1 0 215 403 A 48 48 0 1 0 215 307 Z",
    "M 322 214 H 363 V 400 C 363 404 365 406 368 406 H 370 V 442 H 358 C 334 442 322 428 322 400 V 214 Z",
    "M 382 214 H 423 V 442 H 382 Z"
)
private const val TALK_K_CHEVRON = "M 522 224 H 572 L 486 334 L 548 442 H 498 L 451 364 L 433 382 V 326 L 522 224 Z"

@Composable
fun TalkWordmark(letterColor: Color, height: Dp) {
    // Moa's talk-logo.svg as one vector: bubbles above and to the right, the word below, navy
    // letters, and only the k's chevron in its coral-to-purple gradient. The file's composition,
    // order and colours are kept as they are; letterColor is accepted for call-site compatibility
    // and deliberately not applied, because the lockup is not recoloured.
    androidx.compose.foundation.Image(
        imageVector = YpIcons.TalkLockup,
        contentDescription = null,
        modifier = Modifier.height(height).width(height * (670f / 476f))
    )
}

/**
 * The edit badge on your own avatar: a filled circle with a plus drawn as two centred strokes, so the
 * glyph can never sit off-centre or clip against the edge whatever the size. Same shape in both themes.
 */
@Composable
fun AvatarEditBadge(size: Dp = 26.dp, onClick: (() -> Unit)? = null) {
    val ring = size * 0.075f
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(YpColor.Mint)
            .border(ring, YpColor.Surface, CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(Modifier.size(size * 0.46f)) {
            val s = this.size.minDimension
            val stroke = s * 0.20f
            drawLine(Color.White, Offset(0f, s / 2), Offset(s, s / 2), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color.White, Offset(s / 2, 0f), Offset(s / 2, s), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

/**
 * The verified mark: the exact SVG Moa sent (2026-12-04), a 2-unit ring at r=9.5 with a rounded
 * check, in #1D9BF0. Shipped as the vector drawable ic_verified so it stays sharp at every size.
 * Pass a larger size where it stands alone.
 */
@Composable
fun VerifiedBadge(size: Dp = 14.dp) {
    androidx.compose.foundation.Image(
        painter = androidx.compose.ui.res.painterResource(com.younes.ypharma.R.drawable.ic_verified),
        contentDescription = null,
        modifier = Modifier.size(size)
    )
}

/** The real Talk bubbles artwork at the requested size, brand colours kept. */
@Composable
fun TalkLogoMark(size: Dp) {
    androidx.compose.foundation.Image(
        imageVector = YpIcons.TalkBubbles,
        contentDescription = null,
        modifier = Modifier.size(size)
    )
}

@Composable
fun YpBottomNav(activeId: String, arabic: Boolean, onSelect: (String) -> Unit, modifier: Modifier = Modifier, notifBadge: Int = NotifBadge.count) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    Column(modifier.fillMaxWidth().background(theme.bgSurface)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(theme.borderCard))
        Row(Modifier.fillMaxWidth().height(68.dp), verticalAlignment = Alignment.Top) {
            YpNavItems.filter { it.id != "offers" }.forEach { item ->
                val active = item.id == activeId
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelect(item.id) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.width(28.dp).height(3.dp)
                        .clip(RoundedCornerShape(bottomStart = 1.5.dp, bottomEnd = 1.5.dp))
                        .background(if (active) theme.accent else Color.Transparent))
                    Spacer(Modifier.height(YpSpace.S6))
                    Box {
                        if (item.id == "community") {
                            // the real Talk bubbles artwork: full brand colour when selected,
                            // the shared muted tint when another tab is selected.
                            YpIcon(YpIcons.TalkBubbles, contentDescription = null,
                                tint = if (active) Color.Unspecified else theme.textMuted, size = 22.dp)
                        } else {
                            YpIcon(item.icon, contentDescription = null,
                                tint = if (active) theme.accent else theme.textMuted, size = 22.dp)
                        }
                        if (item.id == "notifications" && notifBadge > 0) {
                            Box(Modifier.align(Alignment.TopEnd).offset(x = 8.dp, y = (-4).dp)
                                .defaultMinSize(minWidth = 16.dp).height(16.dp)
                                .clip(RoundedCornerShape(8.dp)).background(Color(0xFFD81B60))
                                .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center) {
                                Text(if (notifBadge > 99) "99+" else notifBadge.toString(),
                                    style = YpType.NavLabel.copy(color = Color.White))
                            }
                        }
                    }
                    Spacer(Modifier.height(YpSpace.S2))
                    Text(if (arabic) item.labelAr else item.labelEn,
                        style = YpType.NavLabel.copy(
                            fontFamily = if (arabic) YpFont.Arabic else YpFont.Quicksand,
                            color = if (active) theme.accent else theme.textMuted))
                }
            }
        }
    }
}


/** VerificationStatus (spec 3/5): 8px dot + 11px/600 muted text. */
enum class VerificationKind(val dot: Color) {
    NoSource(YpColor.NoSource),
    MachineExtracted(YpColor.Gold),
    Reviewed(YpColor.Mint),
    VerifiedByPharmacist(YpColor.Navy),
}

@Composable
fun YpVerificationStatus(kind: VerificationKind, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(kind.dot))
        Spacer(Modifier.width(YpSpace.S6))
        Text(text, style = YpType.NavLabel.copy(color = YpColor.TextMuted))
    }
}

/** Toggle (spec 3): 46x28 r14, knob 22 white; off BorderStrong, on mint. Row min-h44. */
@Composable
fun YpToggle(checked: Boolean, onChange: (Boolean) -> Unit, contentDescription: String, modifier: Modifier = Modifier) {
    // The parameter used to be accepted and dropped, so a screen reader got an unlabelled box with no
    // role; and the tap area was the 46x28 switch itself. The outer box is the 48dp target and the
    // switch keeps exactly the size it is drawn at.
    Box(
        modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable { onChange(!checked) }
            .semantics(mergeDescendants = true) {
                this.contentDescription = contentDescription
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(width = 46.dp, height = 28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (checked) YpColor.Mint else YpColor.BorderStrong),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(Modifier.padding(horizontal = 3.dp).size(22.dp).clip(CircleShape).background(androidx.compose.material3.MaterialTheme.colorScheme.surface))
        }
    }
}

/** Full-width mint button: h48 r14 (h52 for LASA primary via height param). */
@Composable
fun YpMintButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                 height: Dp = 48.dp, fontSizeSp: Float = 16f, arabic: Boolean = false) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(com.younes.ypharma.ui.theme.YpShape.button)
            .background(YpColor.Mint)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // The label is the thing that moves here, not the brand mint: navy #132A4E was 4.20:1 on the
        // light mint and white was 1.89:1 on the dark one. This ink measures 4.96:1 on #0E9F66 and
        // 8.94:1 on #4FD39C, so one label colour is legible on the mint in both themes.
        Text(text, style = YpType.BodyStrong16.copy(fontSize = fontSizeSp.sp,
            fontFamily = if (arabic) YpFont.Arabic else YpFont.Quicksand,
            fontWeight = FontWeight.W700, color = Color(0xFF0C1D36)))
    }
}

/** Outlined secondary button: h48, 1px border-strong, r14. */
@Composable
fun YpOutlineButton2(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(com.younes.ypharma.ui.theme.YpShape.button)
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .border(YpStroke.CardBorder, YpColor.BorderStrong, com.younes.ypharma.ui.theme.YpShape.button)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = YpType.BodyStrong16.copy(fontWeight = FontWeight.W600, color = YpColor.Text))
    }
}

/** Banner container with tinted bg/border + optional leading icon. */
@Composable
fun YpBanner(bg: Color, borderColor: Color?, textColor: Color,
             icon: androidx.compose.ui.graphics.vector.ImageVector? = null, iconTint: Color = textColor,
             radius: Dp = YpRadius.SmallButton, modifier: Modifier = Modifier,
             content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(radius)
    Row(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .padding(YpSpace.S12),
        verticalAlignment = Alignment.Top
    ) {
        if (icon != null) {
            YpIcon(icon, contentDescription = null, tint = iconTint, size = 20.dp)
            Spacer(Modifier.width(YpSpace.S10))
        }
        Column(Modifier.weight(1f), content = content)
    }
}


/** Dashed 1px border (reference 03 note card). Compose has no built-in dashed border. */
fun Modifier.ypDashedBorder(color: Color, radius: Dp, dash: Float = 6f, gap: Float = 5f): Modifier =
    this.drawBehind {
        val r = androidx.compose.ui.geometry.CornerRadius(radius.toPx())
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.dp.toPx(),
            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(dash, gap), 0f)
        )
        drawRoundRect(color = color, cornerRadius = r, style = stroke)
    }

/** One empty state for lists and feeds: muted, centered, same top gap everywhere. */
@androidx.compose.runtime.Composable
fun YpEmptyState(text: String, modifier: Modifier = Modifier) {
    val theme = com.younes.ypharma.ui.theme.LocalAppTheme.current
    Text(
        text,
        color = theme.textMuted,
        fontSize = 14.sp,
        modifier = modifier.fillMaxWidth().padding(top = 48.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}
