# Kairo 5.0

[Download for Android 13+](https://github.com/shaikr34-boop/Kairo/releases/download/v5.0.0/Kairo-v5.0.apk) · [GitHub release](https://github.com/shaikr34-boop/Kairo/releases/tag/v5.0.0)

## Kairo 5.0 for Android 13 and newer

Kairo is an offline routine timer with 128 editable presets across eight categories. Start with three suggested routines per category, choose your Home shortcuts, or create a sequence with your own notes, breaks and repetitions.

### Highlights
- Schedule automatic starts by weekday and review the next seven days.
- Run several timers and control them from the Home screen widget. Optional notification actions depend on Android lock-screen settings.
- Turn on Insights for completion history, streaks and weekly time by category.
- Choose accent colors, chimes, alarm sounds, vibration or bundled English progress cues.

### Privacy
Kairo has no internet permission or account requirement. Insights, personal rankings, recent routines and timer notifications are off by default. Voice matching is optional and tap-activated. Vibration is optional.


[New features and phone test checklist](docs/release.md)

## Personalize Home

On a new installation, choose Get started, then pick up to three categories or skip this step. Existing users can open Settings → Customize Home → Your categories. Tap a selected category to remove it. The order you select determines the order on Home and in the Library. All eight categories remain available.

The first category supplies the featured routine when no timers are active. Open a routine in Library or Saved routines and tap Feature on Home to override it. Return to Customize Home to switch back to automatic selection. You can hide the featured routine, quick actions and favorites independently. Active timers always stay visible.

Recent routines is off by default. Enable it in Customize Home or Settings → Privacy. Restart a routine from a copy of its stages, notes and timing at the time it was started. The last five distinct starts are kept in the encrypted routine file. Home shows two, and See all shows five. Clear the list there, or turn off Recent routines to erase the list and stop recording. This is independent of Most used by you. Saved routines, favorites and active timers remain separate.


An offline Android routine timer for study sessions, workouts, work breaks and everyday tasks. Run several timers together, pause just one or cancel the whole session. No account or internet permission.

**Beta for Android 13 and later.** Designed for the Galaxy S23 Ultra. On-device validation is still pending. [Phone setup and test guide](docs/phone-guide.md) · [Release notes](docs/release.md)

[Browse all 128 routines](docs/routines.md)


The Library opens with eight categories. Each shows a suggested first routine. Tap a category to see three picks, then See all to browse the rest. Search works across hidden routines. Tap Any length to filter total time including repeats.

Top pick and Recommended are editorial labels. The optional Most used by you setting ranks presets by starts, including sessions you cancel. Enable it in Settings → Privacy. The top result can earn that label after two starts. Counts are stored in the encrypted local routine file without a timeline. Turning it off erases the counts while leaving favorites, timers and saved routines intact.

The voice picker now opens with categories and a shortcut to saved routines. Search covers all categories.

This is a public beta for Android 13+. Install Kairo-v5.0.apk as an update. Test on your phone before relying on alarms.

## Try a routine

- **Home** shows current sessions, a quick timer and favorites. Tap a timer to open the full countdown.
- **Library** contains 128 built-in routines in eight categories. Tap a routine to review it or use the play button to start.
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

Names and notes are hidden from notifications by default. The phone can display a next-alarm indicator. Voice activation is optional and requires a tap and confirmation. The microphone does not run in the background. The learned pattern is sensitive data. Similar sounds may match, so do not use it to verify identity. No network permission. Optional history and ranking counts stay on this device. This project has not received an independent security audit.
