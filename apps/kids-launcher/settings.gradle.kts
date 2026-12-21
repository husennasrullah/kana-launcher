pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kids-launcher"

include(":app")

// Konstanta bersama (CommandType, SubscriptionTier, ...) dipakai juga oleh Parent App
include(":android-shared")
project(":android-shared").projectDir = file("../../packages/shared/android-shared")
