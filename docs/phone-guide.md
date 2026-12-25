# Kairo 3.0 • Built-in water alarms

Android 13+ • Designed for the Galaxy S23 Ultra. For an in-place upgrade, use an APK signed by the same developer key. This repository contains source only.

## Upgrade and setup

1. Remove only the old Kairo or Sir Sips entries manually in Samsung Clock. Those alarms belong to Samsung Clock. Updating or uninstalling Kairo does not remove them. Old round tracking is cleared on upgrade. Your saved schedule and encrypted Kairo voice pattern stay local.
2. Open Kairo. Tap Allow notifications and then Allow alarms & reminders. Return from Android Settings. Use an audible alarm volume and allow alarms through any relevant Do Not Disturb mode.
3. Tap Customize schedule. Choose 1–100 alarms and a positive whole number of minutes per interval. The product must be under 1,440 minutes. For a five-hour round use 20 and 15. Save stores the next schedule. Changes during a round affect the following round.
4. Tap Start manually and confirm within 20 seconds. The first reminder comes one interval from confirmation. The screen can turn off. Android may display a next-alarm icon or time. Kairo adds no Samsung Clock entries.
5. Dismiss from the notification or Kairo to silence only the current reminder. The default alarm tone plays for up to 30 seconds with a beep fallback on playback error. There is no forced full-screen takeover. Only one future alarm is scheduled at a time. After the last reminder, the schedule for that round clears and the daily voice lock remains until midnight or one minute after the final due time, whichever comes later.
6. Cancel all & reset voice stops playback and cancels future Kairo reminders. Confirm Reset now. After completion use Reset voice lock for a new round that day. The microphone stays off. Erase voice pattern removes the enrollment separately.

## Two-minute phone check

Choose two alarms one minute apart. Start and lock the phone. After the first alert, dismiss it. Open Kairo and confirm one remaining. Tap Cancel all & reset voice and confirm. Check that the second does not ring at the two-minute mark. Restore your preferred schedule. For a separate auto-clear check, let a single one-minute reminder finish.

## Voice and privacy

Manual mode needs no microphone. To enroll, tap Teach a phrase, allow microphone access and tap again. Repeat a distinctive phrase three times with short pauses. Use Test without alarms. Tap Listen for a 15-second window, speak, and confirm. Training lasts at most 45 seconds. A voice match is not identity authentication. Similar sounds or recordings can match. The activity releases the microphone on match, timeout, focus loss or leaving the app. Raw audio is processed in memory. A derived voice pattern is encrypted with an Android Keystore key in private no-backup storage. Preferences store the schedule, lock, round ID, position and small setup/status flags.

Kairo uses Android AlarmManager.setAlarmClock with an immutable pending intent to a private receiver. A unique round ID and index reject stale deliveries. The alarm service has media playback capability only. It uses a short wake lock and a notification while sounding. The receiver can restore future reminders after reboot and unlock, app update or exact alarm access restoration. Missed slots are skipped. No Internet, accessibility, contacts, storage, external Clock or background microphone permission. Android Settings opens for permission setup.

Permissions include notifications, exact alarms, boot completion, foreground service and media playback, wake lock, and optional microphone for voice. Device settings, force-stop, revoking permissions, clock changes, power management or a muted alarm volume can affect delivery. Reopen Kairo after force-stop. A reboot requires unlocking before restoration. The app has not been physically tested on an S23 Ultra or independently security audited.

## Developer notes

Open the project in Android Studio with SDK 35, Gradle 8.9 (local distribution) and JDK 17. Build :app:assembleDebug. This source archive has no signing keys or wrapper. The distributed build was assembled with Android SDK tools 35. A local build with another key cannot update the signed distribution in place.

Run the pure Java checks under Bash with a JDK

    mkdir -p out
    javac -d out app/src/main/java/dev/sirsips/{Voice,Plan,Timeline}.java checks/Check.java
    java -ea -cp out dev.sirsips.Check

These checks cover timing, rollover, schedule boundaries, replay rejection, cancellation state, round replacement, missed slots and synthetic sounds. Android scheduling, notification controls and audio require device validation.
