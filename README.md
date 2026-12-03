# Echo

Echo is an Android accessibility app for people who are deaf or hard of hearing. It listens for doorbells, vehicle horns, and everyday phone and tabletop alarm clocks, then shows the detected sound and plays a vibration pattern. Recognition runs offline on the phone.

## Features

- **Live listening** keeps an explicitly started microphone session running while the app is backgrounded or the screen is locked. Stop it in Echo or from the listening notification.
- **Sound alerts** name the detected category and use the same notification priority. Choose which categories are enabled and edit or preview their vibration patterns in Settings.
- **History** shows each detection with its time and source. Events expire after 30 days and can be cleared sooner.
- **Demo mode** lets you trigger simulated sounds without microphone access. Simulated detections are labeled in History.

## Build and try Echo

Use JDK 17 and Android SDK 35. Echo supports Android 8.0 (API 26) and newer.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

The APK builds to `app/build/outputs/apk/debug/app-debug.apk`.

1. Install the APK on a physical Android phone. Open **Listen**, tap **Start listening**, and grant microphone and notification access.
2. Ring a doorbell or play a distinct ringing or beeping alarm from a second device. Check the visual alert, vibration, and history entry.
3. Lock the phone and try another sound with airplane mode enabled. With notifications and lock-screen content enabled, the alert shows the detected category.
4. Tap **Stop listening** in Echo or **Stop** in the listening notification. For a microphone-free walkthrough, open **Demo**, tap **Start demo**, and choose a sound.

## Architecture

![Echo's on-device architecture. Live audio passes through AudioRecord, an in-memory PCM buffer, and YAMNet. Live and demo scores use the same event detection rules. Confirmed detections drive alerts and local history, with DataStore supplying alert preferences.](docs/architecture.svg)

| Component | Role |
| --- | --- |
| Microphone foreground service | Owns the live listening session and releases the microphone when listening stops. |
| AudioRecord and the PCM buffer | Capture 16 kHz mono audio and hold overlapping inference windows in memory. |
| Bundled YAMNet and LiteRT | Run TensorFlow Lite inference and map model scores to doorbell, vehicle horn, and alarm categories. |
| Sound event detection | Applies category settings and confirmation rules. It suppresses repeat detections while a sound remains active. Demo mode uses synthetic scores through the same detection rules. |
| Compose, notifications, and vibration | Show the detected category and play its configured vibration. Live events can also post an Android notification. |
| Room, DataStore, and WorkManager | Store events and preferences locally. WorkManager schedules periodic cleanup of events older than 30 days. |

The bundled model and labels use the Apache License, Version 2.0. [Model attribution](app/src/main/assets/yamnet/NOTICE)

## Privacy and detection limits

Echo keeps microphone audio in memory and has no Internet permission. History stores the category, time, and source of each event.

The initial detector favors sensitivity. Incoming ringtones can trigger alarm alerts, and some melodic phone alarms may be missed. Android notification settings, lock-screen settings, and Do Not Disturb can affect alert delivery. Echo supplements dedicated emergency alerting systems.

## Contributing

Pick an issue, review its acceptance criteria, and assign it to yourself or another contributor. [Echo issue backlog](https://github.com/anwesh2006/Echo/issues)
