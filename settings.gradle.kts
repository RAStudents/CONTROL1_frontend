pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "control"

include(":core:network")
include(":core:access")
include(":core:ui")
include(":features:auth")
include(":features:events")
include(":features:devices")
include(":features:companies")
include(":features:users")
include(":features:audit")
include(":features:statistics")
include(":androidApp")
include(":shared")
include(":webApp")
