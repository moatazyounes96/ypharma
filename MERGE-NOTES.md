# Merge notes (pharmadex 0.1.49.1 source + old APK)

Compared every binary asset the source needs (6 fonts, 10 splash webp, 3 logo png, 5 launcher
foreground png) against the old APK: all 24 are byte-identical. Nothing needed to be taken from the APK.
The APK also holds 8 retired fonts (ypui, Rubik, Space Grotesk, Playfair) that the new source no
longer uses; they were left out on purpose.

Added/fixed for building:
- gradle/wrapper/gradle-wrapper.jar (official Gradle 8.7.0) was missing.
- gradlew and gradlew.bat replaced with the official 8.7.0 scripts (the old gradlew started with a BOM and a stub).
- CI workflow moved to .github/workflows/android.yml, and one misplaced key (if-no-files-found) fixed.
- .gitignore added.

Still needed from you (not in any file I had):
- Repo secrets: SUPABASE_PRIMARY_URL, SUPABASE_PRIMARY_ANON_KEY, SUPABASE_SECONDARY_URL,
  SUPABASE_SECONDARY_ANON_KEY, AUTH_URL, AUTH_PUBLISHABLE_KEY (see local.properties.example).
- Optional signing: ci/generate-keystore.sh, then the 4 ANDROID_KEY* secrets. Without them the release APK stays unsigned; the debug APK is enough for testing.
Not built or tested here (no Android SDK).
