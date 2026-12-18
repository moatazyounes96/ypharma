package com.younes.pharmadex

import com.younes.pharmadex.data.ClinicalReference
import com.younes.pharmadex.data.DoseRule
import org.json.JSONArray
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Replays the shipped strength gate over the whole dose map and prints the counts.
 *
 * The point of this test is that no number about the gate comes from a hand-written copy of it: the
 * rows are the live views the app reads, and the decisions are [ClinicalReference.selectRules] and
 * [DoseRule.strengthFits] themselves. It reads dose_product_public and dose_rule_public with the
 * same anon key the app ships, page by page with Range headers, so a 1,000-row PostgREST cap can
 * never turn a prefix into a total.
 *
 * It prints rather than asserts a number: the map is edited by the dose side, and a test that pins
 * today's count would fail on their next correction. What it does assert is that the arithmetic of
 * its own report adds up, and that at least one row prints.
 */
class DoseMapReplayTest {

    private fun credential(name: String): String? {
        System.getenv(name)?.takeIf { it.isNotBlank() }?.let { return it }
        for (path in listOf("../local.properties", "local.properties")) {
            val f = File(path)
            if (!f.isFile) continue
            val line = f.readLines().firstOrNull { it.startsWith("$name=") } ?: continue
            val v = line.substringAfter('=').trim()
            if (v.isNotEmpty() && !v.contains("placeholder")) return v
        }
        return null
    }

    private fun rows(base: String, key: String, path: String): JSONArray {
        val all = JSONArray()
        var start = 0
        while (true) {
            val c = URL(base.trimEnd('/') + "/rest/v1/" + path).openConnection() as HttpURLConnection
            c.setRequestProperty("apikey", key)
            c.setRequestProperty("Authorization", "Bearer $key")
            c.setRequestProperty("Accept-Profile", "api")
            c.setRequestProperty("Range", "$start-${start + 999}")
            c.setRequestProperty("Range-Unit", "items")
            c.connectTimeout = 30_000
            c.readTimeout = 90_000
            val body = c.inputStream.bufferedReader().use { it.readText() }
            val page = JSONArray(body)
            for (i in 0 until page.length()) all.put(page.getJSONObject(i))
            if (page.length() < 1000) break
            start += 1000
        }
        return all
    }

    @Test
    fun replayTheWholeDoseMap() {
        val url = credential("CLINICAL_URL")
        // The dose views live in the unified project's api schema and answer to that project's
        // key; the retired clinical project's key answers 401 here (measured 2026-12-10).
        val key = credential("PD_API_KEY")
        assumeTrue("CLINICAL_URL and PD_API_KEY are not available to this JVM",
            url != null && key != null)

        val map = rows(url!!, key!!,
            "dose_product_public?select=product_id,rule_key,rule_applies,form_class,strength_ratio," +
                "strength_mg_per_unit&order=product_id")
        val ruleRows = rows(url, key, "dose_rule_public?select=*&order=id")

        val byIngredient = HashMap<String, MutableList<DoseRule>>()
        for (i in 0 until ruleRows.length()) {
            val r = ClinicalReference.parseRule(ruleRows.getJSONObject(i))
            byIngredient.getOrPut(r.ingredientKey.lowercase()) { ArrayList() }.add(r)
        }

        var inMap = 0
        var notApplicable = 0
        var atGate = 0
        var printing = 0
        val mapFalseIds = ArrayList<Long>()
        val gateDarkIds = ArrayList<Long>()
        val evidence = ArrayList<String>()

        for (i in 0 until map.length()) {
            val row = map.getJSONObject(i)
            inMap++
            val id = row.optLong("product_id")
            if (!row.optBoolean("rule_applies", false)) {
                notApplicable++
                mapFalseIds.add(id)
                continue
            }
            atGate++
            val formClass = row.optString("form_class")
            val unitStrength = if (row.isNull("strength_mg_per_unit")) null else row.optDouble("strength_mg_per_unit")
            val ratio = if (row.isNull("strength_ratio")) null else row.optString("strength_ratio")
            val ingredient = row.optString("rule_key").lowercase()
            val approved = (byIngredient[ingredient] ?: emptyList()).filter { it.isApproved }
            val picked = ClinicalReference.selectRules(approved, formClass, unitStrength, ratio)
            if (picked.isEmpty()) {
                gateDarkIds.add(id)
                continue
            }
            printing++
            if ("$ingredient/$unitStrength" in EVIDENCE) {
                evidence.add("  %d %s %s mg -> rule %d %s".format(
                    id, ingredient, unitStrength, picked.first().id, picked.first().indicationKey))
            }
        }

        println("DOSE MAP REPLAY - shipped selectRules + strengthFits")
        println("  rows in dose_product_public : $inMap")
        println("  rule_applies = false        : $notApplicable")
        println("  reaching the gate           : $atGate")
        println("  printing                    : $printing")
        println("  resolving nothing           : ${atGate - printing}")
        println("  total dark                  : ${inMap - printing}")
        println("evidence rows (the strength-sensitive groups in dispute):")
        evidence.forEach { println(it) }
        println("rule_applies = false ids (${mapFalseIds.size}): " + mapFalseIds.joinToString(","))
        println("gate dark ids (${gateDarkIds.size}): " + gateDarkIds.joinToString(","))

        assertTrue("the report must add up", inMap == notApplicable + atGate)
        assertTrue("at least one row must print", printing > 0)
    }

    private companion object {
        /** rivaroxaban 2.5, ketoprofen 150 and omeprazole 10 are the three groups a wrong
         *  predicate moves, so their resolved rule is printed beside the counts. */
        val EVIDENCE = setOf("rivaroxaban/2.5", "ketoprofen/150.0", "omeprazole/10.0")
    }
}
