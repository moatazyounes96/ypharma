package com.younes.pharmadex.data

/**
 * The leaflet heading rule, in the data layer.
 *
 * It lives here rather than in the detail screen because two stages need it: the line-merge step
 * (LeafletText.normalize) must not glue a heading to the paragraph under it, and the screen draws a
 * line the rule recognises with the section-head style. Both call this one rule, so a heading cannot
 * be a heading in one place and body text in the other.
 */
/** Numbered section markers inside a leaflet: "Week 1", "Step 2", "الأسبوع 1", "الخطوة 3". */
internal val LEAFLET_SECTION_MARKER = Regex(
    "^\\s*(?:ال)?(?:أسبوع|اسبوع|شهر|يوم|خطوة|مرحلة|جرعة|week|step|day|month|phase|stage|dose)\\s*[0-9\\u0660-\\u0669]{1,2}\\s*$",
    RegexOption.IGNORE_CASE
)

/** Lines that name what follows them: "How to take X.", "كيفية تناول X.", "Dosage", "Administration". */
internal val LEAFLET_HOW_HEADING = Regex(
    "^\\s*(?:كيفية|طريقة|how to|method of|directions)\\b",
    RegexOption.IGNORE_CASE
)

internal val LEAFLET_TITLE_OPENER = Regex(
    "^\\s*(?:كيفية|طريقة|الاستعمال|الاستخدام|الجرعة|التحذيرات|ملاحظات|how to|method of|directions|administration|dosage|usage)\\b",
    RegexOption.IGNORE_CASE
)

internal val LEAFLET_LEADING_NUM = Regex("^[0-9\u0660-\u0669]{1,2}[.)]?\\s+")

/** A number that stands on its own, not the digit inside a name like "V2-Receptor". */
internal val LEAFLET_STANDALONE_NUM = Regex(
    "(?<![A-Za-z\\u0600-\\u06FF])[0-9\\u0660-\\u0669]+(?:[.,][0-9\\u0660-\\u0669]+)?(?![A-Za-z\\u0600-\\u06FF])"
)

/** Units and measures: a line that starts with one is a dosing-table cell, never a title. */
internal val LEAFLET_UNIT_FIRST = Regex(
    "^(?:kg|kgs|ml|mgs?|g|gm|gms|mcg|\u00b5g|iu|units?|tabs?|tablets?|caps?|capsules?|drops?|puffs?|sprays?|sachets?|vials?|ampoules?|suppositories|times?|hours?|days?|weeks?|months?|years?|%|\u0643\u062c\u0645|\u0643\u062c|\u0645\u0644|\u0645\u062c\u0645|\u062c\u0645|\u0645\u064a\u0643\u0631\u0648\u062c\u0631\u0627\u0645|\u0648\u062d\u062f\u0629|\u0648\u062d\u062f\u0627\u062a|\u0623\u0642\u0631\u0627\u0635|\u0642\u0631\u0635|\u0643\u0628\u0633\u0648\u0644\u0627\u062a|\u0643\u0628\u0633\u0648\u0644\u0629|\u0646\u0642\u0627\u0637|\u0642\u0637\u0631\u0627\u062a|\u0628\u062e\u0627\u062a|\u0623\u0643\u064a\u0627\u0633|\u0643\u064a\u0633|\u0623\u0645\u0628\u0648\u0644\u0627\u062a|\u0641\u064a\u0627\u0644|\u0644\u0628\u0648\u0633|\u0645\u0631\u0627\u062a|\u0645\u0631\u0629|\u0633\u0627\u0639\u0627\u062a|\u0633\u0627\u0639\u0629|\u0623\u064a\u0627\u0645|\u064a\u0648\u0645|\u0623\u0633\u0627\u0628\u064a\u0639|\u0623\u0633\u0628\u0648\u0639|\u0623\u0634\u0647\u0631|\u0634\u0647\u0631|\u0633\u0646\u0648\u0627\u062a|\u0633\u0646\u0629)(?![A-Za-z\\u0600-\\u06FF])",
    RegexOption.IGNORE_CASE
)

/**
 * A numbered heading written into the source: "1 Pregnancy", "3 V2-Receptor Agonist", "2 الإرضاع".
 * Not a dosing-table cell: "10 kg", "5 ml", "10 كجم", "9 (83)", "7 to 10", "10 – 50 ml/min" all start
 * with a number and are not titles, so the number must be followed by a letter, not a unit or a measure,
 * with no standalone number and no parenthesis after it. (153 products, 49,086 lines: 174 -> 16.)
 */
internal fun leafletNumberedTitle(s: String): Boolean {
    val m = LEAFLET_LEADING_NUM.find(s) ?: return false
    if (m.range.first != 0) return false
    val rest = s.substring(m.range.last + 1).trim()
    if (rest.isEmpty() || !rest[0].isLetter()) return false
    if (LEAFLET_UNIT_FIRST.containsMatchIn(rest)) return false
    if (LEAFLET_STANDALONE_NUM.containsMatchIn(rest)) return false
    if (rest.contains('(') || rest.contains(')')) return false
    return true
}

/** Standard leaflet section words that carry no punctuation and would otherwise read as a list item. */
internal val LEAFLET_SECTION_WORDS = setOf(
    "risk summary", "animal data", "carcinogenesis", "mutagenesis", "impairment of fertility",
    "pregnancy", "lactation", "fertility", "breast-feeding", "breastfeeding",
    "angiotensin receptor blockers", "potassium sparing diuretics",
    "strong cyp3a blockers", "moderate cyp3a blockers", "strong cyp3a inducers", "do never use",
    "ملخص المخاطر", "البيانات", "بيانات الحيوان", "السرطنة", "الطفرات", "الحمل",
    "الرضاعة الطبيعية", "ضعف الخصوبة", "الخصوبة"
)

internal fun leafletIsSectionWord(s: String): Boolean {
    val t = s.replace(Regex("^[0-9\\u0660-\\u0669]{1,2}\\s+"), "").trim().lowercase()
    return t in LEAFLET_SECTION_WORDS
}

internal fun leafletAllCaps(s: String): Boolean {
    val letters = s.filter { it.isLetter() }
    if (letters.length < 4) return false
    if (s.any { it.isDigit() }) return false
    return letters.count { it.isUpperCase() } >= 0.8 * letters.length
}

/**
 * A line inside a leaflet body that is a heading, not an item: it renders bold and with no bullet dot,
 * while every ordinary bullet keeps its dot and its inset. Text is never rewritten - the line keeps its
 * words and its trailing colon. (Moa, msg 63547547 and 63549855.)
 *
 * Validated against 153 products (119 medicines, 34 cosmetics), 2038 leaflet sections, 49,086 body lines,
 * Arabic and English: 5,424 lines become headings - 5,211 by the colon alone, 120 by a standard section
 * word, 42 by a title opener, 28 short category titles, 16 numbered titles, 7 ALL-CAPS titles. About 6 of
 * the 5,424 are judged wrong (0.1%), all of them table labels rather than prose. The rule still misses
 * roughly 730 genuine headings that carry no colon and no section word - indication names, drug names as
 * interaction headings, organ-class labels - because in plain text those have the shape of list items.
 * The rule, in order:
 *  1. it ends with a colon - a lead-in to the list under it;
 *  2. it is a numbered section marker on its own - "Week 1", "الأسبوع 2";
 *  3. it is an ALL-CAPS title, up to 60 characters;
 *  4. it is a standard leaflet section word on its own - "Risk Summary", "ملخص المخاطر";
 *  5. it opens with a title word and stays short - "How to take Yasmin.", "كيفية بدء Yasmin.";
 *  6. it is a numbered title written into the source - "1 Pregnancy", "3 V2-Receptor Agonist";
 *  7. it is a short category title joined by & / "and" "و" - "Warnings & Precautions".
 * A line with a colon and more text after it, or one that ends a sentence or trails off with a comma, is
 * prose and stays a bullet. The previous 48-character cap ran before the colon test, which is why the
 * 57-character Arabic lead-in was still bulleted on 1.0.142.
 */
internal fun looksLikeHeading(t: String, prev: String? = null): Boolean {
    val s = t.trim().trimEnd('*').trim()
    if (s.isEmpty()) return false
    // A whole paragraph cannot be a heading: merged leaflet lines arrive from the database ending
    // in ":" (Moa's 500-drug sweep, 6 Dec 2026). The rules below already use 60 as the ceiling.
    if (s.endsWith(":") || s.endsWith("：") || s.endsWith("\u061B")) {
        if (s.length <= 60) return true
        // Length alone must not disqualify a heading: a genuine long sub-heading ends in the colon
        // with no sentence terminator and no second colon before it, while a merged paragraph that
        // runs into its list lead-in carries one or the other (Moa's 500-drug sweep, 6 Dec 2026).
        val body = s.dropLast(1)
        val secondColon = body.any { it == ':' || it == '：' || it == '\u061B' }
        val terminator = body.contains(". ") || body.contains("!") ||
            body.contains("\u061F") || body.contains("\u061B ")
        if (!secondColon && !terminator) return true
    }
    if (LEAFLET_SECTION_MARKER.matches(s)) return true
    if (s.length <= 60 && leafletAllCaps(s)) return true
    // A standard section word on its own line: "Risk Summary", "ملخص المخاطر". A full stop keeps it prose,
    // which is what separates a heading from the same word used as a contraindication item ("Pregnancy.").
    if (s.length <= 48 && leafletIsSectionWord(s) &&
        !(s.endsWith(".") || s.endsWith("!") || s.endsWith("?") || s.endsWith("\u061F"))) return true
    if (s.length > 48) return false
    val words = s.split(Regex("\\s+")).count { it.isNotBlank() }
    val prose = s.dropLast(1).any { it == ':' || it == '\u061B' } || s.endsWith(",") || s.endsWith("\u060C")
    val endsSentence = s.endsWith(".") || s.endsWith("!") || s.endsWith("?") || s.endsWith("\u061F")
    // "How to take Priligy." is a title even with its full stop; "الاستخدام المتزامن للفيبرات." is a
    // wrap fragment, so every other opener line has to be free of sentence punctuation to count.
    if (words <= 6 && LEAFLET_TITLE_OPENER.containsMatchIn(s) &&
        (!endsSentence || LEAFLET_HOW_HEADING.containsMatchIn(s))) return true
    if (endsSentence) return false
    if (words <= 6 && leafletNumberedTitle(s)) return true
    val prevOk = prev == null || prev.trim().let {
        it.endsWith(".") || it.endsWith(":") || it.endsWith("!") || it.endsWith("?") || leafletAllCaps(it)
    }
    val category = s.contains("&") || s.contains("/") || s.contains(" and ") || s.contains(" أو ") || s.contains(" و ")
    if (!category || words > 6 || s.first().isLowerCase()) return false
    if (s.any { it.isDigit() } || s.contains('(') || LEAFLET_UNIT_FIRST.containsMatchIn(s)) return false
    return prevOk
}
