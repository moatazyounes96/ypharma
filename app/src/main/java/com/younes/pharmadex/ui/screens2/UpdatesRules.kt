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
