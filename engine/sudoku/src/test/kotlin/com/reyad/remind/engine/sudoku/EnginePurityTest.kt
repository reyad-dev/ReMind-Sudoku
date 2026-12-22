package com.reyad.remind.engine.sudoku

import org.junit.Assert.assertThrows
import org.junit.Test

class EnginePurityTest {
    @Test
    fun `android and ui classes are not reachable from the engine`() {
        listOf("android.content.Context", "androidx.compose.runtime.Composer").forEach { name ->
            assertThrows(ClassNotFoundException::class.java) { Class.forName(name) }
        }
    }
}
