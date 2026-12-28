package com.sameerasw.essentials.island.ui

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the split that keeps the island content lambda small.
 *
 * The previous version kept the whole rendering body in one lambda. D8 merged
 * register types across a nullable branch and the device rejected the class
 * with VerifyError. The body now reads a typed renderer class, so the lambda
 * captures one value and the renderer exposes explicit types.
 */
class IslandRootStructureTest {
    private val source: String by lazy {
        val candidates = listOf(
            File("src/main/java/com/sameerasw/essentials/island/ui/IslandRoot.kt"),
            File("app/src/main/java/com/sameerasw/essentials/island/ui/IslandRoot.kt"),
        )
        candidates.firstOrNull { it.isFile }?.readText()
            ?: error("IslandRoot.kt not found from ${File(".").absolutePath}")
    }

    @Test
    fun rendererAndBodyAreSeparateDeclarations() {
        assertTrue(source.contains("private class IslandRootRenderer("))
        assertTrue(source.contains("private fun IslandRootBody(renderer: IslandRootRenderer)"))
        assertTrue(source.contains("IslandRootBody(renderer)"))
        assertFalse(source.contains("renderer = object"))
    }

    @Test
    fun rendererParametersHaveExplicitTypesAndStayBelowTheArgumentLimit() {
        val block = source
            .substringAfter("private class IslandRootRenderer(")
            .substringBefore("\n) {")
        val parameters = block.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "," }
            .toList()

        assertTrue("renderer should expose the captured state", parameters.size > 100)
        assertTrue("a JVM method can receive at most 255 arguments", parameters.size < 255)
        assertTrue("every renderer value needs an explicit type", parameters.all { it.contains(": ") })
    }
}
