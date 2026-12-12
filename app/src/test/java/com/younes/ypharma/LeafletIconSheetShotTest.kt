package com.younes.ypharma

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.younes.ypharma.ui.components.YpIcon
import com.younes.ypharma.ui.components.YpIcons
import com.younes.ypharma.ui.theme.AppThemeState
import com.younes.ypharma.ui.theme.ThemeMode
import com.younes.ypharma.ui.theme.YpharmaTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The thirteen leaflet marks, drawn as a proposal sheet: the icon, the Arabic section it belongs to,
 * its Lucide name and its colour, once on the light canvas and once on the dark one. Nothing in the app
 * reads this yet; the sheet exists so the icons and colours can be approved before any screen changes.
 */
private data class SheetRow(
    val ar: String,
    val lucide: String,
    val icon: ImageVector,
    val light: Long,
    val darkHex: Long,
)

private val sheetRows = listOf(
    SheetRow("التركيب والتركيز", "flask-conical", YpIcons.FlaskConical, 0xFF4F46E5, 0xFF8B85F0),
    SheetRow("دواعي الاستعمال", "stethoscope", YpIcons.Stethoscope, 0xFF1F9A66, 0xFF45C08D),
    SheetRow("الجرعة وطريقة الاستعمال", "pill", YpIcons.PillDose, 0xFF2563EB, 0xFF6BA6F8),
    SheetRow("موانع الاستعمال", "ban", YpIcons.Ban, 0xFFDC2626, 0xFFF0736F),
    SheetRow("التحذيرات والاحتياطات", "triangle-alert", YpIcons.TriangleAlert, 0xFFF59E0B, 0xFFF7B84E),
    SheetRow("الآثار الجانبية", "heart-pulse", YpIcons.HeartPulse, 0xFFEA580C, 0xFFF58B4E),
    SheetRow("التداخلات الدوائية", "git-compare", YpIcons.GitCompare, 0xFF0D9488, 0xFF45C7BC),
    SheetRow("الحمل والرضاعة", "baby", YpIcons.Baby, 0xFFDB2777, 0xFFEE6FA6),
    SheetRow("الجرعة الزائدة وعلاجها", "siren", YpIcons.Siren, 0xFF9F1239, 0xFFD8506F),
    SheetRow("الحفظ ومدة الصلاحية", "thermometer-snowflake", YpIcons.ThermometerSnowflake, 0xFF65A30D, 0xFFA3CE4B),
    SheetRow("القيادة واستخدام الآلات", "car", YpIcons.Car, 0xFF475569, 0xFF93A2B5),
    SheetRow("الخواص الدوائية والفارماكولوجية", "microscope", YpIcons.Microscope, 0xFFC026D3, 0xFFDC74E6),
    SheetRow("التصنيف التشريحي العلاجي (ATC)", "layers", YpIcons.Layers, 0xFFA16207, 0xFFCFA03A),
)

@Composable
private fun IconSheet(dark: Boolean) {
    val canvas = if (dark) Color(0xFF09090B) else Color(0xFFF2F5FA)
    val panel = if (dark) Color(0xFF18181B) else Color(0xFFFFFFFF)
    val edge = if (dark) Color(0x26FFFFFF) else Color(0xFFE2E8F0)
    val ink = if (dark) Color(0xFFFFFFFF) else Color(0xFF0F172A)
    val muted = if (dark) Color(0xFFA1A1AA) else Color(0xFF64748B)
    Column(
        Modifier.fillMaxSize().background(canvas).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            if (dark) "أيقونات النشرة الدوائية — الثيم الداكن" else "أيقونات النشرة الدوائية — الثيم الفاتح",
            color = ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold,
        )
        Text(
            if (dark) "ألوان مرفوعة للقراءة على الأسود، مشتقة من نفس الـ hex"
            else "نفس الـ hex الذي بعته، بلا تغيير",
            color = muted, fontSize = 10.sp, fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(4.dp))
        sheetRows.forEach { row ->
            val color = Color(if (dark) row.darkHex else row.light)
            val hex = String.format("#%06X", (if (dark) row.darkHex else row.light).and(0xFFFFFF))
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(panel)
                    .border(1.dp, edge, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(62.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(color.copy(alpha = 0.13f))
                        .border(1.dp, color.copy(alpha = 0.38f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    YpIcon(row.icon, null, color, size = 42.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.ar, color = ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    Text(row.lucide, color = muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.width(8.dp))
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
                ) {
                    Text(hex, color = color, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "ar-ldrtl-w390dp-h2300dp-port-mdpi-keyshidden-nonav")
class LeafletIconSheetShotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @After fun reset() { AppThemeState.mode = ThemeMode.LIGHT }

    private fun shot(name: String, dark: Boolean) {
        AppThemeState.mode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT
        rule.setShotContent { YpharmaTheme { IconSheet(dark = dark) } }
        rule.settleForShot()
        rule.captureShotFrame("li-$name.png")
    }

    @Test fun sheetLight() = shot("icons-light-ar", dark = false)
    @Test fun sheetDark() = shot("icons-dark-ar", dark = true)
}
