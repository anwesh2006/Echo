package com.echo.accessibility.listening

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.echo.accessibility.EchoApplication
import com.echo.accessibility.audio.MicrophoneCapture
import com.echo.accessibility.audio.MicrophoneUnavailable
import com.echo.accessibility.audio.SoundCategory
import com.echo.accessibility.audio.LiveSoundDetector
import com.echo.accessibility.audio.YamnetClassifier
import com.echo.accessibility.data.CategoryPreferences
import com.echo.accessibility.data.SoundEvent
import com.echo.accessibility.ui.AlertVibrator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ListeningStatus(val isRunning: Boolean = false) {
    STOPPED,
    STARTING(true),
    LISTENING(true),
    STOPPING(true),
    MICROPHONE_UNAVAILABLE,
    MODEL_UNAVAILABLE,
    START_FAILED,
}

class ListeningService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var session: Job? = null
    private lateinit var notifications: ListeningNotifications
    private lateinit var vibrator: AlertVibrator

    override fun onCreate() {
        super.onCreate()
        notifications = ListeningNotifications(this)
        notifications.createChannels()
        vibrator = AlertVibrator(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> if (session == null) startSession()
            ACTION_STOP -> stopSession()
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        vibrator.cancel()
        if (mutableStatus.value.isRunning) mutableStatus.value = ListeningStatus.STOPPED
        super.onDestroy()
    }

    private fun startSession() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            fail(ListeningStatus.MICROPHONE_UNAVAILABLE)
            return
        }
        try {
            ServiceCompat.startForeground(
                this,
                ListeningNotifications.SESSION_ID,
                notifications.session(active = false),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                },
            )
        } catch (error: RuntimeException) {
            Log.w(TAG, "Could not start microphone foreground service", error)
            fail(ListeningStatus.START_FAILED)
            return
        }
        session = scope.launch { runSession() }
    }

    private suspend fun runSession() {
        val app = application as EchoApplication
        try {
            coroutineScope {
                val preferences = MutableStateFlow(app.preferences.categories.first())
                val observePreferences = launch {
                    app.preferences.categories.collect { preferences.value = it }
                }
                try {
                    withContext(Dispatchers.IO) { capture(app, preferences) }
                } finally {
                    observePreferences.cancel()
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "Listening stopped", error)
            fail(
                when (error) {
                    is MicrophoneUnavailable, is SecurityException -> ListeningStatus.MICROPHONE_UNAVAILABLE
                    is ModelUnavailable -> ListeningStatus.MODEL_UNAVAILABLE
                    else -> ListeningStatus.START_FAILED
                },
            )
        }
    }

    private suspend fun capture(
        app: EchoApplication,
        preferences: StateFlow<Map<SoundCategory, CategoryPreferences>>,
    ) {
        val classifier = try {
            YamnetClassifier.open(assets)
        } catch (error: Exception) {
            throw ModelUnavailable(error)
        } catch (error: LinkageError) {
            throw ModelUnavailable(error)
        }
        val detector = LiveSoundDetector()
        classifier.use { model ->
            MicrophoneCapture.collect(
                onStarted = {
                    withContext(Dispatchers.Main.immediate) {
                        mutableStatus.value = ListeningStatus.LISTENING
                        notifications.updateSession()
                    }
                },
                onWindow = { samples ->
                    val settings = preferences.value
                    val enabled = settings.filterValues { it.enabled }.keys
                    val scores = if (enabled.isEmpty()) emptyMap() else model.classify(samples)
                    for (category in detector.accept(scores, enabled)) {
                        deliver(app, category, settings.getValue(category))
                    }
                },
            )
        }
    }

    private suspend fun deliver(app: EchoApplication, category: SoundCategory, settings: CategoryPreferences) {
        val event = SoundEvent(category.key, System.currentTimeMillis(), "live")
        withContext(Dispatchers.Main.immediate) {
            mutableLatestEvent.value = event
            if (notifications.deliverAlert(category)) {
                vibrator.play(settings.pattern, backgroundAlert = true)
            }
        }
        try {
            app.history.add(event)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "Could not save sound event", error)
        }
    }

    private class ModelUnavailable(cause: Throwable) : Exception(cause)

    private fun stopSession() {
        if (mutableStatus.value == ListeningStatus.STOPPING) return
        mutableStatus.value = ListeningStatus.STOPPING
        scope.launch {
            session?.cancelAndJoin()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun fail(status: ListeningStatus) {
        mutableStatus.value = status
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val TAG = "EchoListening"
        private const val ACTION_START = "com.echo.accessibility.START_LISTENING"
        internal const val ACTION_STOP = "com.echo.accessibility.STOP_LISTENING"
        private val mutableStatus = MutableStateFlow(ListeningStatus.STOPPED)
        private val mutableLatestEvent = MutableStateFlow<SoundEvent?>(null)
        val status = mutableStatus.asStateFlow()
        val latestEvent = mutableLatestEvent.asStateFlow()

        fun start(context: Context) {
            if (mutableStatus.value.isRunning) return
            mutableStatus.value = ListeningStatus.STARTING
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, ListeningService::class.java).setAction(ACTION_START),
                )
            } catch (error: RuntimeException) {
                Log.w(TAG, "Could not request a listening session", error)
                mutableStatus.value = ListeningStatus.START_FAILED
            }
        }

        fun stop(context: Context) {
            if (!mutableStatus.value.isRunning || mutableStatus.value == ListeningStatus.STOPPING) return
            context.startService(Intent(context, ListeningService::class.java).setAction(ACTION_STOP))
        }
    }
}
