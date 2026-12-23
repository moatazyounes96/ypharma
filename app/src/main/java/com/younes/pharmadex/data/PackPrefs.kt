package com.younes.pharmadex.data

import android.content.Context

/**
 * Which packs the person asked for, kept on the phone so the answer survives a restart.
 *
 * The owner's rule (20 Dec 2026): medicines is required and is shown as required - there is no
 * search without it - and the company logos come with it because they are the only source of the
 * company logos. Interactions, dose rules and prices are on by default, leaflets are off by
 * default. A pack switched off is not a failure: every screen that needs it says «مقفول باختيارك»
 * and puts the switch beside that line, instead of the "not downloaded" wording that reads as a
 * defect.
 */
object PackPrefs {
    private const val FILE = "pd_pack_choice"

    /** True for the packs that cannot be switched off. */
    fun required(part: DeviceDb.Part): Boolean = when (part) {
        // The search index cannot be switched off: a phone without it has no search at all.
        DeviceDb.Part.Medicines, DeviceDb.Part.Logos, DeviceDb.Part.Search -> true
        else -> false
    }

    /** What a fresh install starts with, before the person touches a switch. */
    fun defaultOn(part: DeviceDb.Part): Boolean = when (part) {
        DeviceDb.Part.Medicines,
        DeviceDb.Part.Search,
        DeviceDb.Part.Logos,
        DeviceDb.Part.Interactions,
        DeviceDb.Part.Doses,
        DeviceDb.Part.Images,
        DeviceDb.Part.Prices -> true
        else -> false
    }

    fun isChosen(ctx: Context, part: DeviceDb.Part): Boolean {
        if (required(part)) return true
        return ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean("pack_${part.key}", defaultOn(part))
    }

    fun setChosen(ctx: Context, part: DeviceDb.Part, on: Boolean) {
        if (required(part)) return
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit()
            .putBoolean("pack_${part.key}", on)
            .apply()
    }

    fun chosen(ctx: Context, parts: Collection<DeviceDb.Part>): List<DeviceDb.Part> =
        parts.filter { isChosen(ctx, it) }
}
