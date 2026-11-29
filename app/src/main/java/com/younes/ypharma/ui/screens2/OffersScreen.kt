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
 * OffersScreen — Honest state:
 * Displays clear information that real-time pharmacy offers and store-level pricing have no source table in EDA database.
 */
@Composable
fun OffersScreen(
    arabic: Boolean = false,
    onSelectTab: (String) -> Unit = {}
) {
    Column(Modifier.fillMaxSize().background(YpColor.Bg)) {
        YpHeader {
            Text(
                text = if (arabic) "عروض الصيدليات والأسعار" else "Pharmacy Offers & Store Pricing",
                style = if (arabic) YpType.DrugName.ar().copy(color = Color.White)
                else YpType.DrugName.copy(color = Color.White)
            )
            Spacer(Modifier.height(YpSpace.S2))
            Text(
                text = if (arabic) "مقارنة الخصومات وأسعار الصيدليات"
                else "Pharmacy discounts and marketplace pricing",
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
                title = if (arabic) "عروض الصيدليات: لا يوجد مصدر بيانات" else "Pharmacy Offers: No Source Table Yet",
                message = if (arabic) "قاعدة البيانات الجديدة خاصة بتسجيلات هيئة الدواء المصرية الرسمية فقط، ولا تشتمل على جدول عروض الصيدليات التجارية أو الأسعار المتغيرة حسب المنافذ."
                else "The current EDA cloud database provides official government registration data. Dynamic pharmacy store offers and marketplace promotions have no source table in this database.",
                arabic = arabic,
                icon = YpIcons.PriceTag,
                isWarning = false
            )
        }

        YpBottomNav(activeId = "search", arabic = arabic, onSelect = onSelectTab)
    }
}
