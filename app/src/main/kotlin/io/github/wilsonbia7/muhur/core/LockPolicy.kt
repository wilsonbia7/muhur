package io.github.wilsonbia7.muhur.core

/** How long an app stays open after the user leaves it. */
enum class RelockDelay(val graceMillis: Long, val endsWithScreen: Boolean) {
    IMMEDIATE(0, true),
    SECONDS_30(30_000, false),
    MINUTE_1(60_000, false),
    MINUTES_5(300_000, false),
    SCREEN_OFF(Long.MAX_VALUE, true),
}

/**
 * Decides when an app must be locked. Holds no Android types, so every rule can be unit tested.
 * Times come from a clock that cannot be changed by the user (elapsed time since boot).
 */
class LockPolicy(
    private val isLocked: (String) -> Boolean,
    private val delay: () -> RelockDelay,
) {
    private class Session(var leftAt: Long? = null)

    private val sessions = HashMap<String, Session>()

    var foreground: String? = null
        private set

    /** Returns true if [app] came to the front and has to be locked now. */
    fun onForeground(app: String, now: Long): Boolean {
        if (app != foreground) {
            leaveForeground(now)
            foreground = app
        }
        return mustLock(app, now)
    }

    fun onUnlocked(app: String, now: Long) {
        if (app != foreground) {
            leaveForeground(now)
            foreground = app
        }
        sessions[app] = Session()
    }

    fun onScreenOff(now: Long) {
        if (delay().endsWithScreen) sessions.clear() else leaveForeground(now)
    }

    /** The phone was unlocked again. Returns the app to lock, if the one in front needs it. */
    fun onScreenBack(now: Long): String? = foreground?.takeIf { mustLock(it, now) }

    private fun leaveForeground(now: Long) {
        foreground?.let(sessions::get)?.let { if (it.leftAt == null) it.leftAt = now }
    }

    private fun mustLock(app: String, now: Long): Boolean {
        if (!isLocked(app)) return false
        val session = sessions[app] ?: return true
        val leftAt = session.leftAt
        if (leftAt != null && now - leftAt >= delay().graceMillis) {
            sessions.remove(app)
            return true
        }
        session.leftAt = null
        return false
    }
}
