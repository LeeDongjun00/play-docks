pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        val localMirror = file("../.build/maven")
        if (localMirror.isDirectory) maven { url = uri(localMirror) }
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")
rootProject.name = "play-dock"

val coreProfile = providers.gradleProperty("playdock.core").orElse("all").get()
require(coreProfile in setOf("all", "nds", "gameboy", "psp", "switch")) {
    "Invalid playdock.core '$coreProfile'. Use all, nds, gameboy, psp, or switch."
}

include(":app")
include(":common")
include(":masterswitch")
include(":rcheevos-api")
if (coreProfile == "all" || coreProfile == "switch") include(":eden")
