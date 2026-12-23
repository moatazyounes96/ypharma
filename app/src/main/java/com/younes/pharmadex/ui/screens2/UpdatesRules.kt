package com.younes.pharmadex.ui.screens2

import com.younes.pharmadex.data.CatalogueAutoUpdate
import com.younes.pharmadex.data.DeviceDb

/**
 * The rules the updates page and the settings banner both draw by, kept out of the composables so
 * they can be tested without a phone.
 */

/**
 * The packs that are waiting for something: a version file offering a newer build, or a required
 * pack that is not on the phone at all.
 *
 * A download in flight is deliberately still "waiting". The header used to leave those out, so a
 * pack mid-download made the page say "All up to date" directly above a card that said "Update
 * ready" (his screenshot, 23 Dec 2026). The cards and the header now read one rule.
 */
internal fun pendingPacks(
    live: List<DeviceDb.Part>,
    newer: Set<DeviceDb.Part>,
    onDisk: Map<DeviceDb.Part, Boolean>,
    chosen: Map<DeviceDb.Part, Boolean>,
): List<DeviceDb.Part> = live.filter { p ->
    chosen[p] != false && (newer.contains(p) || (!p.optional && onDisk[p] != true))
}

/**
 * The packs that are actually worth offering right now: [pendingPacks], minus the ones already
 * installed at the version the pack file offers.
 *
 * One rule for both screens. The settings card's chip used to count a retired offer and a leaflet
 * pack the person had turned off, so it said "Update available" beside v2026122309 while the updates
 * page said everything was up to date (his report, 23 Dec 2026). Neither screen decides for itself
 * any more.
 */
internal fun packsToOffer(
    live: List<DeviceDb.Part>,
    newer: Map<DeviceDb.Part, DeviceDb.Meta>,
    installed: (DeviceDb.Part) -> Long,
    onDisk: Map<DeviceDb.Part, Boolean>,
    chosen: Map<DeviceDb.Part, Boolean>,
): List<DeviceDb.Part> = pendingPacks(live, newer.keys, onDisk, chosen).filter { p ->
    val offered = newer[p]?.version ?: 0L
    if (offered > 0L) offered > installed(p) else onDisk[p] != true
}

/**
 * The offer's lines that are still true on this phone: a line leaves the banner as soon as the pack
 * it names is installed at that version or newer, so the banner cannot outlive the download it
 * announced.
 */
internal fun packsStillMissing(
    offer: List<CatalogueAutoUpdate.Pending>,
    installedVersion: (DeviceDb.Part) -> Long,
): List<CatalogueAutoUpdate.Pending> = offer.filter { p ->
    installedVersion(p.part) < p.meta.version
}
