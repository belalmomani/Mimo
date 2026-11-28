package com.mimo.companion.domain.mood

import com.mimo.companion.mood.MoodStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Calendar

class MoodRepository(private val store: MoodStore) {
    private val _entries = MutableStateFlow(store.load())
    val entries: StateFlow<List<MoodEntry>> = _entries

    fun log(level: MoodLevel, note: String = "") {
        val entry = MoodEntry(level, note)
        store.append(entry)
        _entries.value = store.load()
    }

    fun loggedToday(): Boolean {
        val today = todayStart()
        return _entries.value.any { it.timestamp >= today }
    }

    fun todayEntry(): MoodEntry? {
        val today = todayStart()
        return _entries.value.lastOrNull { it.timestamp >= today }
    }

    private fun todayStart(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
