package dev.kokaki.alarm;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Tick the alarms that should use a song, or add a new time. Nothing changes until Apply. */
public class ApplyActivity extends Activity {
    private Song song;
    private List<Alarm> alarms;
    private final Set<Alarm> ticked = new HashSet<>();
    private ViewGroup list;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Store store = new Store(this);
        song = store.song(getIntent().getIntExtra(CutActivity.EXTRA_SONG, 0));
        if (song == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_apply);
        Ui.fitSystemBars(findViewById(R.id.root));
        list = findViewById(R.id.list);
        ((TextView) findViewById(R.id.song)).setText(
                getString(R.string.song_and_part, song.name, Ui.part(this, song)));

        alarms = store.all();
        for (Alarm alarm : alarms) {
            if (alarm.songId == song.id) ticked.add(alarm);
            addRow(alarm);
        }
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.new_time).setOnClickListener(v -> askNewTime());
        findViewById(R.id.apply).setOnClickListener(v -> apply());
    }

    private void addRow(Alarm alarm) {
        View row = getLayoutInflater().inflate(R.layout.row_apply, list, false);
        ((TextView) row.findViewById(R.id.time)).setText(Ui.time(this, alarm));
        ((TextView) row.findViewById(R.id.days)).setText(Ui.days(this, alarm));
        CheckBox tick = row.findViewById(R.id.tick);
        tick.setContentDescription(Ui.time(this, alarm));
        tick.setChecked(ticked.contains(alarm));
        tick.setOnCheckedChangeListener((button, on) -> {
            if (on) ticked.add(alarm);
            else ticked.remove(alarm);
        });
        row.setOnClickListener(v -> tick.toggle());
        list.addView(row);
    }

    private void askNewTime() {
        Alarm alarm = new Alarm();
        new TimePickerDialog(this, (picker, hour, minute) -> {
            alarm.hour = hour;
            alarm.minute = minute;
            alarms.add(alarm);
            ticked.add(alarm);
            addRow(alarm);
        }, alarm.hour, alarm.minute, DateFormat.is24HourFormat(this)).show();
    }

    private void apply() {
        if (alarms.isEmpty()) {
            Toast.makeText(this, R.string.add_time_first, Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder times = new StringBuilder();
        for (Alarm alarm : alarms) {
            boolean used = alarm.songId == song.id;
            boolean use = ticked.contains(alarm);
            if (use) {
                if (times.length() > 0) times.append(", ");
                times.append(Ui.time(this, alarm));
            }
            if (use == used) continue;
            if (alarm.id == 0 && !use) continue; // A new time that was unticked again.
            alarm.songId = use ? song.id : 0;
            if (use) alarm.enabled = true;
            Scheduler.apply(this, alarm);
        }
        String message = times.length() == 0 ? getString(R.string.not_used)
                : getString(R.string.applied_to, times);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
        finish();
    }
}
