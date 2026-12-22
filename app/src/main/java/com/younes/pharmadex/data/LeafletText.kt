package com.younes.pharmadex.data

/**
 * Render-time clean-up for catalog leaflet text. Nothing here changes stored data.
 *
 * The catalog's long sections (overdose, warnings, adverse effects, interactions, pregnancy,
 * dosage, pharmacology) were extracted from printed leaflets line by line, and the extractor
 * put a bullet in front of every physical line. A single sentence therefore arrives as two or
 * three bullets, cut mid-clause. Measured over the whole catalog: 94% of the 20,471 rows that
 * have Arabic overdose text carry a bullet on 80% or more of their lines, and 15% of all lines
 * end mid-sentence. Moa approved the merge on 2026-12-06.
 *
 * Two rules, both approved:
 *  - if 80% or more of a section's lines start with a bullet, the bullets are extraction noise
 *    and are stripped; otherwise bullets stay as real list markers.
 *  - a line joins the previous one when the previous line does not end a sentence, or when the
 *    next line starts with a lowercase letter. The second rule is what makes the English text
 *    merge: its extractor put a false full stop at the end of every wrapped line.
 */
object LeafletText {

    private const val BULLET = '•'

    private fun endsSentence(s: String): Boolean {
        val t = s.trimEnd()
        if (t.isEmpty()) return false
        val c = t.last()
        return c == '.' || c == '!' || c == '?' || c == ':' || c == '؛' || c == '»' || c == ')'
    }

    private fun startsLowercase(s: String): Boolean {
        val t = s.trimStart()
        if (t.isEmpty()) return false
        val c = t.first()
        return c.isLetter() && c.isLowerCase()
    }

    /** Attach [next] to [prev], with no space before Arabic punctuation and a space otherwise. */
    private fun join(prev: String, next: String): String {
        val a = prev.trimEnd()
        val b = next.trimStart()
        if (b.isEmpty()) return a
        val first = b.first()
        val glue = if (first == '،' || first == '.' || first == '؛' || first == ':' || first == ')' || first == '»') "" else " "
        return a + glue + b
    }

    /**
     * Merge the PDF line-wrap dump back into sentences. Returns null for blank input so callers
     * keep their existing "is there anything to show" behaviour.
     */
    fun normalize(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty() || text == "null") return null
        val lines = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size <= 1) return lines.firstOrNull()?.trimStart(BULLET)?.trim()

        val bulleted = lines.count { it.startsWith(BULLET) }
        val artifact = bulleted * 10 >= lines.size * 8

        val out = ArrayList<String>(lines.size)
        for (line in lines) {
            val isBullet = line.startsWith(BULLET)
            val body = if (isBullet) line.trimStart(BULLET).trim() else line
            if (body.isEmpty()) continue
            if (out.isEmpty()) {
                out.add(body)
                continue
            }
            val previous = out.last()
            // In artifact mode every line is a fragment, so punctuation alone decides.
            // With real bullets, a bullet starts a new item unless the previous line was cut off.
            // The lowercase rule is the English wrap artifact and applies only to artifact
            // sections; anywhere else a line joins only when the previous one was cut off.
            // A heading is never joined to the paragraph under it. The merge exists to repair wrapped
            // prose, and gluing a sub-heading ("الحمل", "الرضاعة الطبيعية", "الخصوبة") to the sentence
            // below turned the leaflet's own headings into body text (his note, 22 Dec 2026). The same
            // rule the screen uses to draw a head decides it, so the two cannot disagree.
            val continuation = if (looksLikeHeading(previous)) false else if (artifact) {
                !endsSentence(previous) || startsLowercase(body)
            } else {
                !endsSentence(previous)
            }
            if (continuation) {
                // The English extractor put a full stop at the end of every wrapped line, so when
                // the next line starts lowercase that full stop is the wrap, not the sentence.
                // The English extractor put a full stop at the end of every wrapped line, so in an
                // artifact section a lowercase continuation means that stop was the wrap, not the
                // sentence. In a section with real bullets a full stop is a full stop.
                val prev = if (artifact && startsLowercase(body) && previous.endsWith(".")) previous.dropLast(1) else previous
                out[out.size - 1] = join(prev, body)
            } else out.add(body)
        }
        val merged = out.joinToString("\n").replace(Regex("[ \t]{2,}"), " ").trim()
        return merged.ifEmpty { null }
    }

    /**
     * Latin medical terms translated by hand, per Moa's approval of 2026-12-06. Drug and
     * substance names stay Latin, and every code he was unsure about (UGT, OATP, OAT, BCRP)
     * is deliberately absent so it stays as it is. Keys are matched as whole words, case
     * insensitive, in Arabic fields only.
     */
    private val GLOSSARY: List<Pair<String, String>> = listOf(
        "cyp" to "السيتوكروم CYP",
        "auc" to "المساحة تحت المنحنى (AUC)",
        "cmax" to "أقصى تركيز في البلازما (Cmax)",
        "cmin" to "أدنى تركيز في البلازما (Cmin)",
        "tmax" to "زمن الوصول إلى أقصى تركيز (Tmax)",
        "alt" to "إنزيم ناقلة أمين الألانين (ALT)",
        "ast" to "إنزيم ناقلة أمين الأسبارتات (AST)",
        "inr" to "نسبة التطبيع الدولية (INR)",
        "p-gp" to "البروتين الناقل P-gp",
        "ace" to "الإنزيم المحول للأنجيوتنسين (ACE)",
        "qtc" to "فترة QT المصححة (QTc)",
        "egfr" to "معدل الترشيح الكبيبي المقدّر (eGFR)",
        "gfr" to "معدل الترشيح الكبيبي (GFR)",
        "crcl" to "تصفية الكرياتينين (CrCl)",
        "clcr" to "تصفية الكرياتينين (CrCl)",
        "uln" to "الحد الأعلى للطبيعي (ULN)",
        "mic" to "الحد الأدنى للتركيز المثبط (MIC)",
        "dress" to "متلازمة DRESS",
        "sjs" to "متلازمة ستيفنز-جونسون (SJS)",
        "ten" to "انحلال البشرة السمي (TEN)",
        "nms" to "متلازمة الذهان الخبيث (NMS)",
        "child-pugh" to "تصنيف تشايلد-بيو (Child-Pugh)",
        "hmg-coa" to "إنزيم HMG-CoA",
        "hba" to "الهيموغلوبين السكري HbA1c",
        "ldl-c" to "الكوليسترول منخفض الكثافة (LDL-C)",
        "ldl" to "الكوليسترول منخفض الكثافة (LDL)",
        "hdl-c" to "الكوليسترول عالي الكثافة (HDL-C)",
        "hdl" to "الكوليسترول عالي الكثافة (HDL)",
        "cpk" to "إنزيم الكرياتين كيناز (CPK)",
        "anc" to "العدل المطلق للعدلات (ANC)",
        "vte" to "الجلطات الوريدية (VTE)",
        "esrd" to "الداء الكلوي في مرحلة انتهائية (ESRD)",
        "nyha" to "تصنيف NYHA",
        "bmi" to "مؤشر كتلة الجسم (BMI)",
        "pfs" to "البقاء بدون تقدم (PFS)",
        "bid" to "مرتين يوميًا (BID)",
        "ssris" to "مثبطات استرداد السيروتونين الانتقائية (SSRIs)",
        "snris" to "مثبطات استرداد السيروتونين والنورأدرينالين (SNRIs)",
        "nsaids" to "مضادات الالتهاب غير الستيرويدية (NSAIDs)",
        "ppi" to "مثبطات مضخة البروتون (PPIs)",
        "maois" to "مثبطات أكسيداز أحادي الأمين (MAOIs)",
        "maoi" to "مثبط أكسيداز أحادي الأمين (MAOI)",
        "raas" to "نظام الرينين-أنجيوتنسين-الألدوستيرون (RAAS)",
        "meddra" to "قاموس MedDRA",
        "hcv" to "التهاب الكبد الوبائي C",
        "hbv" to "التهاب الكبد الوبائي B",
        "hiv" to "فيروس نقص المناعة البشري (HIV)",
        "dna" to "الحمض النووي DNA",
        "spp" to "أنواع (spp.)",
        "clostridium" to "المطثية العسيرة (Clostridioides difficile)",
        "difficile" to "",
        "streptococcus" to "العقدية (Streptococcus)",
        "pneumoniae" to "الرئوية (pneumoniae)",
        "staphylococcus" to "المكورات العنقودية (Staphylococcus)",
        "aureus" to "الذهبية (aureus)",
        "haemophilus" to "المستدمية (Haemophilus)",
        "influenzae" to "الإنفلونزا (influenzae)",
        "pylori" to "البوابية (pylori)",
        "klebsiella" to "الكليبسيلة (Klebsiella)",
        "pseudomonas" to "الزائفة (Pseudomonas)",
        "enterococcus" to "المكورات المعوية (Enterococcus)",
        "neisseria" to "النيسرية (Neisseria)",
        "enterobacter" to "المعوية (Enterobacter)",
        "proteus" to "المتقلبة (Proteus)"
    )

    private val GLOSSARY_PATTERNS: List<Pair<Regex, String>> by lazy {
        GLOSSARY.map { (k, v) -> Regex("(?<![A-Za-z])" + Regex.escape(k) + "(?![A-Za-z])", RegexOption.IGNORE_CASE) to v }
    }

    /**
     * DISABLED on Moa's instruction of 2026-12-06: every Latin term stays exactly as stored,
     * abbreviations, medical terms and bacterium names alike. The table below is kept only as a
     * record of the review; no replacement runs. Restore by removing the early return.
     */
    fun localizeArabic(raw: String?): String? {
        if (true) return raw?.ifBlank { null }
        val text = raw ?: return null
        if (text.isBlank()) return null
        var out = text
        for ((pattern, arabic) in GLOSSARY_PATTERNS) {
            out = pattern.replace(out, Regex.escapeReplacement(arabic))
        }
        // An entry that maps to "" exists only to drop a Latin word already carried by its
        // neighbour (the species half of a bacterium name).
        return out.replace(Regex("[ \t]{2,}"), " ").replace(Regex(" +([،.؛:])"), "$1").trim()
    }

    /** True when a "description" field is really a manufacturer address, not a description. */
    fun looksLikeAddress(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        if (t.isEmpty()) return false
        if (t.contains("شارع") || t.contains("Street") || t.contains("St.") || t.contains("Road")) return true
        // A postal code next to a country name, e.g. "51368 ليفركوزن، ألمانيا".
        return Regex("\\d{4,5}").containsMatchIn(t) && Regex("(ألمانيا|مصر|فرنسا|إيطاليا|أمريكا|الهند|سويسرا|بريطانيا|إسبانيا|بلجيكا|النمسا|السويد|الدنمارك|هولندا|اليابان|الصين|الأردن|السعودية|الإمارات)").containsMatchIn(t)
    }

    /** A therapeutic-class value that carries no class: "(", "-", "•" and the like. */
    fun isStubClass(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        return t.length <= 3
    }

    /** Strip extraction bullets and stray brackets from an ATC line. */
    fun cleanAtc(raw: String?): String? {
        val text = normalize(raw) ?: return null
        val cleaned = text
            .replace(Regex("(?m)^\\s*[•\\-]\\s*"), "")
            .replace("(", " ")
            .replace(")", " ")
            .replace(Regex("[ \t]{2,}"), " ")
            .trim()
        return cleaned.ifEmpty { null }
    }

    private fun trimZeros(s: String): String {
        if (!s.contains('.')) return s
        var t = s.trimEnd('0')
        if (t.endsWith('.')) t = t.dropLast(1)
        return t.ifEmpty { "0" }
    }

    /**
     * The strength figure as the leaflet prints it, minus trailing zeros. It used to convert the
     * digits to Arabic-Indic, which was a second converter beside ArNum; numerals are Western in both
     * languages (Moa, 10 Dec), so the only job left is trimming.
     */
    private fun toArabicDigits(s: String): String = trimZeros(s)

    private fun splitIngredients(raw: String?): List<String> =
        raw?.trim().orEmpty()
            .split('+', '،', ',')
            .flatMap { it.split(Regex("\\s+و\\s*")) }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "null" }

    private data class Dose(val amount: String, val unit: String)

    private fun parseDoses(raw: String?): List<Dose> {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return emptyList()
        val re = Regex("([0-9]+(?:[.,][0-9]+)?)\\s*(مجم|ملجم|جم|ميكروجرام|ميكروغرام|وحدة دولية|وحدة|mg|mcg|µg|g|IU|ml|مل)", RegexOption.IGNORE_CASE)
        return re.findAll(text).map { m ->
            Dose(m.groupValues[1].replace(',', '.'), m.groupValues[2])
        }.toList()
    }

    private fun unitAr(unit: String): String = when (unit.lowercase()) {
        "mg" -> "مجم"
        "mcg", "µg" -> "ميكروجرام"
        "g" -> "جم"
        "iu" -> "وحدة دولية"
        "ml", "مل" -> "مل"
        else -> unit
    }

    /**
     * The strength sentence Moa asked for: "٣ مجم من <ingredient> و٣ مجم من <ingredient>".
     * Only built when the number of doses matches the number of ingredients; otherwise the
     * caller falls back to the catalog's own composition sentence, and hides the line when
     * that is missing too. Nothing is invented.
     */
    fun strengthSentence(ingredientsAr: String?, strengthAr: String?, compositionAr: String?): String? {
        val names = splitIngredients(ingredientsAr)
        val doses = parseDoses(strengthAr)
        // The strength line can carry more numbers than there are actives: Yasmin lists the two
        // actives (0.030 mg ethinylestradiol, 3 mg drospirenone) and then the lactose content
        // (46 mg / 48.17 mg). The actives come first, so the first N numbers are the ones that pair.
        if (names.size >= 2 && doses.size >= names.size) {
            val parts = names.indices.map { i ->
                toArabicDigits(doses[i].amount) + " " + unitAr(doses[i].unit) + " من " + names[i]
            }
            return parts.joinToString(" و")
        }
        // A single ingredient keeps its own strength in the summary chip; the section shows the
        // catalog sentence when there is one.
        val comp = compositionAr?.trim()?.takeIf { it.isNotBlank() && it != "null" }
        if (comp != null) return comp
        return if (names.size == 1 && doses.size == 1) {
            toArabicDigits(doses[0].amount) + " " + unitAr(doses[0].unit) + " من " + names[0]
        } else null
    }

    /** The first ingredient name, used to tell whether a catalog sentence already names it. */
    fun firstIngredient(raw: String?): String? = splitIngredients(raw).firstOrNull()
}
