package com.younes.ypharma.ui.screens2

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.younes.ypharma.R

/** One medicinal plant shown on the splash screen and behind sign-in / register. */
data class SplashPlant(
    @DrawableRes val bg: Int,
    val titleEn: String, val bodyEn: String,
    val titleAr: String, val bodyAr: String
)

object SplashPlants {
    val all = listOf(
        SplashPlant(R.drawable.splash_bg_chamomile,
            "Chamomile — a medicinal plant", "Used for centuries to soothe the stomach,\nimprove sleep and ease stress.",
            "البابونج — نبات طبي", "يُستخدم منذ قرون لتهدئة المعدة\nوتحسين النوم وتخفيف التوتر."),
        SplashPlant(R.drawable.splash_bg_mint,
            "Mint — a cooling herb", "Traditionally used to ease indigestion\nand freshen the breath.",
            "النعناع — عشب منعش", "يُستخدم تقليديًا لتخفيف عسر الهضم\nوإنعاش النَّفَس."),
        SplashPlant(R.drawable.splash_bg_lavender,
            "Lavender — a calming herb", "Used to ease tension, support sleep\nand soothe the mind.",
            "الخزامى — عشب مهدّئ", "يُستخدم لتخفيف التوتر ودعم النوم\nوتهدئة الذهن."),
        SplashPlant(R.drawable.splash_bg_aloe_vera,
            "Aloe vera — a soothing plant", "Its gel is used to soothe sunburn\nand calm irritated skin.",
            "الألوفيرا — نبات مهدّئ", "يُستخدم جِلُّها لتهدئة حروق الشمس\nوالبشرة المتهيجة."),
        SplashPlant(R.drawable.splash_bg_rosemary,
            "Rosemary — a warming herb", "Traditionally used to support\ndigestion and memory.",
            "إكليل الجبل — عشب دافئ", "يُستخدم تقليديًا لدعم الهضم\nوالذاكرة."),
        SplashPlant(R.drawable.splash_bg_ginger,
            "Ginger — a warming root", "Used to ease nausea\nand an upset stomach.",
            "الزنجبيل — جذر دافئ", "يُستخدم لتخفيف الغثيان\nواضطراب المعدة."),
        SplashPlant(R.drawable.splash_bg_eucalyptus,
            "Eucalyptus — a refreshing leaf", "Its oil is used to ease congestion\nand open the airways.",
            "الأوكالبتوس — ورق منعش", "يُستخدم زيته لتخفيف احتقان الأنف\nوفتح مجرى التنفس."),
        SplashPlant(R.drawable.splash_bg_sage,
            "Sage — a soothing herb", "Used for sore throats\nand mild digestive discomfort.",
            "المريمية — عشب مهدّئ", "تُستخدم لتهدئة التهاب الحلق\nوعسر الهضم الخفيف."),
        SplashPlant(R.drawable.splash_bg_thyme,
            "Thyme — a cough-soothing herb", "Traditionally used to ease\ncoughs and sore throats.",
            "الزعتر — عشب للسعال", "يُستخدم تقليديًا لتخفيف\nالسعال والتهاب الحلق."),
        SplashPlant(R.drawable.splash_bg_calendula,
            "Calendula — a skin-care flower", "Used in creams to soothe\ndry and irritated skin.",
            "كالنديولا — زهرة للبشرة", "تدخل في الكريمات لتهدئة\nالبشرة الجافة والمتهيجة."),
    )

    /** Index shown this launch. Set once per app start by [pick]; the sign-in screens reuse it. */
    @Volatile var current: Int = 0

    /** Rotates to the next plant on every app launch. */
    fun pick(ctx: Context) {
        val p = ctx.getSharedPreferences("yp_splash", Context.MODE_PRIVATE)
        val next = (p.getInt("idx", -1) + 1).mod(all.size)
        p.edit().putInt("idx", next).apply()
        current = next
    }
}

/** Full-bleed plant photo (cropped to fill). */
@Composable
fun PlantPhoto(plant: SplashPlant, modifier: Modifier = Modifier.fillMaxSize()) {
    Image(
        painter = painterResource(plant.bg),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Crop
    )
}
