package dev.kokaki.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Called by Android at the alarm time. */
public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int id = intent.getIntExtra(Scheduler.EXTRA_ID, 0);
        Alarm alarm = new Store(context).get(id);
        if (alarm == null) return;

        boolean fromSnooze = intent.getData() != null
                && "/snooze".equals(intent.getData().getPath());
        if (fromSnooze) {
            alarm.snoozeAt = 0;
        } else if (alarm.days == 0) {
            alarm.enabled = false;
        }
        // Set up the next day first, so it is safe even if ringing fails.
        Scheduler.apply(context, alarm);
        AlarmService.ring(context, id);
    }
}
