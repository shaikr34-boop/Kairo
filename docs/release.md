# Kairo 5.0 · Public beta

Install Kairo-v5.0.apk on Android 13 or newer. Choose Update over the signed 4.4 build. Wait for important timers to finish before updating. Do not clear storage. No intermediate APK is required.

## Try the new features

- **Timers → Insights** enables local history for new routines. Run a 15-second quick timer and let it finish. The chart groups completions by local finish date. Use the arrows to compare seven-day periods. Pauses are excluded, breaks are included, and concurrent timers count separately. An earlier skipped stage contributes only time spent. Canceling or skipping the last stage records no finish. A streak can end today or yesterday. History stores the most recent 2,000 finishes without notes or recordings. Turning history off clears it.
- **Library → routine title → Schedule** saves a copy with a local start time and selected weekdays. Routines can also be chosen from Saved. Allow notifications and Alarms & reminders. Timers → Schedules shows next starts, a seven-day agenda, editing, disabling and deletion. Scheduled copies are independent of edits or deletion of the original. Cancel all timers leaves future schedules enabled. Pause all schedules to stop future starts. A start missed by at least a minute or overlapping the same routine is skipped. Time-zone changes use local wall time. Spring gaps move forward, and a repeated hour uses its first occurrence.
- **Widget** — Long-press a blank area of the phone Home screen, choose Widgets, find Kairo and add the timer. Tap the countdown to open Kairo. Pause, resume, add a minute or switch between timers. The Next button selects another timer. It does not skip a stage.
- **Settings → Display & alerts** offers four accents, three chimes, three ring sounds, English progress cues and optional vibration. Ring and Silent retain their own behavior. Enabling spoken stage changes replaces stage chimes with bundled speech. No microphone is needed to play cues.
- **Timer notification** is opt-in under Display & alerts. Android and Samsung lock-screen settings determine which controls appear. Someone holding the phone may be able to change a timer. Keep the feature off if that is a concern. Routine names are hidden by default on widget and notification. The widget uses the system launcher. Remove it to stop displaying controls there.

## Phone checks

1. Check previous favorites and Home choices. Confirm microphone access stays off until explicitly used.
2. Start two quick timers. Switch timers from the widget, pause one, extend it and check both remaining times in Kairo.
3. Enable Insights, finish a new short timer, then disable history and confirm it clears. Recent routines and Most used by you are separate preferences.
4. Schedule a short test two minutes ahead for today. Lock the screen, check the start and end alerts, then delete that test schedule. Repeat after reboot and first unlock before using recurring schedules regularly.
5. Test the controls with both lock-screen privacy settings, large text, muted alerts and battery saver. Android force-stop, disabled alarms, notification restrictions and vendor power management can interrupt delivery.

## Build checks

Automated Java checks cover 128 presets, 7,404 interval combinations, 5,715 recurrence transitions, DST changes, privacy resets, history totals, pause and resume, and widget action validation. A simulated upgrade from 4.4 preserved saved items, ranking counts, Home choices, paused and running timers. No hardware, battery life or Android accessibility results have been verified. This is a public beta.

The added permission is VIBRATE. Kairo has no internet permission or account. Kairo's app data stays in local storage, and routine history and schedule copies use the encrypted routine file.

APK SHA-256  `15f1892c4fc9958430bd883fb4b3c6c5d9c488ad5954d0569cdd09d63b040b51`
