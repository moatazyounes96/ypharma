package com.younes.pharmadex

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.younes.pharmadex.data.CloudCatalogRepository
import com.younes.pharmadex.data.CloudCatalogRepository.HomeSlide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The three states the home slider has to tell apart, and the rule that separates them:
 * the platform is the only source of truth, an empty answer is the admin's decision, and a failed
 * read is not a decision at all.
 */
@RunWith(AndroidJUnit4::class)
class HomeSlidesStateTest {

    private fun slide(id: String, order: Int = 0) = HomeSlide(
        id = id,
        sortOrder = order,
        titleEn = "Title $id",
        titleAr = "عنوان $id",
        bodyEn = "Body $id",
        bodyAr = null,
        imageUrl = "https://example.test/$id.png",
        target = "feature:dose_calculator",
    )

    private val seeded = listOf(slide("a", 10), slide("b", 20), slide("c", 30), slide("d", 40))

    // 1. fresh install: the platform answered with its seeded rows, so those rows show
    @Test fun thePlatformsAnswerIsWhatShows() {
        assertEquals(seeded, CloudCatalogRepository.decideHomeSlides(null, seeded))
    }

    // 2. all-hidden: the platform answered with nothing, and nothing is what shows - the cache from
    //    earlier must not be resurrected over an explicit admin decision
    @Test fun anEmptyAnswerIsTheAdminsDecisionAndIsNotOverridden() {
        val shown = CloudCatalogRepository.decideHomeSlides(seeded, emptyList())
        assertTrue("an all-hidden table must show nothing, got $shown", shown.isEmpty())
    }

    // 3. failed read: not a decision, so the last known good list stays on screen
    @Test fun aFailedReadKeepsTheLastKnownGoodList() {
        assertEquals(seeded, CloudCatalogRepository.decideHomeSlides(seeded, null))
    }

    // 3b. failed read with nothing ever read: nothing to show, and no invented default
    @Test fun aFailedReadWithNoCacheShowsNothing() {
        assertTrue(CloudCatalogRepository.decideHomeSlides(null, null).isEmpty())
    }

    // 3c. never reached the platform and nothing cached: the pack's own slides keep the rail alive
    @Test fun thePacksOwnSlidesCoverAPhoneThatNeverReachedThePlatform() {
        assertEquals(seeded, CloudCatalogRepository.decideHomeSlidesWithPack(null, null, seeded))
    }

    // 3d. the platform answered with nothing: the pack must not resurrect the rail over that
    @Test fun anEmptyPlatformAnswerBeatsThePacksOwnSlides() {
        val shown = CloudCatalogRepository.decideHomeSlidesWithPack(seeded, emptyList(), seeded)
        assertTrue("an all-hidden table must still show nothing, got $shown", shown.isEmpty())
    }

    // 3e. a failed read keeps the cache, and only a phone with no cache ever sees the pack's rows
    @Test fun aFailedReadPrefersTheCacheOverThePack() {
        val packed = listOf(slide("z", 90))
        assertEquals(seeded, CloudCatalogRepository.decideHomeSlidesWithPack(seeded, null, packed))
    }

    // the cache round-trips every field the card draws, so a cached slide is the same card
    @Test fun theCacheRoundTripsEveryField() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CloudCatalogRepository.writeCachedHomeSlides(ctx, seeded)
        assertEquals(seeded, CloudCatalogRepository.readCachedHomeSlides(ctx))
    }

    // and an empty successful read overwrites the cache, so the next failure keeps the section hidden
    @Test fun anEmptyAnswerOverwritesTheCache() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        CloudCatalogRepository.writeCachedHomeSlides(ctx, seeded)
        CloudCatalogRepository.writeCachedHomeSlides(ctx, emptyList())
        assertEquals(emptyList<HomeSlide>(), CloudCatalogRepository.readCachedHomeSlides(ctx))
    }

    @Test fun noCacheReadsAsNull() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("pd_home_slides", Context.MODE_PRIVATE).edit().clear().commit()
        assertNull(CloudCatalogRepository.readCachedHomeSlides(ctx))
    }
}
