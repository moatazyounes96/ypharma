package com.younes.pharmadex.ui.components

import androidx.annotation.DrawableRes
import com.younes.pharmadex.R

/**
 * 1-to-1 WHO ATC Level 2 therapeutic category icon mapper (94 icons total:
 * 13 original Pharmadex icons preserved + 81 new Level 2 icons).
 */
object AtcLevel2Icons {

    @DrawableRes
    fun drawableForAtcCode(atcCode: String?): Int {
        val clean = atcCode?.trim()?.uppercase().orEmpty()
        val prefix3 = if (clean.length >= 3) clean.substring(0, 3) else clean
        return when (prefix3) {
            "A01" -> R.drawable.ic_atc_a01 // Stomatological preparations
            "A02" -> R.drawable.ic_atc_gastro // Drugs for acid related disorders
            "A03" -> R.drawable.ic_atc_a03 // Drugs for functional gastrointestinal disorders
            "A04" -> R.drawable.ic_atc_a04 // Antiemetics and antinauseants
            "A05" -> R.drawable.ic_atc_a05 // Bile and liver therapy
            "A06" -> R.drawable.ic_atc_a06 // Drugs for constipation
            "A07" -> R.drawable.ic_atc_a07 // Antidiarrheals, intestinal antiinflammatory/antiinfective agents
            "A08" -> R.drawable.ic_atc_a08 // Antiobesity preparations, excl. diet products
            "A09" -> R.drawable.ic_atc_a09 // Digestives, incl. enzymes
            "A10" -> R.drawable.ic_atc_a10 // Drugs used in diabetes
            "A11" -> R.drawable.ic_atc_vitamins // Vitamins
            "A12" -> R.drawable.ic_atc_a12 // Mineral supplements
            "A13" -> R.drawable.ic_atc_a13 // Tonics
            "A14" -> R.drawable.ic_atc_a14 // Anabolic agents for systemic use
            "A15" -> R.drawable.ic_atc_a15 // Appetite stimulants
            "A16" -> R.drawable.ic_atc_a16 // Other alimentary tract and metabolism products
            "B01" -> R.drawable.ic_atc_b01 // Antithrombotic agents
            "B02" -> R.drawable.ic_atc_b02 // Antihemorrhagics
            "B03" -> R.drawable.ic_atc_b03 // Antianemic preparations
            "B05" -> R.drawable.ic_atc_b05 // Blood substitutes and perfusion solutions
            "B06" -> R.drawable.ic_atc_b06 // Other hematological agents
            "C01" -> R.drawable.ic_atc_cardio // Cardiac therapy
            "C02" -> R.drawable.ic_atc_bp // Antihypertensives
            "C03" -> R.drawable.ic_atc_c03 // Diuretics
            "C04" -> R.drawable.ic_atc_c04 // Peripheral vasodilators
            "C05" -> R.drawable.ic_atc_c05 // Vasoprotectives
            "C07" -> R.drawable.ic_atc_c07 // Beta blocking agents
            "C08" -> R.drawable.ic_atc_c08 // Calcium channel blockers
            "C09" -> R.drawable.ic_atc_c09 // Agents acting on the renin-angiotensin system
            "C10" -> R.drawable.ic_atc_c10 // Lipid modifying agents
            "D01" -> R.drawable.ic_atc_d01 // Antifungals for dermatological use
            "D02" -> R.drawable.ic_atc_skin // Emollients and protectives
            "D03" -> R.drawable.ic_atc_d03 // Preparations for treatment of wounds and ulcers
            "D04" -> R.drawable.ic_atc_d04 // Antipruritics, incl. antihistamines, anesthetics, etc.
            "D05" -> R.drawable.ic_atc_d05 // Antipsoriatics
            "D06" -> R.drawable.ic_atc_d06 // Antibiotics and chemotherapeutics for dermatological use
            "D07" -> R.drawable.ic_atc_d07 // Corticosteroids, dermatological preparations
            "D08" -> R.drawable.ic_atc_d08 // Antiseptics and disinfectants
            "D09" -> R.drawable.ic_atc_d09 // Medicated dressings
            "D10" -> R.drawable.ic_atc_d10 // Anti-acne preparations
            "D11" -> R.drawable.ic_atc_d11 // Other dermatological preparations
            "G01" -> R.drawable.ic_atc_g01 // Gynecological antiinfectives and antiseptics
            "G02" -> R.drawable.ic_atc_g02 // Other gynecologicals
            "G03" -> R.drawable.ic_atc_g03 // Sex hormones and modulators of the genital system
            "G04" -> R.drawable.ic_atc_kidney // Urologicals
            "H01" -> R.drawable.ic_atc_h01 // Pituitary and hypothalamic hormones and analogues
            "H02" -> R.drawable.ic_atc_h02 // Corticosteroids for systemic use
            "H03" -> R.drawable.ic_atc_h03 // Thyroid therapy
            "H04" -> R.drawable.ic_atc_h04 // Pancreatic hormones
            "H05" -> R.drawable.ic_atc_h05 // Calcium homeostasis
            "J01" -> R.drawable.ic_atc_bacteria // Antibacterials for systemic use
            "J02" -> R.drawable.ic_atc_j02 // Antimycotics for systemic use
            "J04" -> R.drawable.ic_atc_j04 // Antimycobacterials
            "J05" -> R.drawable.ic_atc_j05 // Antivirals for systemic use
            "J06" -> R.drawable.ic_atc_j06 // Immune sera and immunoglobulins
            "J07" -> R.drawable.ic_atc_j07 // Vaccines
            "L01" -> R.drawable.ic_atc_l01 // Antineoplastic agents
            "L02" -> R.drawable.ic_atc_l02 // Endocrine therapy
            "L03" -> R.drawable.ic_atc_immune // Immunostimulants
            "L04" -> R.drawable.ic_atc_l04 // Immunosuppressants
            "M01" -> R.drawable.ic_atc_m01 // Antiinflammatory and antirheumatic products
            "M02" -> R.drawable.ic_atc_m02 // Topical products for joint and muscular pain
            "M03" -> R.drawable.ic_atc_m03 // Muscle relaxants
            "M04" -> R.drawable.ic_atc_m04 // Antigout preparations
            "M05" -> R.drawable.ic_atc_bone // Drugs for treatment of bone diseases
            "M09" -> R.drawable.ic_atc_m09 // Other drugs for disorders of the musculo-skeletal system
            "N01" -> R.drawable.ic_atc_n01 // Anesthetics
            "N02" -> R.drawable.ic_atc_n02 // Analgesics
            "N03" -> R.drawable.ic_atc_n03 // Antiepileptics
            "N04" -> R.drawable.ic_atc_n04 // Anti-parkinson drugs
            "N05" -> R.drawable.ic_atc_n05 // Psycholeptics
            "N06" -> R.drawable.ic_atc_n06 // Psychoanaleptics
            "N07" -> R.drawable.ic_atc_brain // Other nervous system drugs
            "P01" -> R.drawable.ic_atc_p01 // Antiprotozoals
            "P02" -> R.drawable.ic_atc_p02 // Anthelmintics
            "P03" -> R.drawable.ic_atc_p03 // Ectoparasiticides, incl. scabicides, insecticides and repellents
            "R01" -> R.drawable.ic_atc_r01 // Nasal preparations
            "R02" -> R.drawable.ic_atc_r02 // Throat preparations
            "R03" -> R.drawable.ic_atc_resp // Drugs for obstructive airway diseases
            "R05" -> R.drawable.ic_atc_cold_flu // Cough and cold preparations
            "R06" -> R.drawable.ic_atc_r06 // Antihistamines for systemic use
            "R07" -> R.drawable.ic_atc_r07 // Other respiratory system products
            "S01" -> R.drawable.ic_atc_eye // Ophthalmologicals
            "S02" -> R.drawable.ic_atc_s02 // Otologicals
            "S03" -> R.drawable.ic_atc_s03 // Ophthalmological and otological preparations
            "V01" -> R.drawable.ic_atc_v01 // Allergens
            "V03" -> R.drawable.ic_atc_v03 // All other therapeutic products
            "V04" -> R.drawable.ic_atc_v04 // Diagnostic agents
            "V06" -> R.drawable.ic_atc_v06 // General nutrients
            "V07" -> R.drawable.ic_atc_v07 // All other non-therapeutic products
            "V08" -> R.drawable.ic_atc_v08 // Contrast media
            "V09" -> R.drawable.ic_atc_v09 // Diagnostic radiopharmaceuticals
            "V10" -> R.drawable.ic_atc_v10 // Therapeutic radiopharmaceuticals
            "V20" -> R.drawable.ic_atc_v20 // Surgical dressings
            else -> when (clean.firstOrNull()) {
                'A' -> R.drawable.ic_atc_gastro
                'B' -> R.drawable.ic_atc_b03
                'C' -> R.drawable.ic_atc_cardio
                'D' -> R.drawable.ic_atc_skin
                'G' -> R.drawable.ic_atc_kidney
                'H' -> R.drawable.ic_atc_h03
                'J' -> R.drawable.ic_atc_bacteria
                'L' -> R.drawable.ic_atc_immune
                'M' -> R.drawable.ic_atc_bone
                'N' -> R.drawable.ic_atc_brain
                'P' -> R.drawable.ic_atc_p01
                'R' -> R.drawable.ic_atc_resp
                'S' -> R.drawable.ic_atc_eye
                'V' -> R.drawable.ic_atc_v03
                else -> R.drawable.ic_atc_vitamins
            }
        }
    }
}
