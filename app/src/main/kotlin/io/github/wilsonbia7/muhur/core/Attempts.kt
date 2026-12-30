package io.github.wilsonbia7.muhur.core

/** Someone reached a lock and did not get in, or got in only after fingerprints that did not match. */
data class Attempt(val app: String, val time: Long, val misses: Int, val opened: Boolean)

/**
 * Follows one lock from the moment it asks until it is opened or left.
 * Android tells apps about fingerprints that do not match, but not about a wrong PIN.
 */
class AttemptTracker(private val onAttempt: (Attempt) -> Unit) {
    private var app: String? = null
    private var since = 0L
    private var misses = 0

    fun onAsked(app: String, now: Long) {
        if (app == this.app) return
        onLeft(now)
        this.app = app
        since = now
        misses = 0
    }

    fun onMiss() {
        misses++
    }

    fun onOpened(now: Long) {
        app?.let { if (misses > 0) onAttempt(Attempt(it, now, misses, opened = true)) }
        app = null
    }

    /** Another app came to the front. */
    fun onForeground(app: String, now: Long) {
        if (app != this.app) onLeft(now)
    }

    fun onLeft(now: Long) {
        // Opening the wrong app and turning back at once is not worth a note.
        app?.let { if (misses > 0 || now - since >= SHORTEST_MILLIS) onAttempt(Attempt(it, now, misses, opened = false)) }
        app = null
    }

    companion object {
        const val SHORTEST_MILLIS = 2_000L
    }
}
