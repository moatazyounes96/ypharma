package com.younes.pharmadex.data

/**
 * The same URL with a buster appended.
 *
 * Nothing between the phone and the worker is ours to trust: a carrier proxy, a corporate cache or
 * Cloudflare itself can answer a manifest that has already been replaced. The pricing agent's report
 * of 23 Dec 2026 is exactly that happening: `medicines.version.txt` asked for bare answered
 * 2026122014 - three published versions behind - while the same path with a query answered
 * 2026122317. A version file that names an old build is why a screen can sit there saying "up to
 * date" while the phone is behind.
 *
 * Every version read goes through this, and `CacheBustTest` walks the parts to prove it.
 */
internal fun bustUrl(url: String, tag: String): String =
    url + (if (url.contains('?')) "&" else "?") + "v=" + tag
