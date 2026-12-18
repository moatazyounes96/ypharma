package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.LocalPushInbox
import com.younes.pharmadex.ui.screens2.NotifCategory
import com.younes.pharmadex.ui.screens2.classifyNotification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * The Updates tab had no writer: the only thing a newer pack did was post a system notification,
 * which the Notifications screen cannot see. This pins the row that closes that gap - one per
 * version, classified as an update, with the size in its body.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "ar-rEG-w390dp-h1400dp-port-mdpi-keyshidden-nonav")
class UpdateOfferRowTest {

    private lateinit var ctx: Context

    @Before
    fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        LocalPushInbox.deleteAll(ctx)
    }

    @Test
    fun anOfferedVersionLandsInTheUpdatesTab() {
        val inserted = CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.2 ميجابايت", arabic = true)
        assertTrue("the row was written", inserted)
        val row = LocalPushInbox.list(ctx).single()
        assertEquals(NotifCategory.UPDATE, classifyNotification(row.kind, row.title))
        assertTrue("the size is in the body: ${row.body}", row.body.contains("3.2"))
        assertEquals("data_update", row.kind)
    }

    @Test
    fun theSameVersionIsOneRowHoweverManyTimesItIsChecked() {
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.2 MB", arabic = false)
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.2 MB", arabic = false)
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.2 MB", arabic = false)
        assertEquals("one row for one version", 1, LocalPushInbox.list(ctx).size)
    }

    @Test
    fun aNewerVersionIsItsOwnRow() {
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121804L, sizeText = "3.2 MB", arabic = false)
        CatalogueAutoUpdate.recordUpdateOffer(ctx, version = 2026121805L, sizeText = "3.3 MB", arabic = false)
        assertEquals("two versions, two rows", 2, LocalPushInbox.list(ctx).size)
    }
}
