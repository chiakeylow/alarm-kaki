package dev.kokaki.alarm;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;

/** Full-screen Stop / Snooze page, shown over the lock screen. */
public class RingActivity extends Activity {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT < 27) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        setContentView(R.layout.activity_ring);
        Ui.fitSystemBars(findViewById(R.id.root));
        findViewById(R.id.stop).setOnClickListener(v -> AlarmService.stop(this));
        findViewById(R.id.snooze).setOnClickListener(v -> AlarmService.snooze(this));
    }

    @Override
    protected void onStart() {
        super.onStart();
        Alarm alarm = AlarmService.ringing;
        if (alarm == null) {
            finish();
            return;
        }
        AlarmService.onEnded = this::finish;
        ((TextView) findViewById(R.id.time)).setText(Ui.time(this, alarm));
        ((TextView) findViewById(R.id.date)).setText(DateUtils.formatDateTime(this,
                System.currentTimeMillis(), DateUtils.FORMAT_SHOW_WEEKDAY | DateUtils.FORMAT_SHOW_DATE));
        Song song = new Store(this).song(alarm.songId);
        ((TextView) findViewById(R.id.sound)).setText(
                song == null ? getString(R.string.default_sound) : song.name);
        TextView part = findViewById(R.id.part);
        part.setVisibility(song == null ? View.GONE : View.VISIBLE);
        if (song != null) {
            part.setText(getString(song.loop ? R.string.part_loop : R.string.part_once,
                    Ui.part(this, song)));
        }
    }

    @Override
    protected void onStop() {
        AlarmService.onEnded = null;
        super.onStop();
    }
}
