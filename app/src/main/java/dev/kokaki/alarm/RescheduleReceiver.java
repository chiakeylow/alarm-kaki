package dev.kokaki.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Sets alarms again after a restart, an app update, or a clock or time zone change. */
public class RescheduleReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean restarted = Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)
                || Intent.ACTION_BOOT_COMPLETED.equals(action);
        Scheduler.applyAll(context, restarted);
    }
}
