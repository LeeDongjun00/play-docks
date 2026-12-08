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

include(":app")
include(":common")
include(":masterswitch")
include(":rcheevos-api")
include(":eden")
