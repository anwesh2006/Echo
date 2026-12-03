package com.echo.accessibility.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.echo.accessibility.EchoApplication
import com.echo.accessibility.audio.DemoScoreSource
import com.echo.accessibility.audio.SoundCategory
import com.echo.accessibility.audio.SoundEventDetector
import com.echo.accessibility.audio.VibrationPattern
import com.echo.accessibility.data.CategoryPreferences
import com.echo.accessibility.data.SoundEvent
import com.echo.accessibility.listening.ListeningService
import com.echo.accessibility.listening.ListeningStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EchoState(
    val demoActive: Boolean = false,
    val listening: ListeningStatus = ListeningStatus.STOPPED,
    val notificationsAvailable: Boolean = true,
    val latestLive: SoundEvent? = null,
    val latestDemo: SoundEvent? = null,
    val microphonePermissionDenied: Boolean = false,
    val history: List<SoundEvent> = emptyList(),
    val preferences: Map<SoundCategory, CategoryPreferences> = emptyMap(),
    val message: String? = null,
)

class EchoViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as EchoApplication
    private val history = app.history
    private val preferences = app.preferences
    private val vibrator = AlertVibrator(application)
    private val detector = SoundEventDetector(SoundCategory.entries.associateWith { 0.7f })

    private val mutableState = MutableStateFlow(EchoState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            ListeningService.status.collect { status ->
                mutableState.update { it.copy(listening = status) }
            }
        }
        viewModelScope.launch {
            ListeningService.latestEvent.collect { event ->
                if (event != null) mutableState.update { it.copy(latestLive = event) }
            }
        }
        viewModelScope.launch {
            history.observe()
                .catch { report("Couldn’t load sound history.") }
                .collect { events -> mutableState.update { it.copy(history = events) } }
        }
        viewModelScope.launch {
            preferences.categories
                .catch { report("Couldn’t load alert settings.") }
                .collect { categories -> mutableState.update { it.copy(preferences = categories) } }
        }
    }

    fun toggleDemo() {
        if (state.value.listening.isRunning) return
        if (state.value.demoActive) {
            stopDemo()
        } else {
            detector.reset()
            mutableState.update { it.copy(demoActive = true) }
        }
    }

    fun stopDemo() {
        if (!state.value.demoActive) return
        detector.reset()
        vibrator.cancel()
        mutableState.update { it.copy(demoActive = false) }
    }

    fun updateNotificationAvailability(available: Boolean) {
        mutableState.update { it.copy(notificationsAvailable = available) }
    }

    fun updateMicrophonePermissionDenied(denied: Boolean) {
        mutableState.update { it.copy(microphonePermissionDenied = denied) }
    }

    fun simulate(category: SoundCategory) {
        val current = state.value
        if (!current.demoActive || current.preferences[category]?.enabled != true) return

        val enabled = current.preferences.filterValues { it.enabled }.keys
        DemoScoreSource.windowsFor(category).forEach { scores ->
            detector.accept(scores, enabled).forEach { detected ->
                val event = SoundEvent(detected.key, System.currentTimeMillis(), "demo")
                mutableState.update { it.copy(latestDemo = event) }
                vibrator.play(current.preferences.getValue(detected).pattern)
                save("Couldn’t save this detection.") { history.add(event) }
            }
        }
    }

    fun setEnabled(category: SoundCategory, enabled: Boolean) {
        save("Couldn’t update alert settings.") { preferences.setEnabled(category, enabled) }
    }

    fun setPattern(category: SoundCategory, pattern: VibrationPattern) {
        save("Couldn’t save the vibration pattern.") { preferences.setPattern(category, pattern) }
    }

    fun previewPattern(pattern: VibrationPattern) {
        if (!vibrator.play(pattern)) report("This device has no vibration motor.")
    }

    fun clearHistory() {
        save("Couldn’t clear sound history.") { history.clear() }
    }

    fun dismissMessage() {
        mutableState.update { it.copy(message = null) }
    }

    override fun onCleared() {
        if (state.value.demoActive) vibrator.cancel()
    }

    private fun report(message: String) {
        mutableState.update { it.copy(message = message) }
    }

    private fun save(errorMessage: String, operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                report(errorMessage)
            }
        }
    }
}
