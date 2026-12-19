package com.mimo.companion.water

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class WaterTracker(context: Context) {
    private val prefs = context.getSharedPreferences("mimo_water", Context.MODE_PRIVATE)

    val dailyGoal: Int = 8
    private val _glasses = MutableStateFlow(loadToday())
    val glasses: StateFlow<Int> = _glasses

    fun addGlass() {
        val new = (_glasses.value + 1).coerceAtMost(dailyGoal)
        saveToday(new)
        _glasses.value = new
    }

    fun removeGlass() {
        val new = (_glasses.value - 1).coerceAtLeast(0)
        saveToday(new)
        _glasses.value = new
    }

    fun reset() { saveToday(0); _glasses.value = 0 }

    fun goalReached(): Boolean = _glasses.value >= dailyGoal

    /** عدد أكواب يوم معيّن (للتقارير) */
    fun glassesOn(c: java.util.Calendar): Int =
        prefs.getInt("${c.get(java.util.Calendar.YEAR)}_${c.get(java.util.Calendar.DAY_OF_YEAR)}", 0)

    private fun todayKey(): String {
        val c = java.util.Calendar.getInstance()
        return "${c.get(java.util.Calendar.YEAR)}_${c.get(java.util.Calendar.DAY_OF_YEAR)}"
    }

    private fun loadToday(): Int = prefs.getInt(todayKey(), 0)
    private fun saveToday(v: Int) = prefs.edit().putInt(todayKey(), v).apply()
}
