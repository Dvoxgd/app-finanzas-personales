plugins {
    id("finanzas.kmp.library")
}

kotlin {
    android {
        namespace = "org.finanzaspersonales.core.common"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
    }
}
