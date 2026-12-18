package com.younes.pharmadex

import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.data.SearchIdxRow
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudDataMappingTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun testSearchIdxDeserialization() {
        val sampleJson = """
            {
                "category": "drugs",
                "row_no": 6693,
                "product_id": "29902",
                "trade_name_en": "Panadol Cold & Flu day",
                "s_en": "paracetamol 500 mg\ncaffeine 25 mg",
                "s_ar": "باراسيتامول 500 مجم",
                "subtitle": "Film Coated Tablets",
                "price": "38.00 EGP"
            }
        """.trimIndent()

        val item = json.decodeFromString<SearchIdxRow>(sampleJson)
        assertEquals("drugs", item.category)
        assertEquals(6693L, item.rowNo)
        assertEquals("Panadol Cold & Flu day", item.tradeNameEn)
        assertEquals("primary-drugs-6693", item.id)
        assertEquals("38.00 EGP", item.price)
    }

    @Test
    fun testPackagesMappingEveryPopulatedColumn() {
        val samplePkgJson = """
            {
                "category": "drugs",
                "row_no": 9895,
                "product_id": "34674",
                "trade_name_en": "Vancolon 1g",
                "name_strength_en": "Vancomycin HCl 1g",
                "name_strength_ar": "فانكوميسين 1 جم",
                "form_manufacturer_en": "Powder for Solution\nJULPHAR",
                "form_manufacturer_ar": "مسحوق للحقن\nجلفار",
                "indications_en": "Treatment of severe infections",
                "indications_ar": "علاج العدوى الشديدة",
                "dosage_en": "15 to 20 mg/kg every 8 to 12 h",
                "dosage_ar": "15 إلى 20 مجم/كجم كل 8 إلى 12 ساعة",
                "contraindications_en": "Hypersensitivity to vancomycin",
                "contraindications_ar": "فرط الحساسية للفانكوميسين",
                "warnings_en": "Monitor renal function",
                "warnings_ar": "مراقبة وظائف الكلى",
                "adverse_effects_en": "Nephrotoxicity, Red man syndrome",
                "adverse_effects_ar": "سمية كلوية، متلازمة الرجل الأحمر",
                "interactions_en": "Ototoxic and nephrotoxic drugs",
                "interactions_ar": "الأدوية السامة للأذن والكلى",
                "pregnancy_lactation_en": "Use only if clearly needed",
                "pregnancy_lactation_ar": "يستخدم فقط عند الضرورة القصوى",
                "overdose_en": "Supportive care",
                "overdose_ar": "علاج داعم",
                "storage_shelf_life_en": "Store below 30°C",
                "storage_shelf_life_ar": "يحفظ تحت 30 درجة مئوية",
                "driving_machines_en": "No effect",
                "driving_machines_ar": "لا يؤثر",
                "pharmacology_en": "Glycopeptide antibacterial",
                "pharmacology_ar": "مضاد حيوي جلايكوببتيدي",
                "packs_price_en": "1 vial - 226 EGP",
                "packs_price_ar": "فيال واحد - 226 جنيه",
                "atc_en": "J01XA01",
                "atc_ar": "J01XA01",
                "text_approval": "yes",
                "text_approval_note": "reviewed"
            }
        """.trimIndent()

        val pkg = json.decodeFromString<PackageDetail>(samplePkgJson)
        val sections = pkg.buildClinicalSections()

        // Verify that all clinical sections were cleanly mapped
        assertTrue("Should contain composition section", sections.any { it.key == "composition" })
        assertTrue("Should contain indications section", sections.any { it.key == "indications" })
        assertTrue("Should contain dosage section", sections.any { it.key == "dosage" })
        assertTrue("Should contain contraindications section", sections.any { it.key == "contraindications" })
        assertTrue("Should contain warnings section", sections.any { it.key == "warnings" })
        assertTrue("Should contain adverse_effects section", sections.any { it.key == "adverse_effects" })
        assertTrue("Should contain interactions section", sections.any { it.key == "interactions" })
        assertTrue("Should contain pregnancy_lactation section", sections.any { it.key == "pregnancy_lactation" })
        assertTrue("Should contain overdose section", sections.any { it.key == "overdose" })
        assertTrue("Should contain storage section", sections.any { it.key == "storage" })
        assertTrue("Should contain pharmacology section", sections.any { it.key == "pharmacology" })
        assertTrue("Should contain packs_price section", sections.any { it.key == "packs_price" })
        assertTrue("Should contain atc section", sections.any { it.key == "atc" })
        assertTrue("Should contain product_id section", sections.any { it.key == "product_id" })
    }

    @Test
    fun testUnpopulatedFieldsStayEmptyAndNeverFabricate() {
        val emptyPkg = PackageDetail(
            category = "drugs",
            rowNo = 1,
            tradeNameEn = "Test Med"
        )
        val sections = emptyPkg.buildClinicalSections()
        assertTrue("Empty package should produce no sections", sections.isEmpty())
    }

    @Test
    fun testKnownCategoriesDivision() {
        val cats = CloudCatalogRepository.knownCategories
        assertEquals(CategoryLabels.DEPARTMENTS.size, cats.size)
        assertTrue(cats.any { it.id == "drugs" })
        assertTrue(cats.any { it.id == "cosmetics" })
        assertTrue(cats.any { it.id == "biocides" })
        assertTrue(cats.any { it.id == "biological" })
    }
}
