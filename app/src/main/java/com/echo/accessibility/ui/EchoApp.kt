package com.echo.accessibility.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.echo.accessibility.audio.SoundCategory
import com.echo.accessibility.data.SoundEvent
import com.echo.accessibility.listening.ListeningStatus
import java.text.DateFormat
import java.util.Date

private enum class Screen(val label: String, val icon: ImageVector) {
    LISTEN("Listen", Icons.Filled.Home),
    DEMO("Demo", Icons.Filled.Notifications),
    HISTORY("History", Icons.AutoMirrored.Filled.List),
    SETTINGS("Settings", Icons.Filled.Settings),
}

@Composable
fun EchoApp(
    model: EchoViewModel,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onNotificationSettings: () -> Unit,
    onAppSettings: () -> Unit,
) {
    val state by model.state.collectAsStateWithLifecycle()
    var screen by rememberSaveable { mutableStateOf(Screen.LISTEN) }
    val snackbar = remember { SnackbarHostState() }

    BackHandler(enabled = screen != Screen.LISTEN) { screen = Screen.LISTEN }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            model.dismissMessage()
        }
    }

    Scaffold(
        containerColor = Ink,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Panel) {
                Screen.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = screen == destination,
                        onClick = { screen = destination },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        label = { Text(destination.label) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MintDark),
                    )
                }
            }
        },
    ) { insets ->
        Box(
            Modifier.fillMaxSize().padding(insets),
            contentAlignment = Alignment.TopCenter,
        ) {
            val contentWidth = Modifier.widthIn(max = 560.dp).fillMaxWidth()
            key(screen) {
                if (screen == Screen.HISTORY) {
                    HistoryScreen(state.history, model::clearHistory, contentWidth)
                } else {
                    Column(
                        modifier = contentWidth
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        when (screen) {
                            Screen.LISTEN -> ListenScreen(
                                state,
                                onStartListening,
                                onStopListening,
                                onNotificationSettings,
                                onAppSettings,
                            )
                            Screen.DEMO -> DemoScreen(state, model::toggleDemo, model::simulate)
                            Screen.SETTINGS -> SettingsScreen(
                                state.preferences,
                                model::setEnabled,
                                model::setPattern,
                                model::previewPattern,
                            )
                            Screen.HISTORY -> Unit
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListenScreen(
    state: EchoState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onNotificationSettings: () -> Unit,
    onAppSettings: () -> Unit,
) {
    Text("Echo", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
    val status = state.listening
    val latestAlert = remember { BringIntoViewRequester() }
    EchoPanel(horizontalAlignment = Alignment.CenterHorizontally) {
        SignalGraphic(status == ListeningStatus.LISTENING)
        val title = when (status) {
            ListeningStatus.STOPPED -> "Ready to listen"
            ListeningStatus.STARTING -> "Starting microphone"
            ListeningStatus.LISTENING -> "Listening"
            ListeningStatus.STOPPING -> "Stopping"
            ListeningStatus.MICROPHONE_UNAVAILABLE -> "Microphone unavailable"
            ListeningStatus.MODEL_UNAVAILABLE -> "Sound model unavailable"
            ListeningStatus.START_FAILED -> "Listening interrupted"
        }
        val description = when (status) {
            ListeningStatus.STOPPED -> "Detect doorbells, vehicle horns, and everyday alarms. Audio stays on this device."
            ListeningStatus.STARTING -> "Preparing on-device sound recognition."
            ListeningStatus.LISTENING -> "Echo keeps listening when the screen locks."
            ListeningStatus.STOPPING -> "Releasing the microphone."
            ListeningStatus.MICROPHONE_UNAVAILABLE -> "Check microphone access and close any app using the microphone, then try again."
            ListeningStatus.MODEL_UNAVAILABLE -> "Restart Echo and try again."
            ListeningStatus.START_FAILED -> "Tap Start listening to try again."
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = Muted,
        )
        if (status.isRunning) {
            OutlinedButton(
                onClick = onStop,
                enabled = status != ListeningStatus.STOPPING,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Stop listening") }
        } else {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Start listening") }
        }
    }

    if (state.microphonePermissionDenied) {
        EchoPanel {
            Text("Microphone access is off", style = MaterialTheme.typography.titleMedium)
            Text("Allow microphone access in Android settings to start live listening.", color = Muted)
            OutlinedButton(onClick = onAppSettings) { Text("App settings") }
        }
    }

    if (!state.notificationsAvailable) {
        EchoPanel {
            Text("Sound notifications are off", style = MaterialTheme.typography.titleMedium)
            Text("Open Echo to see detections. Enable notifications for lock-screen alerts and vibration.", color = Muted)
            OutlinedButton(onClick = onNotificationSettings) { Text("Notification settings") }
        }
    }

    state.latestLive?.let { event ->
        Column(
            Modifier.bringIntoViewRequester(latestAlert)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            EventCard(event, latest = true)
        }
        LaunchedEffect(event) { latestAlert.bringIntoView() }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DemoScreen(
    state: EchoState,
    onToggle: () -> Unit,
    onSimulate: (SoundCategory) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Echo", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Text(
            "Simulated sounds",
            color = Mint,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.background(MintDark, CircleShape).padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }

    val latestAlert = remember { BringIntoViewRequester() }

    EchoPanel(horizontalAlignment = Alignment.CenterHorizontally) {
        SignalGraphic(state.demoActive)
        Text(
            if (state.demoActive) "Demo running" else "Ready to test",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Text(
            if (state.demoActive) "Choose a sound to trigger an alert."
            else if (state.listening.isRunning) "Stop live listening to start a demo."
            else "Try visual and vibration alerts with simulated sounds.",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = Muted,
        )
        if (state.demoActive) {
            OutlinedButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) { Text("Stop demo") }
        } else {
            Button(
                onClick = onToggle,
                enabled = state.preferences.isNotEmpty() && !state.listening.isRunning,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Start demo")
            }
        }
    }

    state.latestDemo?.let { event ->
        Column(
            Modifier.bringIntoViewRequester(latestAlert)
                .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            EventCard(event, latest = true)
        }
        LaunchedEffect(event) { latestAlert.bringIntoView() }
    }

    if (state.demoActive) {
        SectionTitle("Simulate a sound")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundCategory.entries.forEach { category ->
                val enabled = state.preferences[category]?.enabled == true
                FilledTonalButton(
                    onClick = { onSimulate(category) },
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (enabled) category.title else "${category.title} · Disabled in settings")
                }
            }
        }
    }
}

@Composable
private fun SignalGraphic(active: Boolean) {
    val stroke = if (active) Mint else Muted
    Canvas(Modifier.size(if (active) 100.dp else 148.dp)) {
        val radius = size.minDimension / 2f
        drawCircle(MintDark.copy(alpha = if (active) 0.75f else 0.25f), radius * 0.61f)
        for (factor in listOf(0.61f, 0.79f, 0.98f)) {
            drawCircle(stroke.copy(alpha = 0.28f), radius * factor, style = Stroke(width = 1.dp.toPx()))
        }
        val heights = listOf(0.20f, 0.42f, 0.64f, 0.40f, 0.22f)
        heights.forEachIndexed { index, height ->
            val x = center.x + (index - 2) * radius * 0.16f
            val halfHeight = height * radius / 2f
            drawLine(
                color = stroke,
                start = Offset(x, center.y - halfHeight),
                end = Offset(x, center.y + halfHeight),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun EchoPanel(
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier.fillMaxWidth().background(Panel, shape).border(1.dp, Line, shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = horizontalAlignment,
    ) {
        content()
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
}

@Composable
internal fun EventCard(event: SoundEvent, latest: Boolean = false) {
    val category = SoundCategory.fromKey(event.categoryKey) ?: return
    val caption = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(event.occurredAtMillis))
    EchoPanel {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CategoryIcon(category)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (latest) Text("Latest alert", style = MaterialTheme.typography.labelMedium, color = category.tint)
                Text(
                    if (latest) category.alertTitle else category.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (event.source == "demo") "$caption · Simulated" else caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
    }
}

@Composable
internal fun CategoryIcon(category: SoundCategory) {
    Box(
        modifier = Modifier.size(44.dp).background(category.tint.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        when (category) {
            SoundCategory.DOORBELL ->
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = category.tint)
            SoundCategory.HORN -> Canvas(Modifier.size(22.dp)) {
                val lineWidth = 2.dp.toPx()
                val middle = size.height / 2
                drawLine(category.tint, Offset(0f, middle), Offset(size.width * .55f, middle), lineWidth)
                drawLine(category.tint, Offset(size.width * .55f, middle), Offset(size.width * .9f, middle * .45f), lineWidth)
                drawLine(category.tint, Offset(size.width * .55f, middle), Offset(size.width * .9f, middle * 1.55f), lineWidth)
                drawLine(category.tint, Offset(size.width * .9f, middle * .45f), Offset(size.width * .9f, middle * 1.55f), lineWidth)
            }
            SoundCategory.ALARM ->
                Icon(Icons.Filled.Warning, contentDescription = null, tint = category.tint)
        }
    }
}

private val SoundCategory.tint: Color
    get() = when (this) {
        SoundCategory.DOORBELL -> Mint
        SoundCategory.HORN -> Gold
        SoundCategory.ALARM -> Rose
    }
