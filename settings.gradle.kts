pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories {
        google()
        // Google's mirror of Maven Central, ahead of Central itself: Maven Central rate-limits
        // GitHub-hosted runners by IP (429 on 11 Dec 2026), and the mirror serves the same
        // artifacts without that limit. Central stays listed as the fallback.
        maven("https://maven-central.storage-download.googleapis.com/maven2/") {
            name = "CentralMirror"
        }
        mavenCentral()
    }
}
rootProject.name = "pharmadex"
include(":app")
