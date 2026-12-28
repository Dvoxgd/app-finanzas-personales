plugins {
    id("finanzas.cmp.library")
}

kotlin {
    android {
        namespace = "org.finanzaspersonales.features.cycle.ui"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":features:cycle:domain"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
    }
}
