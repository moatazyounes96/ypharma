package com.younes.pharmadex.data

/**
 * The rules whose number the owner gated on kidney or liver function, and only those.
 *
 * He classified the 347 rules that say "times a day" and also mention renal, hepatic or CrCl on
 * 26 Dec 2026: 48 must not show a number at all (47 with a product behind them), 102 stay visible
 * with the caution line, and 25 are renal-slot rules that must wait for a creatinine value.
 * Only those are listed here, by id, exactly as he marked them, plus ropinirole PD-DOSE-09975
 * that he added on 26 Dec 2026 (its indication says ESRD on haemodialysis and the stored dose is
 * the ordinary starting dose). The condition is not widened by
 * a word match: a drug that merely carries a renal flag is not the same thing as a dose that
 * depends on the kidneys.
 *
 * Generated from his renal-hepatic-block.csv; RenalHepaticGateTest holds the count and the edges.
 */
internal object RenalHepaticGate {

    /** Rules whose number depends on kidney or liver function: text, never a figure. */
    private val GATED: Set<String> = setOf(
        // Added on the owner's decision, relayed by main on 26 Dec 2026: the indication says ESRD on
        // haemodialysis and the stored dose is the ordinary starting dose, so the row itself is wrong.
        "PD-DOSE-09975",
        // The same shape, found by the sweep he asked for on 26 Dec 2026: the indication names
        // dialysis or ESRD and the stored figure is the ordinary label dose, not a dialysis dose.
        "PD-DOSE-09976",   // ropinirole ER 2 mg once a day, indication ESRD on haemodialysis
        "PD-DOSE-09977",   // ropinirole 0.25 mg once a day, RLS, indication ESRD on haemodialysis
        "PD-DOSE-21334",   // oxaprozin 600 mg once a day, indication "Dialysis"
        "PD-DOSE-31260",   // rivaroxaban 15 mg once a day, indication "Dialysis: NVAF, ESRD"
        "PD-CDOSE-02610",
        "PD-CDOSE-02611",
        "PD-CDOSE-02614",
        "PD-DOSE-01280",
        "PD-DOSE-01283",
        "PD-DOSE-03046",
        "PD-DOSE-03047",
        "PD-DOSE-03049",
        "PD-DOSE-03050",
        "PD-DOSE-03051",
        "PD-DOSE-03052",
        "PD-DOSE-03053",
        "PD-DOSE-03054",
        "PD-DOSE-03241",
        "PD-DOSE-03242",
        "PD-DOSE-03915",
        "PD-DOSE-04281",
        "PD-DOSE-04823",
        "PD-DOSE-05747",
        "PD-DOSE-06203",
        "PD-DOSE-06439",
        "PD-DOSE-06440",
        "PD-DOSE-09759",
        "PD-DOSE-09955",
        "PD-DOSE-11848",
        "PD-DOSE-11849",
        "PD-DOSE-11850",
        "PD-DOSE-20936",
        "PD-DOSE-20937",
        "PD-DOSE-20938",
        "PD-DOSE-20939",
        "PD-DOSE-20940",
        "PD-DOSE-20941",
        "PD-DOSE-21692",
        "PD-DOSE-21693",
        "PD-DOSE-21868",
        "PD-DOSE-22689",
        "PD-DOSE-23438",
        "PD-DOSE-23541",
        "PD-DOSE-25703",
        "PD-DOSE-27185",
        "PD-DOSE-27186",
        "PD-DOSE-28870",
        "PD-DOSE-29719",
        "PD-DOSE-30954",
        "PD-DOSE-30955",
        "PD-DOSE-30972",
        "PD-DOSE-30973",
    )

    /** The 25 that are renal-slot rules and must wait for a creatinine value. */
    internal val NEEDS_CREATININE: Set<String> = setOf(
        "PD-CDOSE-05274",
        "PD-DOSE-01281",
        "PD-DOSE-01282",
        "PD-DOSE-01293",
        "PD-DOSE-01294",
        "PD-DOSE-03043",
        "PD-DOSE-03045",
        "PD-DOSE-06201",
        "PD-DOSE-09299",
        "PD-DOSE-12512",
        "PD-DOSE-12649",
        "PD-DOSE-13024",
        "PD-DOSE-15356",
        "PD-DOSE-15358",
        "PD-DOSE-21249",
        "PD-DOSE-21690",
        "PD-DOSE-22227",
        "PD-DOSE-23540",
        "PD-DOSE-25264",
        "PD-DOSE-25699",
        "PD-DOSE-25701",
        "PD-DOSE-26239",
        "PD-DOSE-27182",
        "PD-DOSE-30951",
        "PD-DOSE-30969",
    )

    fun isGated(ruleId: String): Boolean = ruleId in GATED

    fun count(): Int = GATED.size
}
