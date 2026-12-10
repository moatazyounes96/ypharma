package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.kit.KitState
import com.younes.ypharma.ui.kit.YpDims
import com.younes.ypharma.ui.kit.YpKitBadge
import com.younes.ypharma.ui.kit.YpKitButton
import com.younes.ypharma.ui.kit.YpKitCard
import com.younes.ypharma.ui.kit.YpKitChip
import com.younes.ypharma.ui.kit.YpKitField
import com.younes.ypharma.ui.kit.YpKitRow
import com.younes.ypharma.ui.kit.YpKitSectionHeader
import com.younes.ypharma.ui.kit.YpKitState
import com.younes.ypharma.ui.kit.KitTone
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.ThemeStyle
import com.younes.ypharma.ui.theme.YpColor
import com.younes.ypharma.ui.theme.YpType
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The home page, laid out on the kit, rendered full screen so the whole page can be judged at once
 * rather than a grid of parts.
 *
 * This is a composition for review, not a wired screen: it draws the page structure with the kit's
 * real components, and every list that needs live catalogue data shows the kit's own empty state
 * instead of invented rows. No numbers, prices or drug names are made up here.
 *
 * Run: ./gradlew :app:testDebugUnitTest --tests '*HomePageShotTest*' -Proborazzi.test.record=true
 * Output: one PNG per appearance under app/build/design-sheet/
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-port-mdpi-keyshidden-nonav")
class HomePageShotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val outDir = "build/design-sheet"

    @Test fun home_ar_light() = shot(ThemeStyle.STANDARD, ThemeMode.LIGHT, "light", arabic = true)

    @Test fun home_ar_dark() = shot(ThemeStyle.STANDARD, ThemeMode.DARK, "dark", arabic = true)

    private fun shot(style: ThemeStyle, mode: ThemeMode, appearance: String, arabic: Boolean) {
        java.io.File(outDir).mkdirs()
        AppThemeState.style = style
        AppThemeState.mode = mode
        composeRule.setContent {
            YpharmaTheme {
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (arabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    Box(Modifier.fillMaxSize().background(YpColor.Bg)) {
                        HomePageOnKit(arabic)
                    }
                }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("$outDir/home_page_${if (arabic) "ar" else "en"}_$appearance.png")
    }
}

/** The page itself. Kit components only, so a colour or spacing change is one token, not a rebuild. */
@Composable
fun HomePageOnKit(arabic: Boolean) {
    val t = { ar: String, en: String -> if (arabic) ar else en }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // Header band: the wordmark and the language control, on the brand navy.
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                .background(com.younes.ypharma.ui.kit.YpBrand.SplashNavy)
                .padding(horizontal = YpDims.inset, vertical = YpDims.s4)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "ypharma",
                    style = YpType.ScreenTitle,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(Modifier.width(YpDims.s2))
                YpKitBadge(t("ع", "en"), KitTone.Neutral)
                Spacer(Modifier.weight(1f))
                YpKitBadge(t("محفوظاتي", "Saved"), KitTone.Neutral)
            }
        }

        Column(Modifier.padding(horizontal = YpDims.inset)) {
            Spacer(Modifier.height(YpDims.s5))
            Text(
                t("عن ماذا تبحث؟", "What are you looking for?"),
                style = YpType.ScreenTitle,
                color = YpColor.Text
            )
            Spacer(Modifier.height(YpDims.s3))
            YpKitField(
                label = t("ابحث بالاسم أو المادة الفعالة", "Search by name or active ingredient"),
                value = "",
                onValueChange = {},
                placeholder = t("مثال: أموكسيسيلين", "e.g. amoxicillin"),
            )
            Spacer(Modifier.height(YpDims.s4))
            Row(horizontalArrangement = Arrangement.spacedBy(YpDims.s2)) {
                YpKitChip(t("أدوية", "Medicines"), true, {})
                YpKitChip(t("مستحضرات", "Cosmetics"), false, {})
                YpKitChip(t("مكملات", "Supplements"), false, {})
            }

            Spacer(Modifier.height(YpDims.s5))
            YpKitSectionHeader(t("أدواتك", "Your tools"))
            Row(horizontalArrangement = Arrangement.spacedBy(YpDims.s3)) {
                YpKitCard(Modifier.weight(1f)) {
                    Column {
                        Text(t("الجرعات", "Doses"), style = YpType.BodyStrong, color = YpColor.Text)
                        Spacer(Modifier.height(YpDims.s1))
                        Text(t("لا توجد جرعات اليوم", "No doses today"), style = YpType.Caption, color = YpColor.TextMuted)
                    }
                }
                YpKitCard(Modifier.weight(1f)) {
                    Column {
                        Text(t("التفاعلات", "Interactions"), style = YpType.BodyStrong, color = YpColor.Text)
                        Spacer(Modifier.height(YpDims.s1))
                        Text(t("افحص دواءين", "Check two medicines"), style = YpType.Caption, color = YpColor.TextMuted)
                    }
                }
            }

            Spacer(Modifier.height(YpDims.s5))
            YpKitSectionHeader(t("بحثت عنه قريبًا", "Recently searched"))
            // No catalogue in this render: the kit's own empty state, not invented rows.
            YpKitState(
                state = KitState.Empty,
                title = t("لا يوجد بحث سابق", "Nothing searched yet"),
                body = t("ابحث عن دواء ليظهر هنا", "Search for a medicine and it appears here")
            )

            Spacer(Modifier.height(YpDims.s4))
            YpKitRow(
                title = t("حاسبة الجرعة", "Dose calculator"),
                subtitle = t("متوقفة حتى مراجعة قواعد الجرعات", "Paused until the dosing rules are reviewed"),
                enabled = false,
                trailing = { YpKitButton(t("قريبًا", "Soon"), {}, enabled = false) }
            )
            Spacer(Modifier.height(YpDims.s6))
        }
    }
}
