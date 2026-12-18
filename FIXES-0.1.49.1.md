# pharmadex — source repair notes for 0.1.49.1

This patch is based on the supplied `pharmadex-0.1.49-src-fixed.zip`. It preserves the existing app architecture and does not invent a medical data service or change the Supabase schema.

## Changes applied

1. **NameIndex retry behavior** — removed the one-shot `started` latch. Cache loading/refresh is serialized with a coroutine Mutex. A failed network refresh no longer permanently disables future refresh attempts; it retries after 15 minutes and preserves a readable stale cache.
2. **Cloud search failure semantics** — shard search now preserves HTTP/transport/JSON failures as failures. If either required catalog shard fails, the repository returns `Resource.Error` instead of presenting an empty result as if the drug did not exist. Prefix-search failures remain non-fatal ranking fallbacks.
3. **Launcher contrast** — changed the adaptive-icon background from white to the existing brand navy so the white foreground mark is visible.
4. **Notification glyph** — added a dedicated 24dp monochrome `ic_notification.xml` and switched both notification builders to it instead of scaling the 108dp adaptive launcher foreground.
5. **Brand Y mark** — `PdLogoY` now references the supplied `pharmadex_y_logo.png` asset rather than rendering the full wordmark in a square icon slot.
6. **Pharmaceutical glyphs** — added a distinct `ThumbDown`, `Blister`, and a vertically oriented suppository glyph. Rectal/vaginal route and blister/strip pack descriptions now resolve to the matching glyphs rather than a capsule.
7. **Community voting UI** — down-vote controls now use the dedicated down glyph rather than rotating the up glyph.
8. **Icon semantics** — replaced the generic route fallback mouth with a route/path glyph, redrew the community secondary figure, adjusted chart centering, and replaced the active-ingredient flask with a molecular-node glyph. The dosage metadata row now uses a tablet icon rather than a lightning bolt.

## Existing issues checked and already fixed in the supplied 0.1.49 tree

- Both adaptive launcher XML files already reference `@drawable/ic_launcher_foreground` (not the missing mipmap resource).
- `PdLogo.kt` already references an existing resource (updated here to the dedicated Y PNG).
- Widget already uses `@drawable/widget_background`; the widget title and drug name are white on a dark background.
- Dosage-form keyword matching already runs before the shared `DosageForms.kindOf` fallback, so the older unreachable-branch finding does not apply to this tree.
- The disinfectant path in this tree has no stray dot.
- The old report `REVIEW-FINDINGS.md` describes a 0.1.48 source tree and is not a reliable current-state checklist for 0.1.49.

## Not safely completed from this source archive alone

1. **Drug–drug interaction service:** production `RemindersRepository` deliberately has no interaction data source and reports the check as failed/unavailable. No documented cloud endpoint, RPC contract, authentication policy, or server-side DDInter table/schema is supplied. Guessing these could produce medically unsafe false negatives. A server contract and verified interaction dataset are required before wiring this.
2. **Supabase server-side anti-abuse policies:** client-side guards are bypassable. The SQL scripts are present, but applying policies requires access to the owner's Supabase project and confirmation of the intended public categories/RPC migration. No remote database changes were made.
3. **Secret rotation:** credentials must be rotated in the owner's Supabase/Auth projects and deployment configuration. This cannot be done by editing this archive.
4. **Build and device verification:** the archive is missing `gradle/wrapper/gradle-wrapper.jar`. No system Gradle installation or Android SDK is available in this environment, so Gradle compilation, unit tests, APK installation, notification rendering, and device behavior could not be verified.

## Required verification on a configured Android build machine

- Restore the official Gradle 8.7 wrapper JAR (or regenerate the wrapper with Gradle 8.7).
- Supply the required local Supabase/Auth properties as documented in `BUILD_GUIDE.md`.
- Run `./gradlew clean assembleDebug testDebugUnitTest`.
- Install on Android and verify launcher icon, notification small icon, widget, medicine search after offline-to-online recovery, and the route/pack/vote glyphs.
- Do not release until the interaction checker has a real validated server-side source and negative/positive interaction test cases pass.
