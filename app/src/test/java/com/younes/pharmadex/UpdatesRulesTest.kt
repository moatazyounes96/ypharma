package com.younes.pharmadex

import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb
import com.younes.pharmadex.ui.screens2.packsStillMissing
import com.younes.pharmadex.ui.screens2.packsToOffer
import com.younes.pharmadex.ui.screens2.pendingPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The updates page and the settings banner draw from one rule each. These are the two things his
 * screenshots of 23 Dec 2026 showed going wrong: a page that said "All up to date" over a card that
 * said "Update ready", and a banner that kept offering a pack the card below it already held.
 */
class UpdatesRulesTest {

    private val live = listOf(
        DeviceDb.Part.Medicines,
        DeviceDb.Part.Search,
        DeviceDb.Part.Leaflets,
        DeviceDb.Part.Interactions,
        DeviceDb.Part.Doses,
    )

    @Test
    fun theSearchIndexIsALivePack() {
        assertTrue("the search index belongs on the updates page", live.contains(DeviceDb.Part.Search))
    }

    @Test
    fun aRequiredPackMissingFromThePhoneIsWaiting() {
        val waiting = pendingPacks(
            live = live,
            newer = emptySet(),
            onDisk = mapOf(DeviceDb.Part.Medicines to true, DeviceDb.Part.Search to false),
            chosen = emptyMap(),
        )
        assertTrue(waiting.contains(DeviceDb.Part.Search))
    }

    @Test
    fun aPackWithANewerVersionFileIsWaiting() {
        val waiting = pendingPacks(
            live = live,
            newer = setOf(DeviceDb.Part.Medicines),
            onDisk = live.associateWith { true },
            chosen = emptyMap(),
        )
        assertEquals(listOf(DeviceDb.Part.Medicines), waiting)
    }

    @Test
    fun anOptionalPackThatIsNotOnThePhoneIsNotWaiting() {
        val waiting = pendingPacks(
            live = live,
            newer = emptySet(),
            onDisk = live.associateWith { true } - DeviceDb.Part.Leaflets,
            chosen = emptyMap(),
        )
        assertTrue("an absent optional pack is not an update", waiting.isEmpty())
    }

    @Test
    fun aDownloadInFlightStillCounts() {
        // The header used to exclude these, and said "All up to date" over a card offering the update.
        val waiting = pendingPacks(
            live = live,
            newer = setOf(DeviceDb.Part.Search),
            onDisk = live.associateWith { true },
            chosen = emptyMap(),
        )
        assertTrue(waiting.contains(DeviceDb.Part.Search))
    }

    @Test
    fun aDeclinedPackIsNotCounted() {
        val waiting = pendingPacks(
            live = live,
            newer = setOf(DeviceDb.Part.Doses),
            onDisk = live.associateWith { true },
            chosen = mapOf(DeviceDb.Part.Doses to false),
        )
        assertTrue(waiting.isEmpty())
    }

    @Test
    fun theBannerDropsALineOnceThatPackIsInstalled() {
        val offer = listOf(
            CatalogueAutoUpdate.Pending(DeviceDb.Part.Search, meta(DeviceDb.Part.Search, 2026122306)),
            CatalogueAutoUpdate.Pending(DeviceDb.Part.Medicines, meta(DeviceDb.Part.Medicines, 2026122306)),
        )
        val still = packsStillMissing(offer) { part ->
            if (part == DeviceDb.Part.Search) 2026122306L else 2026122304L
        }
        assertEquals(listOf(DeviceDb.Part.Medicines), still.map { it.part })
    }

    @Test
    fun theBannerGoesAwayWhenEveryPackIsInstalled() {
        val offer = listOf(CatalogueAutoUpdate.Pending(DeviceDb.Part.Search, meta(DeviceDb.Part.Search, 2026122306)))
        val still = packsStillMissing(offer) { 2026122306L }
        assertTrue("nothing is left to offer", still.isEmpty())
    }

    private fun meta(part: DeviceDb.Part, version: Long) = DeviceDb.Meta(
        version = version,
        bytes = 13_000_956L,
        dbBytes = 69_861_376L,
        sha256 = "",
        built = "2026-12-23",
        file = part.partName,
        codec = "xz",
        dbSha256 = "",
    )

    // ---------------------------------------------------------------- what the chip may say

    /** A version file that offers something, as the check hands it over. */
    private fun offer(version: Long) = DeviceDb.Meta(
        version = version, bytes = 1L, dbBytes = 1L, sha256 = "", built = "2026-12-23",
        file = "", codec = "xz",
    )

    @Test
    fun aPackAlreadyInstalledAtTheOfferedVersionIsNotAnUpdate() {
        // The chip said "Update available" beside v2026122309 while every pack was on 2026122309
        // (his report, 23 Dec 2026).
        val offered = packsToOffer(
            live = live,
            newer = mapOf(DeviceDb.Part.Medicines to offer(2026122309)),
            installed = { 2026122309L },
            onDisk = live.associateWith { true },
            chosen = emptyMap(),
        )
        assertTrue("nothing is waiting: $offered", offered.isEmpty())
    }

    @Test
    fun aPackOfferedNewerThanTheOneOnThePhoneIsAnUpdate() {
        val offered = packsToOffer(
            live = live,
            newer = mapOf(DeviceDb.Part.Medicines to offer(2026122310)),
            installed = { 2026122309L },
            onDisk = live.associateWith { true },
            chosen = emptyMap(),
        )
        assertEquals(listOf(DeviceDb.Part.Medicines), offered)
    }

    @Test
    fun aPackTurnedOffIsNeverOffered() {
        // The leaflet pack is published and 337 MB; he turned it off, so it is not an update.
        val offered = packsToOffer(
            live = live,
            newer = mapOf(DeviceDb.Part.Leaflets to offer(2026122320)),
            installed = { 0L },
            onDisk = live.associateWith { true } - DeviceDb.Part.Leaflets,
            chosen = mapOf(DeviceDb.Part.Leaflets to false),
        )
        assertTrue("the leaflet pack was offered: $offered", offered.isEmpty())
    }

    @Test
    fun aRequiredPackMissingFromThePhoneIsStillOffered() {
        val offered = packsToOffer(
            live = live,
            newer = emptyMap(),
            installed = { 0L },
            onDisk = mapOf(DeviceDb.Part.Medicines to true, DeviceDb.Part.Search to false),
            chosen = emptyMap(),
        )
        assertTrue(offered.contains(DeviceDb.Part.Search))
    }
}
