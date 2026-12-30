package io.github.wilsonbia7.muhur.core

/** A page that came to the front, at the wall clock time Android noted for it. */
data class Opened(val packageName: String, val activity: String, val time: Long)

/**
 * Finds what is new each time Android's usage log is read again.
 * Every look overlaps the previous one: Android may enter a page late, or stamp it slightly off after correcting
 * the phone's clock, and relying on the newest time alone would then miss an app that was opened.
 */
class OpenedLog {
    private val seen = HashSet<Opened>()

    /** [page] is all that the log holds since [from], oldest first. Returns the unseen part, ending with what is in front now. */
    fun add(page: List<Opened>, from: Long): List<Opened> {
        seen.removeAll { it.time < from }
        val fresh = page.filter(seen::add)
        return if (fresh.isEmpty() || fresh.last() == page.last()) fresh else fresh + page.last()
    }
}
