package com.echo.accessibility

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import com.echo.accessibility.listening.ListeningNotifications
import com.echo.accessibility.listening.ListeningService
import com.echo.accessibility.ui.EchoApp
import com.echo.accessibility.ui.EchoTheme
import com.echo.accessibility.ui.EchoViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model: EchoViewModel by viewModels()
    private val microphonePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        model.updateMicrophonePermissionDenied(!granted)
        if (granted) {
            lifecycleScope.launch { lifecycle.withResumed { prepareNotifications() } }
        }
    }
    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        lifecycleScope.launch { lifecycle.withResumed { startListening() } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        ListeningNotifications(this).createChannels()
        setContent {
            EchoTheme {
                EchoApp(
                    model = model,
                    onStartListening = ::requestListening,
                    onStopListening = { ListeningService.stop(this) },
                    onNotificationSettings = ::openNotificationSettings,
                    onAppSettings = ::openAppSettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.updateNotificationAvailability(ListeningNotifications.alertsAvailable(this))
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            model.updateMicrophonePermissionDenied(false)
        }
    }

    private fun requestListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            prepareNotifications()
        } else {
            microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun prepareNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED &&
            !getPreferences(MODE_PRIVATE).getBoolean(NOTIFICATION_PROMPTED, false)
        ) {
            getPreferences(MODE_PRIVATE).edit { putBoolean(NOTIFICATION_PROMPTED, true) }
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startListening()
        }
    }

    private fun startListening() {
        model.updateNotificationAvailability(ListeningNotifications.alertsAvailable(this))
        ListeningService.start(this)
        model.stopDemo()
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
        )
    }

    private fun openAppSettings() {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
    }

    private companion object {
        const val NOTIFICATION_PROMPTED = "notification_permission_requested"
    }
}
