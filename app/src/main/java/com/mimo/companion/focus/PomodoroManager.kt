package com.mimo.companion.focus

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class PomodoroState { IDLE, WORK, SHORT_BREAK, LONG_BREAK }

class PomodoroManager {
    var workMinutes = 25
    var shortBreakMinutes = 5
    var longBreakMinutes = 15
    var sessionsBeforeLongBreak = 4

    private val _state = MutableStateFlow(PomodoroState.IDLE)
    val state: StateFlow<PomodoroState> = _state

    private val _secondsLeft = MutableStateFlow(0)
    val secondsLeft: StateFlow<Int> = _secondsLeft

    private val _sessionCount = MutableStateFlow(0)
    val sessionCount: StateFlow<Int> = _sessionCount

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null

    var onWorkStart: (() -> Unit)? = null
    var onBreakStart: (() -> Unit)? = null
    var onSessionDone: (() -> Unit)? = null

    fun start() {
        if (_state.value != PomodoroState.IDLE) return
        startWork()
    }

    fun stop() {
        timerJob?.cancel()
        _state.value = PomodoroState.IDLE
        _secondsLeft.value = 0
    }

    private fun startWork() {
        _state.value = PomodoroState.WORK
        _secondsLeft.value = workMinutes * 60
        onWorkStart?.invoke()
        startTimer { onWorkFinished() }
    }

    private fun onWorkFinished() {
        val count = _sessionCount.value + 1
        _sessionCount.value = count
        onSessionDone?.invoke()
        if (count % sessionsBeforeLongBreak == 0) startLongBreak()
        else startShortBreak()
    }

    private fun startShortBreak() {
        _state.value = PomodoroState.SHORT_BREAK
        _secondsLeft.value = shortBreakMinutes * 60
        onBreakStart?.invoke()
        startTimer { startWork() }
    }

    private fun startLongBreak() {
        _state.value = PomodoroState.LONG_BREAK
        _secondsLeft.value = longBreakMinutes * 60
        onBreakStart?.invoke()
        startTimer { stop() }
    }

    private fun startTimer(onDone: () -> Unit) {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (_secondsLeft.value > 0) {
                delay(1000)
                _secondsLeft.value -= 1
            }
            onDone()
        }
    }
}
