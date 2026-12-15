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
        unitTests.isIncludeAndroidResources = true
    }
    defaultConfig {
        // The device proofs (calculator, search breadth and the dose-data cases) drive the real
        // activity on an emulator. Carried here from qa/device-1262 with the tests themselves: the
        // test source set compiles only when the runner and the compose test artifacts are declared.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
    tasks.withType<Test>().configureEach {
        maxHeapSize = "768m"; maxParallelForks = 1
        // A hang must cost seconds, not half an hour. Three builds today sat in the test phase for
        // 20+ minutes with no result: the settle fix removed one cause, not every cause, so the
        // harness needs a bound of its own. The task now fails at 12 minutes, and every test is
        // logged as it STARTS, so the last "started" line names the test that hung.
        timeout.set(Duration.ofMinutes(12))
        // A test that reads the published file needs a socket, so it is not part of this budget:
        // the ordinary run excludes it by category and the workflow runs it in its own step with
        // its own timeout. -PnetworkTests selects exactly that step's tests and forces a re-run.
        if (project.hasProperty("networkTests")) {
            useJUnit { includeCategories("com.younes.ypharma.NetworkTest") }
            outputs.upToDateWhen { false }
        } else {
            useJUnit { excludeCategories("com.younes.ypharma.NetworkTest") }
        }
        testLogging { events("started") }
        // A test that makes a live HTTP call must never gate a release. DoseMapReplayTest reads the
        // real dose views over the network, so on 12 Dec 2026 a release build failed on an
        // IOException at its line 52 - infrastructure, not the app, and it would have failed again
        // on a day that mattered more. It runs in live-schema-check.yml instead, nightly, with
        // -PincludeLiveTests=true; the unit suite stays offline.
        if (project.findProperty("includeLiveTests") != "true" && !project.hasProperty("integrationLive")) {
            filter { excludeTestsMatching("com.younes.ypharma.DoseMapReplayTest") }
            // Same reason, and it says so itself: this class prints what the server path returns for
            // one name and asserts it is not empty. With no live project behind the build it can only
            // fail (run 49190624544), and it is a diagnostic, not a behaviour test.
            filter { excludeTestsMatching("com.younes.ypharma.SearchPathDiagnosticTest") }
        }
        // The screenshot matrix hangs as a batch. On 13 Dec 2026 a 471-test release run spent its
        // whole bound in ten AppNotIdleException timeouts across these five classes, with no
        // assertion failure, no pixel diff and no compile error, while the same classes rendered
        // green when dispatched one class per run (QA pass, 250+ frames, zero AppNotIdle). A gate
        // that runs them all together cannot finish, so the release gate runs the behaviour subset
        // and the matrix is proven per class in matrix-class.yml. The exclusion is named here, one
        // class at a time, rather than done by a wildcard, and it is never a retry: the red run
        // stays the record.
        // The release gate runs the deterministic behaviour tests. Every screenshot class runs
        // per class in matrix-class.yml instead, as a non-blocking evidence job on the same commit
        // (main, 13 Dec 18:16). Before this the gate carried a hand-written list of nine excluded
        // classes and the list kept growing: each exclusion only moved the failure to the next shot
        // class, because the mechanism is contention - eleven AppNotIdleException timeouts at 60
        // seconds each exhaust the task's 12-minute budget and the task is stopped (runs 49122549640,
        // 49124250749, 49126043563, 49131038801). A rule that names the whole family is honest about
        // what it removes; a list of nine names was not.
        //
        // The rule that keeps this from becoming a way to ignore a red: a shot class that fails when
        // run alone is a real app defect, not a harness problem. Non-blocking means it does not hold
        // the artifact, not that it may stay red.
        if (project.findProperty("skipScreenshotMatrix") == "true") {
            filter {
                excludeTestsMatching("com.younes.ypharma.*ShotTest")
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
    // The xz decoder for the two catalogue files that ship as .xz. Pure Java, 116 KB, no native
    // libraries, so the APK grows once rather than once per ABI. See db/DEVICE-DB.md.
    implementation("org.tukaani:xz:1.9")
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

// Unit tests declare no Room/KSP-annotated symbols; skip KSP on test sources (memory on small CI boxes).
tasks.matching { it.name.startsWith("ksp") && it.name.contains("UnitTest") }.configureEach {
    enabled = false
}
