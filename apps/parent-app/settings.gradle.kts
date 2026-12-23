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

rootProject.name = "parent-app"

include(":app")

// Konstanta bersama (CommandType, SubscriptionTier, ...) dipakai juga oleh Kana Launcher
include(":android-shared")
project(":android-shared").projectDir = file("../../packages/shared/android-shared")
