package com.box.adbtool.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltinCommandsTest {

    @Test
    fun normalizeShellCommand_stripsAdbAndShellPrefixes() {
        assertEquals("logcat -v time", BuiltinCommands.normalizeShellCommand("logcat -v time"))
        assertEquals("df -h", BuiltinCommands.normalizeShellCommand("shell df -h"))
        assertEquals("df -h", BuiltinCommands.normalizeShellCommand("adb shell df -h"))
        assertEquals(
            "pm list packages -3",
            BuiltinCommands.normalizeShellCommand("adb -s 192.168.0.159:5555 shell pm list packages -3")
        )
        assertEquals(
            "logcat *:E",
            BuiltinCommands.normalizeShellCommand("  ADB -s 192.168.0.159:5555   logcat *:E  ")
        )
        assertEquals("", BuiltinCommands.normalizeShellCommand("   "))
    }

    @Test
    fun isStreamingCommand_detectsLiveVsOneShotCommands() {
        assertTrue(BuiltinCommands.isStreamingCommand("logcat"))
        assertTrue(BuiltinCommands.isStreamingCommand("logcat -v time"))
        assertTrue(BuiltinCommands.isStreamingCommand("logcat -v time *:E"))
        assertTrue(BuiltinCommands.isStreamingCommand("top"))
        assertTrue(BuiltinCommands.isStreamingCommand("dmesg -w"))

        assertFalse(BuiltinCommands.isStreamingCommand("logcat -d -t 200"))
        assertFalse(BuiltinCommands.isStreamingCommand("logcat -c"))
        assertFalse(BuiltinCommands.isStreamingCommand("logcat -g"))
        assertFalse(BuiltinCommands.isStreamingCommand("top -n 1"))
        assertFalse(BuiltinCommands.isStreamingCommand("df -h"))
        assertFalse(BuiltinCommands.isStreamingCommand(""))
    }
}
