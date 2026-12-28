package org.finanzaspersonales.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.properties
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

class KonsistArchitectureTest {

    private val projectScope = Konsist.scopeFromProject()

    @Test
    fun `R8 - core model and domain packages must not use Double or Float properties`() {
        projectScope
            .classes()
            .filter { cls ->
                val pkg = cls.packagee?.name.orEmpty()
                pkg.startsWith("org.finanzaspersonales.core.model") || pkg.contains(".domain.")
            }
            .properties()
            .assertFalse { prop ->
                val typeName = prop.type?.name
                typeName == "Double" || typeName == "Float"
            }
    }

    @Test
    fun `R1 - domain packages must not import UI, SQLDelight, or Ktor`() {
        val forbiddenPrefixes = listOf(
            "androidx.compose",
            "app.cash.sqldelight",
            "io.ktor",
        )
        projectScope
            .files
            .filter { file -> file.packagee?.name?.contains(".domain.") == true }
            .assertFalse { file ->
                file.imports.any { imp ->
                    forbiddenPrefixes.any { prefix -> imp.name.startsWith(prefix) }
                }
            }
    }

    @Test
    fun `R2 - features must not depend directly on other features`() {
        val featureRegex = Regex("^org\\.finanzaspersonales\\.features\\.([^.]+)\\.")
        projectScope
            .files
            .filter { file -> file.packagee?.name?.startsWith("org.finanzaspersonales.features.") == true }
            .assertFalse { file ->
                val ownerFeature = featureRegex.find(file.packagee?.name.orEmpty())?.groupValues?.get(1)
                file.imports.any { imp ->
                    val targetFeature = featureRegex.find(imp.name)?.groupValues?.get(1)
                    targetFeature != null && targetFeature != ownerFeature
                }
            }
    }

    @Test
    fun `R4 - ui packages must not import data packages`() {
        projectScope
            .files
            .filter { file -> file.packagee?.name?.contains(".ui") == true }
            .assertFalse { file ->
                file.imports.any { imp -> imp.name.contains(".data.") }
            }
    }

    @Test
    fun `R6 - core modules must not import features packages`() {
        projectScope
            .files
            .filter { file -> file.packagee?.name?.startsWith("org.finanzaspersonales.core.") == true }
            .assertFalse { file ->
                file.imports.any { imp ->
                    imp.name.startsWith("org.finanzaspersonales.features.")
                }
            }
    }
}
