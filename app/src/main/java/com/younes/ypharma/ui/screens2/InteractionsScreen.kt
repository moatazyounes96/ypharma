package com.younes.ypharma.ui.screens2

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.ui.components.*
import com.younes.ypharma.ui.theme.*

/**
 * InteractionsScreen — Honest state:
 * Displays clear information that multi-drug interaction checker has no table in this database.
 */
@Composable
fun InteractionsScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {},
    onSelectTab: (String) -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                YpBackButton(onClick = onBack)
                Spacer(Modifier.width(YpSpace.S10))
                Column {
                    Text(
                        text = if (arabic) "التداخلات الدوائية" else "Drug Interactions Checker",
                        style = if (arabic) YpType.DrugName.ar().copy(color = Color.White)
                        else YpType.DrugName.copy(color = Color.White)
                    )
                    Spacer(Modifier.height(YpSpace.S2))
                    Text(
                        text = if (arabic) "فحص التفاعلات بين الأدوية المتعددة"
                        else "Multi-drug interaction analysis & severity checker",
                        style = if (arabic) YpType.Body.ar().copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                        else YpType.Body.copy(color = YpColor.TextOnNavyMuted, fontSize = 13.sp)
                    )
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YpSpace.ScreenPadding, vertical = YpSpace.S24)
        ) {
            YpHonestStateCard(
                title = if (arabic) "فحص التداخلات: لا يوجد مصدر بيانات حالياً" else "Drug Interactions: No Data Source Yet",
                message = if (arabic) "قاعدة بيانات هيئة الدواء المصرية المتاحة حالياً تتضمن تسجيلات المستحضرات والنشرات الرسمية فقط، ولا تشمل مصفوفة موثقة للتداخلات الدوائية. نعرض هذه الحالة بصدق بدلاً من عرض نتائج غير موثقة، وستُفعّل الميزة فور توفر مصدر موثوق."
                else "The current EDA cloud database holds official product registrations and monograph texts. An automated pair interaction matrix is not present in this database, and honest state is shown without fabricating clinical data.",
                arabic = arabic,
                icon = YpIcons.Interactions,
                isWarning = false
            )
        }

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
