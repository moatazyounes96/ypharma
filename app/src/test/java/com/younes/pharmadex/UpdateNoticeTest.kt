package com.younes.pharmadex

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.younes.pharmadex.data.AppUpdateNotifier
import com.younes.pharmadex.data.LocalPushInbox
import com.younes.pharmadex.data.PdTrace
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * The update notice, proven against the notifier that ships.
 *
 * The notice is the only thing that tells him a release exists, so the ways it can be wrong are what
 * matters, not the one way it can be right: it must never announce a build he already has, never
 * announce the same build twice (not on a second launch, not after the six-hour window), never post
 * on a manifest it could not read, and always leave the row the Notifications screen reads. Every
 * refusal leaves a trace line, and each case below asserts that line as well as the silence.
 *
 * The manifest read and the installed version code come from outside the notifier, so this test
 * supplies both and never touches the network or a real phone.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class UpdateNoticeTest {

    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private val installedCode = 1539L // 1.0.231, the build before the notifier shipped
    private val published = AppUpdate(
        versionCode = 1540L,
        versionName = "1.0.232",
        apkUrl = "https://cdn.pharmadex.workers.dev/releases/pharmadex-1.0.232.apk",
        sha256 = "5027d87280a25e0a49001a84c4347f416c577e284ded42fd378640a05bb8c04e",
        sizeBytes = 26937825L,
        notesEn = "The offline badge now says which state the pack is in.",
        notesAr = "شارة قاعدة الأدوية بقت بتقول حالة القاعدة.",
    )

    private val t0 = 1_798_000_000_000L

    @Before
    fun setUp() {
        Locale.setDefault(Locale.ENGLISH)
        PdTrace.init(ctx)
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
            .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        Locale.setDefault(Locale.US)
    }

    private fun notices(): List<Notification> {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return shadowOf(nm).allNotifications.toList()
    }

    private fun traceSince(mark: Int): String {
        val text = PdTrace.file()?.readText().orEmpty()
        return text.drop(mark)
    }

    private fun traceMark(): Int = PdTrace.file()?.readText()?.length ?: 0

    @Test
    fun aNewerVersionIsAnnouncedOnceAndNamesTheRealVersionAndItsNotes() {
        val mark = traceMark()
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(published) }

        val posted = notices()
        assertEquals("one notice, not a stack", 1, posted.size)
        val title = posted[0].extras.getString(Notification.EXTRA_TITLE)
        val body = posted[0].extras.getString(Notification.EXTRA_TEXT)
        assertEquals("New update · 1.0.232", title)
        assertEquals(published.notesEn, body)
        assertTrue(
            "a tapped notice must clear itself",
            posted[0].flags and Notification.FLAG_AUTO_CANCEL != 0,
        )
        assertTrue(traceSince(mark).contains("posted for 1.0.232 (1540)"))
    }

    @Test
    fun theInboxRowTheNotificationsScreenReadsIsWritten() {
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(published) }

        val rows = LocalPushInbox.list(ctx)
        assertEquals(1, rows.size)
        val row = rows[0]
        assertEquals("push-update-1540", row.id)
        assertEquals("New update · 1.0.232", row.title)
        assertEquals(published.notesEn, row.body)
        assertEquals("update", row.kind)
        assertEquals("update", row.target)
        assertEquals(1540, row.versionCode ?: -1)
        assertTrue(row.unread)
        assertEquals(1, LocalPushInbox.unreadCount(ctx))
    }

    @Test
    fun aSecondCallInsideTheWindowSaysNothing() {
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(published) }
        assertEquals(1, notices().size)

        val mark = traceMark()
        AppUpdateNotifier.maybeNotify(ctx, t0 + 60_000L, installedCode) { AppUpdater.Check.Available(published) }

        assertEquals("no second notice", 1, notices().size)
        assertEquals("no second inbox row", 1, LocalPushInbox.list(ctx).size)
        assertEquals("a throttled call writes no line at all", "", traceSince(mark).trim())
    }

    @Test
    fun aSecondCallAfterTheWindowDoesNotAnnounceTheSameVersionAgain() {
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(published) }
        assertEquals(1, notices().size)

        val mark = traceMark()
        val sixHoursLater = t0 + 6L * 60L * 60L * 1000L + 1L
        AppUpdateNotifier.maybeNotify(ctx, sixHoursLater, installedCode) { AppUpdater.Check.Available(published) }

        assertEquals("the same version is never announced twice", 1, notices().size)
        assertEquals(1, LocalPushInbox.list(ctx).size)
        assertTrue(traceSince(mark).contains("already told about 1540"))
    }

    @Test
    fun aManifestThatNamesTheInstalledVersionSaysNothing() {
        val same = published.copy(versionCode = installedCode, versionName = "1.0.231")
        val mark = traceMark()
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(same) }

        assertTrue(notices().isEmpty())
        assertTrue(LocalPushInbox.list(ctx).isEmpty())
        assertTrue(traceSince(mark).contains("nothing to say"))
    }

    @Test
    fun aManifestThatCannotBeReadSaysNothingAndLeavesATrace() {
        val mark = traceMark()
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Failed }

        assertTrue("an unreadable manifest is not an update", notices().isEmpty())
        assertTrue(LocalPushInbox.list(ctx).isEmpty())
        val trace = traceSince(mark)
        assertTrue("the reason must be in the trace, not guessed at", trace.contains("check=Failed installed=1539"))
        assertFalse(trace.contains("posted"))
    }

    @Test
    fun withoutTheNotificationPermissionNothingIsPostedAndTheTraceSaysWhy() {
        shadowOf(ApplicationProvider.getApplicationContext<android.app.Application>())
            .denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val mark = traceMark()
        AppUpdateNotifier.maybeNotify(ctx, t0, installedCode) { AppUpdater.Check.Available(published) }

        assertTrue(notices().isEmpty())
        assertTrue(LocalPushInbox.list(ctx).isEmpty())
        assertTrue(traceSince(mark).contains("no POST_NOTIFICATIONS permission: not posted"))
    }
}
