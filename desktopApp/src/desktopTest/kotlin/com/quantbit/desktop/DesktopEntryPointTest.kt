package com.quantbit.desktop

import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DesktopEntryPointTest {
    @Test
    fun `packaged launcher has a Java String array main entry point`() {
        val entryPoint = Class.forName("com.quantbit.desktop.MainKt").getMethod("main", Array<String>::class.java)

        assertTrue(Modifier.isStatic(entryPoint.modifiers))
        assertEquals(Void.TYPE, entryPoint.returnType)
    }
}
