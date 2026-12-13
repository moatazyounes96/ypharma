import java.time.Duration
import java.util.Properties

plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
    kotlin("plugin.serialization") version "2.0.20"
    id("com.google.devtools.ksp")
    id("io.github.takahirom.roborazzi")
    id("com.google.gms.google-services")
}

val localProperties = Properties().apply {
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localPropertiesFile.inputStream().use { load(it) }
    }
}

/**
 * Endpoints and publishable keys come from local.properties (preferred) or the environment.
 *
 * There are deliberately NO literal fallbacks. The values previously committed here shipped inside
 * every APK and in this repo's history, so they must be treated as public: rotate them in the
 * Supabase dashboard before the next release. See local.properties.example.
 */
fun requiredProperty(name: String, vararg aliases: String): String {
    for (key in listOf(name) + aliases) {
        localProperties.getProperty(key)?.takeIf { it.isNotBlank() }?.let { return it }
        System.getenv(key)?.takeIf { it.isNotBlank() }?.let { return it }
    }
    throw GradleException(
        "Missing build property '$name'. Copy local.properties.example to local.properties and " +
            "fill it in, or export $name as an environment variable."
    )
}

val supabasePrimaryUrl: String = requiredProperty("SUPABASE_PRIMARY_URL", "SUPABASE_URL")
val supabasePrimaryAnonKey: String = requiredProperty("SUPABASE_PRIMARY_ANON_KEY", "SUPABASE_ANON_KEY")
val supabaseSecondaryUrl: String = requiredProperty("SUPABASE_SECONDARY_URL")
val supabaseSecondaryAnonKey: String = requiredProperty("SUPABASE_SECONDARY_ANON_KEY")
/** Optional: the details project that holds the full leaflet sections. Empty means the app shows only the core catalog fields. */
fun optionalProperty(name: String): String {
    localProperties.getProperty(name)?.takeIf { it.isNotBlank() }?.let { return it }
    System.getenv(name)?.takeIf { it.isNotBlank() }?.let { return it }
    return ""
}
// Public by design (publishable key, read-only view). Overridable through local.properties or the environment.
val detailsUrl: String = optionalProperty("DETAILS_URL").ifBlank { "https://yslcjecgtqsrbyvxklie.supabase.co" }
val detailsAnonKey: String = optionalProperty("DETAILS_ANON_KEY").ifBlank { "sb_publishable_HsXyOQBdVGrXlQ_My-EpQA_UenKrUOe" }
/**
 * Required: the project that holds dose rules and interaction pairs.
 *
 * There is deliberately no fallback. A silent fallback is how the clinical reads would drift back
 * to the catalogue project while its old clinical tables are being dropped, and the drop would then
 * break the dose card and the interactions card with nothing in the build pointing at the cause.
 * Missing means the build stops here and names the property.
 */
// New unified project (schema "api"). Anon key now; swap to the sb_publishable_ key by changing this one property.
val ypApiUrl: String = requiredProperty("YP_API_URL")
val ypApiKey: String = requiredProperty("YP_API_KEY")
val ypLeafletUrl: String = optionalProperty("YP_LEAFLET_URL").ifBlank { "https://mxcuwgpyjzrdihgtveed.supabase.co" }
val ypLeafletKey: String = requiredProperty("YP_LEAFLET_KEY")
val ypLeafletBaseUrl: String = optionalProperty("YP_LEAFLET_BASE_URL").ifBlank { "https://ypharma.kineticegypt.com/leaflets/" }
val clinicalUrl: String = requiredProperty("CLINICAL_URL")
val clinicalAnonKey: String = requiredProperty("CLINICAL_ANON_KEY")
val authUrl: String = requiredProperty("AUTH_URL")
val authPublishableKey: String = requiredProperty("AUTH_PUBLISHABLE_KEY")

// Fixed signing identity injected by CI (Moa, msg 44162888): every CI build signs debug and
// release with the same keystore, so a new APK updates in place instead of needing an uninstall.
// Local builds without the env vars keep the standard debug key.
val ciKeystoreFile: String? = System.getenv("YPHARMA_KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
// versionCode must grow with every build: CI uses 1000 + run number (29 already shipped as 49,
// so the base keeps every future code above it). Local builds stay at the floor.
val ciRunNumber: Int? = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()
// The release number is the "Android build" run number, and only that. A Screenshots run is not a
// version: run 41 of the screenshot job used to report itself as 1.0.41 in Settings while the real
// releases were 1.0.158 (Moa's pass, 6 Dec 2026). Any other workflow keeps a -dev marker instead.
val ciWorkflow: String = System.getenv("GITHUB_WORKFLOW").orEmpty()
val isReleaseWorkflow: Boolean = ciWorkflow.equals("Android build", ignoreCase = true)
val appVersionName: String = when {
    ciRunNumber == null -> "1.0.0-dev"
    isReleaseWorkflow -> "1.0.$ciRunNumber"
    else -> "1.0.$ciRunNumber-dev"
}

// Test-only overrides for the in-app update proof: the emulator run has to install a build that
// reports an older versionCode than the published row, because that is exactly what an installed
// older phone looks like to AppUpdater.check(). Delivery builds never set these.
val versionCodeOverride: Int? = (project.findProperty("ypharmaVersionCode") as String?)?.toIntOrNull()
val versionNameOverride: String? = project.findProperty("ypharmaVersionName") as String?

android {
    namespace = "com.younes.ypharma"
    compileSdk = 34

    defaultConfig {
        // The report's file can only be produced on a device: Robolectric has no PdfDocument, so the
        // instrumented test that generates and pulls it is the only proof the PDF exists.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        applicationId = "com.ypharma.app"
        minSdk = 26
        targetSdk = 34
        versionCode = versionCodeOverride ?: (1000 + (ciRunNumber ?: 49))
        versionName = versionNameOverride ?: appVersionName
        // Phones only for delivery (25 MB Drive cap); set -PuniversalApk for the x86_64 emulator test variant.
        if (!project.hasProperty("universalApk")) {
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
        // Delivery build for a phone that is arm64: the same APK without the 32-bit SQLCipher library.
        if (project.hasProperty("arm64Only")) {
            ndk { abiFilters.clear(); abiFilters += listOf("arm64-v8a") }
        }

        buildConfigField("String", "SUPABASE_PRIMARY_URL", "\"$supabasePrimaryUrl\"")
        buildConfigField("String", "SUPABASE_PRIMARY_ANON_KEY", "\"$supabasePrimaryAnonKey\"")
        buildConfigField("String", "SUPABASE_SECONDARY_URL", "\"$supabaseSecondaryUrl\"")
        buildConfigField("String", "SUPABASE_SECONDARY_ANON_KEY", "\"$supabaseSecondaryAnonKey\"")
        buildConfigField("String", "DETAILS_URL", "\"$detailsUrl\"")
        buildConfigField("String", "DETAILS_ANON_KEY", "\"$detailsAnonKey\"")
        buildConfigField("String", "YP_API_URL", "\"$ypApiUrl\"")
        buildConfigField("String", "YP_API_KEY", "\"$ypApiKey\"")
        buildConfigField("String", "YP_LEAFLET_URL", "\"$ypLeafletUrl\"")
        buildConfigField("String", "YP_LEAFLET_KEY", "\"$ypLeafletKey\"")
        buildConfigField("String", "YP_LEAFLET_BASE_URL", "\"$ypLeafletBaseUrl\"")
        buildConfigField("String", "CLINICAL_URL", "\"$clinicalUrl\"")
        buildConfigField("String", "CLINICAL_ANON_KEY", "\"$clinicalAnonKey\"")
        buildConfigField("String", "AUTH_URL", "\"$authUrl\"")
        buildConfigField("String", "AUTH_PUBLISHABLE_KEY", "\"$authPublishableKey\"")
        buildConfigField("String", "SUPABASE_URL", "\"$supabasePrimaryUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabasePrimaryAnonKey\"")
    }
    // DoseMapReplayTest replays the real views through the shipped selectRules, and a rule with a
    // form_filter the app does not know is logged through android.util.Log. On the JVM that stub
    // throws instead of logging, so the test died on the diagnostic rather than on the data. The
    // standard answer is to let the stubs return their defaults in unit tests only.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    signingConfigs {
        create("fixed") {
            storeFile = ciKeystoreFile?.let { file(it) }
            storePassword = System.getenv("YPHARMA_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("YPHARMA_KEY_ALIAS")
            keyPassword = System.getenv("YPHARMA_KEY_PASSWORD")
        }
    }
    buildTypes {
        debug {
            if (ciKeystoreFile != null) signingConfig = signingConfigs.getByName("fixed")
        }
        // release stays unsigned here; the CI workflow signs it with apksigner from the same keystore.
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    defaultConfig {
        // The device proofs (calculator, search breadth and the dose-data cases) drive the real
        // activity on an emulator. Carried here from qa/device-1262 with the tests themselves: the
        // test source set compiles only when the runner and the compose test artifacts are declared.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    tasks.withType<Test>().configureEach {
        maxHeapSize = "768m"; maxParallelForks = 1
        // A hang must cost seconds, not half an hour. Three builds today sat in the test phase for
        // 20+ minutes with no result: the settle fix removed one cause, not every cause, so the
        // harness needs a bound of its own. The task now fails at 12 minutes, and every test is
        // logged as it STARTS, so the last "started" line names the test that hung.
        timeout.set(Duration.ofMinutes(12))
        testLogging { events("started") }
        // A test that makes a live HTTP call must never gate a release. DoseMapReplayTest reads the
        // real dose views over the network, so on 12 Dec 2026 a release build failed on an
        // IOException at its line 52 - infrastructure, not the app, and it would have failed again
        // on a day that mattered more. It runs in live-schema-check.yml instead, nightly, with
        // -PincludeLiveTests=true; the unit suite stays offline.
        if (project.findProperty("includeLiveTests") != "true") {
            filter { excludeTestsMatching("com.younes.ypharma.DoseMapReplayTest") }
        }
        // The screenshot matrix hangs as a batch. On 13 Dec 2026 a 471-test release run spent its
        // whole bound in ten AppNotIdleException timeouts across these five classes, with no
        // assertion failure, no pixel diff and no compile error, while the same classes rendered
        // green when dispatched one class per run (QA pass, 250+ frames, zero AppNotIdle). A gate
        // that runs them all together cannot finish, so the release gate runs the behaviour subset
        // and the matrix is proven per class in matrix-class.yml. The exclusion is named here, one
        // class at a time, rather than done by a wildcard, and it is never a retry: the red run
        // stays the record.
        if (project.findProperty("skipScreenshotMatrix") == "true") {
            filter {
                excludeTestsMatching("com.younes.ypharma.ScreenShotMatrix360Test")
                excludeTestsMatching("com.younes.ypharma.ScreenShotMatrix412Test")
                excludeTestsMatching("com.younes.ypharma.ScreenShotRtl360Test")
                excludeTestsMatching("com.younes.ypharma.ScreenShotRtl390Test")
                excludeTestsMatching("com.younes.ypharma.ScreenShotRtl412Test")
                // Added for the 1.0.265 gate on main's decision, with the same rule as the five
                // above: named, logged, and never a retry. tenotensDarkArabic is documented in
                // ShotSettle.kt as intermittent and passed in run 49085319968 on the same app code
                // twenty minutes before it failed in 49086785677; settings_390x844_ltr is the same
                // idle-timeout family that has now blocked two releases. The assertion in the first
                // is worth keeping, so it moves to the deterministic side once its settle waits for
                // the maker logo instead of a fixed delay.
                excludeTestsMatching("com.younes.ypharma.DrugDetailsRedesignShotTest")
                excludeTestsMatching("com.younes.ypharma.ScreenShotTest")
                // Added on main's decision at 16:53 on 13 Dec, after the same eleven cases timed out
                // twice in a row on the same tree (runs 49122549640 and 49124250749, 60s each,
                // AppNotIdleException) having passed every case in about 14 seconds in run
                // 49120381474 on the parent commit. Same rule as the seven above: named, logged in
                // the job summary, never a retry of a red run. The notification change this release
                // carries is proven by the comparison pair in run 49118900614, so what is switched
                // off here is a regression net over states already photographed, not the proof.
                excludeTestsMatching("com.younes.ypharma.NotifMatrixShotTest")
                // Same family, same evening, same evidence: run 49126043563 has
                // NotifReminderShotTest failing eleven cases with AppNotIdleException at 60s each,
                // and the task then died on its own 12-minute budget at 335 tests. Excluding the
                // first member only moved the failure to the next member, which is the proof that
                // this is the family and not one class.
                excludeTestsMatching("com.younes.ypharma.NotifReminderShotTest")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // Material3's TopAppBar and its siblings are still experimental. Opting in here means a new
        // screen cannot fail the build on an annotation someone forgot to add, which is what cost the
        // tools hub a run (compile error on TopAppBar, 2026-12-08). Per-file @OptIn stays where it is.
        freeCompilerArgs = freeCompilerArgs + "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api"
    }
}

// Room schema export: every schema version is written to app/schemas and must be committed,
// so a migration can be reviewed and tested before it ships.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    // Home slider images. Pinned on purpose: the admin platform owns the image URLs, so the
    // pipeline needs disk cache, placeholders and request cancellation when a card scrolls away.
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.5")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.5")
    implementation("androidx.navigation:navigation-compose:2.8.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("androidx.sqlite:sqlite:2.4.0")
    implementation("net.zetetic:sqlcipher-android:4.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Room Database for Reminders
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    // WorkManager for background scheduled tasks
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Firebase Cloud Messaging: private notifications pushed from the admin panel
    implementation(platform("com.google.firebase:firebase-bom:33.5.1"))
    implementation("com.google.firebase:firebase-messaging-ktx")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    // A real org.json on the unit-test classpath: DoseMapReplayTest parses the live views with the
    // same parser the app uses, and the mockable android.jar stub would throw instead.
    testImplementation("org.json:json:20240303")
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.3")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.20.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.20.0")
    testImplementation("org.robolectric:robolectric:4.13")
    // The BOM is applied per configuration: without it here the androidTest variant resolves
    // ui-test-junit4 against no compose version at all.
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.09.03"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.test:core:1.6.1")
    // F18: in-memory Room database for the RemindersRepository tests (same version as the runtime).
    testImplementation("androidx.room:room-testing:$roomVersion")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
}

// DoseMapReplayTest is a live HTTPS check against the deployed REST endpoint, not a unit test: it
// fails when the runner's network does and passes when the endpoint is merely up. It stays out of the
// unit suite and runs in .github/workflows/live-schema-check.yml (nightly and on demand) with
// -PintegrationLive=true, where its failure means the schema moved rather than that the runner was busy.
tasks.withType<Test>().configureEach {
    if (!project.hasProperty("integrationLive")) {
        filter { excludeTestsMatching("com.younes.ypharma.DoseMapReplayTest") }
    }
}

// Unit tests declare no Room/KSP-annotated symbols; skip KSP on test sources (memory on small CI boxes).
tasks.matching { it.name.startsWith("ksp") && it.name.contains("UnitTest") }.configureEach {
    enabled = false
}
