package io.github.wilsonbia7.muhur.data

import android.content.Context
import androidx.core.content.edit
import io.github.wilsonbia7.muhur.core.RelockDelay
import io.github.wilsonbia7.muhur.core.Schedule
import java.time.DayOfWeek
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LockSettings(
    val lockedApps: Set<String> = emptySet(),
    val enabled: Boolean = true,
    val relockDelay: RelockDelay = RelockDelay.IMMEDIATE,
    val askForNewApps: Boolean = false,
    val schedule: Schedule = Schedule(),
)

/** The only data the app keeps. It lives in private storage and is left out of backups. */
class LockStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("lock", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())

    val settings: StateFlow<LockSettings> = state.asStateFlow()

    fun update(change: (LockSettings) -> LockSettings) {
        state.update(change)
        val now = state.value
        prefs.edit {
            putStringSet(LOCKED, now.lockedApps)
            putBoolean(ENABLED, now.enabled)
            putString(DELAY, now.relockDelay.name)
            putBoolean(ASK, now.askForNewApps)
            putBoolean(SCHEDULE, now.schedule.on)
            putStringSet(DAYS, now.schedule.days.map { it.name }.toSet())
            putInt(START, now.schedule.start)
            putInt(END, now.schedule.end)
        }
    }

    fun setLocked(app: String, locked: Boolean) = update {
        it.copy(lockedApps = if (locked) it.lockedApps + app else it.lockedApps - app)
    }

    private fun read() = LockSettings(
        lockedApps = prefs.getStringSet(LOCKED, null)?.toSet().orEmpty(),
        enabled = prefs.getBoolean(ENABLED, true),
        relockDelay = RelockDelay.entries.find { it.name == prefs.getString(DELAY, null) } ?: RelockDelay.IMMEDIATE,
        askForNewApps = prefs.getBoolean(ASK, false),
        schedule = Schedule().let { default ->
            Schedule(
                on = prefs.getBoolean(SCHEDULE, default.on),
                days = prefs.getStringSet(DAYS, null)?.let { saved -> DayOfWeek.entries.filter { it.name in saved }.toSet() }
                    ?: default.days,
                start = prefs.getInt(START, default.start),
                end = prefs.getInt(END, default.end),
            )
        },
    )

    companion object {
        private const val LOCKED = "locked_apps"
        private const val ENABLED = "enabled"
        private const val DELAY = "relock_delay"
        private const val ASK = "ask_for_new_apps"
        private const val SCHEDULE = "schedule"
        private const val DAYS = "schedule_days"
        private const val START = "schedule_start"
        private const val END = "schedule_end"

        @Volatile private var instance: LockStore? = null

        fun get(context: Context): LockStore = instance ?: synchronized(this) {
            instance ?: LockStore(context.applicationContext).also { instance = it }
        }
    }
}
