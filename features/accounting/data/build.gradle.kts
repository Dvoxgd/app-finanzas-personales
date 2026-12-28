plugins {
    id("finanzas.kmp.library")
}

kotlin {
    android {
        namespace = "org.finanzaspersonales.features.accounting.data"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":features:accounting:domain"))
            implementation(project(":core:database"))
            implementation(project(":core:common"))
            implementation(project(":core:model"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.sqldelight.coroutines)
        }
    }
}
