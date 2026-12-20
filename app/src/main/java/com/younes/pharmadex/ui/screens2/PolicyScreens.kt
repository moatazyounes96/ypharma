package com.younes.pharmadex.ui.screens2

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.pharmadex.ui.theme.PdColor
import androidx.compose.ui.graphics.Color

private fun sections(which: String, arabic: Boolean): Pair<String, List<Pair<String, String>>> = when (which) {
    "community" -> if (arabic) "معايير المجتمع" to listOf(
        "الاحترام أولاً" to "لا سباب ولا تجريح ولا استهداف لأي زميل. الخلاف المهني يُطرح بالدليل لا بالسخرية.",
        "لا معلومات شخصية" to "لا تنشر أرقام مرضى أو بياناتهم أو صوراً تكشف هويتهم. هذا مخالف للقانون وللمهنة.",
        "لا ترويج" to "لا إعلانات ولا ترويج لمنتجات أو عيادات أو أكواد خصم داخل المنشورات والتعليقات.",
        "الدقة المهنية" to "اذكر المصدر عند الاقتباس. ما تكتبه يقرأه زملاء ويبنون عليه قراراً.",
        "الإشراف" to "يحق للإدارة حجب أو حذف ما يخالف المعايير، وحظر الحساب المتكرر في المخالفة."
    ) else "Community standards" to listOf(
        "Respect first" to "No insults and no targeting. Professional disagreement is argued with evidence.",
        "No personal data" to "Never post patient numbers, records or identifying photos.",
        "No promotion" to "No ads, clinic promotion or discount codes in posts and comments.",
        "Professional accuracy" to "Cite your source. Colleagues read what you write and act on it.",
        "Moderation" to "The team may hide or remove content that breaks these rules and suspend repeat accounts."
    )
    "privacy" -> if (arabic) "الخصوصية" to listOf(
        "ما نحفظه" to "البريد الإلكتروني، الاسم، الدور المهني، وحالة التوثيق، وما تكتبه في المجتمع أو الرسائل الخاصة.",
        "تقارير الأخطاء" to "تُرسل تقارير تقنية تلقائية عند الانهيار: طراز الجهاز، إصدار أندرويد والتطبيق، الشاشة والوقت. لا تُرسل بيانات الحساب ولا نص البحث.",
        "من يرى بياناتك" to "لا يرى بريدك أحد من المستخدمين. ما تنشره في المجتمع عام، والرسائل الخاصة تصل لصاحبها فقط.",
        "حقوقك" to "يمكنك طلب حذف حسابك وبياناتك من الإدارة، ويُنفذ بعد التحقق من الملكية."
    ) else "Privacy" to listOf(
        "What we store" to "Your email, name, professional role, verification state, and what you write in the community or in private messages.",
        "Error reports" to "Automatic crash reports include device model, Android/app version, screen and time. Account data and search text are not sent.",
        "Who sees your data" to "No user sees your email. Community posts are public; private messages reach only their recipient.",
        "Your rights" to "You can ask the team to delete your account and data; it is done after ownership is verified."
    )
    else -> if (arabic) "إخلاء المسؤولية" to listOf(
        "المحتوى مستخرج آلياً" to "بيانات الأدوية والجرعات والبدائل والتفاعلات تُجمع وتُستخرج آلياً من مصادر مرجعية، وقد تحتوي على أخطاء أو نقص أو معلومات قديمة.",
        "ليس بديلاً عن النشرة" to "هذا التطبيق أداة مساعدة وليس مرجعاً نهائياً. راجع النشرة الرسمية للدواء أو الصيدلي المسؤول قبل أي قرار سريري.",
        "لا نصيحة طبية" to "ما يُعرض لا يُعد استشارة طبية أو وصفة، والمسؤولية النهائية على الممارس المرخّص.",
        "أبلغنا بالخطأ" to "إن وجدت معلومة خاطئة أبلغ عنها من داخل التطبيق ليتم تصحيحها."
    ) else "Disclaimer" to listOf(
        "Automatically extracted" to "Drug data, doses, alternatives and interactions are collected and extracted automatically from reference sources and may contain errors, gaps or outdated information.",
        "Not a substitute for the leaflet" to "This app is an aid, not the final reference. Check the official leaflet or a responsible pharmacist before any clinical decision.",
        "No medical advice" to "Nothing shown here is a medical consultation or prescription; final responsibility rests with the licensed practitioner.",
        "Report mistakes" to "If you find something wrong, report it in the app so it can be corrected."
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PolicyScreen(which: String, arabic: Boolean = false, onBack: () -> Unit = {}) {
    val (title, body) = sections(which, arabic)
    Scaffold(containerColor = Color.Transparent, topBar = {
        TopAppBar(
            title = { Text(title, fontWeight = FontWeight.Bold, color = ddTokens().textPrimary) },
            navigationIcon = { TextButton(onClick = onBack) { Text(if (arabic) "رجوع" else "Back", color = ddTokens().textPrimary) } },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )
    }) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp)
        ) {
            body.forEach { (h, t) ->
                Text(h, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = ddTokens().textPrimary)
                Text(t, fontSize = 13.sp, color = PdColor.TextMuted, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
            }
        }
    }
}
