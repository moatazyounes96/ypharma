package com.younes.pharmadex.data

/**
 * The dose calculator's release gate, as the owner decided it on 13 December 2026.
 *
 * His rule, in his words: a lock must propagate offline, an unlock must be confirmed by the server.
 * So this is a one-way latch with an expiry, not a flag:
 *
 *  - **Locked is sticky.** Once the server says locked, the calculator stays off on that phone even
 *    with no network, and nothing local can turn it back on. That is the point: a wrong dose rule
 *    that cannot be switched off on other people's phones is worse than a calculator that is off.
 *  - **Unlocked is a lease.** The server says unlocked, the app opens the calculator and records the
 *    moment it was confirmed. The lease lasts [LEASE_MILLIS] (a week). If the app cannot re-confirm
 *    before it expires, the calculator closes itself until it can. Offline for a fortnight means off,
 *    not "still open from a fortnight ago".
 *  - **A rolled-back clock does not extend the lease.** The highest wall-clock time ever seen is
 *    stored beside the confirmation. If the phone's clock now reads earlier than that by more than
 *    [CLOCK_TOLERANCE_MILLIS], the time is not trusted, so the lease is treated as expired until the
 *    server confirms again. Moving the clock back is the obvious way to keep an expired unlock alive,
 *    and it is the one attack this has to survive.
 *
 * Everything here is pure: the caller passes the clock, the server's answer and a [Store]. That is
 * what makes the rules testable without a device, and they are rules that must not be re-derived at
 * a call site.
 */
object DoseGate {

    /** How long an unlock survives without a fresh confirmation from the server. */
    const val LEASE_MILLIS: Long = 7L * 24 * 60 * 60 * 1000

    /** How far the clock may disagree with the highest time already seen before it is distrusted. */
    const val CLOCK_TOLERANCE_MILLIS: Long = 24L * 60 * 60 * 1000

    /** What the server last said, and what this phone has seen since. */
    class State(
        /** The last status the server stated: "approved" opens the calculator, anything else closes it. */
        var serverStatus: String? = null,
        /** When that status was confirmed, in wall-clock milliseconds. */
        var confirmedAtMillis: Long = 0L,
        /** The highest wall-clock reading this phone has ever recorded, for rollback detection. */
        var highestSeenMillis: Long = 0L,
    )

    interface Store {
        fun read(): State
        fun write(state: State)
    }

    class MemoryStore(private var state: State = State()) : Store {
        override fun read(): State = State(state.serverStatus, state.confirmedAtMillis, state.highestSeenMillis)
        override fun write(state: State) { this.state = State(state.serverStatus, state.confirmedAtMillis, state.highestSeenMillis) }
    }

    /** The server answered. Record it, and note the clock reading it arrived at. */
    fun applyServerStatus(store: Store, status: String, nowMillis: Long) {
        val s = store.read()
        s.serverStatus = status
        s.confirmedAtMillis = nowMillis
        s.highestSeenMillis = maxOf(s.highestSeenMillis, nowMillis)
        store.write(s)
    }

    /**
     * Is the calculator open right now?
     *
     * Called on every launch and before every calculation, so the answer must be cheap and must never
     * be optimistic: anything unknown reads as closed.
     */
    fun isOpen(store: Store, nowMillis: Long): Boolean {
        val s = store.read()
        // Any call is also a chance to advance the highest clock this phone has seen, so a rollback is
        // caught the moment the clock is wound back, not only when the lease is next checked.
        if (nowMillis > s.highestSeenMillis) {
            s.highestSeenMillis = nowMillis
            store.write(s)
        }
        if (s.serverStatus != "approved") return false
        if (s.confirmedAtMillis <= 0L) return false
        // A clock reading earlier than the highest already seen, by more than the tolerance, is a
        // rollback: the lease cannot be measured, so it is not honoured.
        if (nowMillis + CLOCK_TOLERANCE_MILLIS < s.highestSeenMillis) return false
        val age = nowMillis - s.confirmedAtMillis
        if (age < 0) return false
        return age <= LEASE_MILLIS
    }

    /** Milliseconds left on the lease, or 0 when it is closed. For a card that wants to say so. */
    fun remainingMillis(store: Store, nowMillis: Long): Long {
        if (!isOpen(store, nowMillis)) return 0L
        val s = store.read()
        return (s.confirmedAtMillis + LEASE_MILLIS - nowMillis).coerceAtLeast(0L)
    }
}
