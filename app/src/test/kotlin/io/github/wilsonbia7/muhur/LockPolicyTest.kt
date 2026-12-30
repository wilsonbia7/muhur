package io.github.wilsonbia7.muhur

import io.github.wilsonbia7.muhur.core.LockPolicy
import io.github.wilsonbia7.muhur.core.RelockDelay
import io.github.wilsonbia7.muhur.core.SystemApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LockPolicyTest {
    private val locked = mutableSetOf("bank", "photos")
    private var delay = RelockDelay.IMMEDIATE
    private val policy = LockPolicy({ it in locked }, { delay })

    @Test fun `free app is never locked`() = assertFalse(policy.onForeground("clock", 0))

    @Test fun `locked app stays locked until confirmed`() {
        assertTrue(policy.onForeground("bank", 0))
        assertTrue(policy.onForeground("bank", 1))
        policy.onUnlocked("bank", 2)
        assertFalse(policy.onForeground("bank", 3))
    }

    @Test fun `immediate locks again after leaving`() {
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 1)
        policy.onForeground("home", 2)
        assertTrue(policy.onForeground("bank", 2))
    }

    @Test fun `opening one app does not open another`() {
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 1)
        assertTrue(policy.onForeground("photos", 2))
    }

    @Test fun `grace time counts from leaving the app`() {
        delay = RelockDelay.SECONDS_30
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 0)
        policy.onForeground("home", 100_000)
        assertFalse(policy.onForeground("bank", 129_999))
        policy.onForeground("home", 130_000)
        assertTrue(policy.onForeground("bank", 160_000))
    }

    @Test fun `other apps opened meanwhile do not extend the grace time`() {
        delay = RelockDelay.SECONDS_30
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 0)
        policy.onForeground("home", 1_000)
        policy.onForeground("clock", 20_000)
        assertTrue(policy.onForeground("bank", 31_000))
    }

    @Test fun `screen off locks at once with immediate`() {
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 1)
        policy.onScreenOff(2)
        assertEquals("bank", policy.onScreenBack(3))
    }

    @Test fun `screen off starts the grace time`() {
        delay = RelockDelay.MINUTE_1
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 0)
        policy.onScreenOff(10_000)
        assertNull(policy.onScreenBack(69_000))
        policy.onScreenOff(70_000)
        assertEquals("bank", policy.onScreenBack(130_000))
    }

    @Test fun `until screen off keeps the app open however long`() {
        delay = RelockDelay.SCREEN_OFF
        policy.onForeground("bank", 0)
        policy.onUnlocked("bank", 0)
        policy.onForeground("home", 1)
        assertFalse(policy.onForeground("bank", 1_000_000_000))
        policy.onScreenOff(1_000_000_001)
        assertEquals("bank", policy.onScreenBack(1_000_000_002))
    }

    @Test fun `leaving a lock screen without confirming keeps the lock`() {
        delay = RelockDelay.MINUTES_5
        assertTrue(policy.onForeground("bank", 0))
        policy.onForeground("home", 1)
        assertTrue(policy.onForeground("bank", 2))
    }

    @Test fun `accessibility and installer pages follow the Settings lock`() {
        listOf("com.samsung.accessibility", "com.google.android.packageinstaller", "com.samsung.android.lool")
            .forEach { assertEquals(SystemApps.SETTINGS, SystemApps.lockKey(it)) }
        assertEquals("bank", SystemApps.lockKey("bank"))
    }
}
