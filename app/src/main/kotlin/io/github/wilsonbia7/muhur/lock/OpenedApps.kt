package io.github.wilsonbia7.muhur.lock

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import io.github.wilsonbia7.muhur.core.Opened
import io.github.wilsonbia7.muhur.core.OpenedLog
import io.github.wilsonbia7.muhur.core.SystemApps
import io.github.wilsonbia7.muhur.ui.MainActivity

/** Reads from Android's usage log which apps came to the front since the last look. Nothing of it is stored. */
class OpenedApps(private val context: Context) {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val log = OpenedLog()
    private var lastLook = 0L

    fun read(): List<Opened> {
        val now = System.currentTimeMillis()
        val firstLook = lastLook == 0L
        val from = if (firstLook) now - FIRST_LOOK_MILLIS else minOf(lastLook, now) - OVERLAP_MILLIS
        val events = usage.queryEvents(from, now + OVERLAP_MILLIS) ?: return emptyList()
        lastLook = now
        val page = ArrayList<Opened>()
        val event = UsageEvents.Event()
        while (events.getNextEvent(event)) {
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            val opened = Opened(event.packageName ?: continue, event.className.orEmpty(), event.timeStamp)
            if (countsAsOpened(opened)) page += opened
        }
        val fresh = log.add(page, from)
        // After a (re)start only the app in front matters, not the way that led to it.
        return if (firstLook) fresh.takeLast(1) else fresh
    }

    private fun countsAsOpened(opened: Opened) = when (opened.packageName) {
        // The lock screen belongs to the app behind it.
        context.packageName -> opened.activity == MainActivity::class.java.name
        else -> opened.packageName !in SystemApps.transient
    }

    private companion object {
        const val FIRST_LOOK_MILLIS = 6 * 60 * 60 * 1000L
        const val OVERLAP_MILLIS = 10_000L
    }
}
