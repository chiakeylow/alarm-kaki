package dev.kokaki.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;

import java.util.TimeZone;

/** Hands alarms to Android, which wakes the phone at the exact time even if the app is closed. */
final class Scheduler {
    static final String EXTRA_ID = "id";
    static final int SNOOZE_MINUTES = 5;

    private Scheduler() {}

    /** Saves the alarm and makes Android's schedule match it. */
    static void apply(Context c, Alarm a) {
        long now = System.currentTimeMillis();
        a.nextAt = a.enabled ? NextTime.after(now, a.hour, a.minute, a.days, TimeZone.getDefault()) : 0;
        if (a.snoozeAt <= now) a.snoozeAt = 0;
        new Store(c).save(a);
        set(c, a.id, "main", a.nextAt);
        set(c, a.id, "snooze", a.snoozeAt);
    }

    static void delete(Context c, int id) {
        set(c, id, "main", 0);
        set(c, id, "snooze", 0);
        new Store(c).delete(id);
    }

    /** Android forgets alarms after a restart, so set them all again. */
    static void applyAll(Context c, boolean afterRestart) {
        long now = System.currentTimeMillis();
        for (Alarm a : new Store(c).all()) {
            boolean missedOnce = a.days == 0 && a.nextAt > 0 && a.nextAt <= now;
            if (afterRestart && missedOnce) a.enabled = false;
            apply(c, a);
        }
    }

    static boolean canSchedule(Context c) {
        return Build.VERSION.SDK_INT < 31
                || c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }

    private static void set(Context c, int id, String kind, long at) {
        AlarmManager manager = c.getSystemService(AlarmManager.class);
        // The data address keeps each alarm's main and snooze entries separate.
        Intent intent = new Intent(c, AlarmReceiver.class)
                .setData(Uri.parse("alarm://" + id + "/" + kind))
                .putExtra(EXTRA_ID, id);
        PendingIntent ring = PendingIntent.getBroadcast(c, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        manager.cancel(ring);
        if (at > 0 && canSchedule(c)) {
            PendingIntent show = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            manager.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), ring);
        }
    }
}
