package io.github.wilsonbia7.muhur

import io.github.wilsonbia7.muhur.core.Attempt
import io.github.wilsonbia7.muhur.core.AttemptTracker
import io.github.wilsonbia7.muhur.core.Opened
import io.github.wilsonbia7.muhur.core.OpenedLog
import io.github.wilsonbia7.muhur.core.Schedule
import java.time.DayOfWeek
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreTest {
    private fun opened(app: String, time: Long) = Opened(app, "Main", time)
    private val home = opened("home", 1_000)
    private val bank = opened("bank", 2_000)

    // Usage log

    @Test fun `each opening is reported once`() {
        val log = OpenedLog()
        assertEquals(listOf(home, bank), log.add(listOf(home, bank), 0))
        assertEquals(emptyList<Opened>(), log.add(listOf(home, bank), 0))
    }

    @Test fun `the same app opened again is reported again`() {
        val log = OpenedLog()
        log.add(listOf(home, bank), 0)
        assertEquals(listOf(opened("bank", 3_000)), log.add(listOf(home, bank, opened("bank", 3_000)), 0))
    }

    @Test fun `an opening stamped before the newest one is not missed`() {
        val log = OpenedLog()
        log.add(listOf(opened("home", 5_000)), 0)
        // The phone set its clock back: the bank was opened later but carries an earlier time.
        assertTrue(bank in log.add(listOf(bank, opened("home", 5_000)), 0))
    }

    @Test fun `a late entry does not hide what is in front`() {
        val log = OpenedLog()
        log.add(listOf(bank), 0)
        assertEquals(bank, log.add(listOf(home, bank), 0).last())
    }

    // Hours. 28 December 2026 is a Monday.

    private fun at(day: Int, hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 12, day, hour, minute)

    @Test fun `without a schedule apps are always locked`() = assertTrue(Schedule(on = false, days = emptySet()).isActive(at(28, 12)))

    @Test fun `hours within a day`() {
        val work = Schedule(true, setOf(DayOfWeek.MONDAY), 9 * 60, 17 * 60)
        assertFalse(work.isActive(at(28, 8, 59)))
        assertTrue(work.isActive(at(28, 9)))
        assertTrue(work.isActive(at(28, 16, 59)))
        assertFalse(work.isActive(at(28, 17)))
        assertFalse(work.isActive(at(29, 12)))
    }

    @Test fun `a night belongs to the day on which it began`() {
        val night = Schedule(true, setOf(DayOfWeek.MONDAY), 22 * 60, 7 * 60)
        assertFalse(night.isActive(at(28, 3)))
        assertTrue(night.isActive(at(28, 23)))
        assertTrue(night.isActive(at(29, 6, 59)))
        assertFalse(night.isActive(at(29, 7)))
        assertFalse(night.isActive(at(29, 23)))
    }

    @Test fun `sunday night reaches into monday`() =
        assertTrue(Schedule(true, setOf(DayOfWeek.SUNDAY), 22 * 60, 7 * 60).isActive(at(28, 3)))

    @Test fun `the same time twice is a whole day`() {
        val day = Schedule(true, setOf(DayOfWeek.MONDAY), 8 * 60, 8 * 60)
        assertTrue(day.isActive(at(28, 8)))
        assertTrue(day.isActive(at(29, 7, 59)))
        assertFalse(day.isActive(at(29, 8)))
    }

    // Attempts

    private val noted = ArrayList<Attempt>()
    private val tracker = AttemptTracker(noted::add)

    @Test fun `opening at the first try is not noted`() {
        tracker.onAsked("bank", 0)
        tracker.onForeground("bank", 1)
        tracker.onOpened(9_000)
        tracker.onForeground("home", 9_001)
        assertEquals(emptyList<Attempt>(), noted)
    }

    @Test fun `leaving a lock is noted once`() {
        tracker.onAsked("bank", 0)
        tracker.onAsked("bank", 3_000)
        tracker.onForeground("home", 5_000)
        tracker.onLeft(6_000)
        assertEquals(listOf(Attempt("bank", 5_000, 0, false)), noted)
    }

    @Test fun `turning back at once is not noted`() {
        tracker.onAsked("bank", 0)
        tracker.onForeground("home", 1_500)
        assertEquals(emptyList<Attempt>(), noted)
    }

    @Test fun `fingerprints that do not match are always noted`() {
        tracker.onAsked("bank", 0)
        tracker.onMiss()
        tracker.onForeground("home", 500)
        tracker.onAsked("photos", 1_000)
        tracker.onMiss()
        tracker.onMiss()
        tracker.onOpened(2_000)
        assertEquals(listOf(Attempt("bank", 500, 1, false), Attempt("photos", 2_000, 2, true)), noted)
    }
}
