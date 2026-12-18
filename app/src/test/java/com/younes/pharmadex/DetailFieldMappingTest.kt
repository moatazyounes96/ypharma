package com.younes.pharmadex

import com.younes.pharmadex.data.PackageDetail
import com.younes.pharmadex.ui.screens2.extractFacts
import org.junit.Assert.*
import org.junit.Test

class DetailFieldMappingTest {
 private fun nebilet() = PackageDetail(category="drugs",rowNo=81977L,productId="2",tradeNameEn="Nebilet Plu",registrationNo="33320",formManufacturerEn="Tablet / Medsites Pharmaceutical Trading",formManufacturerAr="أقراص مغلفة / Medsites Pharmaceutical Trading",activeIngredientEn="Nebivolol Hydrochloride + Hydrochlorothiazide",priceEgp=101.0)
 @Test fun registrationNeverUsesInternalId() {
  val p=nebilet()
  assertEquals("33320",extractFacts(p,false).regNo)
  assertEquals("33320",extractFacts(p,true).regNo)
  assertNull(extractFacts(p.copy(registrationNo=null),false).regNo)
 }
 @Test fun nedaHidesStoredNumber() {
  val p=nebilet().copy(productId="NEDA-1234",registrationNo=null)
  assertEquals("Not registered with EDA",p.registrationDisplay(false))
  assertEquals("غير مسجل بهيئة الدواء",p.registrationDisplay(true))
  assertFalse(p.buildClinicalSections().first{it.key=="eda_registration"}.contentEn!!.contains("1234"))
 }
 @Test fun manufacturerAndIngredientReachTheirSections() {
  val p=nebilet()
  assertEquals("Medsites Pharmaceutical Trading",extractFacts(p,false).manufacturer)
  assertEquals("Medsites Pharmaceutical Trading",extractFacts(p,true).manufacturer)
  assertEquals(p.activeIngredientEn,p.buildClinicalSections().first{it.key=="active_ingredients"}.contentEn)
  assertEquals("101",extractFacts(p,false).priceNum)
 }
}
