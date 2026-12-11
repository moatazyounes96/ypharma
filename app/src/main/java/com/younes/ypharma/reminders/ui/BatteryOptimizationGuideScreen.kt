package com.younes.ypharma.reminders.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.younes.ypharma.R
import com.younes.ypharma.ui.theme.*

@Composable
fun BatteryOptimizationGuideScreen(
    arabic: Boolean = false,
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var isIgnoringBattery by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                powerManager.isIgnoringBatteryOptimizations(context.packageName)
            } else true
        )
    }
    // The user grants the exemption in the system dialog, which leaves this screen and comes back.
    // Read once in remember{} it stayed at the old answer, so the screen kept asking for a permission
    // the user had already given (review H-10). Re-read it on every resume.
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                isIgnoringBattery = powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(containerColor = Color.Transparent, 
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.material3.MaterialTheme.colorScheme.surface)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        com.younes.ypharma.ui.components.YpGlyph(if (arabic) com.younes.ypharma.ui.components.YpIcons.ArrowRight else com.younes.ypharma.ui.components.YpIcons.ArrowLeft, 20.dp, YpColor.Navy)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.title_battery_guide),
                        style = if (arabic) YpType.ScreenTitle.ar() else YpType.ScreenTitle,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = YpColor.Navy
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // STATUS HERO CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (arabic) "حالة تحسين البطارية" else "Battery Optimization Status",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = YpColor.Navy
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isIgnoringBattery) YpColor.MintTint else YpColor.DangerTint)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isIgnoringBattery) (if (arabic) "مستثنى (آمن)" else "Exempted (Safe)")
                                else (if (arabic) "مقيد (قد يتأخر التنبيه)" else "Restricted"),
                                color = if (isIgnoringBattery) YpColor.MintText else (if (com.younes.ypharma.ui.theme.LocalAppTheme.current.isDark) Color(0xFFF87171) else Color(0xFFDC2626)),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (arabic) "تقوم بعض أنظمة أندرويد بقتل التطبيقات في الخلفية لتوفير الطاقة، مما قد يؤخر تنبيهات مواعيد الجرعات. استثناء التطبيق يضمن انطلاق المنبه في الموعد بدقة."
                        else "Some Android skins kill background processes to save power, delaying life-critical dose alarms. Exempting the app ensures exact timely alarms.",
                        fontSize = 12.sp,
                        color = YpColor.TextMuted,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!isIgnoringBattery && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    } catch (_: Exception) {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            })
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = YpColor.Mint)
                        ) {
                            Text(
                                text = if (arabic) "طلب استثناء البطارية الآن" else "Request Exemption Now",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            // OEM SPECIFIC INSTRUCTIONS (Xiaomi, Huawei, Samsung, Oppo)
            Text(
                text = if (arabic) "إرشادات الشركات المصنعة" else "Manufacturer Instructions",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = YpColor.Navy
            )

            listOf(
                "Xiaomi / Redmi (MIUI)" to (if (arabic) "الإعدادات ← التطبيقات ← إدارة التطبيقات ← ypharma ← تفعيل (التشغيل التلقائي) وضبط موفر البطارية على (لا توجد قيود)."
                else "Settings → Apps → Manage Apps → ypharma → Enable AutoStart & set Battery Saver to 'No restrictions'."),
                "Samsung (OneUI)" to (if (arabic) "الإعدادات ← العناية بالجهاز ← البطارية ← حدود استخدام الخلفية ← إضافة ypharma إلى (تطبيقات لا يتم وضعها في وضع السكون)."
                else "Settings → Device Care → Battery → Background usage limits → Add ypharma to 'Never sleeping apps'."),
                "Huawei / Honor" to (if (arabic) "الإعدادات ← البطارية ← تشغيل التطبيقات ← إيقاف الإدارة التلقائية وتفعيل (التشغيل التلقائي، التشغيل الثانوي، والعمل في الخلفية)."
                else "Settings → Battery → App Launch → Turn off Manage automatically, enable Auto-launch, Secondary launch & Run in background."),
                "Oppo / Vivo / Realme" to (if (arabic) "الإعدادات ← إدارة التطبيقات ← ypharma ← تفعيل (السماح بالتشغيل التلقائي) وتعيين إدارة استهلاك الطاقة على (السماح بالعمل في الخلفية)."
                else "Settings → App Management → ypharma → Enable Allow Auto-startup & Allow background activity.")
            ).forEach { (brand, instruction) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(brand, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = YpColor.Navy)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(instruction, fontSize = 11.sp, color = YpColor.TextMuted, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}
