# Echo

Echo is an Android accessibility app that turns selected environmental sounds into visual and vibration alerts. The first milestone is an offline, interactive demo of the alert flow for doorbells, vehicle horns, and alarms.

## Run the demo

Open this project in Android Studio with JDK 17 and Android SDK 35, or run:

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. The minimum supported device version is Android 8.0 (API 26). Use a physical phone to feel the vibration patterns.

1. In **Listen**, tap **Start demo**.
2. Simulate a **Doorbell**, **Vehicle horn**, or **Alarm**. Each tap runs synthetic score windows through the event detector and produces a visual alert, the category’s vibration pattern, and a history entry.
3. Open **History** to review detections. Demo entries are marked **Simulated**.
4. In **Settings**, enable categories, edit the pulse count and duration, or preview a pattern.

This milestone uses on-screen sound simulations. It has no microphone or Internet permission. History and preferences are stored on the device, with Android app backup disabled.

## Architecture

```mermaid
flowchart LR
    Demo["Demo score source"] --> Detector["Sound event detector"]
    Detector --> Alert["Compose alert + Android vibration"]
    Detector --> History["Room history"]
    Settings["DataStore preferences"] --> Detector
    Settings --> Alert
```

- **`audio`** contains the score source for the demo, category definitions, and the detector. The detector accepts chronological category scores, requires consecutive windows to confirm an event, and suppresses repeats until the sound clears. Its thresholds are demo defaults.
- **`data`** persists events with Room and saves enabled categories and vibration patterns with DataStore. History records the category, event time, and source. It contains no raw audio.
- **`ui`** contains the Listen, History, and Settings screens. A view model coordinates demo input, the detector, history, and alert delivery.

## Next milestone

Connect `AudioRecord` to a rolling in-memory PCM buffer and a bundled TensorFlow Lite audio model. Verify the model’s label map and start with doorbell recognition. Map the model output to Echo’s category scores and deliver those windows to the existing detector. Then tune horn and alarm thresholds using representative recordings and background sounds.

For real listening, start a microphone foreground service from a visible user action, provide a persistent Stop action, and add background alert delivery. Verify offline detection, locked-screen behavior, and alert latency on a physical device. Echo is a supplemental accessibility aid. Keep relying on dedicated emergency alerting systems.
