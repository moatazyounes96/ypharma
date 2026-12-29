package com.younes.pharmadex.ui.components

import androidx.compose.ui.platform.testTag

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
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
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
import com.younes.pharmadex.R
import com.younes.pharmadex.AppLanguage
import com.younes.pharmadex.AppSettings
import com.younes.pharmadex.ui.theme.HeaderStatusBarColor
import com.younes.pharmadex.ui.theme.PdColor
import com.younes.pharmadex.ui.theme.PdFont
import com.younes.pharmadex.ui.theme.PdRadius
import com.younes.pharmadex.ui.theme.PdSpace
import com.younes.pharmadex.ui.theme.PdStroke
import com.younes.pharmadex.ui.theme.PdType
import com.younes.pharmadex.ui.theme.LocalAppTheme
import com.younes.pharmadex.ui.theme.ar
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import com.younes.pharmadex.ui.components.PdBottomNavOverlay
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState

private val NoIndication = null

/** Brand wordmark: delegates to the approved gradient wordmark in PdLogo.kt
 *  (navy 'y' + emerald 'pharma' + underline bar with bandage end-mark). */
@Composable
fun PdWordmark(sizeSp: Float, onNavy: Boolean, modifier: Modifier = Modifier) {
    PdWordmark(sizeSp = sizeSp, onNavy = onNavy, onDark = false,
        showTagline = false, arabic = false, modifier = modifier)
}

/** Navy header. Home variant: padding 28/20/26, bottom radius 28. Standard: 24/16. */
/** Shot-test hook: when set, replaces the zero status-bar inset of Robolectric with the design inset. */
val PdTestStatusBarInset = androidx.compose.runtime.compositionLocalOf<androidx.compose.ui.unit.Dp?> { null }

@Composable
fun PdHeader(home: Boolean = false, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    HeaderStatusBarColor(PdColor.NavyFill)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = if (home) PdRadius.HomeHeaderBottom else 0.dp,
                bottomEnd = if (home) PdRadius.HomeHeaderBottom else 0.dp))
            .background(PdColor.NavyFill)
            .then(PdTestStatusBarInset.current?.let { Modifier.padding(top = it) } ?: Modifier.statusBarsPadding())
            .padding(
                start = if (home) PdSpace.S20 else PdSpace.S16,
                end = if (home) PdSpace.S20 else PdSpace.S16,
                top = if (home) 28.dp else 24.dp,
                bottom = if (home) 26.dp else PdSpace.S16,
            ),
        content = content
    )
}

/**
 * The one back chevron. Points right in RTL and left in LTR, decided here and nowhere
 * else, so an RTL fix cannot land in one header and miss another.
 */
@Composable
fun PdBackChevron(tint: Color = Color.White, size: androidx.compose.ui.unit.Dp = 22.dp) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    // The label follows the same direction the chevron does, so a screen reader in Arabic does not
    // announce an English word for a control that already points the other way.
    PdIcon(if (rtl) PdIcons.ChevronRight else PdIcons.ChevronLeft,
        contentDescription = if (rtl) "رجوع" else "Back", tint = tint, size = size)
}

/** 44x44 radius 12 navy-2 back button with white chevron (points right in RTL via auto-mirror). */
@Composable
fun PdBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(PdStroke.TouchMin)
            .clip(RoundedCornerShape(PdRadius.SmallButton))
            .background(PdColor.Navy2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        PdBackChevron()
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
fun PdCard(modifier: Modifier = Modifier, borderColor: Color = PdColor.Border, content: @Composable ColumnScope.() -> Unit) {
    val glass = com.younes.pharmadex.ui.theme.LocalAppTheme.current.isGlass
    val dark = com.younes.pharmadex.ui.theme.LocalAppTheme.current.isDark
    val shape = RoundedCornerShape(PdRadius.Card)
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
                } else Modifier.border(PdStroke.CardBorder, borderColor, shape)
            )
            // A card that asks for a semantic border - a warning, a red interaction - keeps it in the glass
            // style too: dropping it would silently remove the only signal that card carries.
            .then(
                if (glass && borderColor != PdColor.Border) Modifier.border(PdStroke.CardBorder, borderColor, shape)
                else Modifier
            )
            .padding(vertical = PdSpace.S12, horizontal = PdSpace.S14),
        content = content
    )
}

enum class PdChipKind {
    Rx, Otc, Absolute, Precaution, Equivalent, Major, Moderate, NoneListed, Neutral, Verified;

    val bg: Color
        get() = when (this) {
            Rx, Equivalent, NoneListed, Verified -> PdColor.MintTint
            Otc -> PdColor.InfoTint
            Absolute, Major -> PdColor.DangerTint
            Precaution, Moderate -> PdColor.WarningTint
            Neutral -> PdColor.Bg
        }

    val fg: Color
        get() = when (this) {
            Rx, Equivalent, NoneListed, Verified -> PdColor.MintText
            Otc -> PdColor.Info
            Absolute, Major -> PdColor.Danger
            Precaution, Moderate -> PdColor.Warning
            Neutral -> PdColor.TextMuted
        }
}

/** Chip: r8, padding 3x8 small, 11px 700 (spec 3). */
@Composable
fun PdChip(text: String, kind: PdChipKind, modifier: Modifier = Modifier) {
    Text(text, style = PdType.Chip.copy(color = kind.fg),
        modifier = modifier
            .clip(RoundedCornerShape(PdRadius.Chip))
            .background(kind.bg)
            .padding(horizontal = PdSpace.S8, vertical = 3.dp))
}

/** ToolCard (home): min-h64 r14 pad 10/12, icon tile 36x36 r10, EN 14/600 + AR Cairo 12 muted. */
enum class ToolTint {
    Green, Amber, Red, Blue;

    val bg: Color
        get() = when (this) {
            Green -> PdColor.MintTint
            Amber -> PdColor.WarningTint
            Red -> PdColor.DangerTint
            Blue -> PdColor.InfoTint
        }

    val fg: Color
        get() = when (this) {
            Green -> PdColor.MintText
            Amber -> PdColor.Warning
            Red -> PdColor.Danger
            Blue -> PdColor.Info
        }
}

/** ListRow (recent): min-h56 r14 pad 8/14, name 14/600, AR+ingredient 12 muted Cairo, trailing chip. */
@Composable
fun PdListRow(name: String, subLine: String, chip: PdChipKind?, chipText: String?,
              onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(PdRadius.Card))
            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            .border(PdStroke.CardBorder, PdColor.Border, RoundedCornerShape(PdRadius.Card))
            .clickable(onClick = onClick)
            .padding(vertical = PdSpace.S8, horizontal = PdSpace.S14),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = PdType.Body.copy(fontWeight = FontWeight.W600, color = PdColor.Text),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(subLine, style = PdType.Label.ar().copy(color = PdColor.TextMuted),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (chip != null && chipText != null) {
            Spacer(Modifier.width(PdSpace.S10))
            PdChip(chipText, chip)
        }
    }
}

/** BottomNav (spec 3): h68 white, 1px top border, 5 items, icon 22, label 11/600,
 *  active mint-text + 3px mint inset indicator on TOP edge. */
data class PdNavItem(val icon: androidx.compose.ui.graphics.vector.ImageVector, val labelEn: String, val labelAr: String, val id: String)

val PdNavItems = listOf(
    PdNavItem(PdIcons.Search, "Medicines", "الأدوية", "search"),
    PdNavItem(PdIcons.Bell, "Notifications", "الإشعارات", "notifications"),
    PdNavItem(PdIcons.Community, "Talk", "المجتمع", "community"),
    PdNavItem(PdIcons.Tools, "Tools", "أدوات", "tools"),
    PdNavItem(PdIcons.Gear, "Settings", "الإعدادات", "more")
)

/**
 * Unread notification count shared by the bottom bar on every tab; filled from my_notifications.
 *
 * Three states, not two: a number, 0 for a read that answered with nothing unread, and null for a
 * read that never answered. Null draws nothing, exactly as 0 does, but the two are not the same
 * claim: writing 0 on a failed read would say "nothing unread" about a call we never got an answer
 * from, and the next reader could not tell it apart from a real empty inbox.
 */
object NotifBadge {
    var count by androidx.compose.runtime.mutableStateOf<Int?>(null)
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
        imageVector = PdIcons.TalkLockup,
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
        modifier = Modifier.size(size).clip(CircleShape).background(PdColor.Mint)
            .border(ring, PdColor.Surface, CircleShape)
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
        painter = androidx.compose.ui.res.painterResource(com.younes.pharmadex.R.drawable.ic_verified),
        contentDescription = null,
        modifier = Modifier.size(size)
    )
}

/**
 * The dock's own height: the 66dp bar plus the 10dp padding above and below it. A list that scrolls
 * under the dock pads its end by this plus the system inset, so the last row is never cut in half
 * (owner, 24 Dec 2026).
 */
val PdDockHeight = 86.dp

/**
 * The room a scrolling page needs at its end when the dock floats over it: the bar's own height plus
 * the system's bottom inset, and nothing while the keyboard is up (the dock is gone then).
 *
 * The dock is an overlay now, not a row that owns layout height, so every long list ends with this
 * padding and its content really does pass under the bar (owner, 24 Dec 2026).
 */
@Composable
fun rememberDockInset(): Dp {
    val imeOpen = rememberImeVisible()
    val navBottom = with(LocalDensity.current) {
        WindowInsets.navigationBars.getBottom(this).toDp()
    }
    return if (imeOpen) 0.dp else PdDockHeight + navBottom
}

/**
 * The keyboard rule (owner, 24 Dec 2026, through main): the dock belongs to the bottom of the page,
 * so while the keyboard is up it goes away instead of floating over the results, and it comes back
 * when the keyboard closes. One wrapper here rather than a rule per screen, because every screen
 * that writes into a field draws this same bar - search, the dose calculator, Talk and Settings
 * included. The slide is short on purpose: the bar must be gone before the keyboard covers it.
 */
@Composable
fun PdBottomNav(
    activeId: String,
    arabic: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    notifBadge: Int? = NotifBadge.count,
    tagPrefix: String = "pd-tab-",
) {
    val imeOpen = rememberImeVisible()
    androidx.compose.animation.AnimatedVisibility(
        visible = !imeOpen,
        enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) +
            androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(180)),
        exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) +
            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(140)),
        modifier = modifier,
    ) {
        PdBottomNavBar(
            activeId = activeId,
            arabic = arabic,
            onSelect = onSelect,
            notifBadge = notifBadge,
            tagPrefix = tagPrefix,
        )
    }
}

/**
 * The dock in a Scaffold's `bottomBar` slot, without owning its height.
 *
 * A Scaffold measures its bottomBar and reserves that much space, so a page whose list also keeps
 * its own bottom padding showed an empty band under its last row and the content stopped above the
 * bar (his screenshots of Settings, 25 Dec 2026). Here the slot measures zero and the bar is drawn
 * upward over the page: the content runs to the bottom, the bar floats on top of it, and the list's
 * own padding is what keeps the last row reachable.
 */
@Composable
fun PdBottomNavOverlay(
    activeId: String,
    arabic: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    notifBadge: Int? = NotifBadge.count,
    tagPrefix: String = "pd-tab-",
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(0.dp)
            .wrapContentHeight(align = Alignment.Bottom, unbounded = true),
    ) {
        PdBottomNav(
            activeId = activeId,
            arabic = arabic,
            onSelect = onSelect,
            notifBadge = notifBadge,
            tagPrefix = tagPrefix,
        )
    }
}

/**
 * Whether the keyboard is up, read from the window's IME inset.
 *
 * The manifest keeps adjustResize, so the window shrinks for the keyboard and the IME inset is what
 * reports its height; reading it here means the dock leaves on the same frame the keyboard starts
 * to rise, not after it has landed.
 */
@Composable
fun rememberImeVisible(): Boolean {
    // Measured on the phone, 24 Dec 2026: with adjustResize the window is resized and the IME inset
    // reads 0, so reading WindowInsets.ime said "closed" while the keyboard was up and the dock
    // stayed on screen (device round on 1.0.123). The root window insets still report the IME's
    // visibility flag, so the dock follows the keyboard's own state instead of a consumed inset.
    val view = LocalView.current
    var imeVisible by remember { mutableStateOf(false) }
    // One reader for every path: the layout listener can miss a change when nothing re-lays out, and
    // a flag that stayed true after the keyboard closed hid the dock on screens that never had a
    // keyboard at all (owner's screenshots, 24 Dec 2026: the bar was simply gone). The poll below
    // makes a stale value correct itself instead of outliving the keyboard.
    fun readIme(): Boolean = runCatching {
        val insets = androidx.core.view.ViewCompat.getRootWindowInsets(view)
        insets?.isVisible(androidx.core.view.WindowInsetsCompat.Type.ime()) == true
    }.getOrDefault(false)
    DisposableEffect(view) {
        val listener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
            val showing = readIme()
            if (showing != imeVisible) imeVisible = showing
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose { view.viewTreeObserver.removeOnGlobalLayoutListener(listener) }
    }
    LaunchedEffect(view) {
        while (true) {
            val showing = readIme()
            if (showing != imeVisible) imeVisible = showing
            kotlinx.coroutines.delay(400)
        }
    }
    return imeVisible
}

@Composable
private fun PdBottomNavBar(
    activeId: String,
    arabic: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    notifBadge: Int? = NotifBadge.count,
    tagPrefix: String = "pd-tab-",
) {
    // Null means the unread read never answered; it draws nothing, the same as a real zero.
    val unread = notifBadge ?: 0
    val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
    val isDark = theme.isDark

    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Redesigned pharmadex Fusion Obsidian Glass Floating Bottom Dock
        val dockShape = RoundedCornerShape(24.dp)
        val dockBg = Brush.verticalGradient(
            listOf(
                Color(0xFF191D26).copy(alpha = 0.96f),
                Color(0xFF0D1016).copy(alpha = 0.98f),
            )
        )
        val dockBorder = if (isDark) Color(0xFF34D399).copy(alpha = 0.20f) else Color.White.copy(alpha = 0.12f)
        val activePillBg = Brush.linearGradient(
            listOf(
                Color(0xFF0EA5E9).copy(alpha = 0.24f),
                Color(0xFF14B8C4).copy(alpha = 0.19f),
                Color(0xFF34D399).copy(alpha = 0.19f),
            )
        )
        val activeBarBrush = Brush.horizontalGradient(
            listOf(Color(0xFF0EA5E9), Color(0xFF14B8C4), Color(0xFF34D399))
        )
        Box(
            Modifier
                .widthIn(max = 388.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = Color(0xFF090B0E).copy(alpha = 0.50f),
                    spotColor = Color(0xFF090B0E).copy(alpha = 0.55f),
                )
                .clip(dockShape)
                .background(dockBg)
                .border(1.dp, dockBorder, dockShape),
        ) {
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PdNavItems.filter { it.id != "offers" }.forEach { item ->
                    val active = item.id == activeId
                    val label = if (arabic) item.labelAr else item.labelEn
                    // The community tab is his "Talk" brand, and in Arabic it is the same word written
                    // in Arabic letters (his answer, 29 Dec 2026).
                    val shortLabel = if (item.id == "community") (if (arabic) "توك" else "Talk") else label
                    val scale by animateFloatAsState(
                        targetValue = if (active) 1.08f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f),
                        label = "dock-scale",
                    )
                    val itemShape = RoundedCornerShape(17.dp)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(itemShape)
                            .then(
                                if (active) {
                                    Modifier
                                        .background(activePillBg)
                                        .border(1.dp, Color(0xFF34D399).copy(alpha = 0.42f), itemShape)
                                } else {
                                    Modifier
                                }
                            )
                            .testTag(tagPrefix + item.id)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onSelect(item.id) }
                            .semantics { contentDescription = label },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (active) {
                            // Inside the pill, not on its edge: sitting at the very top, the bar's own
                            // corners were cut by the pill's 17dp rounding and it read as a notch half
                            // outside the shape (his answer, 29 Dec 2026).
                            Box(
                                Modifier
                                    .align(Alignment.TopCenter)
                                    .offset(y = 3.dp)
                                    .width(22.dp)
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(bottomStart = 99.dp, bottomEnd = 99.dp))
                                    .background(activeBarBrush)
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Image(
                                painter = painterResource(dockIcon(item.id, active, true)),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                        alpha = if (active) 1f else 0.74f
                                    },
                            )
                            androidx.compose.runtime.CompositionLocalProvider(
                                androidx.compose.ui.platform.LocalDensity provides
                                    androidx.compose.ui.unit.Density(
                                        androidx.compose.ui.platform.LocalDensity.current.density,
                                        fontScale = 1f,
                                    ),
                            ) {
                                Text(
                                    text = shortLabel,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.58f),
                                    fontSize = 9.5.sp,
                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (item.id == "notifications" && unread > 0) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-6).dp, y = 4.dp)
                                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE11D48))
                                    .border(1.5.dp, Color(0xFF131720), CircleShape)
                                    .padding(horizontal = 3.5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                androidx.compose.runtime.CompositionLocalProvider(
                                    androidx.compose.ui.platform.LocalDensity provides
                                        androidx.compose.ui.unit.Density(
                                            androidx.compose.ui.platform.LocalDensity.current.density,
                                            fontScale = 1f,
                                        ),
                                ) {
                                    Text(
                                        text = if (unread > 99) "99+" else unread.toString(),
                                        color = Color.White,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The artwork for one dock tab: its own full-colour icon when active, the theme's frosted one otherwise. */
private fun dockIcon(id: String, active: Boolean, isDark: Boolean): Int = when (id) {
    "search" -> when {
        active -> R.drawable.ic_nav_drugs_active
        isDark -> R.drawable.ic_nav_drugs_inactive_dark
        else -> R.drawable.ic_nav_drugs_inactive_light
    }
    "notifications" -> when {
        active -> R.drawable.ic_nav_notifications_active
        isDark -> R.drawable.ic_nav_notifications_inactive_dark
        else -> R.drawable.ic_nav_notifications_inactive_light
    }
    "community" -> when {
        active -> R.drawable.ic_nav_talk_active
        isDark -> R.drawable.ic_nav_talk_inactive_dark
        else -> R.drawable.ic_nav_talk_inactive_light
    }
    "tools" -> when {
        active -> R.drawable.ic_nav_tools_active
        isDark -> R.drawable.ic_nav_tools_inactive_dark
        else -> R.drawable.ic_nav_tools_inactive_light
    }
    else -> when {
        active -> R.drawable.ic_nav_settings_active
        isDark -> R.drawable.ic_nav_settings_inactive_dark
        else -> R.drawable.ic_nav_settings_inactive_light
    }
}


/** VerificationStatus (spec 3/5): 8px dot + 11px/600 muted text. */
enum class VerificationKind(val dot: Color) {
    NoSource(PdColor.NoSource),
    MachineExtracted(PdColor.Gold),
    Reviewed(PdColor.Mint),
    VerifiedBpharmadexcist(PdColor.Navy),
}

/** Full-width mint button: h48 r14 (h52 for LASA primary via height param). */
@Composable
fun PdMintButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier,
                 height: Dp = 48.dp, fontSizeSp: Float = 16f, arabic: Boolean = false) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(com.younes.pharmadex.ui.theme.PdShape.button)
            .background(PdColor.Mint)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // The label is the thing that moves here, not the brand mint: navy #132A4E was 4.20:1 on the
        // light mint and white was 1.89:1 on the dark one. This ink measures 4.96:1 on #0E9F66 and
        // 8.94:1 on #4FD39C, so one label colour is legible on the mint in both themes.
        val btnBg = PdColor.Mint
        val btnInk = if (0.2126f * btnBg.red + 0.7152f * btnBg.green + 0.0722f * btnBg.blue > 0.42f) Color(0xFF09090B) else Color.White
        Text(text, style = PdType.BodyStrong16.copy(fontSize = fontSizeSp.sp,
            fontFamily = if (arabic) PdFont.Arabic else PdFont.Quicksand,
            fontWeight = FontWeight.W700, color = btnInk))
    }
}


/** Dashed 1px border (reference 03 note card). Compose has no built-in dashed border. */
fun Modifier.pdDashedBorder(color: Color, radius: Dp, dash: Float = 6f, gap: Float = 5f): Modifier =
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
fun PdEmptyState(text: String, modifier: Modifier = Modifier) {
    val theme = com.younes.pharmadex.ui.theme.LocalAppTheme.current
    Text(
        text,
        color = theme.textMuted,
        fontSize = 14.sp,
        modifier = modifier.fillMaxWidth().padding(top = 48.dp),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}
