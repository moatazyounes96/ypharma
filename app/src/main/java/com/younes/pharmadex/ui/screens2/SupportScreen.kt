package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.PdColor
import androidx.compose.ui.graphics.Color

/**
 * Support page: what the app is, why support matters, and the public support channels.
 * No payment icons and no in-app money handling - every link opens the platform itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(arabic: Boolean = false, onBack: () -> Unit = {}) {
    val uri = LocalUriHandler.current
    Scaffold(containerColor = Color.Transparent, topBar = {
        TopAppBar(
            title = { Text(if (arabic) "دعم التطبيق" else "Support the app", fontWeight = FontWeight.Bold, color = ddTokens().textPrimary) },
            navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = ddTokens().textPrimary) } },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )
    }) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgCard)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (arabic) "عن التطبيق" else "About the app", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ddTokens().textPrimary)
                    Text(
                        if (arabic) "pharmadex دليل أدوية للصيادلة والأطباء في مصر: بطاقات الأدوية، البدائل، الجرعات، والتفاعلات، ومجتمع مهني للنقاش وتبادل الخبرة. المحتوى مستخرج آلياً من مصادر مرجعية وقد يحتوي على أخطاء، فراجع دائماً النشرة الرسمية للدواء قبل القرار السريري."
                        else "pharmadex is a medicine reference for pharmacists and doctors in Egypt: drug cards, alternatives, doses and interactions, plus a professional community for discussion. The content is extracted automatically from reference sources and may contain errors, so always check the official leaflet before a clinical decision.",
                        fontSize = 13.sp, color = PdColor.TextMuted
                    )
                }
            }
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgCard)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (arabic) "لماذا الدعم" else "Why support", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ddTokens().textPrimary)
                    Text(
                        if (arabic) "التطبيق مجاني بالكامل. الدعم يساهم في بناء البنية التحتية: الخوادم وقواعد البيانات والتحديث المستمر للدليل، ويحافظ على بقائه مجانياً لكل صيدلي."
                        else "The app is free. Support helps build the infrastructure: servers, databases and the constant refresh of the catalogue, and keeps it free for every pharmacist.",
                        fontSize = 13.sp, color = PdColor.TextMuted
                    )
                }
            }
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = com.younes.pharmadex.ui.theme.LocalAppTheme.current.bgCard)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (arabic) "قنوات الدعم" else "Support channels", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = ddTokens().textPrimary)
                    OutlinedButton(onClick = { runCatching { uri.openUri("https://ipn.eg/S/moatazyounes96/instapay/8MONrB") } }, modifier = Modifier.fillMaxWidth()) {
                        Text("InstaPay", color = ddTokens().textPrimary, fontSize = 13.sp)
                    }
                    Text(
                        if (arabic) "اللينك يفتح صفحة إنستاباي الخاصة بنا في المتصفح، ولا يتم أي دفع داخل التطبيق."
                        else "The link opens our InstaPay page in the browser; nothing is paid inside the app.",
                        fontSize = 11.sp, color = PdColor.TextMuted
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
