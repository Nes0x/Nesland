pluginManagement {
    repositories {
        google()
        if (System.getenv("CI_MAVEN_MIRROR") == "1") {
            maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        } else {
            mavenCentral()
        }
        gradlePluginPortal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        if (System.getenv("CI_MAVEN_MIRROR") == "1") {
            maven { url = uri("https://maven-central.storage-download.googleapis.com/maven2/") }
        } else {
            mavenCentral()
        }
        maven {
            url = uri("https://jitpack.io")
            content {
                includeGroup("com.github.d4rken-org.porter-api")
                includeGroup("com.github.topjohnwu.libsu")
            }
        }
    }
}

rootProject.name = "Nesland"
include(":app")
include(":stub")

// Shared Island Kit consumed from the sibling repository; substitutes pl.nes0x.islandkit:* coordinates locally.
includeBuild(providers.gradleProperty("islandKitDir")
    .orElse(providers.environmentVariable("ISLAND_KIT_DIR"))
    .orElse("../nesland-island-kit").get())
