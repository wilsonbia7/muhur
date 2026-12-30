package io.github.wilsonbia7.muhur.data

import android.content.Context
import androidx.core.content.edit
import io.github.wilsonbia7.muhur.core.Attempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Attempts(val list: List<Attempt> = emptyList(), val seenUntil: Long = 0) {
    val unseen get() = list.count { !it.opened && it.time > seenUntil }
}

/** The last failed attempts, newest first. Kept in private storage on this phone only. */
class AttemptStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("attempts", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(
        Attempts(prefs.getString(LIST, null).orEmpty().lines().mapNotNull(::parse), prefs.getLong(SEEN, 0)),
    )

    val attempts: StateFlow<Attempts> = state.asStateFlow()

    fun add(attempt: Attempt) = save(state.value.copy(list = (listOf(attempt) + state.value.list).take(LIMIT)))

    fun markSeen() {
        val newest = state.value.list.firstOrNull() ?: return
        save(state.value.copy(seenUntil = newest.time))
    }

    fun clear() = save(Attempts())

    private fun save(new: Attempts) {
        state.value = new
        prefs.edit {
            putString(LIST, new.list.joinToString("\n") { "${it.time} ${it.misses} ${it.opened} ${it.app}" })
            putLong(SEEN, new.seenUntil)
        }
    }

    private fun parse(line: String): Attempt? {
        val parts = line.split(' ', limit = 4)
        if (parts.size < 4) return null
        return Attempt(parts[3], parts[0].toLongOrNull() ?: return null, parts[1].toIntOrNull() ?: 0, parts[2].toBoolean())
    }

    companion object {
        private const val LIST = "list"
        private const val SEEN = "seen_until"
        private const val LIMIT = 100

        @Volatile private var instance: AttemptStore? = null

        fun get(context: Context): AttemptStore = instance ?: synchronized(this) {
            instance ?: AttemptStore(context.applicationContext).also { instance = it }
        }
    }
}
