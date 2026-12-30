# Kokaki Alarm

An Android alarm that plays the part of an audio file you choose, from one second to another.

## Put it on your phone

1. Install Android Studio and open this folder. Let it finish syncing, and accept any SDK download it offers.
2. On the phone, turn on Developer options, then USB debugging.
3. Connect the phone by USB and press Run.

Needs Android 8 or newer.

## Add a song from Pixabay

1. Open **Audio**, tap **Add from Pixabay**, then **Open Pixabay** and download a track.
2. Go back to the app and tap **Pick the song**. The track is in Downloads.
3. Drag the handles, tap − and +, or type From and To. Choose if it loops. Tap Play to check.
4. Tap **Use for alarm**, tick the times and tap **Apply**.

Do not put Pixabay tracks inside the app itself without checking their licence. It bans sharing tracks on their own.

## Test before you trust it

Set each alarm 2 minutes ahead.

- [ ] Rings with the screen off and the app swiped away
- [ ] Loop on: plays only the chosen seconds, and repeats them
- [ ] Loop off: plays once, then only vibrates
- [ ] One song applied to two alarms plays on both
- [ ] Stop and Snooze work on the lock screen
- [ ] Rings after a restart, before you unlock the phone
- [ ] Rings overnight

Some phones (Xiaomi, Oppo, Vivo, Huawei, Samsung) stop apps to save battery. If an alarm is missed,
set the app's battery use to Unrestricted and allow auto-start if the phone has that setting.

## Where things are

| File | Job |
|---|---|
| `MainActivity` | List of alarms |
| `EditActivity` | Time, days and sound of one alarm |
| `AudioActivity`, `PixabayActivity` | Your songs, and adding new ones |
| `AudioImportActivity` | Copies a picked file into the app |
| `CutActivity`, `RangeBar` | From, To and Loop |
| `ApplyActivity` | Puts a song on several alarms |
| `Clip` | Rules for the From and To times |
| `NextTime`, `Scheduler` | When to ring next, and telling Android |
| `AlarmReceiver`, `AlarmService` | Ringing |
| `ClipPlayer` | Plays one part of a sound, looping |
| `RingActivity` | Stop and Snooze screen |
| `RescheduleReceiver` | Sets alarms again after a restart |

Run the logic tests with `./gradlew test`.
