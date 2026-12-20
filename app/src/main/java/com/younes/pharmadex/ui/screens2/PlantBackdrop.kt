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

/**
 * One medicinal plant: its background photo and everything the intro screens say about it.
 * The catalogue is the 44-plant sheet the owner sent with the backgrounds (main, 19 Dec 2026).
 */
data class SplashPlant(
    @DrawableRes val bg: Int,
    /** Botanical (Latin) name, always drawn LTR. */
    val latin: String,
    val catEn: String, val catAr: String,
    val titleEn: String, val bodyEn: String,
    val titleAr: String, val bodyAr: String,
)

object SplashPlants {
    val all = listOf(
        SplashPlant(
            bg = R.drawable.intro_mint,
            latin = "Mentha piperita",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Peppermint", bodyEn = "Soothes the stomach and freshens the breath.",
            titleAr = "النعناع الفلفلي", bodyAr = "يريح المعدة وينعش النفس.",
        ),
        SplashPlant(
            bg = R.drawable.intro_chamomile,
            latin = "Matricaria chamomilla",
            catEn = "Soothing herb", catAr = "نبات مهدئ",
            titleEn = "Chamomile", bodyEn = "Helps you relax and calms the stomach.",
            titleAr = "البابونج", bodyAr = "يساعد على الاسترخاء ويهدئ المعدة.",
        ),
        SplashPlant(
            bg = R.drawable.intro_rosemary,
            latin = "Salvia rosmarinus",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Rosemary", bodyEn = "Supports focus and stimulates circulation.",
            titleAr = "إكليل الجبل", bodyAr = "يدعم التركيز وينشط الدورة الدموية.",
        ),
        SplashPlant(
            bg = R.drawable.intro_lavender,
            latin = "Lavandula angustifolia",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Lavender", bodyEn = "Helps you relax and improves sleep quality.",
            titleAr = "اللافندر", bodyAr = "يساعد على الاسترخاء ويحسن جودة النوم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_aloe_vera,
            latin = "Aloe vera",
            catEn = "Skin herb", catAr = "نبات جلدي",
            titleEn = "Aloe vera", bodyEn = "Soothes and moisturises the skin.",
            titleAr = "الصبار", bodyAr = "يهدئ الجلد ويرطبه.",
        ),
        SplashPlant(
            bg = R.drawable.intro_sage,
            latin = "Salvia officinalis",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Sage", bodyEn = "Supports digestion and mouth and throat health.",
            titleAr = "المريمية", bodyAr = "يدعم الهضم وصحة الفم والحلق.",
        ),
        SplashPlant(
            bg = R.drawable.intro_thyme,
            latin = "Thymus vulgaris",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Thyme", bodyEn = "Supports the respiratory system.",
            titleAr = "الزعتر", bodyAr = "يدعم صحة الجهاز التنفسي.",
        ),
        SplashPlant(
            bg = R.drawable.intro_basil,
            latin = "Ocimum basilicum",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Basil", bodyEn = "Supports digestion and eases tension.",
            titleAr = "الريحان", bodyAr = "يدعم الهضم ويخفف التوتر.",
        ),
        SplashPlant(
            bg = R.drawable.intro_eucalyptus,
            latin = "Eucalyptus globulus",
            catEn = "Respiratory herb", catAr = "نبات تنفسي",
            titleEn = "Eucalyptus", bodyEn = "Supports breathing and clears the airways.",
            titleAr = "الأوكالبتوس", bodyAr = "يدعم التنفس وينعش الشعب الهوائية.",
        ),
        SplashPlant(
            bg = R.drawable.intro_ginger,
            latin = "Zingiber officinale",
            catEn = "Medicinal root", catAr = "جذر طبي",
            titleEn = "Ginger", bodyEn = "Soothes the stomach and eases nausea.",
            titleAr = "الزنجبيل", bodyAr = "يريح المعدة ويخفف الغثيان.",
        ),
        SplashPlant(
            bg = R.drawable.intro_turmeric,
            latin = "Curcuma longa",
            catEn = "Medicinal root", catAr = "جذر طبي",
            titleEn = "Turmeric", bodyEn = "Supports joint and liver health.",
            titleAr = "الكركم", bodyAr = "يدعم صحة المفاصل والكبد.",
        ),
        SplashPlant(
            bg = R.drawable.intro_hibiscus,
            latin = "Hibiscus sabdariffa",
            catEn = "Medicinal flower", catAr = "زهرة طبية",
            titleEn = "Hibiscus", bodyEn = "Supports heart health and blood pressure.",
            titleAr = "الكركديه", bodyAr = "يدعم صحة القلب وضغط الدم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_fennel,
            latin = "Foeniculum vulgare",
            catEn = "Aromatic seed", catAr = "بذور عطرية",
            titleEn = "Fennel", bodyEn = "Soothes the stomach and eases bloating.",
            titleAr = "الشمر", bodyAr = "يريح المعدة ويخفف الانتفاخ.",
        ),
        SplashPlant(
            bg = R.drawable.intro_anise,
            latin = "Pimpinella anisum",
            catEn = "Aromatic seed", catAr = "بذور عطرية",
            titleEn = "Anise", bodyEn = "Calms the stomach and supports breathing.",
            titleAr = "اليانسون", bodyAr = "يهدئ المعدة ويدعم التنفس.",
        ),
        SplashPlant(
            bg = R.drawable.intro_coriander,
            latin = "Coriandrum sativum",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Coriander", bodyEn = "Supports digestion and refreshes the body.",
            titleAr = "الكزبرة", bodyAr = "يدعم الهضم وينعش الجسم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_parsley,
            latin = "Petroselinum crispum",
            catEn = "Culinary herb", catAr = "نبات غذائي",
            titleEn = "Parsley", bodyEn = "Supports kidney health and fluid balance.",
            titleAr = "البقدونس", bodyAr = "يدعم صحة الكلى وتوازن السوائل.",
        ),
        SplashPlant(
            bg = R.drawable.intro_nettle,
            latin = "Urtica dioica",
            catEn = "Medicinal herb", catAr = "نبات طبي",
            titleEn = "Nettle", bodyEn = "Supports joint and urinary tract health.",
            titleAr = "القراص", bodyAr = "يدعم صحة المفاصل والمسالك البولية.",
        ),
        SplashPlant(
            bg = R.drawable.intro_dandelion,
            latin = "Taraxacum officinale",
            catEn = "Medicinal herb", catAr = "نبات طبي",
            titleEn = "Dandelion", bodyEn = "Supports liver health and digestion.",
            titleAr = "الهندباء", bodyAr = "يدعم صحة الكبد والهضم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_calendula,
            latin = "Calendula officinalis",
            catEn = "Medicinal flower", catAr = "زهرة طبية",
            titleEn = "Calendula", bodyEn = "Soothes the skin and supports healing.",
            titleAr = "الآذريون", bodyAr = "يهدئ الجلد ويدعم التئامه.",
        ),
        SplashPlant(
            bg = R.drawable.intro_echinacea,
            latin = "Echinacea purpurea",
            catEn = "Medicinal flower", catAr = "زهرة طبية",
            titleEn = "Echinacea", bodyEn = "Supports the immune system.",
            titleAr = "الإخناسيا", bodyAr = "يدعم الجهاز المناعي.",
        ),
        SplashPlant(
            bg = R.drawable.intro_ginseng,
            latin = "Panax ginseng",
            catEn = "Medicinal root", catAr = "جذر طبي",
            titleEn = "Ginseng", bodyEn = "Supports energy and focus.",
            titleAr = "الجنسنج", bodyAr = "يدعم الطاقة والتركيز.",
        ),
        SplashPlant(
            bg = R.drawable.intro_ashwagandha,
            latin = "Withania somnifera",
            catEn = "Medicinal root", catAr = "جذر طبي",
            titleEn = "Ashwagandha", bodyEn = "Supports balance and eases stress.",
            titleAr = "الأشواغاندا", bodyAr = "يدعم التوازن ويخفف التوتر.",
        ),
        SplashPlant(
            bg = R.drawable.intro_licorice,
            latin = "Glycyrrhiza glabra",
            catEn = "Medicinal root", catAr = "جذر طبي",
            titleEn = "Licorice", bodyEn = "Soothes the throat and the stomach.",
            titleAr = "العرقسوس", bodyAr = "يهدئ الحلق والمعدة.",
        ),
        SplashPlant(
            bg = R.drawable.intro_senna,
            latin = "Senna alexandrina",
            catEn = "Medicinal herb", catAr = "نبات طبي",
            titleEn = "Senna", bodyEn = "Supports bowel movement.",
            titleAr = "السنا", bodyAr = "يدعم حركة الأمعاء.",
        ),
        SplashPlant(
            bg = R.drawable.intro_olive,
            latin = "Olea europaea",
            catEn = "Medicinal tree", catAr = "شجرة طبية",
            titleEn = "Olive", bodyEn = "Supports heart health.",
            titleAr = "الزيتون", bodyAr = "يدعم صحة القلب.",
        ),
        SplashPlant(
            bg = R.drawable.intro_pomegranate,
            latin = "Punica granatum",
            catEn = "Medicinal fruit", catAr = "ثمرة طبية",
            titleEn = "Pomegranate", bodyEn = "Supports heart and skin health.",
            titleAr = "الرمان", bodyAr = "يدعم صحة القلب والبشرة.",
        ),
        SplashPlant(
            bg = R.drawable.intro_fig,
            latin = "Ficus carica",
            catEn = "Medicinal fruit", catAr = "ثمرة طبية",
            titleEn = "Fig", bodyEn = "Supports digestion and gut health.",
            titleAr = "التين", bodyAr = "يدعم الهضم وصحة الأمعاء.",
        ),
        SplashPlant(
            bg = R.drawable.intro_grape,
            latin = "Vitis vinifera",
            catEn = "Medicinal fruit", catAr = "ثمرة طبية",
            titleEn = "Grape", bodyEn = "Supports vascular health.",
            titleAr = "العنب", bodyAr = "يدعم صحة الأوعية الدموية.",
        ),
        SplashPlant(
            bg = R.drawable.intro_nigella,
            latin = "Nigella sativa",
            catEn = "Medicinal seed", catAr = "بذور طبية",
            titleEn = "Black seed", bodyEn = "Supports immunity and general health.",
            titleAr = "حبة البركة", bodyAr = "يدعم المناعة والصحة العامة.",
        ),
        SplashPlant(
            bg = R.drawable.intro_flax,
            latin = "Linum usitatissimum",
            catEn = "Medicinal seed", catAr = "بذور طبية",
            titleEn = "Flax", bodyEn = "Supports digestion and heart health.",
            titleAr = "الكتان", bodyAr = "يدعم الهضم وصحة القلب.",
        ),
        SplashPlant(
            bg = R.drawable.intro_moringa,
            latin = "Moringa oleifera",
            catEn = "Culinary herb", catAr = "نبات غذائي",
            titleEn = "Moringa", bodyEn = "Supports energy and daily nutrition.",
            titleAr = "المورينجا", bodyAr = "يدعم الطاقة والتغذية اليومية.",
        ),
        SplashPlant(
            bg = R.drawable.intro_neem,
            latin = "Azadirachta indica",
            catEn = "Medicinal tree", catAr = "شجرة طبية",
            titleEn = "Neem", bodyEn = "Supports skin and oral health.",
            titleAr = "النيم", bodyAr = "يدعم صحة الجلد والفم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_green_tea,
            latin = "Camellia sinensis",
            catEn = "Stimulant herb", catAr = "نبات منشط",
            titleEn = "Green tea", bodyEn = "Supports focus and metabolism.",
            titleAr = "الشاي الأخضر", bodyAr = "يدعم التركيز والتمثيل الغذائي.",
        ),
        SplashPlant(
            bg = R.drawable.intro_coffee,
            latin = "Coffea arabica",
            catEn = "Stimulant herb", catAr = "نبات منشط",
            titleEn = "Coffee", bodyEn = "Supports wakefulness and focus.",
            titleAr = "القهوة", bodyAr = "يدعم اليقظة والتركيز.",
        ),
        SplashPlant(
            bg = R.drawable.intro_cinnamon,
            latin = "Cinnamomum verum",
            catEn = "Aromatic bark", catAr = "لحاء عطري",
            titleEn = "Cinnamon", bodyEn = "Supports blood sugar balance and digestion.",
            titleAr = "القرفة", bodyAr = "يدعم توازن سكر الدم والهضم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_clove,
            latin = "Syzygium aromaticum",
            catEn = "Aromatic bud", catAr = "براعم عطرية",
            titleEn = "Clove", bodyEn = "Supports oral and dental health.",
            titleAr = "القرنفل", bodyAr = "يدعم صحة الفم والأسنان.",
        ),
        SplashPlant(
            bg = R.drawable.intro_cardamom,
            latin = "Elettaria cardamomum",
            catEn = "Aromatic seed", catAr = "بذور عطرية",
            titleEn = "Cardamom", bodyEn = "Soothes the stomach and freshens the breath.",
            titleAr = "الهيل", bodyAr = "يريح المعدة وينعش النفس.",
        ),
        SplashPlant(
            bg = R.drawable.intro_saffron,
            latin = "Crocus sativus",
            catEn = "Medicinal flower", catAr = "زهرة طبية",
            titleEn = "Saffron", bodyEn = "Supports mood and emotional balance.",
            titleAr = "الزعفران", bodyAr = "يدعم المزاج والتوازن النفسي.",
        ),
        SplashPlant(
            bg = R.drawable.intro_damask_rose,
            latin = "Rosa damascena",
            catEn = "Aromatic flower", catAr = "زهرة عطرية",
            titleEn = "Damask rose", bodyEn = "Calms the skin and helps you relax.",
            titleAr = "الورد الدمشقي", bodyAr = "يهدئ البشرة ويساعد على الاسترخاء.",
        ),
        SplashPlant(
            bg = R.drawable.intro_jasmine,
            latin = "Jasminum officinale",
            catEn = "Aromatic flower", catAr = "زهرة عطرية",
            titleEn = "Jasmine", bodyEn = "Helps you relax and lifts the mood.",
            titleAr = "الياسمين", bodyAr = "يساعد على الاسترخاء ويحسن المزاج.",
        ),
        SplashPlant(
            bg = R.drawable.intro_orange_blossom,
            latin = "Citrus sinensis",
            catEn = "Aromatic flower", catAr = "زهرة عطرية",
            titleEn = "Orange blossom", bodyEn = "Helps you relax and calms the nerves.",
            titleAr = "زهر البرتقال", bodyAr = "يساعد على الاسترخاء ويهدئ الأعصاب.",
        ),
        SplashPlant(
            bg = R.drawable.intro_lemon_balm,
            latin = "Melissa officinalis",
            catEn = "Soothing herb", catAr = "نبات مهدئ",
            titleEn = "Lemon balm", bodyEn = "Helps you relax and improves sleep quality.",
            titleAr = "المليسا", bodyAr = "يساعد على الاسترخاء ويحسن جودة النوم.",
        ),
        SplashPlant(
            bg = R.drawable.intro_cumin,
            latin = "Cuminum cyminum",
            catEn = "Aromatic seed", catAr = "بذور عطرية",
            titleEn = "Cumin", bodyEn = "Supports digestion and eases bloating.",
            titleAr = "الكمون", bodyAr = "يدعم الهضم ويخفف الانتفاخ.",
        ),
        SplashPlant(
            bg = R.drawable.intro_dill,
            latin = "Anethum graveolens",
            catEn = "Aromatic herb", catAr = "نبات عطري",
            titleEn = "Dill", bodyEn = "Soothes the stomach and supports digestion.",
            titleAr = "الشبت", bodyAr = "يريح المعدة ويدعم الهضم.",
        ),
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
