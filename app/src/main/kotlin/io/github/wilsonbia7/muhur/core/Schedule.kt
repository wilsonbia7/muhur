package io.github.wilsonbia7.muhur.core

import java.time.DayOfWeek
import java.time.LocalDateTime

/** The hours in which apps are locked. Times are minutes since midnight. */
data class Schedule(
    val on: Boolean = false,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val start: Int = 22 * 60,
    val end: Int = 7 * 60,
) {
    /** The same time twice means the whole day. */
    val endsNextDay get() = end <= start

    /** Without a schedule apps are locked at all times. A night belongs to the day on which it began. */
    fun isActive(now: LocalDateTime): Boolean {
        if (!on) return true
        val minute = now.hour * 60 + now.minute
        val today = now.dayOfWeek
        if (!endsNextDay) return today in days && minute in start until end
        return (today in days && minute >= start) || (today.minus(1) in days && minute < end)
    }
}
