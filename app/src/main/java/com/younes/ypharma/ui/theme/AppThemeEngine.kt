package com.younes.ypharma.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.younes.ypharma.AppSettings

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

data class YpharmaPalette(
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
val StandardLightPalette = YpharmaPalette(
    themeType = AppVisualTheme.STANDARD_LIGHT,
    bgPage = Color(0xFFF3F5FA),
    bgSurface = Color(0xFFFFFFFF),
    bgCard = Color(0xFFFFFFFF),
    borderCard = Color(0xFFE2E8F0),
    textMain = Color(0xFF132A4E),
    textMuted = Color(0xFF64748B),
    textSoft = Color(0xFF94A3B8),
    accent = Color(0xFF0E9F66),
    accentTint = Color(0xFFDDF3E9),
    goldPrice = Color(0xFF8F5B00),
    isDark = false,
    isGlass = false,
    ambientBrush = null
)

val StandardDarkPalette = YpharmaPalette(
    themeType = AppVisualTheme.STANDARD_DARK,
    bgPage = Color(0xFF000000),
    bgSurface = Color(0xFF0E0E0E),
    bgCard = Color(0xFF111111),
    borderCard = Color(0xFF262626),
    textMain = Color(0xFFF5F5F5),
    textMuted = Color(0xFFA3A3A3),
    textSoft = Color(0xFF737373),
    accent = Color(0xFF4FD39C),
    accentTint = Color(0x294FD39C),
    goldPrice = Color(0xFFF2C94C),
    isDark = true,
    isGlass = false,
    ambientBrush = null
)

val GlassLightPalette = YpharmaPalette(
    themeType = AppVisualTheme.GLASS_LIGHT,
    bgPage = Color(0xFFEDF3F1),
    bgSurface = Color(0xD9FFFFFF), // 85% opacity
    bgCard = Color(0xB8FFFFFF),    // 72% opacity frosted
    borderCard = Color(0xA6FFFFFF),// 65% opacity specular edge
    textMain = Color(0xFF132A4E),
    textMuted = Color(0xFF52637A),
    textSoft = Color(0xFF8596AA),
    accent = Color(0xFF0E9F66),
    accentTint = Color(0x330E9F66),
    goldPrice = Color(0xFF8F5B00),
    isDark = false,
    isGlass = true,
    ambientBrush = Brush.radialGradient(
        colors = listOf(Color(0x260E9F66), Color(0x1F3B82F6), Color(0x14F2C94C), Color.Transparent)
    )
)

val GlassDarkPalette = YpharmaPalette(
    themeType = AppVisualTheme.GLASS_DARK,
    bgPage = Color(0xFF000000),
    bgSurface = Color(0xE60A0A0A),
    bgCard = Color(0xBF121212),
    borderCard = Color(0x2EFFFFFF),
    textMain = Color(0xFFF5F5F5),
    textMuted = Color(0xFFA3A3A3),
    textSoft = Color(0xFF737373),
    accent = Color(0xFF4FD39C),
    accentTint = Color(0x294FD39C),
    goldPrice = Color(0xFFF2C94C),
    isDark = true,
    isGlass = true,
    ambientBrush = Brush.radialGradient(
        colors = listOf(Color(0x2E0E9F66), Color(0x1F8B5CF6), Color.Transparent)
    )
)

val LocalAppTheme = staticCompositionLocalOf { StandardLightPalette }

object AppThemeState {
    private var prefs: android.content.SharedPreferences? = null
    var style by mutableStateOf(ThemeStyle.STANDARD)
    var mode by mutableStateOf(ThemeMode.LIGHT)
    var systemDark by mutableStateOf(false)
    var bgStyle by mutableStateOf(0)       // 0 diffusion, 1 orbits, 2 plain
        private set
    var buttonShape by mutableStateOf(0)   // 0 pill, 1 rounded, 2 soft square
        private set
    var accentIndex by mutableStateOf(0)
        private set
    val accents = listOf(
        Color(0xFF0E9F66), Color(0xFF0EA5E9), Color(0xFF3B82F6),
        Color(0xFF8B5CF6), Color(0xFFEC4899), Color(0xFFF59E0B)
    )
    val accent: Color get() = accents[accentIndex.coerceIn(0, accents.size - 1)]
    /** Luminous accent in dark mode for contrast on black. */
    val effectiveAccent: Color get() = if (isDark) androidx.compose.ui.graphics.lerp(accent, Color.White, 0.28f) else accent
    val isDark: Boolean get() = when (mode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> systemDark
    }

    fun init(ctx: android.content.Context) {
        val p = ctx.getSharedPreferences("yp_appearance", android.content.Context.MODE_PRIVATE)
        prefs = p
        style = if (p.getInt("style", 0) == 1) ThemeStyle.GLASS else ThemeStyle.STANDARD
        mode = ThemeMode.values()[p.getInt("mode", 0).coerceIn(0, 2)]
        bgStyle = p.getInt("bg", 0).coerceIn(0, 2)
        buttonShape = p.getInt("shape", 0).coerceIn(0, 2)
        accentIndex = p.getInt("accent", 0).coerceIn(0, 5)
    }
    fun save() {
        prefs?.edit()?.putInt("style", if (style == ThemeStyle.GLASS) 1 else 0)?.putInt("mode", mode.ordinal)
            ?.putInt("bg", bgStyle)?.putInt("shape", buttonShape)?.putInt("accent", accentIndex)?.apply()
    }
    fun setBg(i: Int) { bgStyle = i; save() }
    fun setShape(i: Int) { buttonShape = i; save() }
    fun setAccent(i: Int) { accentIndex = i; save() }

    fun resolvePalette(isSystemDark: Boolean): YpharmaPalette {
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
        val resolvedAccent = if (effectiveDark) androidx.compose.ui.graphics.lerp(accent, Color.White, 0.28f) else accent
        return base.copy(accent = resolvedAccent, accentTint = resolvedAccent.copy(alpha = if (effectiveDark) 0.16f else 0.14f))
    }
}

object YpShape {
    val button: androidx.compose.ui.graphics.Shape
        get() = when (AppThemeState.buttonShape) {
            0 -> androidx.compose.foundation.shape.RoundedCornerShape(50)
            1 -> androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
            else -> androidx.compose.foundation.shape.RoundedCornerShape(6.dp)
        }
}

/**
 * F11: the animated background used to build its infinite transition on every composition of the
 * theme, even when the background is set to "plain" (nothing is drawn) and even when the user has
 * turned system animations off. The transition is now created only when something is actually
 * drawn, and reduced-motion (animator duration scale 0) freezes it at a static phase.
 */
@Composable
private fun rememberBackgroundPhase(animate: Boolean): Float {
    if (!animate) return 0f
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "bg")
    val phase by transition.animateFloat(
        0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(14000, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "phase"
    )
    return phase
}

@Composable
fun YpharmaTheme(
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    SideEffect { AppThemeState.systemDark = isSystemDark }
    LaunchedEffect(AppThemeState.style, AppThemeState.mode) { AppThemeState.save() }
    val palette = remember(AppThemeState.style, AppThemeState.mode, isSystemDark, AppThemeState.accentIndex) {
        AppThemeState.resolvePalette(isSystemDark)
    }

    val acc = AppThemeState.accent
    val bgs = if (palette.isGlass && AppThemeState.bgStyle == 2) 0 else AppThemeState.bgStyle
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
    val phase = rememberBackgroundPhase(animate = bgs != 0 && !reduceMotion)
    // Exactly two families: Cairo for Arabic, Quicksand for Latin. The Material typography follows
    // the in-app language so every stock component inherits the right one.
    val base = androidx.compose.material3.Typography()
    val ff = YpFont.defaultFor(AppSettings.language)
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
    androidx.compose.material3.MaterialTheme(typography = appTypography) {
    CompositionLocalProvider(
        LocalAppTheme provides palette,
        androidx.compose.material3.LocalTextStyle provides androidx.compose.material3.LocalTextStyle.current.copy(fontFamily = ff)
    ) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.androidx_deco(bgs, acc, palette.isDark, palette.isGlass, phase)
        ) { content() }
    }
    }
}


private fun androidx.compose.ui.Modifier.androidx_deco(style: Int, accent: Color, dark: Boolean, glass: Boolean, phase: Float): androidx.compose.ui.Modifier =
    this.then(androidx.compose.ui.Modifier.drawWithContent {
        drawContent()
        val a = (if (dark) 0.14f else 0.16f) * (if (glass) 1.5f else 1f)
        val ang = phase * 2f * Math.PI.toFloat()
        val dx = kotlin.math.cos(ang) * size.width * 0.08f
        val dy = kotlin.math.sin(ang) * size.height * 0.04f
        when (style) {
            0 -> drawRect(Brush.radialGradient(listOf(accent.copy(alpha = a * 1.6f), Color.Transparent), center = androidx.compose.ui.geometry.Offset(size.width * 0.85f + dx, size.height * 0.05f + dy), radius = size.width * 0.9f))
            1 -> {
                val c = accent.copy(alpha = a)
                drawCircle(c, radius = size.width * 0.35f, center = androidx.compose.ui.geometry.Offset(size.width * 0.9f + dx, size.height * 0.12f + dy))
                drawCircle(c, radius = size.width * 0.25f, center = androidx.compose.ui.geometry.Offset(size.width * 0.05f - dx, size.height * 0.55f + dy))
                drawCircle(c, radius = size.width * 0.3f, center = androidx.compose.ui.geometry.Offset(size.width * 0.8f + dx, size.height * 0.95f - dy))
            }
            else -> {}
        }
    })
