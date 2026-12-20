package com.younes.pharmadex.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Color
import com.younes.pharmadex.AppSettings

enum class ThemeStyle {
    STANDARD,
    GLASS
}

enum class ThemeMode {
    LIGHT,
    DARK,
    AUTO
}

enum class AppVisualTheme {
    STANDARD_LIGHT,
    STANDARD_DARK,
    GLASS_LIGHT,
    GLASS_DARK
}

data class PharmadexPalette(
    val themeType: AppVisualTheme,
    val bgPage: Color,
    val bgSurface: Color,
    val bgCard: Color,
    val borderCard: Color,
    val textMain: Color,
    val textMuted: Color,
    val textSoft: Color,
    val accent: Color,
    val accentTint: Color,
    val goldPrice: Color,
    val isDark: Boolean,
    val isGlass: Boolean,
    val ambientBrush: Brush? = null
)

// The 4 Official Palettes
val StandardLightPalette = PharmadexPalette(
    themeType = AppVisualTheme.STANDARD_LIGHT,
    bgPage = Color(0xFFF6F7F9),
    bgSurface = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFFFFFF),
    borderCard = Color(0xFFE2E5EC),
    textMain = Color(0xFF111318),
    textMuted = Color(0xFF525866),
    // The hint token now draws (the Settings hint lines read it): 4.74:1 on the page (#F3F5FA) and
    // 5.17:1 on the white card, against 2.56:1 for the old #94A3B8. Set by the page, the darker of
    // the two surfaces it sits on.
    textSoft = Color(0xFF646B7A),
    accent = Color(0xFF0B79C4),
    accentTint = Color(0xFFE3F4FF),
    goldPrice = Color(0xFF8F5B00),
    isDark = false,
    isGlass = false,
    ambientBrush = null
)

val StandardDarkPalette = PharmadexPalette(
    themeType = AppVisualTheme.STANDARD_DARK,
    // Pure black is a literal choice, not a derived value and not a framework default: nothing in the
    // app computes this. No reason for it is recorded anywhere, so do not assume one - it also means
    // the card (#0E0E0E) has almost no separation from the page, which is why the card border carries
    // the whole job of saying where a card is.
    bgPage = Color(0xFF0C0F14),
    bgSurface = Color(0xFF111318),
    bgCard = Color(0xFF171B21),
    // 2.16:1 on the card. At #262626 it was 1.25:1 and the card had no edge in dark mode. #666666 is
    // the WCAG component-boundary value (3.34:1) and was not taken: at that weight it is a drawn outline.
    borderCard = Color(0xFF262B34),
    textMain = Color(0xFFF8FAFC),
    textMuted = Color(0xFFA1A7B5),
    // 4.78:1 on the card (#111111) and 4.89:1 on the surface (#0E0E0E), against 3.98:1 before.
    textSoft = Color(0xFF7E8594),
    accent = Color(0xFF15A1F8),
    accentTint = Color(0x2915A1F8),
    goldPrice = Color(0xFFF2C94C),
    isDark = true,
    isGlass = false,
    ambientBrush = null
)

val GlassLightPalette = PharmadexPalette(
    themeType = AppVisualTheme.GLASS_LIGHT,
    bgPage = Color(0xFFEDF3F1),
    // The frosted sheet: white at 65% for bars and 52% for cards over the tinted page. He chose 52% on
    // 2026-12-10 ("ده كويس" on that frame of the alpha sweep) because the cards read solid at 72%.
    // Measured on the frames at this alpha: the card draws as #EBF5F7 at the brightest point of the
    // backdrop and #DCEBF4 at the darkest, navy ink 11.73:1 and muted ink 5.03:1 at the worse of the two,
    // soft 5.75:1. Its step above the page is 1.12:1 at the brightest point, 1.26:1 at the darkest -
    // in the light style the depth is carried by the shadow and the specular line, not by tint.
    // Dark deliberately does NOT match: see GlassDarkPalette below.
    bgSurface = Color(0xA6FFFFFF),
    bgCard = Color(0x85FFFFFF),
    borderCard = Color(0xCCFFFFFF),// 80% opacity specular edge
    textMain = Color(0xFF111318),
    textMuted = Color(0xFF525866),
    // Measured against the card as it is actually drawn: 40% white over the mesh composites to
    // #DCEEE8 and its darkest point is #D7EDE5. 5.72:1 at that worst point, against 4.81:1 for the
    // hardcoded #5A647E this replaces.
    textSoft = Color(0xFF4A5A72),
    accent = Color(0xFF0B79C4),
    accentTint = Color(0x330B79C4),
    goldPrice = Color(0xFF8F5B00),
    isDark = false,
    isGlass = true,
    ambientBrush = Brush.radialGradient(
        colors = listOf(Color(0x260E9F66), Color(0x1F3B82F6), Color(0x14F2C94C), Color.Transparent)
    )
)

val GlassDarkPalette = PharmadexPalette(
    themeType = AppVisualTheme.GLASS_DARK,
    // The glass page is a gradient now (#07100D at the top to #05070A at the bottom, see GlassBackdrop),
    // so this is only the window behind it. AMOLED note: the glass page is deliberately not #000000 - a
    // sheet needs a page just above black to sit on, and that costs a few black pixels.
    bgPage = Color(0xFF0B0D11),
    // The dark sheet is a smoked pane, not a white wash. White at 12% over the mint blob put the muted
    // ink at 2.9:1 on the brightest point of the backdrop, and raising the white made it worse, because
    // in dark the text is light and a whiter sheet walks toward it.
    // Cards are 60% and bars 88%, chosen on 2026-12-10, and deliberately not the light 52%: in dark the
    // constraint is the card's own edge, not the ink. Measured at the glow as it was, a 70% card drew as
    // #1D2D2A on a #0D2F2C backdrop at the brightest point - an edge of 1.00:1, no boundary at all where
    // the mint blob peaks; a 60% card computes to 0.997:1 there. Walking the alpha back was not the fix,
    // because he chose the thinner sheet. So the glow itself was halved (GlassBackdrop and the pattern
    // damping below): modelled at half glow the 60% card sits about 1.10:1 above that backdrop. That
    // number is computed from the measured frames, not rendered - the render belongs on a runner.
    bgSurface = Color(0xE01A1D24),
    bgCard = Color(0x991E222B),
    borderCard = Color(0x4DFFFFFF),
    textMain = Color(0xFFF5F5F5),
    textMuted = Color(0xFFA3A3A3),
    // 4.96:1 on the frosted card as it is actually drawn (#25302C), against 3.4:1 for the #808080 this
    // replaces. It was #949494, which measures 4.49:1, and 4.49 is not 4.5: raised rather than argued.
    textSoft = Color(0xFF9C9C9C),
    accent = Color(0xFF23B3BE),
    accentTint = Color(0x2923B3BE),
    goldPrice = Color(0xFFF2C94C),
    isDark = true,
    isGlass = true,
    ambientBrush = Brush.radialGradient(
        colors = listOf(Color(0x2E0E9F66), Color(0x1F8B5CF6), Color.Transparent)
    )
)

val LocalAppTheme = staticCompositionLocalOf { StandardLightPalette }

/**
 * The pre-2026-12-10 accent index mapped to the accent that keeps its hue: green to emerald, cyan to
 * sky, blue and purple to themselves, pink to crimson (the nearest red), gold to amber.
 */
private val ACCENT_MIGRATION = listOf(1, 2, 3, 4, 0, 5)

object AppThemeState {
    private var prefs: android.content.SharedPreferences? = null
    var style by mutableStateOf(ThemeStyle.STANDARD)
    var mode by mutableStateOf(ThemeMode.LIGHT)
    var systemDark by mutableStateOf(false)
    var bgStyle by mutableStateOf(0)       // 0 mesh, 1 silk, 2 plain, 3 dots
        private set
    var buttonShape by mutableStateOf(0)   // 0 pill, 1 rounded, 2 soft square
        private set
    var accentIndex by mutableStateOf(0)
        private set
    /**
     * The six accents, in the order the appearance panel lists them, as the mockup has them: crimson
     * first, because crimson is the app's primary and the redesigned screens are built on it.
     *
     * Order is the storage format: [accentIndex] is what is persisted, so this list is append-only in
     * spirit. When the list changed on 2026-12-10 the saved index was migrated by [ACCENT_MIGRATION],
     * not reused, because index 0 used to be green and is now crimson.
     */
    val accents = listOf(
        Color(0xFF0B79C4), // pharmadex pd blue, darkened to carry white text on a light page
        Color(0xFF0B79C4), // emerald
        Color(0xFF0EA5E9), // sky
        Color(0xFF3B82F6), // blue
        Color(0xFF8B5CF6), // purple
        Color(0xFFF59E0B), // amber
    )
    /**
     * The same six on a dark card. The light hexes are tuned for a white page: on near-black they read
     * as neon and glow off the surface. These are the same hues lifted and slightly desaturated so a dot
     * sits on the card instead of burning out of it, and still carry the contrast a control needs.
     * The light theme keeps the exact hexes that were specified.
     */
    val accentsDark = listOf(
        Color(0xFF15A1F8), // pharmadex pd blue, measured from the charcoal kit icon
        Color(0xFF45C08D), // emerald
        Color(0xFF5FC1F0), // sky
        Color(0xFF7BA6F8), // blue
        Color(0xFFAE93F8), // purple
        Color(0xFFF7B84E), // amber
    )
    /** The six for the theme on screen: the dots and the controls both read this. */
    val accentsForTheme: List<Color> get() = if (isDark) accentsDark else accents
    val accent: Color get() = accentsForTheme[accentIndex.coerceIn(0, accents.size - 1)]
    /** Accent colour already tuned for the active light/dark theme. */
    val effectiveAccent: Color get() = accent
    val isDark: Boolean get() = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> systemDark
    }

    fun init(ctx: android.content.Context) {
        val p = ctx.getSharedPreferences("pd_appearance", android.content.Context.MODE_PRIVATE)
        prefs = p
        style = if (p.getInt("style", 0) == 1) ThemeStyle.GLASS else ThemeStyle.STANDARD
        mode = ThemeMode.values()[p.getInt("mode", 0).coerceIn(0, 2)]
        bgStyle = p.getInt("bg", 0).coerceIn(0, 3)
        buttonShape = p.getInt("shape", 0).coerceIn(0, 2)
        // The accent list changed order and meaning on 2026-12-10 (green, cyan, blue, purple, pink, gold
        // became crimson, emerald, sky, blue, purple, amber). A stored index from before that date
        // points at a different colour now, so it is migrated once by nearest hue and stamped, rather
        // than being read as the new list: a person who chose green must not be handed crimson.
        val hasStoredAccent = p.contains("accent")
        val stored = p.getInt("accent", 0).coerceIn(0, 5)
        val migrated = p.getInt("accentVersion", 0) >= 1
        accentIndex = when {
            !hasStoredAccent -> 0
            migrated -> stored.coerceIn(0, accents.size - 1)
            else -> ACCENT_MIGRATION[stored]
        }
        if (!migrated) {
            p.edit().putInt("accent", accentIndex).putInt("accentVersion", 1).apply()
        }
    }
    fun save() {
        prefs?.edit()?.putInt("style", if (style == ThemeStyle.GLASS) 1 else 0)?.putInt("mode", mode.ordinal)
            ?.putInt("bg", bgStyle)?.putInt("shape", buttonShape)?.putInt("accent", accentIndex)
            ?.putInt("accentVersion", 1)?.apply()
    }
    fun setBg(i: Int) { bgStyle = i; save() }
    fun setShape(i: Int) { buttonShape = i; save() }
    fun setAccent(i: Int) { accentIndex = i; save() }

    fun resolvePalette(isSystemDark: Boolean): PharmadexPalette {
        val effectiveDark = when (mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.AUTO -> isSystemDark
        }
        val base = when {
            style == ThemeStyle.GLASS && !effectiveDark -> GlassLightPalette
            style == ThemeStyle.GLASS && effectiveDark -> GlassDarkPalette
            style == ThemeStyle.STANDARD && effectiveDark -> StandardDarkPalette
            else -> StandardLightPalette
        }
        val resolvedAccent = (if (effectiveDark) accentsDark else accents)[accentIndex.coerceIn(0, accents.size - 1)]
        return base.copy(accent = resolvedAccent, accentTint = resolvedAccent.copy(alpha = if (effectiveDark) 0.16f else 0.14f))
    }
}

object PdShape {
    val button: androidx.compose.ui.graphics.Shape
        get() = when (AppThemeState.buttonShape) {
            0 -> androidx.compose.foundation.shape.RoundedCornerShape(50)
            1 -> androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
            else -> androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
        }
}

/**
 * Background phase 0..1, one loop every [BG_LOOP_SECONDS]. Driven by frame time but only
 * updated about 20 times a second, and only read inside the draw lambda (no recomposition).
 * Created only when something is drawn; reduced-motion keeps it at a static phase.
 */
private const val BG_LOOP_SECONDS = 50f

@Composable
private fun rememberBackgroundPhase(animate: Boolean): State<Float> {
    val phase = remember { mutableStateOf(0.1f) }
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var start = -1L
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { t ->
                if (start < 0) start = t
                if (t - last >= 50_000_000L) {
                    last = t
                    phase.value = (((t - start) / 1_000_000_000f) / BG_LOOP_SECONDS) % 1f
                }
            }
        }
    }
    return phase
}

@Composable
fun PharmadexTheme(
    /**
     * Test-only: replaces the resolved palette, so a render can measure a sheet alpha that is not the
     * shipped one. Null everywhere in the app; the appearance screen and every screen use the resolved
     * palette from [AppThemeState].
     */
    paletteOverride: PharmadexPalette? = null,
    /**
     * Test-only: multiplies the strength of the glass backdrop (the two brand blobs and the pattern
     * damping), so a render can measure the card's edge against the glow at a strength that is not the
     * shipped one. 1f everywhere in the app.
     */
    glowScale: Float = 1f,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    SideEffect { AppThemeState.systemDark = isSystemDark }
    LaunchedEffect(AppThemeState.style, AppThemeState.mode) { AppThemeState.save() }
    val palette = remember(
        AppThemeState.style, AppThemeState.mode, isSystemDark, AppThemeState.accentIndex, paletteOverride
    ) {
        paletteOverride ?: AppThemeState.resolvePalette(isSystemDark)
    }

    // System bars follow the screen: the status bar takes the colour of the header that is on top
    // (HeaderStatusBar), and falls back to the page background on a screen with no header, so there
    // is never a strip of a different colour above the app. The icons are chosen by that colour's
    // brightness rather than by the theme's dark flag, because a light header in a dark theme is a
    // combination this app really draws. themes.xml keeps the launch-time default only.
    val barCtx = androidx.compose.ui.platform.LocalContext.current
    val headerBar = HeaderStatusBar.current
    val canvasTop = when {
        palette.isGlass && palette.isDark -> Color(0xFF0D0D10)
        palette.isGlass -> Color(0xFFE8EEF6)
        else -> palette.bgPage
    }
    val rawStatusBar = headerBar ?: palette.bgPage
    // Composite semi-transparent glass headers over the page's top canvas colour so the system
    // status bar matches the exact rendered header pixel colour with no windowBackground bleed.
    val statusBarColor = if (rawStatusBar.alpha < 1f) rawStatusBar.compositeOver(canvasTop) else rawStatusBar
    androidx.compose.runtime.SideEffect {
        val win = barCtx.findActivity()?.window
        if (win != null) {
            win.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            @Suppress("DEPRECATION")
            win.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            @Suppress("DEPRECATION")
            win.statusBarColor = statusBarColor.toArgb()
            @Suppress("DEPRECATION")
            win.navigationBarColor = palette.bgPage.toArgb()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                win.isStatusBarContrastEnforced = false
            }
            val ctl = androidx.core.view.WindowCompat.getInsetsController(win, win.decorView)
            ctl.isAppearanceLightStatusBars = statusBarWantsDarkIcons(statusBarColor)
            ctl.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    val acc = palette.accent
    val bgs = AppThemeState.bgStyle
    // F11: respect the system "remove animations" setting (animator duration scale 0).
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val reduceMotion = remember(ctx) {
        try {
            android.provider.Settings.Global.getFloat(
                ctx.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) { false }
    }
    // Under Robolectric/UI tests an endless frame loop keeps the app from ever being idle.
    val underTest = remember { android.os.Build.FINGERPRINT.orEmpty().contains("robolectric", ignoreCase = true) }
    val phase = rememberBackgroundPhase(animate = bgs != 2 && !reduceMotion && !underTest)
    // Exactly two families: Cairo for Arabic, Quicksand for Latin. The Material typography follows
    // the in-app language so every stock component inherits the right one.
    val base = androidx.compose.material3.Typography()
    val ff = PdFont.defaultFor(AppSettings.language)
    val appTypography = androidx.compose.material3.Typography(
        displayLarge = base.displayLarge.copy(fontFamily = ff), displayMedium = base.displayMedium.copy(fontFamily = ff),
        displaySmall = base.displaySmall.copy(fontFamily = ff), headlineLarge = base.headlineLarge.copy(fontFamily = ff),
        headlineMedium = base.headlineMedium.copy(fontFamily = ff), headlineSmall = base.headlineSmall.copy(fontFamily = ff),
        titleLarge = base.titleLarge.copy(fontFamily = ff), titleMedium = base.titleMedium.copy(fontFamily = ff),
        titleSmall = base.titleSmall.copy(fontFamily = ff), bodyLarge = base.bodyLarge.copy(fontFamily = ff),
        bodyMedium = base.bodyMedium.copy(fontFamily = ff), bodySmall = base.bodySmall.copy(fontFamily = ff),
        labelLarge = base.labelLarge.copy(fontFamily = ff), labelMedium = base.labelMedium.copy(fontFamily = ff),
        labelSmall = base.labelSmall.copy(fontFamily = ff)
    )
    // B-01: colorScheme was never set, so every stock Material3 dialog, text field, chip and switch
    // fell back to the default LIGHT scheme inside a dark app, which is why the dark-mode contrast
    // reports looked like a dozen separate styling bugs. It is derived from the same palette the
    // screens draw with, so there is still one source of colour.
    // The dark scheme's accent is the light mint (#4FD39C), and white on it is 1.89:1 - unreadable.
    // This navy ink measures 7.58:1 on it. Nothing paints a filled Material button today, which is
    // exactly why this has to be right now: the next one added in dark mode would be illegible, and
    // the cause would be two lines away from where the bug shows. Do not change these to white.
    val darkOnAccent = Color(0xFF0B0D11)
    val appColorScheme = if (palette.isDark) androidx.compose.material3.darkColorScheme(
        primary = palette.accent, onPrimary = darkOnAccent,
        primaryContainer = palette.accentTint, onPrimaryContainer = palette.textMain,
        secondary = palette.accent, onSecondary = darkOnAccent,
        background = palette.bgPage, onBackground = palette.textMain,
        surface = palette.bgCard, onSurface = palette.textMain,
        surfaceVariant = palette.bgSurface, onSurfaceVariant = palette.textMuted,
        outline = palette.borderCard, outlineVariant = palette.borderCard,
        error = Color(0xFFEF4444), onError = Color.White
    ) else androidx.compose.material3.lightColorScheme(
        primary = palette.accent, onPrimary = Color.White,
        primaryContainer = palette.accentTint, onPrimaryContainer = palette.textMain,
        secondary = palette.accent, onSecondary = Color.White,
        background = palette.bgPage, onBackground = palette.textMain,
        surface = palette.bgCard, onSurface = palette.textMain,
        surfaceVariant = palette.bgSurface, onSurfaceVariant = palette.textMuted,
        outline = palette.borderCard, outlineVariant = palette.borderCard,
        error = Color(0xFFB91C1C), onError = Color.White
    )
    androidx.compose.material3.MaterialTheme(colorScheme = appColorScheme, typography = appTypography) {
    CompositionLocalProvider(
        LocalAppTheme provides palette,
        // A Text or an icon given a style with no colour falls back to LocalContentColor, whose default
        // is black. Outside a Material Surface that made the label black in dark mode - the home page's
        // section label drew at 1.18:1 on the #000000 page. The palette's main ink is the right default
        // in both modes, and anything that sets its own colour still wins.
        androidx.compose.material3.LocalContentColor provides palette.textMain,
        androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = ff)
    ) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier
                // In the glass style the page itself is the backdrop: a mint-to-blue gradient, with the
                // chosen background pattern drawn over it by androidx_deco and the content over both. The
                // gradient used to be painted inside the content, on top of the pattern, which is why the
                // background-style setting changed nothing visible in the glass style.
                .background(
                    if (palette.isGlass) glassPage(palette.isDark)
                    else androidx.compose.ui.graphics.SolidColor(palette.bgPage)
                )
                .androidx_deco(bgs, acc, palette.isDark, palette.isGlass, phase, glowScale)
        ) {
            // Two brand blobs over the pattern, under the content. No blur: the only thing behind a card
            // is this same gradient, so a RenderEffect here blurred the blobs themselves at full-screen
            // cost and changed nothing. Frosted glass over moving content needs layer capture, which the
            // brief rules out; what the sheet does instead is dim and lift (see the palettes).
            if (palette.isGlass) GlassBackdrop(palette.isDark, glowScale)
            content()
            // On Android 15+ / edge-to-edge devices where window.statusBarColor is ignored and
            // WindowInsets.statusBars is non-zero inside Compose, paint the exact header colour
            // across the top status-bar inset so it matches the header seamlessly.
            androidx.compose.foundation.layout.Box(
                androidx.compose.ui.Modifier
                    .align(androidx.compose.ui.Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(statusBarColor)
            )
        }
    }
    }
}


private fun glassPage(dark: Boolean): Brush = Brush.verticalGradient(
    if (dark) listOf(Color(0xFF07100D), Color(0xFF05070A))
    else listOf(Color(0xFFE3F1EE), Color(0xFFD6E7F0))
)

/**
 * The two brand blobs the glass page is made of, drawn over the pattern and under the content.
 *
 * Absolute positions inside the draw pass, not Modifier.offset: offset mirrors in RTL, so the
 * background used to move when the app language changed.
 */
@Composable
private fun GlassBackdrop(dark: Boolean, glow: Float = 1f) {
    // Half strength in dark (2026-12-10): on a 60% sheet the glow is what erases the card's edge at its
    // peak, so it pays for the transparency he chose. Light keeps the full glow - a white sheet over a
    // pale page never had the problem. `glow` is a render-only multiplier; the app leaves it at 1f.
    val mint = Color(0xFF0B79C4).copy(alpha = (if (dark) 0.10f else 0.22f) * glow)
    val blue = Color(0xFF3B82F6).copy(alpha = (if (dark) 0.06f else 0.14f) * glow)
    androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.fillMaxSize()) {
        // The outer stop is the same colour at zero alpha, not Color.Transparent: that stop is not
        // premultiplied, so it fades toward grey and leaves a faint halo instead of the blob.
        drawRect(
            Brush.radialGradient(
                0f to mint, 1f to mint.copy(alpha = 0f),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.16f, size.height * 0.10f),
                radius = size.width * 1.15f
            )
        )
        drawRect(
            Brush.radialGradient(
                0f to blue, 1f to blue.copy(alpha = 0f),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.58f),
                radius = size.width * 1.0f
            )
        )
    }
}

private fun androidx.compose.ui.Modifier.androidx_deco(style: Int, accent: Color, dark: Boolean, glass: Boolean, phase: State<Float>, glow: Float = 1f): androidx.compose.ui.Modifier =
    this.then(androidx.compose.ui.Modifier.drawWithContent {
        // The pattern is the page background: paint it first, then the content on top.
        // Drawing it after drawContent() put silk lines and dot grids over cards and text.
        if (style != 2) {
        // Damped in the glass style rather than boosted: the sheet is translucent, so a loud pattern
        // under it is noise, and at 1.4x the pattern alone pushed the dark card's ink to 4.36:1.
        // The ink mesh is part of the backdrop that eats the card edge, so it is halved in dark with the
        // blobs. Light keeps 0.55.
        val k = (if (dark) 0.3f else 0.55f) * (if (glass) 0.6f else 1f) * glow
        val p = phase.value * 2f * Math.PI.toFloat()
        val ink = if (dark) Color.White else Color(0xFF0D2B45)
        val teal = Color(0xFF26A69A)
        val sx = size.width / 300f
        val sy = size.height / 560f
        fun blob(x: Float, y: Float, r: Float, c: Color, a: Float) {
            drawRect(
                Brush.radialGradient(
                    0f to c.copy(alpha = a * k), 0.6f to c.copy(alpha = a * k * 0.35f), 1f to Color.Transparent,
                    center = androidx.compose.ui.geometry.Offset(x * sx, y * sy), radius = r * sx
                )
            )
        }
        when (style) {
            // Mesh: large soft colour fields drifting slowly.
            0 -> {
                blob(90f + 70f * kotlin.math.cos(p), 130f + 60f * kotlin.math.sin(p), 260f, accent, 0.30f)
                blob(230f + 60f * kotlin.math.sin(p), 300f + 90f * kotlin.math.cos(p), 250f, teal, 0.26f)
                blob(70f + 50f * kotlin.math.cos(p + 2f), 470f + 50f * kotlin.math.sin(p + 1f), 240f, ink, 0.16f)
                blob(250f + 40f * kotlin.math.sin(p + 4f), 530f + 40f * kotlin.math.cos(p + 3f), 200f, accent, 0.20f)
            }
            // Silk: nine fine flowing lines.
            1 -> {
                val tau = 2f * Math.PI.toFloat()
                for (k2 in 0 until 9) {
                    val path = androidx.compose.ui.graphics.Path()
                    var x = -5f
                    var first = true
                    while (x <= 305f) {
                        val u = x / 300f
                        val y = 300f + (k2 - 4) * 26f + 46f * kotlin.math.sin(u * tau * 0.9f + p + k2 * 0.38f) +
                            22f * kotlin.math.sin(u * tau * 1.8f - p * 2f + k2 * 0.2f)
                        if (first) { path.moveTo(x * sx, y * sy); first = false } else path.lineTo(x * sx, y * sy)
                        x += 6f
                    }
                    val col = if (k2 % 3 == 2) ink else accent
                    drawPath(path, col.copy(alpha = ((0.16f + 0.05f * (4 - kotlin.math.abs(k2 - 4))) * (k / 0.55f)).coerceAtMost(0.6f)),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2f * sx.coerceAtLeast(1f)))
                }
            }
            // Dots: a fine grid with slow ripples passing through from two corners.
            3 -> {
                var y = 14f
                while (y < 560f) {
                    var x = 14f
                    while (x < 300f) {
                        val d = kotlin.math.hypot(x - 230f, y - 120f) / 260f
                        val e = kotlin.math.hypot(x - 40f, y - 470f) / 240f
                        val w = 0.5f + 0.5f * kotlin.math.sin(d * 7f - p) * kotlin.math.max(0f, 1f - d * 0.85f) +
                            0.5f * kotlin.math.sin(e * 7f - p + 2f) * kotlin.math.max(0f, 1f - e * 0.9f) * 0.8f
                        val v = (w - 0.35f).coerceIn(0f, 1f)
                        drawCircle(
                            (if (v > 0.55f) accent else ink).copy(alpha = ((0.10f + 0.45f * v) * (k / 0.55f)).coerceAtMost(0.7f)),
                            radius = (0.8f + 2.6f * v) * sx.coerceAtLeast(1f),
                            center = androidx.compose.ui.geometry.Offset(x * sx, y * sy)
                        )
                        x += 22f
                    }
                    y += 22f
                }
            }
            else -> {}
        }
        }
        drawContent()
    })


private tailrec fun android.content.Context.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is android.content.ContextWrapper -> baseContext.findActivity()
    else -> null
}

/** 1051: fill of the always-dark panels on the login photo. Standard style keeps 5% transparency; glass keeps the see-through look. */
fun photoPanelFill(): Color =
    if (AppThemeState.style == ThemeStyle.GLASS) Color(0xB3111318) else Color(0xF2111318)

/**
 * 1051: frosted-glass card background. Glass style adds a soft top-light sheen over the translucent fill
 * (a faked frost that works on every Android version). Standard style is just the solid fill.
 */
fun androidx.compose.ui.Modifier.pdCardBackground(theme: PharmadexPalette): androidx.compose.ui.Modifier =
    if (!theme.isGlass) this.background(theme.bgCard)
    else this.background(theme.bgCard).background(
        Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (theme.isDark) 0.10f else 0.35f),
            0.55f to Color.White.copy(alpha = if (theme.isDark) 0.03f else 0.10f),
            1f to Color.Transparent
        )
    )
