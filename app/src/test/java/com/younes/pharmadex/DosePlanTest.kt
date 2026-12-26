package com.younes.pharmadex

import com.younes.pharmadex.data.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DosePlanTest {
    private fun rule(
        id: String = "R", slot: String = "weight", basis: String = "per_kg", dose: Double = 10.0,
        unit: String = "mg", period: String? = "per_dose", times: Double? = 3.0, text: String = "10 mg/kg",
        maxSingle: Double? = null, maxDaily: Double? = null, indication: String = "a",
        crclMin: Double? = null, crclMax: Double? = null,
    ) = PlanRule(
        MatchedEngineRule(
            id, "K", null, null, "Tier 1", slot, "oral", "syrup", "", indication, "standard", basis,
            dose, dose, unit, period, null, null, times, times, maxSingle, maxSingle?.let { "mg" },
            maxDaily, maxDaily?.let { "mg" }, false, false, null, null, text, null, null,
        ),
        0.0, 1440.0, 0.0, 300.0, crclMin, crclMax,
    )

    private val syrup = PlanProduct(mgPerMl = 50.0)
    private val child = PlanPatient(ageMonths = 60.0, weightKg = 20.0)
    private val adult = PlanPatient(ageMonths = 480.0, weightKg = 70.0, serumCreatinine = 6.0)
    private fun lines(p: DosePlan) = p.groups.values.flatten()

    @Test fun millilitresFromTheProduct() {
        val d = lines(DosePlanner.plan(listOf(rule()), child, syrup)).single().dose!!
        assertEquals(200.0, d.high, 1e-9)
        assertEquals(4.0, (d.highProduct as DoseConversion.Result.Amount).ml!!, 1e-9)
    }

    @Test fun everyIndicationIsShown() {
        val p = DosePlanner.plan(listOf(rule("A"), rule("B", indication = "b", dose = 15.0)), child, syrup)
        assertEquals(setOf("a", "b"), p.groups.keys)
    }

    @Test fun missingFrequencyGivesNoNumber() {
        val l = lines(DosePlanner.plan(listOf(rule(times = null)), child, syrup)).single()
        assertNull(l.dose)
        assertEquals(Block.NO_FREQUENCY, l.block)
    }

    @Test fun dividedDayTotalIsNotOneDose() {
        val r = rule(dose = 0.1, period = "per_day", times = 1.0, text = "0.1 mg/kg per day, divided into 3 doses")
        assertEquals(Block.DAILY_AS_SINGLE, lines(DosePlanner.plan(listOf(r), child, syrup)).single().block)
    }

    @Test fun perKiloCapStoredAsAbsoluteIsRefused() {
        val r = rule(dose = 15.0, times = 4.0, maxSingle = 15.0, maxDaily = 75.0, text = "15 mg/kg")
        assertEquals(Block.SUSPECT_CAP, lines(DosePlanner.plan(listOf(r), child, syrup)).single().block)
    }

    @Test fun roundingNeverPassesTheCap() {
        val r = rule(maxSingle = 190.0, dose = 10.0)
        val a = lines(DosePlanner.plan(listOf(r), child, PlanProduct(isSolid = true, unitStrengthMg = 125.0)))
            .single().dose!!.highProduct
        assertTrue(a !is DoseConversion.Result.Amount || a.count!! * 125.0 <= 190.0)
    }

    @Test fun renalBanNeverFallsBackToTheNormalDose() {
        val normal = rule("N", basis = "fixed", dose = 500.0)
        val ban = rule(
            "X", slot = "renal", basis = "fixed", dose = 30.0, unit = "mL", crclMin = 0.0, crclMax = 30.0,
            text = "CrCl less than 30 mL/min: not recommended",
        )
        val p = DosePlanner.plan(listOf(normal, ban), adult, syrup)
        assertEquals(RenalAlert.NOT_RECOMMENDED, p.alerts.single().kind)
        assertTrue(lines(p).all { it.dose == null })
    }

    @Test fun noClearanceForAChild() {
        val renal = rule("X", slot = "renal", crclMin = 0.0, crclMax = 30.0)
        val p = DosePlanner.plan(listOf(renal), child.copy(serumCreatinine = 3.0), syrup)
        assertNull(p.crcl)
        assertTrue(p.renalUnchecked)
    }

    private fun guard(text: String, dose: Double) =
        DoseEngine.guardRefusal("per_dose", 2.0, null, text, null, dose)

    @Test fun amountWithItsFrequencyIsOpened() {
        assertNull(guard("oral suspension 2 mg twice daily for 12 weeks", 2.0))
        assertNull(guard("2.5 mL orally 4 times daily", 2.5))
        assertNull(full("100 to 250 mg once or twice daily", 100.0, 250.0, "mg"))
    }

    @Test fun otherDailyWordingStaysBlocked() {
        val blocked = "daily_total_as_single_dose"
        assertEquals(blocked, guard("160/4.5 mcg: 2 inhalations orally twice daily", 4.5))
        assertEquals(blocked, guard("Each gram: neomycin 3,300 units + bacitracin 250 units; once to four times daily", 3300.0))
        assertEquals(blocked, guard("Apply twice daily; per gram: diflucortolone 1 mg", 1.0))
        assertEquals(blocked, guard("One tablet up to three times daily", 3.0))
        assertEquals(blocked, guard("4 mg/day twice daily", 4.0))
    }

    private fun full(text: String, low: Double, high: Double, unit: String) =
        DoseEngine.guardRefusal("per_dose", 2.0, null, text, null, low, high, unit)

    @Test fun wrongRulesFoundInTheReviewStayBlocked() {
        val blocked = "daily_total_as_single_dose"
        // PD-CDOSE-02289: stored as mg, written as ml.
        assertEquals(blocked, full("oral liquid: 1 mL orally 4 times daily", 1.0, 1.0, "mg"))
        // PD-DOSE-25070
        assertEquals(blocked, full("WARNING - NOT a sodium dose: 0.5-1 g three times daily", 0.5, 1.0, "g"))
        // PD-DOSE-10026: the range mixes an oral and an IV regimen.
        assertEquals(blocked, full("250 mg orally 2-3 times daily or 250 to 500 mg IV", 250.0, 500.0, "mg"))
        // PD-DOSE-00147
        assertEquals(blocked, full("May increase to 50 mg twice daily", 50.0, 50.0, "mg"))
        assertEquals(blocked, full("CrCl 40-59: Induction Dose 450 mg twice daily", 450.0, 450.0, "mg"))
        assertEquals(blocked, full("BSA 0.81-1.16: 200 mg twice daily; >=1.7: 250 mg twice daily", 250.0, 250.0, "mg"))
    }

    @Test fun ordinaryDoseStillOpens() {
        assertNull(full("5 mg twice daily", 5.0, 5.0, "mg"))
        assertNull(full("2 capsules 2-4 times daily", 2.0, 2.0, "capsule"))
    }

    @Test fun kidneyAndLiverFlagsReachTheScreen() {
        val r = rule().let { it.copy(rule = it.rule.copy(renalFlag = true, hepaticFlag = true)) }
        val p = DosePlanner.plan(listOf(r), child, syrup)
        assertTrue(p.renalCaution && p.hepaticCaution)
    }

    @Test fun contraindicationStaysBesideTheDose() {
        val r = rule().let {
            it.copy(rule = it.rule.copy(sourceNote = "Take after food. Contraindicated in severe renal impairment."))
        }
        val l = lines(DosePlanner.plan(listOf(r), child, syrup)).single()
        assertTrue(l.dose != null)
        assertEquals("Contraindicated in severe renal impairment.", l.contraindication)
    }

    @Test fun oneCardPerPrintedLineAndTheTierStaysReadable() {
        val a = rule("A")
        val b = rule("B").let { it.copy(rule = it.rule.copy(severityTier = "severe")) }
        val l = lines(DosePlanner.plan(listOf(a, b), child, syrup)).single()
        assertTrue(l.dose != null)
        assertEquals(listOf("severe"), l.alsoAppliesTo)
    }

    @Test fun aDifferentNumberIsItsOwnCard() {
        val a = rule("A")
        val b = rule("B", dose = 20.0).let { it.copy(rule = it.rule.copy(severityTier = "severe")) }
        assertEquals(2, lines(DosePlanner.plan(listOf(a, b), child, syrup)).size)
    }

    @Test fun aMergedCardKeepsEveryContraindication() {
        val a = rule("A").let {
            it.copy(rule = it.rule.copy(sourceNote = "Contraindicated in severe renal impairment."))
        }
        val b = rule("B").let {
            it.copy(
                rule = it.rule.copy(
                    severityTier = "severe",
                    sourceNote = "Contraindicated in severe hepatic impairment.",
                ),
            )
        }
        val c = lines(DosePlanner.plan(listOf(a, b), child, syrup)).single().contraindication!!
        assertTrue(c.contains("renal"))
        assertTrue(c.contains("hepatic"))
    }

    @Test fun aStrayMarkInsideTheSentenceIsCleaned() {
        val r = rule().let {
            it.copy(
                rule = it.rule.copy(
                    sourceNote = "Take after food. Contraindicated in severe hepatic impairment ; and severe renal " +
                        "impairment; caution in hepatic/renal impairment and elderly.",
                ),
            )
        }
        val l = lines(DosePlanner.plan(listOf(r), child, syrup)).single()
        assertEquals(
            "Contraindicated in severe hepatic impairment; and severe renal impairment; " +
                "caution in hepatic/renal impairment and elderly.",
            l.contraindication,
        )
    }
}
