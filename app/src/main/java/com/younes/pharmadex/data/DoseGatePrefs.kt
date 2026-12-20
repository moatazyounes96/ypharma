package com.younes.pharmadex.data

import android.content.Context

/**
 * Where the dose gate keeps its latch on this phone: the last status the server stated, when it
 * stated it, and the highest wall-clock reading seen. Plain preferences, because the values are three
 * numbers and a word — the rules that matter live in [DoseGate], not in the storage.
 */
class DoseGatePrefs(ctx: Context) : DoseGate.Store {

    private val prefs = ctx.applicationContext.getSharedPreferences("pd_dose_gate", Context.MODE_PRIVATE)

    override fun read(): DoseGate.State = DoseGate.State(
        serverStatus = prefs.getString(KEY_STATUS, null),
        confirmedAtMillis = prefs.getLong(KEY_CONFIRMED, 0L),
        highestSeenMillis = prefs.getLong(KEY_HIGHEST, 0L),
    )

    override fun write(state: DoseGate.State) {
        prefs.edit()
            .putString(KEY_STATUS, state.serverStatus)
            .putLong(KEY_CONFIRMED, state.confirmedAtMillis)
            .putLong(KEY_HIGHEST, state.highestSeenMillis)
            .apply()
    }

    private companion object {
        const val KEY_STATUS = "server_status"
        const val KEY_CONFIRMED = "confirmed_at"
        const val KEY_HIGHEST = "highest_seen"
    }
}
