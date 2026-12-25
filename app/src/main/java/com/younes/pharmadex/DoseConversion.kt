package com.younes.pharmadex

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The one place a dose becomes "how many tablets" or "how many ml".
 *
 * His spec (25 Dec 2026) asks for a single pure function used by every screen and reminder:
 *  - tablets and capsules are whole, because the pack does not say a tablet may be split;
 *  - a liquid is millilitres to 0.1;
 *  - rounding never pushes the dose over a cap, and a count is never forced up to 1;
 *  - a count that is zero, or more than 10% away from the dose it came from, is not shown at all -
 *    the card says the product's strength does not fit and gives the milligrams instead;
 *  - with no strength on the product there is no conversion, only milligrams.
 */
object DoseConversion {

    /** More than this and the product's strength does not fit the dose. */
    private const val MAX_ROUNDING_GAP = 0.10

    sealed class Result {
        /** [count] tablets, or [ml] millilitres, on top of the dose in [mg]. */
        data class Amount(val mg: Double, val count: Int? = null, val ml: Double? = null) : Result()

        /** The strength of this product cannot carry the dose: show the milligrams and say so. */
        data class StrengthDoesNotFit(val mg: Double) : Result()

        /** No strength or concentration on the product: milligrams only. */
        data class MilligramsOnly(val mg: Double) : Result()
    }

    fun convert(
        mg: Double,
        unitStrengthMg: Double?,
        concentrationMgPerMl: Double?,
        isSolid: Boolean,
        capMg: Double? = null,
    ): Result {
        if (mg <= 0.0) return Result.MilligramsOnly(mg)

        if (isSolid) {
            val strength = unitStrengthMg?.takeIf { it > 0.0 } ?: return Result.MilligramsOnly(mg)
            val exact = mg / strength
            var count = exact.roundToInt()
            // Never round up past a cap the rule already set.
            if (capMg != null && count * strength > capMg) count = floor(capMg / strength).toInt()
            if (count < 1) return Result.StrengthDoesNotFit(mg)
            val delivered = count * strength
            if (delivered > 0 && abs(delivered - mg) / mg > MAX_ROUNDING_GAP) {
                return Result.StrengthDoesNotFit(mg)
            }
            return Result.Amount(mg = mg, count = count)
        }

        val conc = concentrationMgPerMl?.takeIf { it > 0.0 } ?: return Result.MilligramsOnly(mg)
        val exact = mg / conc
        var ml = (exact * 10).roundToInt() / 10.0
        if (capMg != null && ml * conc > capMg) {
            ml = floor(capMg / conc * 10) / 10.0
        }
        if (ml <= 0.0) return Result.StrengthDoesNotFit(mg)
        val delivered = ml * conc
        if (delivered > 0 && abs(delivered - mg) / mg > MAX_ROUNDING_GAP) {
            return Result.StrengthDoesNotFit(mg)
        }
        return Result.Amount(mg = mg, ml = ml)
    }
}
