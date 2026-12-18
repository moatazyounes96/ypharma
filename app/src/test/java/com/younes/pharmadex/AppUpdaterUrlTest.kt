package com.younes.pharmadex

import com.younes.pharmadex.AppUpdater.isAllowedApkUrl
import com.younes.pharmadex.AppUpdater.resolveApkUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The app_versions row may carry a path rather than a URL.
 *
 * 1.0.1313's row held "releases/pharmadex-1.0.1313.apk", and every step below the check refuses a value
 * that is not an absolute https link to an allowlisted host. So the app read a published build as "no
 * update": the notification opened the updates page, the check failed, and there was no card and no
 * download button to press (owner, 18 Dec 2026). A relative value now resolves against the same Worker
 * base the database packs are fetched from, and a foreign absolute URL is still refused.
 */
class AppUpdaterUrlTest {

    @Test
    fun aRelativePathResolvesToTheWorkerAndPasses() {
        val url = resolveApkUrl("releases/pharmadex-1.0.1313.apk")
        assertEquals("https://pharmadex-leaflet.moatazyounes96.workers.dev/releases/pharmadex-1.0.1313.apk", url)
        assertTrue(isAllowedApkUrl(url))
    }

    @Test
    fun aLeadingSlashIsTolerated() {
        assertEquals(
            "https://pharmadex-leaflet.moatazyounes96.workers.dev/releases/x.apk",
            resolveApkUrl("/releases/x.apk"),
        )
    }

    @Test
    fun anAbsoluteAllowedUrlIsLeftExactlyAsItIs() {
        val absolute = "https://pharmadex-leaflet.moatazyounes96.workers.dev/releases/pharmadex-1.0.1313.apk"
        assertEquals(absolute, resolveApkUrl(absolute))
        assertTrue(isAllowedApkUrl(absolute))
    }

    @Test
    fun aForeignAbsoluteUrlStaysForeignAndIsRefused() {
        val foreign = "https://example.invalid/pharmadex.apk"
        assertEquals(foreign, resolveApkUrl(foreign))
        assertFalse(isAllowedApkUrl(foreign))
    }

    @Test
    fun aCleartextUrlIsNotResolvedIntoOne() {
        // Resolving must never turn a plain http link into an allowed one: the allowlist demands https.
        val cleartext = "http://pharmadex-leaflet.moatazyounes96.workers.dev/releases/x.apk"
        assertEquals(cleartext, resolveApkUrl(cleartext))
        assertFalse(isAllowedApkUrl(cleartext))
    }
}
