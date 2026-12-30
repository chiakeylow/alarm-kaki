package dev.kokaki.alarm;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

/** Add or change one alarm: time, days and sound. */
public class EditActivity extends Activity {
    private Alarm alarm;
    private TimePicker picker;

    /** Goes back to the open Edit alarm page with this song chosen. 0 is the phone's alarm sound. */
    static void useSong(Activity from, int songId) {
        from.startActivity(new Intent(from, EditActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(CutActivity.EXTRA_SONG, songId));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_edit);
        Ui.fitSystemBars(findViewById(R.id.root));
        picker = findViewById(R.id.picker);

        loadAlarm(state);
        picker.setIs24HourView(DateFormat.is24HourFormat(this));
        picker.setHour(alarm.hour);
        picker.setMinute(alarm.minute);
        showDays();

        findViewById(R.id.sound_row).setOnClickListener(v ->
                startActivity(new Intent(this, AudioActivity.class)
                        .putExtra(AudioImportActivity.EXTRA_FOR_ALARM, true)));
        findViewById(R.id.cancel).setOnClickListener(v -> finish());
        findViewById(R.id.save).setOnClickListener(v -> save());
        View delete = findViewById(R.id.delete);
        delete.setVisibility(alarm.id == 0 ? View.GONE : View.VISIBLE);
        delete.setOnClickListener(v -> {
            Scheduler.delete(this, alarm.id);
            finish();
        });
    }

    private void loadAlarm(Bundle state) {
        if (state != null) {
            try {
                alarm = Alarm.fromJson(new JSONObject(state.getString("draft", "{}")));
                return;
            } catch (JSONException e) {
                // Fall through and load the saved one.
            }
        }
        alarm = new Store(this).get(getIntent().getIntExtra(Scheduler.EXTRA_ID, 0));
        if (alarm == null) alarm = new Alarm();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        alarm.songId = intent.getIntExtra(CutActivity.EXTRA_SONG, alarm.songId);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Song song = new Store(this).song(alarm.songId);
        if (song == null) alarm.songId = 0; // It was deleted on the Audio page.
        TextView part = findViewById(R.id.sound_part);
        part.setVisibility(song == null ? View.GONE : View.VISIBLE);
        if (song != null) part.setText(Ui.part(this, song));
        ((TextView) findViewById(R.id.sound_name)).setText(
                song == null ? getString(R.string.default_sound) : song.name);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        readTime();
        out.putString("draft", alarm.toJson().toString());
    }

    private void showDays() {
        ViewGroup row = findViewById(R.id.days);
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView chip = (TextView) row.getChildAt(i);
            int bit = 1 << i;
            chip.setText(Ui.dayName(i, false).substring(0, 1));
            chip.setContentDescription(Ui.dayName(i, true));
            chip.setSelected((alarm.days & bit) != 0);
            chip.setOnClickListener(v -> {
                alarm.days ^= bit;
                chip.setSelected((alarm.days & bit) != 0);
            });
        }
    }

    private void readTime() {
        alarm.hour = picker.getHour();
        alarm.minute = picker.getMinute();
    }

    private void save() {
        picker.clearFocus(); // Takes in a time that was typed but not confirmed.
        readTime();
        alarm.enabled = true;
        alarm.snoozeAt = 0;
        Scheduler.apply(this, alarm);
        Toast.makeText(this, Ui.ringsIn(this, alarm.nextAt), Toast.LENGTH_SHORT).show();
        finish();
    }
}
