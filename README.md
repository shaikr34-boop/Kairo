# Kairo

Offline water reminders for Android 13+ with optional voice activation. Set the number of alarms and the minutes between them. Kairo schedules one alarm at a time and clears the round when it ends.

**Status** • Personal Android project, version 3.0. Built for the Galaxy S23 Ultra. Physical-device validation of this version is pending.

## Why I built it

I wanted a reminder every 15 minutes for five hours. The first version sent 20 alarms to Samsung Clock. When I pressed Cancel All, the phone opened Clock and left the cleanup to me.

I moved scheduling into Kairo. It stores the round locally and registers only the next alarm with Android. That gives the app a single pending reminder to cancel and keeps the phone’s Clock list clear.

## Try it

📱 **[Download Kairo v3.0.0 (APK)](https://github.com/shaikr34-boop/Kairo/releases/download/v3.0.0/Kairo-S23-v3.0.apk)**

### Installation

1. Download the APK using the link above.
2. Install it on your Android device.
3. Allow notifications and Alarms & reminders.
4. Customize your alarm schedule.
5. Train your wake phrase or start manually.

### Requirements

- Android 13 or higher
- Microphone access (optional, for voice activation)
- No internet connection required

### Feedback

Found a bug or have a feature suggestion?

[Open an issue](https://github.com/shaikr34-boop/Kairo/issues)

## How it works

| Component | Responsibility |
| --- | --- |
| [Plan](app/src/main/java/dev/sirsips/Plan.java) | Validates the schedule and calculates alarm times and the daily lock. |
| [Timeline](app/src/main/java/dev/sirsips/Timeline.java) | Tracks the current round and rejects stale deliveries using a round ID and index. |
| [Reminder](app/src/main/java/dev/sirsips/Reminder.java) | Schedules, restores and cancels alarms through Android AlarmManager. |
| [Ring](app/src/main/java/dev/sirsips/Ring.java) | Plays the alarm for up to 30 seconds and exposes a Dismiss action. |
| [Ear](app/src/main/java/dev/sirsips/Ear.java) and [Voice](app/src/main/java/dev/sirsips/Voice.java) | Capture short samples and compare spectral features with dynamic time warping. |
| [Vault](app/src/main/java/dev/sirsips/Vault.java) | Encrypts the learned pattern using AES-GCM and an Android Keystore key. |

## Privacy and limitations

Kairo has no internet permission. Tap Listen to open a 15-second listening window. Training allows up to 45 seconds. A match releases the microphone and requires confirmation. Audio samples stay in memory. You can delete the encrypted pattern in the app. Similar sounds can match, so voice activation is unsuitable for identity verification.

The [manifest](app/src/main/AndroidManifest.xml) declares alarm, notification, playback, wake lock, reboot and microphone permissions. Force-stopping Kairo or changing system permissions can interrupt reminders. After reboot, unlock the phone to allow restoration. Test alarm volume and notification behavior on your device.

## Build

Use Android Studio with SDK 35, JDK 17 and a local Gradle 8.9 installation. Open this folder as the project root. No Gradle wrapper or private signing key is bundled. With Gradle on your path, run the following from the repository root.

```sh
gradle :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. The package ID `dev.sirsips` preserves the project's original Android identity. A debug build cannot replace an installed APK signed with another key.

## Tests

Run the [Java checks](checks/Check.java) from the repository root using Bash and a JDK.

```bash
bash checks/run.sh
```

The checks cover 7,404 valid combinations of alarm counts and intervals, invalid inputs, midnight rollover, daily locks, cancelled or replaced rounds, missed reminders and synthetic sounds. They simulate schedule transitions. Actual Android delivery, lock-screen playback and speech matching require device tests.
