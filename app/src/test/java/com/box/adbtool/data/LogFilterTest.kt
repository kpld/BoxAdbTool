package com.box.adbtool.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LogFilterTest {

    @Test
    fun filter_returnsAllLinesWhenQueryIsBlank() {
        val logs = listOf("line1", "line2", "line3")
        assertEquals(logs, LogFilter.filter(logs, ""))
        assertEquals(logs, LogFilter.filter(logs, "   "))
    }

    @Test
    fun filter_matchesCaseInsensitivelyAndSupportsUnicode() {
        val logs = listOf(
            "12-12 10:28:27.590 D/NetworkSpeedUtils: rxspeed=7728",
            "12-12 10:28:27.638 D/CpuTemperatureLayout: msg.obj=46.0 °C",
            "[安装成功] kiosk-demo.apk"
        )

        assertEquals(
            listOf("12-12 10:28:27.590 D/NetworkSpeedUtils: rxspeed=7728"),
            LogFilter.filter(logs, "networkspeed")
        )
        assertEquals(
            listOf("[安装成功] kiosk-demo.apk"),
            LogFilter.filter(logs, "安装成功")
        )
        assertEquals(emptyList<String>(), LogFilter.filter(logs, "nonexistent"))
    }

    @Test
    fun appendWithLimit_keepsLatestLinesWithinRingBufferCap() {
        val initial = listOf("1", "2", "3")
        assertEquals(
            listOf("1", "2", "3", "4"),
            LogFilter.appendWithLimit(initial, listOf("4"), maxLines = 5)
        )
        assertEquals(
            listOf("3", "4", "5"),
            LogFilter.appendWithLimit(initial, listOf("4", "5"), maxLines = 3)
        )
        assertEquals(
            listOf("6", "7", "8"),
            LogFilter.appendWithLimit(initial, listOf("4", "5", "6", "7", "8"), maxLines = 3)
        )
    }
}
