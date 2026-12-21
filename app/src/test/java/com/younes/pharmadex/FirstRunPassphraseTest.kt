package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.DeviceDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Collections
import java.util.concurrent.CountDownLatch

/**
 * The first run downloads its packs concurrently, and every part encrypts its copy with the one
 * database passphrase. That accessor used to be a bare read-then-write, so two parts could both find
 * nothing stored, both mint a different 32-byte key and both write; the last write won, and the other
 * part's encrypted copy was left keyed with a passphrase nothing on the phone held any more. It could
 * never be opened again, and its card stayed at "Encrypt: pending" for good while the parts that won
 * the race finished - which is the shape he reported: Medicines and Interactions done, Dose rules and
 * Company logos never (his QA, 21 Dec 2026).
 *
 * This is the host harness for that: eight threads start together on a cleared store, forty times,
 * and the whole round must produce exactly one passphrase. Before the lock it produced more than one
 * as soon as two threads interleaved; with it, one is the only possible answer.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FirstRunPassphraseTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Test
    fun everyPartOfOneRunGetsOnePassphrase() {
        val mint = DeviceDb::class.java
            .getDeclaredMethod("getOrCreateDbPassphrase", Context::class.java)
            .apply { isAccessible = true }

        repeat(40) { round ->
            ctx.getSharedPreferences("pd_db_cipher_prefs", Context.MODE_PRIVATE)
                .edit().clear().commit()

            val seen = Collections.synchronizedSet(LinkedHashSet<String>())
            val failures = Collections.synchronizedList(ArrayList<Throwable>())
            val gate = CountDownLatch(1)
            val threads = (1..8).map {
                Thread {
                    try {
                        gate.await()
                        (mint.invoke(DeviceDb, ctx) as String?)?.let { s -> seen.add(s) }
                    } catch (t: Throwable) {
                        failures.add(t)
                    }
                }.also { t -> t.isDaemon = true; t.start() }
            }
            gate.countDown()
            threads.forEach { it.join(10_000) }

            assertTrue("round $round: a thread threw ${failures.firstOrNull()}", failures.isEmpty())
            assertEquals(
                "round $round minted ${seen.size} passphrases for one run: $seen",
                1,
                seen.size,
            )
            assertEquals("round $round stored a different passphrase than it minted", 1, seen.size)
        }
    }
}
