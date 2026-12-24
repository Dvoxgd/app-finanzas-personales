plugins {
    id("finanzas.cmp.library")
}

kotlin {
    android {
        namespace = "org.finanzaspersonales.core.designsystem"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
        }
    }
}
