# Kairo 4.1

[Download the Android APK](https://github.com/shaikr34-boop/Kairo/releases/download/v4.1.0/Kairo-v4.1.apk) · [Release notes](https://github.com/shaikr34-boop/Kairo/releases/tag/v4.1.0)

An offline Android routine timer for study sessions, workouts, work breaks and everyday tasks. Run several timers together, pause just one or cancel the whole session. No account or internet permission.

**Beta for Android 13 and later.** Designed for the Galaxy S23 Ultra. On-device validation is still pending. [Phone setup and test guide](docs/phone-guide.md) · [Release notes](docs/release.md)

## Try a routine

- **Home** shows current sessions, a quick timer and favorites. Tap a timer to open the full countdown.
- **Library** contains 23 built-in routines in eight categories. Tap a routine to review it or use the play button to start.
- **+** opens the routine builder for custom stages, notes, breaks and repetitions.
- **Timers** lets you manage sessions independently or cancel all and reset voice.
- **Settings** includes theme, voice activation and privacy controls.

Try Custom Pomodoro with four 30-minute focus periods, three 5-minute breaks and a final 20-minute break. The total is 2 hours and 35 minutes. Add a subject and a goal, then edit any stage before saving. Presets are customizable starting points. Individual timing choices are not medical or educational recommendations.

## Architecture

| Source | Purpose |
|---|---|
| [Engine](app/src/main/java/dev/sirsips/Engine.java) | Routine snapshots, concurrent timers, stage transitions, daily voice lock, serialization |
| [Library](app/src/main/java/dev/sirsips/Library.java) | Presets and Pomodoro generation |
| [Reminder](app/src/main/java/dev/sirsips/Reminder.java) | One pending Android alarm for the earliest transition, stale broadcast checks and recovery |
| [Ring](app/src/main/java/dev/sirsips/Ring.java) | Short chime or alarm playback with notification controls |
| [Home](app/src/main/java/dev/sirsips/Home.java) | Native Android interface, routine editor and permissions |
| [Store](app/src/main/java/dev/sirsips/Store.java) | AES-GCM storage for routines, notes and timer state via Android Keystore |
| [Ear](app/src/main/java/dev/sirsips/Ear.java), [Voice](app/src/main/java/dev/sirsips/Voice.java) and [Vault](app/src/main/java/dev/sirsips/Vault.java) | Foreground microphone capture, dynamic time warping and separate encrypted phrase storage |

## Build and test

Open this directory in Android Studio with SDK 35, JDK 17 and a local Gradle 8.9 installation. The project has no Gradle wrapper or signing key. Run the commands below from the project root with Gradle and Bash available.

```sh
gradle :app:assembleDebug
bash checks/run.sh
```

The debug APK goes in app/build/outputs/apk/debug/. The application ID dev.sirsips preserves the original Android identity. Local debug builds have a different signer from the distributed beta and cannot install over it.

The Java checks cover all presets, 7,404 interval schedules, simultaneous transitions, cancellation, pausing, resuming, extension, skipping, serialization, missed reminders and synthetic sound matching. They do not exercise Android hardware, process restoration, notification delivery or actual speech. The distributed build was compiled directly with Android SDK tools 35.

## Privacy

Names and notes are hidden from notifications by default. The phone can display a next-alarm indicator. Voice activation is optional and requires a tap and confirmation. The microphone does not run in the background. The learned pattern is sensitive data. Similar sounds may match, so do not use it to verify identity. No tracking or network permission. This project has not received an independent security audit.
