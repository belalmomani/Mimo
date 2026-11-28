package com.mimo.companion.domain.custom

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class CustomPhraseRepository(private val store: CustomPhraseStore) {
    private val _phrases = MutableStateFlow(store.load())
    val phrases: StateFlow<List<CustomPhrase>> = _phrases

    fun add(text: String, event: PhraseEvent, hour: Int = -1, minute: Int = -1) {
        val phrase = CustomPhrase(UUID.randomUUID().toString(), text, event,
            scheduledHour = hour, scheduledMinute = minute)
        val updated = _phrases.value + phrase
        store.save(updated)
        _phrases.value = updated
    }

    fun remove(id: String) {
        val updated = _phrases.value.filterNot { it.id == id }
        store.save(updated)
        _phrases.value = updated
    }

    fun toggle(id: String) {
        val updated = _phrases.value.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        store.save(updated)
        _phrases.value = updated
    }

    fun allEnabled(): List<CustomPhrase> = _phrases.value.filter { it.enabled }

    fun pickForTap(): CustomPhrase? =
        allEnabled().filter { it.event == PhraseEvent.TAP }.randomOrNull()
}
