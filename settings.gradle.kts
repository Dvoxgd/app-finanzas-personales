rootProject.name = "app-finanzas-personales"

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

include(":androidApp")
include(":shared")
include(":core:model")
include(":core:common")
include(":core:database")
include(":core:designsystem")
include(":features:cycle:domain")
include(":features:cycle:data")
include(":features:cycle:ui")
include(":features:accounting:domain")
include(":features:accounting:data")
include(":features:accounting:ui")