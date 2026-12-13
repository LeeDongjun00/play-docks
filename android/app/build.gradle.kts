import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val coreProfile = providers.gradleProperty("playdock.core").orElse("all").get()
val preview = providers.gradleProperty("playdock.preview").orNull == "true"
require(!preview || coreProfile == "all") { "The preview package uses the integrated profile." }
val packageProfile = if (preview) "preview" else coreProfile
val coreSourceSets = linkedMapOf("nds" to "coreNds", "gameboy" to "coreGameBoy", "psp" to "corePsp", "switch" to "coreSwitch")
val selectedCores = if (coreProfile == "all") coreSourceSets.keys else setOf(coreProfile)
val buildsNativeFrontend = "nds" in selectedCores || "gameboy" in selectedCores
if (packageProfile != "all") layout.buildDirectory.set(layout.projectDirectory.dir("build/core-$packageProfile"))

android {
    signingConfigs {
        create("release") {
            val props = Properties().apply {
                val file = rootProject.file("local.properties")
                if (file.exists()) load(file.inputStream())
            }
            (props["MELONDS_KEYSTORE"] as String?)?.let { storeFile = file(it) }
            storePassword = props["MELONDS_KEYSTORE_PASSWORD"] as String? ?: ""
            keyAlias = props["MELONDS_KEY_ALIAS"] as String? ?: ""
            keyPassword = props["MELONDS_KEY_PASSWORD"] as String? ?: ""
        }
    }

    namespace = "me.magnum.melonds"
    compileSdk = AppConfig.compileSdkVersion
    if (buildsNativeFrontend) ndkVersion = AppConfig.ndkVersion
    defaultConfig {
        applicationId = "dev.playdock"
        if (packageProfile != "all") {
            applicationIdSuffix = ".$packageProfile"
            versionNameSuffix = " ($packageProfile)"
        }
        manifestPlaceholders["playDockLabel"] = when (packageProfile) {
            "preview" -> "play-dock · 통합 테스트"
            "nds" -> "play-dock · DS Dev"
            "gameboy" -> "play-dock · Game Boy Dev"
            "psp" -> "play-dock · PSP Dev"
            "switch" -> "play-dock · Switch Dev"
            else -> "play-dock"
        }
        minSdk = AppConfig.minSdkVersion
        targetSdk = AppConfig.targetSdkVersion
        versionCode = 7
        versionName = "0.6.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            val targetAbis = if (providers.gradleProperty("y700.arm64Only").orNull == "true") {
                listOf("arm64-v8a")
            } else {
                listOf("arm64-v8a", "x86_64")
            }
            abiFilters.addAll(targetAbis)
        }
        if (buildsNativeFrontend) {
            externalNativeBuild {
                cmake {
                    cppFlags("-std=c++17 -Wno-write-strings")
                    arguments("-DPLAYDOCK_NDS=${if ("nds" in selectedCores) "ON" else "OFF"}",
                        "-DPLAYDOCK_GAMEBOY=${if ("gameboy" in selectedCores) "ON" else "OFF"}")
                }
            }
        }
    }
    buildFeatures {
        viewBinding = true
        compose = true
    }
    packaging.jniLibs.useLegacyPackaging = true
    lint {
        // Only pre-existing errors in unmodified upstream files are baselined.
        baseline = file("lint-baseline.xml")
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    flavorDimensions += listOf("version", "build")
    productFlavors {
        create("playStore") {
            dimension = "version"
            versionNameSuffix = " PS"
        }
        create("gitHub") {
            dimension = "version"
            isDefault = true
        }

        create("prod") {
            dimension = "build"
            isDefault = true
        }
        create("nightly") {
            dimension = "build"
            applicationIdSuffix = ".nightly"
            versionNameSuffix = " (NIGHTLY)"
        }
    }
    if (buildsNativeFrontend) {
        externalNativeBuild {
            cmake {
                path = file("CMakeLists.txt")
                version = "3.22.1"
                if (packageProfile != "all") buildStagingDirectory = file("../../.build/app-cmake/$packageProfile")
            }
        }
    }
    sourceSets {
        getByName("main") {
            if ("psp" in selectedCores) {
                java.directories.add("../../vendor/ppsspp/android/src")
                java.directories.add("../../vendor/ppsspp-android/src")
                assets.directories.add("../../vendor/ppsspp/assets")
                jniLibs.directories.add("../../.build/ppsspp-jni")
            }
            if ("switch" in selectedCores) jniLibs.directories.add("../../.build/eden-jni/lib")
        }
        // Adds exported schema location as test app assets.
        getByName("androidTest").assets.directories += "$projectDir/schemas"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

androidComponents {
    onVariants { variant ->
        selectedCores.forEach { core ->
            val coreDirectory = "src/${coreSourceSets.getValue(core)}"
            checkNotNull(variant.sources.kotlin).addStaticSourceDirectory("$coreDirectory/java")
            variant.sources.manifests.addStaticManifestFile("$coreDirectory/AndroidManifest.xml")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
        freeCompilerArgs.add("-opt-in=kotlin.ExperimentalUnsignedTypes")
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    if ("switch" in selectedCores) implementation(project(":eden"))
    if ("psp" in selectedCores) implementation(files("../../vendor/ppsspp-android/libs/protobuf-javalite-4.33.5.jar"))
    implementation(projects.masterswitch)
    implementation(projects.rcheevosApi)
    implementation(projects.common)

    implementation(libs.androidx.activity)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.hilt.work)
    implementation(libs.androidx.lifecycle.viewmodel)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.room)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.rxjava)
    implementation(libs.androidx.splashscreen)
    implementation(libs.androidx.startup)
    implementation(libs.androidx.window)
    implementation(libs.androidx.work)
    implementation(libs.android.material)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.compose.markdown)
    implementation(libs.compose.material)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.navigation)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)

    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.coil)
    implementation(libs.gson)
    implementation(libs.hilt)
    implementation(libs.kotlin.serialization)
    implementation(libs.kotlinx.coroutines.rx)
    implementation(libs.picasso)
    implementation(libs.commons.compress)
    implementation(libs.xz)

    "gitHubImplementation"(libs.retrofit)
    "gitHubImplementation"(libs.retrofit.converter.kotlinx)

    ksp(libs.hilt.compiler)
    ksp(libs.hilt.compiler.android)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)

    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
