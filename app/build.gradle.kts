import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.aboutlibraries)
}

composeCompiler {
    if (providers.gradleProperty("composeReports").isPresent) {
        reportsDestination.set(layout.buildDirectory.dir("compose_reports"))
        metricsDestination.set(layout.buildDirectory.dir("compose_reports"))
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.ui.text.ExperimentalTextApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
        )
    }
}

android {
    namespace = "pl.nes0x.nesland"
    compileSdk = 37
    compileSdkMinor = 1

    // Translations for library resources that the pinned Island Kit does not localize.
    sourceSets.getByName("main").res.directories.add("../island-kit-translations/src/main/res")

    androidResources {
        // A language-only filter drops regional resources. Keep both the base
        // language for library fallbacks and each selectable Android qualifier.
        val kit = providers.gradleProperty("islandKitDir")
            .orElse(providers.environmentVariable("ISLAND_KIT_DIR"))
            .orElse("../nesland-island-kit")
        val localeConfig = rootProject.file(kit.get())
            .resolve("island-cards-core/src/main/res/xml/island_kit_locales_config.xml")
        localeFilters += Regex("android:name=\"([^\"]+)\"")
            .findAll(localeConfig.readText())
            .flatMap { match ->
                val tag = match.groupValues[1]
                listOf(tag.substringBefore('-'), tag.replace("-", "-r"))
            }
            .toSet()
    }

    defaultConfig {
        applicationId = "pl.nes0x.nesland"
        minSdk = 26
        targetSdk = 37
        versionCode = 3
        versionName = "1.0.0"


        buildConfigField("int", "REQUIRED_WEAR_VERSION_CODE", "10")
        buildConfigField("boolean", "DEV_BUILD", "false")

        manifestPlaceholders["airsyncBridgePermission"] = "pl.nes0x.nesland.permission.ESSENTIALS_AIRSYNC_BRIDGE"
        manifestPlaceholders["externalControlPermissionGroup"] = "pl.nes0x.nesland.permission-group.EXTERNAL_CONTROL"
        manifestPlaceholders["externalControlPermission"] = "pl.nes0x.nesland.permission.EXTERNAL_CONTROL"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "DEV_BUILD", "true")
        }

        create("sideBySide") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".debug"
            matchingFallbacks += listOf("debug")
            manifestPlaceholders["airsyncBridgePermission"] =
                "pl.nes0x.nesland.debug.permission.ESSENTIALS_AIRSYNC_BRIDGE"
            manifestPlaceholders["externalControlPermissionGroup"] =
                "pl.nes0x.nesland.debug.permission-group.EXTERNAL_CONTROL"
            manifestPlaceholders["externalControlPermission"] =
                "pl.nes0x.nesland.debug.permission.EXTERNAL_CONTROL"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }

        // Private, release-like performance comparison with the installed debug APK.
        // Deliberately uses the debug certificate, never the release signing key.
        create("performance") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    buildFeatures {
        compose = true
        buildConfig = true
        aidl = true
    }
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    compileOnly(project(":stub"))
    implementation(libs.aboutlibraries.core)
    implementation(libs.aboutlibraries.compose.m3)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigationevent)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.material3.adaptive)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(platform(libs.androidx.compose.bom))

    // Android 12+ SplashScreen API with backward compatibility attributes
    implementation(libs.androidx.core.splashscreen)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.biometric)

    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.robolectric)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    // The test APK shares Debug's runtime versions. Compose tests require Futures 1.2.
    constraints {
        add("debugImplementation", "androidx.concurrent:concurrent-futures-ktx:1.2.0")
    }

    // Shizuku
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation("com.github.d4rken-org.porter-api:shizuku-bridge:0.9.0")
    implementation(libs.androidx.car.app)

    // Hidden API Bypass
    implementation(libs.hiddenapibypass)
    implementation(libs.libsu.service)

    implementation(libs.androidx.palette)
    implementation(libs.material.kolor)

    // Reorderable library
    implementation(libs.reorderable)

    // Volume Long Press
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.gson)
    implementation("pl.nes0x.islandkit:island-sdk:1.0.0")
    implementation("pl.nes0x.islandkit:island-cards-core:1.0.0")
    implementation("pl.nes0x.islandkit:island-cards-ui:1.0.0")
    implementation("pl.nes0x.islandkit:island-tasker-plugin:1.0.0")
    implementation(libs.tasker.plugin)

    // Kotlin Reflect for dynamic sealed class serialization
    implementation(kotlin("reflect"))

    implementation(libs.androidx.graphics.shapes)

    // Lottie for animations
    implementation(libs.lottie.compose)
}
