package com.younes.pharmadex.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.younes.pharmadex.R

/**
 * Pastel gradient palette for compact search result cards (both light and Obsidian dark themes).
 */
internal data class CardGradientPalette(
    val background: Brush,
    val border: Color,
    val footerBg: Color,
    val priceGradient: Brush,
    /** The gradient's own first stop, for the places that draw with one flat colour. */
    val priceSolid: Color,
    val priceDecimalColor: Color,
    val priceCurrencyColor: Color,
)

/**
 * Maps every pharmaceutical dosage form (canonical code, form text, route, category, and [FormKind])
 * to its bundled 3D WebP drawable (`drawable-nodpi/ic_dosage_*.webp`) and matching card gradient theme.
 */
internal object DosageForm3dIcons {

    /** Exact canonical form-code mapping (normalized lowercase, spaces). */
    private val byCanonicalCode: Map<String, Int> = mapOf(
        "aerosol" to R.drawable.ic_dosage_aerosol_spray,
        "topical aerosol" to R.drawable.ic_dosage_topical_aerosol,
        "capsule" to R.drawable.ic_dosage_capsules,
        "soft capsule" to R.drawable.ic_dosage_softgel_capsules,
        "softgel capsule" to R.drawable.ic_dosage_softgel_capsules,
        "extended release capsule" to R.drawable.ic_dosage_extended_release_capsules,
        "chewable tablet" to R.drawable.ic_dosage_chewable_tablets,
        "chewing gum" to R.drawable.ic_dosage_medicated_gum,
        "medicated gum" to R.drawable.ic_dosage_medicated_gum,
        "cream" to R.drawable.ic_dosage_cream,
        "drops" to R.drawable.ic_dosage_drops,
        "ear drops" to R.drawable.ic_dosage_ear_drops,
        "eye drops" to R.drawable.ic_dosage_eye_drops,
        "eye drops ophthalmic" to R.drawable.ic_dosage_eye_drops,
        "ophthalmic" to R.drawable.ic_dosage_eye_drops,
        "nasal drops" to R.drawable.ic_dosage_nasal_drops,
        "oral drops" to R.drawable.ic_dosage_oral_drops,
        "effervescent tablet" to R.drawable.ic_dosage_effervescent_tablets,
        "elixir" to R.drawable.ic_dosage_elixir,
        "emulsion" to R.drawable.ic_dosage_emulsion,
        "enema" to R.drawable.ic_dosage_enema,
        "extended release tablet" to R.drawable.ic_dosage_extended_release_tablets,
        "film coated tablet" to R.drawable.ic_dosage_coated_tablets,
        "lactab" to R.drawable.ic_dosage_lactab,
        "foam" to R.drawable.ic_dosage_foam,
        "gel" to R.drawable.ic_dosage_gel,
        "granules" to R.drawable.ic_dosage_granules,
        "gummy" to R.drawable.ic_dosage_gummy,
        "inhalation" to R.drawable.ic_dosage_inhalation_preparation,
        "inhalation preparation" to R.drawable.ic_dosage_inhalation_preparation,
        "metered dose inhaler" to R.drawable.ic_dosage_inhaler,
        "inhaler" to R.drawable.ic_dosage_inhaler,
        "nebuliser solution" to R.drawable.ic_dosage_nebulizer_solution,
        "nebulizer solution" to R.drawable.ic_dosage_nebulizer_solution,
        "nasal preparation" to R.drawable.ic_dosage_nasal_drops,
        "injection infusion solution" to R.drawable.ic_dosage_ampoule_iv,
        "powder for injection infusion" to R.drawable.ic_dosage_vial,
        "ampoule" to R.drawable.ic_dosage_ampoule_iv,
        "vial" to R.drawable.ic_dosage_vial,
        "dialysis solution" to R.drawable.ic_dosage_dialysis_solution,
        "implant" to R.drawable.ic_dosage_implant,
        "intravitreal implant" to R.drawable.ic_dosage_intravitreal_implant,
        "intrauterine device" to R.drawable.ic_dosage_iud,
        "liquid" to R.drawable.ic_dosage_liquid,
        "viscous liquid" to R.drawable.ic_dosage_liquid,
        "liquid ointment" to R.drawable.ic_dosage_liquid_ointment,
        "liniment" to R.drawable.ic_dosage_liniment,
        "lotion" to R.drawable.ic_dosage_lotion,
        "lozenge" to R.drawable.ic_dosage_lozenges,
        "mouthwash" to R.drawable.ic_dosage_mouthwash,
        "nail lacquer" to R.drawable.ic_dosage_medicated_nail_polish,
        "nutritional drink" to R.drawable.ic_dosage_nutritional_drink,
        "oil" to R.drawable.ic_dosage_oil,
        "ointment" to R.drawable.ic_dosage_ointment,
        "oral film" to R.drawable.ic_dosage_oral_film,
        "oral solution" to R.drawable.ic_dosage_oral_solution,
        "solution" to R.drawable.ic_dosage_solution,
        "oral suspension" to R.drawable.ic_dosage_suspension,
        "suspension" to R.drawable.ic_dosage_suspension,
        "powder for oral suspension" to R.drawable.ic_dosage_powder_for_syrup,
        "powder for syrup" to R.drawable.ic_dosage_powder_for_syrup,
        "orodispersible dispersible tablet" to R.drawable.ic_dosage_orally_disintegrating_tablets,
        "paste" to R.drawable.ic_dosage_paste,
        "patch" to R.drawable.ic_dosage_patch,
        "paint" to R.drawable.ic_dosage_liquid_ointment,
        "pesticide" to R.drawable.ic_dosage_pesticide,
        "pills" to R.drawable.ic_dosage_pills,
        "powder" to R.drawable.ic_dosage_powder,
        "milk powder" to R.drawable.ic_dosage_milk_powder,
        "sachet" to R.drawable.ic_dosage_sachets,
        "semisolid" to R.drawable.ic_dosage_semi_solid,
        "solid" to R.drawable.ic_dosage_semi_solid,
        "stick balm" to R.drawable.ic_dosage_stick_balm,
        "serum" to R.drawable.ic_dosage_serum,
        "shampoo" to R.drawable.ic_dosage_shampoo,
        "wash soap" to R.drawable.ic_dosage_cleanser_soap,
        "surgical scrub" to R.drawable.ic_dosage_surgical_wash,
        "douche" to R.drawable.ic_dosage_vaginal_wash,
        "spray" to R.drawable.ic_dosage_spray,
        "trigger spray" to R.drawable.ic_dosage_trigger_spray,
        "sublingual tablet" to R.drawable.ic_dosage_sublingual_tablets,
        "tablet" to R.drawable.ic_dosage_tablets,
        "suppository" to R.drawable.ic_dosage_suppositories,
        "vaginal tablet pessary" to R.drawable.ic_dosage_vaginal_tablets,
        "vaginal ring" to R.drawable.ic_dosage_vaginal_ring,
        "syrup" to R.drawable.ic_dosage_syrup,
        "wipes" to R.drawable.ic_dosage_wet_wipes,
        "ball" to R.drawable.ic_dosage_cotton_ball,
        "mask" to R.drawable.ic_dosage_face_mask,
        "kit" to R.drawable.ic_dosage_kit_set,
        "device accessory" to R.drawable.ic_dosage_device_supplies,
        "dressing" to R.drawable.ic_dosage_dressing_gauze,
        "wax" to R.drawable.ic_dosage_wax,
        "bath fizzy" to R.drawable.ic_dosage_bath_bomb,
        "filter bag" to R.drawable.ic_dosage_tea_bag,
        "personal care" to R.drawable.ic_dosage_care_product,
    )

    @DrawableRes
    fun drawableFor(
        code: String?,
        formEn: String?,
        formAr: String?,
        route: String?,
        category: String?,
    ): Int {
        val cat = category.orEmpty().lowercase()
        val combined = listOfNotNull(code, formEn, formAr, route).joinToString(" ").lowercase()
        val isBiocide = cat.contains("biocide") || cat.contains("pesticide") || cat.contains("insecticide") || cat.contains("مبيد")

        // Biocide/pesticide sprays always draw the trigger-spray bottle.
        if (isBiocide && Regex("spray|aerosol|mist|inhal|رش|رذاذ|بخاخ").containsMatchIn(combined)) {
            return R.drawable.ic_dosage_trigger_spray
        }

        // 1) Exact canonical code lookup when provided
        val normCode = code?.trim()?.lowercase()?.replace('_', ' ')?.replace(Regex("\\s+"), " ")
        if (!normCode.isNullOrEmpty()) {
            byCanonicalCode[normCode]?.let { return it }
        }

        // 2) Specific subtype resolution from form + route text
        specificDrawable(combined)?.let { return it }

        // 3) Fallback to FormKind mapping
        val kind = DosageForms.kindFor(code, formEn ?: formAr, category)
        return kind?.let { drawableForKind(it) } ?: R.drawable.ic_dosage_other
    }

    @DrawableRes
    private fun specificDrawable(t: String): Int? {
        if (t.isBlank()) return null
        return when {
            Regex("intravitreal|داخل الجسم الزجاجي").containsMatchIn(t) -> R.drawable.ic_dosage_intravitreal_implant
            Regex("dialysis|غسيل كلوي").containsMatchIn(t) -> R.drawable.ic_dosage_dialysis_solution
            Regex("nebuli[sz]|جلسات استنشاق|نيبولايزر").containsMatchIn(t) -> R.drawable.ic_dosage_nebulizer_solution
            Regex("powder for (?:oral )?(?:susp|syrup)|بودرة للشراب|بودرة معلق|مسحوق للشراب").containsMatchIn(t) -> R.drawable.ic_dosage_powder_for_syrup
            Regex("effervescent|فوار").containsMatchIn(t) && Regex("tab|قرص|أقراص").containsMatchIn(t) -> R.drawable.ic_dosage_effervescent_tablets
            Regex("sublingual|تحت اللسان").containsMatchIn(t) -> R.drawable.ic_dosage_sublingual_tablets
            Regex("lactab|لاكتاب").containsMatchIn(t) -> R.drawable.ic_dosage_lactab
            Regex("vaginal.*tab|pessar|أقراص مهبلية|لبوس مهبلي").containsMatchIn(t) -> R.drawable.ic_dosage_vaginal_tablets
            Regex("vaginal.*ring|حلقة مهبلية").containsMatchIn(t) -> R.drawable.ic_dosage_vaginal_ring
            Regex("vaginal.*(?:wash|douche)|غسول مهبلي|دش مهبلي").containsMatchIn(t) -> R.drawable.ic_dosage_vaginal_wash
            Regex("soft\\s*gel|soft\\s*cap|كبسول.*رخو|كبسول.*جيلاتين").containsMatchIn(t) -> R.drawable.ic_dosage_softgel_capsules
            Regex("(?:er|sr|xr|mr|extended|sustained|ممتد).*cap|cap.*(?:er|sr|xr|mr|extended|ممتد)|كبسول.*ممتد").containsMatchIn(t) -> R.drawable.ic_dosage_extended_release_capsules
            Regex("chewing\\s*gum|medicated\\s*gum|علكة|لبان").containsMatchIn(t) -> R.drawable.ic_dosage_medicated_gum
            Regex("mouth\\s*wash|gargle|مضمضة|غرغرة").containsMatchIn(t) -> R.drawable.ic_dosage_mouthwash
            Regex("shampoo|شامبو").containsMatchIn(t) -> R.drawable.ic_dosage_shampoo
            Regex("surgical\\s*scrub|غسول جراحي").containsMatchIn(t) -> R.drawable.ic_dosage_surgical_wash
            Regex("drop|نقط|قطر").containsMatchIn(t) -> when {
                Regex("eye|ophthalm|عين").containsMatchIn(t) -> R.drawable.ic_dosage_eye_drops
                Regex("ear|otic|أذن|اذن").containsMatchIn(t) -> R.drawable.ic_dosage_ear_drops
                Regex("nasal|nose|أنف|انف").containsMatchIn(t) -> R.drawable.ic_dosage_nasal_drops
                Regex("oral|فم").containsMatchIn(t) -> R.drawable.ic_dosage_oral_drops
                else -> R.drawable.ic_dosage_drops
            }
            Regex("vial|فيال|قارورة حقن|powder for inj").containsMatchIn(t) -> R.drawable.ic_dosage_vial
            Regex("ampoul|أمبول|امبول|i\\.?v\\b|infus|تسريب").containsMatchIn(t) -> R.drawable.ic_dosage_ampoule_iv
            Regex("topical.*aerosol|aerosol.*topical|إيروسول موضعي").containsMatchIn(t) -> R.drawable.ic_dosage_topical_aerosol
            Regex("elixir|إكسير|اكسير").containsMatchIn(t) -> R.drawable.ic_dosage_elixir
            Regex("oral\\s*sol|محلول فموي").containsMatchIn(t) -> R.drawable.ic_dosage_oral_solution
            Regex("liquid\\s*oint|مرهم سائل").containsMatchIn(t) -> R.drawable.ic_dosage_liquid_ointment
            Regex("granule|حبيبات").containsMatchIn(t) -> R.drawable.ic_dosage_granules
            Regex("semi-?solid|شبه صلب").containsMatchIn(t) -> R.drawable.ic_dosage_semi_solid
            Regex("\\bpills?\\b|حبوب").containsMatchIn(t) -> R.drawable.ic_dosage_pills
            else -> null
        }
    }

    @DrawableRes
    fun drawableForKind(kind: FormKind): Int = when (kind) {
        FormKind.CHEWABLE -> R.drawable.ic_dosage_chewable_tablets
        FormKind.ODT -> R.drawable.ic_dosage_orally_disintegrating_tablets
        FormKind.EXTENDED -> R.drawable.ic_dosage_extended_release_tablets
        FormKind.FC_TABLET -> R.drawable.ic_dosage_coated_tablets
        FormKind.TABLET -> R.drawable.ic_dosage_tablets
        FormKind.CAPSULE -> R.drawable.ic_dosage_capsules
        FormKind.SUSPENSION -> R.drawable.ic_dosage_suspension
        FormKind.SYRUP -> R.drawable.ic_dosage_syrup
        FormKind.SOLUTION -> R.drawable.ic_dosage_solution
        FormKind.DROPS -> R.drawable.ic_dosage_drops
        FormKind.AMPOULE -> R.drawable.ic_dosage_vial
        FormKind.INJECTION -> R.drawable.ic_dosage_ampoule_iv
        FormKind.OINTMENT -> R.drawable.ic_dosage_ointment
        FormKind.CREAM -> R.drawable.ic_dosage_cream
        FormKind.GEL -> R.drawable.ic_dosage_gel
        FormKind.LOTION -> R.drawable.ic_dosage_lotion
        FormKind.SUPPOSITORY -> R.drawable.ic_dosage_suppositories
        FormKind.INHALER -> R.drawable.ic_dosage_inhaler
        FormKind.POWDER -> R.drawable.ic_dosage_powder
        FormKind.PATCH -> R.drawable.ic_dosage_patch
        FormKind.SPRAY -> R.drawable.ic_dosage_spray
        FormKind.AEROSOL -> R.drawable.ic_dosage_aerosol_spray
        FormKind.LIQUID -> R.drawable.ic_dosage_liquid
        FormKind.OIL -> R.drawable.ic_dosage_oil
        FormKind.SERUM -> R.drawable.ic_dosage_serum
        FormKind.EMULSION -> R.drawable.ic_dosage_emulsion
        FormKind.WASH -> R.drawable.ic_dosage_cleanser_soap
        FormKind.FOAM -> R.drawable.ic_dosage_foam
        FormKind.PASTE -> R.drawable.ic_dosage_paste
        FormKind.BALM -> R.drawable.ic_dosage_stick_balm
        FormKind.WIPES -> R.drawable.ic_dosage_wet_wipes
        FormKind.SACHET -> R.drawable.ic_dosage_sachets
        FormKind.LOZENGE -> R.drawable.ic_dosage_lozenges
        FormKind.TEA -> R.drawable.ic_dosage_tea_bag
        FormKind.PEST -> R.drawable.ic_dosage_pesticide
        FormKind.DEVICE -> R.drawable.ic_dosage_device_supplies
        FormKind.BIOLOGICAL -> R.drawable.ic_dosage_vial
        FormKind.PIECE -> R.drawable.ic_dosage_cotton_ball
        FormKind.CANDY -> R.drawable.ic_dosage_gummy
        FormKind.FILM -> R.drawable.ic_dosage_oral_film
        FormKind.RING -> R.drawable.ic_dosage_vaginal_ring
        FormKind.IUD -> R.drawable.ic_dosage_iud
        FormKind.LACQUER -> R.drawable.ic_dosage_medicated_nail_polish
        FormKind.IMPLANT -> R.drawable.ic_dosage_implant
        FormKind.ENEMA -> R.drawable.ic_dosage_enema
        FormKind.PAINT -> R.drawable.ic_dosage_liquid_ointment
        FormKind.DOUCHE -> R.drawable.ic_dosage_vaginal_wash
        FormKind.MASK -> R.drawable.ic_dosage_face_mask
        FormKind.DRINK -> R.drawable.ic_dosage_nutritional_drink
        FormKind.LINIMENT -> R.drawable.ic_dosage_liniment
        FormKind.PESTICIDE -> R.drawable.ic_dosage_pesticide
        FormKind.KIT -> R.drawable.ic_dosage_kit_set
        FormKind.ACCESSORY -> R.drawable.ic_dosage_device_supplies
        FormKind.DRESSING -> R.drawable.ic_dosage_dressing_gauze
        FormKind.WAX -> R.drawable.ic_dosage_wax
        FormKind.MILK_POWDER -> R.drawable.ic_dosage_milk_powder
        FormKind.SCRUB -> R.drawable.ic_dosage_surgical_wash
        FormKind.BATH_FIZZY -> R.drawable.ic_dosage_bath_bomb
        FormKind.FILTER_BAG -> R.drawable.ic_dosage_tea_bag
        FormKind.PERSONAL_CARE -> R.drawable.ic_dosage_care_product
    }

    /**
     * Soft multi-stop diagonal pastel gradient per dosage form / category family (light mode)
     * and subtle tinted Obsidian Charcoal gradient (dark mode).
     */
    fun cardPalette(kind: FormKind?, category: String?, isDark: Boolean): CardGradientPalette {
        val cat = category?.trim()?.lowercase().orEmpty()
        val tone = when {
            cat.contains("cosmet") || kind in setOf(
                FormKind.LOTION, FormKind.EMULSION, FormKind.WASH, FormKind.FOAM,
                FormKind.MASK, FormKind.PERSONAL_CARE, FormKind.SPRAY, FormKind.AEROSOL,
                FormKind.BATH_FIZZY, FormKind.WAX,
            ) -> Tone.LAVENDER

            cat.contains("supplement") || kind in setOf(
                FormKind.SYRUP, FormKind.SUSPENSION, FormKind.SOLUTION, FormKind.OIL,
                FormKind.DRINK, FormKind.PATCH, FormKind.POWDER, FormKind.MILK_POWDER,
                FormKind.CANDY, FormKind.LOZENGE,
            ) -> Tone.AMBER

            kind in setOf(
                FormKind.DROPS, FormKind.SERUM, FormKind.INHALER, FormKind.CAPSULE,
                FormKind.SCRUB, FormKind.LACQUER,
            ) -> Tone.CYAN

            kind in setOf(
                FormKind.AMPOULE, FormKind.INJECTION, FormKind.BIOLOGICAL,
                FormKind.OINTMENT, FormKind.GEL, FormKind.SUPPOSITORY,
                FormKind.ENEMA, FormKind.RING, FormKind.IMPLANT,
            ) -> Tone.BLUE

            else -> Tone.MINT
        }
        return if (isDark) darkPalette(tone) else lightPalette(tone)
    }

    private enum class Tone { MINT, BLUE, LAVENDER, AMBER, CYAN }

    private fun lightPalette(tone: Tone): CardGradientPalette = when (tone) {
        Tone.MINT -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF2FCF8), Color(0xFFDFF7EE))),
            border = Color(0xFFD2F1E6),
            footerBg = Color(0x85FFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF065F46), Color(0xFF0D9488))),
            priceSolid = Color(0xFF065F46),
            priceDecimalColor = Color(0xFF047857),
            priceCurrencyColor = Color(0xFF059669),
        )
        Tone.BLUE -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F7FF), Color(0xFFDFECFD))),
            border = Color(0xFFD2E3FA),
            footerBg = Color(0x85FFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF0C4A6E), Color(0xFF0284C7))),
            priceSolid = Color(0xFF0C4A6E),
            priceDecimalColor = Color(0xFF0369A1),
            priceCurrencyColor = Color(0xFF0284C7),
        )
        Tone.LAVENDER -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF7F3FF), Color(0xFFEAE0FD))),
            border = Color(0xFFDFD2FA),
            footerBg = Color(0x85FFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF7C3AED))),
            priceSolid = Color(0xFF4C1D95),
            priceDecimalColor = Color(0xFF6D28D9),
            priceCurrencyColor = Color(0xFF7C3AED),
        )
        Tone.AMBER -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFFBF0), Color(0xFFFDECC8))),
            border = Color(0xFFF6DFB0),
            footerBg = Color(0x85FFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF78350F), Color(0xFFD97706))),
            priceSolid = Color(0xFF78350F),
            priceDecimalColor = Color(0xFFB45309),
            priceCurrencyColor = Color(0xFFB45309),
        )
        Tone.CYAN -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEFFCFF), Color(0xFFD6F4FA))),
            border = Color(0xFFC7ECF5),
            footerBg = Color(0x85FFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF155E75), Color(0xFF0891B2))),
            priceSolid = Color(0xFF155E75),
            priceDecimalColor = Color(0xFF0E7490),
            priceCurrencyColor = Color(0xFF0891B2),
        )
    }

    private fun darkPalette(tone: Tone): CardGradientPalette = when (tone) {
        Tone.MINT -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFF1A1D24), Color(0xFF182324))),
            border = Color(0xFF263B38),
            footerBg = Color(0x0DFFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF2DD4BF))),
            priceSolid = Color(0xFF34D399),
            priceDecimalColor = Color(0xFF34D399),
            priceCurrencyColor = Color(0xFF5EEAD4),
        )
        Tone.BLUE -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFF1A1D24), Color(0xFF182230))),
            border = Color(0xFF25354B),
            footerBg = Color(0x0DFFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF60A5FA))),
            priceSolid = Color(0xFF38BDF8),
            priceDecimalColor = Color(0xFF38BDF8),
            priceCurrencyColor = Color(0xFF7DD3FC),
        )
        Tone.LAVENDER -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFF1A1D24), Color(0xFF211C2D))),
            border = Color(0xFF352C49),
            footerBg = Color(0x0DFFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFFC084FC), Color(0xFFA78BFA))),
            priceSolid = Color(0xFFC084FC),
            priceDecimalColor = Color(0xFFC084FC),
            priceCurrencyColor = Color(0xFFD8B4FE),
        )
        Tone.AMBER -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFF1A1D24), Color(0xFF252019))),
            border = Color(0xFF3E3323),
            footerBg = Color(0x0DFFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF59E0B))),
            priceSolid = Color(0xFFFBBF24),
            priceDecimalColor = Color(0xFFFBBF24),
            priceCurrencyColor = Color(0xFFFCD34D),
        )
        Tone.CYAN -> CardGradientPalette(
            background = Brush.linearGradient(listOf(Color(0xFF1A1D24), Color(0xFF17242A))),
            border = Color(0xFF233A44),
            footerBg = Color(0x0DFFFFFF),
            priceGradient = Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF38BDF8))),
            priceSolid = Color(0xFF22D3EE),
            priceDecimalColor = Color(0xFF22D3EE),
            priceCurrencyColor = Color(0xFF67E8F9),
        )
    }
}
