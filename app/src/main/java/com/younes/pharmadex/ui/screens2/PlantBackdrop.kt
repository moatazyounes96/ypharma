package com.younes.pharmadex.ui.screens2

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.younes.pharmadex.R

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
        SplashPlant(R.drawable.splash_bg_anise,
            "Anise — a sweet seed", "Traditionally used to ease bloating\nand soothe the stomach.",
            "اليانسون — بذرة حلوة", "يُستخدم تقليديًا لتخفيف الانتفاخ\nوتهدئة المعدة."),
        SplashPlant(R.drawable.splash_bg_arnica,
            "Arnica — a mountain flower", "Used in gels and creams for\nbruises and sore muscles.",
            "الأرنيكا — زهرة جبلية", "تدخل في الجل والكريمات لعلاج\nالكدمات وآلام العضلات."),
        SplashPlant(R.drawable.splash_bg_ashwagandha,
            "Ashwagandha — an adaptogen root", "Traditionally used to help the body\ncope with stress and tiredness.",
            "الأشواغاندا — جذر مقاوم للإجهاد", "يُستخدم تقليديًا لمساعدة الجسم\nعلى تحمل التوتر والتعب."),
        SplashPlant(R.drawable.splash_bg_basil,
            "Basil — a fragrant herb", "Traditionally used to ease\nan upset stomach.",
            "الريحان — عشب عطري", "يُستخدم تقليديًا لتخفيف\nاضطراب المعدة."),
        SplashPlant(R.drawable.splash_bg_bay_leaf,
            "Bay leaf — an aromatic leaf", "Traditionally used to support\ndigestion.",
            "ورق الغار — ورق عطري", "يُستخدم تقليديًا لدعم\nالهضم."),
        SplashPlant(R.drawable.splash_bg_black_seed,
            "Black seed — a traditional seed", "Used for centuries in folk medicine\nand for general wellness.",
            "حبة البركة — بذرة تقليدية", "تُستخدم منذ قرون في الطب الشعبي\nولدعم العافية العامة."),
        SplashPlant(R.drawable.splash_bg_burdock,
            "Burdock — a cleansing root", "Traditionally used to support\nthe skin and digestion.",
            "الأرقطيون — جذر منقٍّ", "يُستخدم تقليديًا لدعم\nالبشرة والهضم."),
        SplashPlant(R.drawable.splash_bg_cardamom,
            "Cardamom — a warming spice", "Traditionally used to ease\nindigestion and freshen the breath.",
            "الهيل — توابل دافئة", "يُستخدم تقليديًا لتخفيف\nعسر الهضم وإنعاش النَّفَس."),
        SplashPlant(R.drawable.splash_bg_cinnamon,
            "Cinnamon — a warming bark", "Traditionally used to ease\nnausea and digestive upset.",
            "القرفة — لحاء دافئ", "تُستخدم تقليديًا لتخفيف\nالغثيان واضطراب الهضم."),
        SplashPlant(R.drawable.splash_bg_clove,
            "Clove — a spice bud", "Its oil is traditionally used\nfor toothache and sore gums.",
            "القرنفل — برعم عطري", "يُستخدم زيته تقليديًا لتخفيف\nألم الأسنان واللثة."),
        SplashPlant(R.drawable.splash_bg_comfrey,
            "Comfrey — a healing leaf", "Used in external creams\nfor sore joints and bruises.",
            "الكونفري — ورق للشفاء", "يدخل في الكريمات الخارجية\nلآلام المفاصل والكدمات."),
        SplashPlant(R.drawable.splash_bg_coriander,
            "Coriander — a fragrant seed", "Traditionally used to ease\nbloating and digestive upset.",
            "الكزبرة — بذرة عطرية", "تُستخدم تقليديًا لتخفيف\nالانتفاخ واضطراب الهضم."),
        SplashPlant(R.drawable.splash_bg_cumin,
            "Cumin — a digestive spice", "Traditionally used to support\ndigestion and ease gas.",
            "الكمون — توابل للهضم", "يُستخدم تقليديًا لدعم\nالهضم وتخفيف الغازات."),
        SplashPlant(R.drawable.splash_bg_dandelion,
            "Dandelion — a bitter herb", "Traditionally used to support\nthe liver and digestion.",
            "الهندباء البرية — عشب مرّ", "تُستخدم تقليديًا لدعم\nالكبد والهضم."),
        SplashPlant(R.drawable.splash_bg_echinacea,
            "Echinacea — a coneflower", "Traditionally used to support\nthe body during colds.",
            "القنفذية — زهرة مخروطية", "تُستخدم تقليديًا لدعم الجسم\nأثناء نزلات البرد."),
        SplashPlant(R.drawable.splash_bg_elderflower,
            "Elderflower — a soothing blossom", "Traditionally used as a tea\nfor colds and sore throats.",
            "زهر البيلسان — زهرة مهدّئة", "يُستخدم تقليديًا كشاي لنزلات البرد\nوالتهاب الحلق."),
        SplashPlant(R.drawable.splash_bg_fennel,
            "Fennel — a digestive seed", "Traditionally used to ease\nbloating and colic.",
            "الشمر — بذرة للهضم", "يُستخدم تقليديًا لتخفيف\nالانتفاخ والمغص."),
        SplashPlant(R.drawable.splash_bg_fenugreek,
            "Fenugreek — a traditional seed", "Traditionally used to support\ndigestion and appetite.",
            "الحلبة — بذرة تقليدية", "تُستخدم تقليديًا لدعم\nالهضم والشهية."),
        SplashPlant(R.drawable.splash_bg_ginseng,
            "Ginseng — an energising root", "Traditionally used to ease\ntiredness and support focus.",
            "الجنسنج — جذر منشّط", "يُستخدم تقليديًا لتخفيف\nالإرهاق ودعم التركيز."),
        SplashPlant(R.drawable.splash_bg_green_tea,
            "Green tea — a gentle leaf", "A leaf rich in antioxidants,\nenjoyed for centuries as a daily tea.",
            "الشاي الأخضر — ورق لطيف", "ورق غني بمضادات الأكسدة،\nيُشرب منذ قرون كمشروب يومي."),
        SplashPlant(R.drawable.splash_bg_hibiscus,
            "Hibiscus — a tart flower", "Enjoyed as a tea and traditionally\nused to support blood pressure.",
            "الكركديه — زهرة منعشة", "يُشرب كشاي ويُستخدم تقليديًا\nلدعم ضغط الدم."),
        SplashPlant(R.drawable.splash_bg_jasmine,
            "Jasmine — a calming flower", "Its scent is traditionally used\nto soothe the mind and ease tension.",
            "الياسمين — زهرة مهدّئة", "يُستخدم عطره تقليديًا\nلتهدئة الذهن وتخفيف التوتر."),
        SplashPlant(R.drawable.splash_bg_lemon_balm,
            "Lemon balm — a calming herb", "Traditionally used to ease\nstress and support sleep.",
            "بلسم الليمون — عشب مهدّئ", "يُستخدم تقليديًا لتخفيف\nالتوتر ودعم النوم."),
        SplashPlant(R.drawable.splash_bg_lemongrass,
            "Lemongrass — a citrus grass", "Traditionally used as a tea\nto ease an upset stomach.",
            "عشبة الليمون — عشب حمضي", "تُستخدم تقليديًا كشاي\nلتهدئة المعدة."),
        SplashPlant(R.drawable.splash_bg_licorice,
            "Licorice — a sweet root", "Traditionally used to soothe\nthe throat and the stomach.",
            "العرقسوس — جذر حلو", "يُستخدم تقليديًا لتهدئة\nالحلق والمعدة."),
        SplashPlant(R.drawable.splash_bg_marjoram,
            "Marjoram — a gentle herb", "Traditionally used to ease\ndigestion and calm the nerves.",
            "البردقوش — عشب لطيف", "يُستخدم تقليديًا لتسهيل\nالهضم وتهدئة الأعصاب."),
        SplashPlant(R.drawable.splash_bg_milk_thistle,
            "Milk thistle — a liver herb", "Traditionally used to support\nthe liver.",
            "الشوك المريمي — عشب للكبد", "يُستخدم تقليديًا لدعم\nالكبد."),
        SplashPlant(R.drawable.splash_bg_moringa,
            "Moringa — a nutritious leaf", "A leaf rich in vitamins and minerals,\nused as a daily supplement.",
            "المورينجا — ورق مغذٍّ", "ورق غني بالفيتامينات والمعادن،\nيُستخدم كمكمّل يومي."),
        SplashPlant(R.drawable.splash_bg_neem,
            "Neem — a cleansing leaf", "Traditionally used in skin care\nand for oral hygiene.",
            "النيم — ورق منقٍّ", "يُستخدم تقليديًا للعناية\nبالبشرة ونظافة الفم."),
        SplashPlant(R.drawable.splash_bg_nettle,
            "Nettle — a nourishing herb", "Traditionally used to support\njoints and ease seasonal allergies.",
            "القرّاص — عشب مغذٍّ", "يُستخدم تقليديًا لدعم المفاصل\nوتخفيف الحساسية الموسمية."),
        SplashPlant(R.drawable.splash_bg_olive_leaf,
            "Olive leaf — a Mediterranean leaf", "Traditionally used as a tea\nto support general wellness.",
            "ورق الزيتون — ورق من المتوسط", "يُستخدم تقليديًا كشاي\nلدعم العافية العامة."),
        SplashPlant(R.drawable.splash_bg_orange_blossom,
            "Orange blossom — a fragrant flower", "Traditionally used to calm the nerves\nand help with sleep.",
            "زهر النارنج — زهرة عطرية", "يُستخدم تقليديًا لتهدئة الأعصاب\nوالمساعدة على النوم."),
        SplashPlant(R.drawable.splash_bg_passionflower,
            "Passionflower — a calming flower", "Traditionally used to ease\nrestlessness and support sleep.",
            "زهرة الآلام — زهرة مهدّئة", "تُستخدم تقليديًا لتخفيف\nالقلق ودعم النوم."),
        SplashPlant(R.drawable.splash_bg_rosehip,
            "Rosehip — a vitamin C fruit", "Rich in vitamin C, used in teas\nand skin-care oils.",
            "ثمر الورد البري — ثمرة غنية بفيتامين ج", "غني بفيتامين ج، ويُستخدم في الشاي\nوزيوت العناية بالبشرة."),
        SplashPlant(R.drawable.splash_bg_tea_tree,
            "Tea tree — a purifying oil", "Its oil is used on the skin\nfor blemishes and minor irritation.",
            "شجرة الشاي — زيت منقٍّ", "يُستخدم زيتها على البشرة\nللشوائب والتهيج الخفيف."),
        SplashPlant(R.drawable.splash_bg_tulsi,
            "Tulsi — a holy basil", "Traditionally used to support\nthe body during stress and colds.",
            "التولسي — ريحان مقدس", "يُستخدم تقليديًا لدعم الجسم\nأثناء التوتر ونزلات البرد."),
        SplashPlant(R.drawable.splash_bg_turmeric,
            "Turmeric — a golden root", "Traditionally used to support\njoints and digestion.",
            "الكركم — جذر ذهبي", "يُستخدم تقليديًا لدعم\nالمفاصل والهضم."),
        SplashPlant(R.drawable.splash_bg_valerian,
            "Valerian — a sleep herb", "Traditionally used to ease\nrestlessness and help with sleep.",
            "الناردين — عشب للنوم", "يُستخدم تقليديًا لتخفيف\nالقلق والمساعدة على النوم."),
        SplashPlant(R.drawable.splash_bg_witch_hazel,
            "Witch hazel — a skin-toning shrub", "Used as a toner to soothe\nirritated and oily skin.",
            "الهاماميليس — شجيرة للبشرة", "يُستخدم كتونر لتهدئة\nالبشرة المتهيجة والدهنية."),
        SplashPlant(R.drawable.splash_bg_yarrow,
            "Yarrow — a wound herb", "Traditionally used on the skin\nand for mild digestive upset.",
            "الألفية — عشب للجروح", "يُستخدم تقليديًا على البشرة\nولاضطراب الهضم الخفيف."),
    )

    /** Index shown this launch. Set once per app start by [pick]; the sign-in screens reuse it. */
    @Volatile var current: Int = 0

    /** Rotates to the next plant on every app launch. */
    fun pick(ctx: Context) {
        val p = ctx.getSharedPreferences("pd_splash", Context.MODE_PRIVATE)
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
