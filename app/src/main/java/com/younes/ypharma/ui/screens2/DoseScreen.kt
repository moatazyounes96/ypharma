package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/**
 * 06 Dose Calculator — Honest state screen:
 * Displays clear information that this feature currently has no data source in the cloud database.
 */
@Composable
fun DoseScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Text(
                text = if (arabic) "حاسبة الجرعات الطبية" else "Dose Calculator",
                style = if (arabic) YpType.DrugName.ar().copy(color = Color.White)
                else YpType.DrugName.copy(color = Color.White)
            )
            Spacer(Modifier.height(YpSpace.S2))
            Text(
                text = if (arabic) "حساب الجرعات للأطفال والبالغين بناءً على الوزن والعمر"
                else "Weight and age-based pediatric and adult dosing",
                style = if (arabic) YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                else YpType.Body.copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
            )
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding, vertical = YpSpace.S24)
        ) {
            YpHonestStateCard(
                title = if (arabic) "حاسبة الجرعات قيد التجهيز" else "Dose Calculator: No Cloud Source Yet",
                message = if (arabic) "قاعدة بيانات هيئة الدواء المصرية المتاحة حالياً تتضمن تسجيلات المستحضرات والنشرات الرسمية فقط، ولا تشمل جداول حساب الجرعات. سيتم تفعيل هذه الميزة فور توفر بيانات الجرعات الموثقة."
                else "The current EDA cloud database project provides registered drug monographs and search projections. Pharmacokinetic dosing tables are not yet available in this database schema.",
                arabic = arabic,
                icon = YpIcons.Calculator,
                isWarning = false
            )
        }

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
