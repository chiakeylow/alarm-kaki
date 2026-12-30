package dev.kokaki.alarm;

import android.Manifest;
import android.app.Activity;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.drawable.AnimatedVectorDrawable;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/** The Alarms page. */
public class MainActivity extends Activity {
    /** The logo moves for 1 second, then rests briefly. */
    private static final int OPENING_MS = 1300;

    private ViewGroup list;
    private TextView warning;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        Ui.fitSystemBars(findViewById(R.id.root));
        list = findViewById(R.id.list);
        warning = findViewById(R.id.warning);
        findViewById(R.id.add).setOnClickListener(v ->
                startActivity(new Intent(this, EditActivity.class)));
        findViewById(R.id.nav_alarms).setSelected(true);
        findViewById(R.id.nav_audio).setOnClickListener(v -> {
            startActivity(new Intent(this, AudioActivity.class));
            overridePendingTransition(0, 0);
        });
        if (state != null) return;
        // Only when opened from the app icon, and never in the way of a ringing alarm.
        if (getIntent().hasCategory(Intent.CATEGORY_LAUNCHER) && AlarmService.ringing == null) {
            showOpening();
        } else {
            askForNotifications();
        }
    }

    /** Plays the logo over the page, which is already loaded behind it. A tap skips it. */
    private void showOpening() {
        View opening = findViewById(R.id.opening);
        ImageView logo = findViewById(R.id.opening_logo);
        Runnable close = () -> {
            opening.setOnClickListener(null);
            opening.animate().alpha(0f).setDuration(200).withEndAction(() -> {
                opening.setVisibility(View.GONE);
                askForNotifications();
            });
        };
        opening.setVisibility(View.VISIBLE);
        opening.setOnClickListener(v -> {
            opening.removeCallbacks(close);
            close.run();
        });
        opening.post(() -> ((AnimatedVectorDrawable) logo.getDrawable()).start());
        opening.postDelayed(close, OPENING_MS);
    }

    private void askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (AlarmService.ringing != null) startActivity(new Intent(this, RingActivity.class));
        new Store(this).deleteUnusedSounds();
        showAlarms();
        showWarning();
    }

    private void showAlarms() {
        List<Alarm> alarms = new Store(this).all();
        list.removeAllViews();
        findViewById(R.id.empty).setVisibility(alarms.isEmpty() ? View.VISIBLE : View.GONE);
        for (Alarm alarm : alarms) {
            View row = getLayoutInflater().inflate(R.layout.row_alarm, list, false);
            TextView time = row.findViewById(R.id.time);
            time.setText(Ui.time(this, alarm));
            time.setAlpha(alarm.isOn() ? 1f : 0.4f);
            ((TextView) row.findViewById(R.id.days)).setText(Ui.days(this, alarm));
            ((TextView) row.findViewById(R.id.sound)).setText(Ui.sound(this, alarm));
            row.setOnClickListener(v -> startActivity(new Intent(this, EditActivity.class)
                    .putExtra(Scheduler.EXTRA_ID, alarm.id)));

            Switch toggle = row.findViewById(R.id.toggle);
            toggle.setChecked(alarm.isOn());
            toggle.setContentDescription(Ui.time(this, alarm));
            toggle.setOnCheckedChangeListener((button, on) -> {
                alarm.enabled = on;
                alarm.snoozeAt = 0;
                Scheduler.apply(this, alarm);
                if (on) Toast.makeText(this, Ui.ringsIn(this, alarm.nextAt), Toast.LENGTH_SHORT).show();
                showAlarms();
            });
            list.addView(row);
        }
    }

    /** Shows the first phone setting that would stop an alarm from working. Tap it to fix. */
    private void showWarning() {
        NotificationManager notifications = getSystemService(NotificationManager.class);
        AudioManager audio = getSystemService(AudioManager.class);
        Uri thisApp = Uri.parse("package:" + getPackageName());

        if (!Scheduler.canSchedule(this)) {
            warn(R.string.warn_exact, new Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, thisApp));
        } else if (!notifications.areNotificationsEnabled()) {
            warn(R.string.warn_notifications, new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        } else if (Build.VERSION.SDK_INT >= 34 && !notifications.canUseFullScreenIntent()) {
            warn(R.string.warn_full_screen, new Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, thisApp));
        } else if (audio.getStreamVolume(AudioManager.STREAM_ALARM) == 0) {
            warn(R.string.warn_volume, new Intent(Settings.ACTION_SOUND_SETTINGS));
        } else {
            warning.setVisibility(View.GONE);
        }
    }

    private void warn(int text, Intent fix) {
        warning.setText(text);
        warning.setVisibility(View.VISIBLE);
        warning.setOnClickListener(v -> startActivity(fix));
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        showWarning();
    }
}
