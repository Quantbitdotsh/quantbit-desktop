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

    @Test
    fun `official logo source mark has trimmed alpha bounds`() {
        val mark = javax.imageio.ImageIO.read(java.io.File("src/desktopMain/composeResources/drawable/quantbit_mark.png"))

        assertEquals(595, mark.width)
        assertEquals(756, mark.height)
        assertEquals(0, mark.getRGB(0, 0) ushr 24)
    }

    @Test
    fun `bundled window icon is a valid local image`() {
        val resource = requireNotNull(DesktopCopy::class.java.getResource("/icons/quantbit.png"))
        val icon = javax.imageio.ImageIO.read(resource)

        assertEquals(256, icon.width)
        assertEquals(256, icon.height)
    }
}
