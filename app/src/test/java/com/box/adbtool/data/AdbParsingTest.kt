package com.box.adbtool.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdbParsingTest {

    @Test
    fun parseEndpoint_usesDefaultPortWhenOmitted() {
        assertEquals("192.168.0.159" to 5555, AdbManager.parseEndpoint("192.168.0.159"))
        assertEquals("192.168.0.159" to 5555, AdbManager.parseEndpoint("  192.168.0.159  "))
    }

    @Test
    fun parseEndpoint_parsesCustomPort() {
        assertEquals("192.168.0.159" to 5556, AdbManager.parseEndpoint("192.168.0.159:5556"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseEndpoint_rejectsInvalidPort() {
        AdbManager.parseEndpoint("192.168.0.159:abc")
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseEndpoint_rejectsBlankInput() {
        AdbManager.parseEndpoint("   ")
    }

    @Test
    fun parsePackages_extractsAndDeduplicatesPackageNames() {
        val raw = """
            package:com.xiaodianshi.tv.yst
            package:com.lipisoft.quickvpn
            package:com.xiaodianshi.tv.yst
            ignored line
            package:
        """.trimIndent()

        assertEquals(
            listOf("com.xiaodianshi.tv.yst", "com.lipisoft.quickvpn"),
            AdbManager.parsePackages(raw)
        )
    }

    @Test
    fun parseAppListerOutput_parsesLabelsAndSortsThirdPartyFirst() {
        val raw = """
            APP	com.android.tv.settings	1	设置
            APP	com.pokercity.ddztv	0	单机斗地主
            APP	com.lipisoft.quickvpn	0	QuickVPN
            APP	com.example.nolabel	0	
            malformed line
        """.trimIndent()

        val apps = AdbManager.parseAppListerOutput(raw)
        assertEquals(4, apps.size)

        // Third-party apps come first, sorted case-insensitively by appName
        assertFalse(apps[0].isSystem)
        assertEquals("com.example.nolabel", apps[0].appName)

        assertFalse(apps[1].isSystem)
        assertEquals("QuickVPN", apps[1].appName)

        assertFalse(apps[2].isSystem)
        assertEquals("单机斗地主", apps[2].appName)

        // System apps follow third-party apps
        assertTrue(apps[3].isSystem)
        assertEquals("设置", apps[3].appName)
        assertEquals("com.android.tv.settings", apps[3].packageName)
    }
}
