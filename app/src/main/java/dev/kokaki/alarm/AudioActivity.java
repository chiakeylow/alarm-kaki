package dev.kokaki.alarm;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.List;

/** The Audio page: all your songs. Also used by Edit alarm to choose a sound. */
public class AudioActivity extends AudioImportActivity {
    private ViewGroup list;
    private TextView addPhone;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_audio);
        Ui.fitSystemBars(findViewById(R.id.root));
        list = findViewById(R.id.list);
        addPhone = findViewById(R.id.add_phone);
        addPhone.setOnClickListener(v -> pickAudio());
        findViewById(R.id.add_pixabay).setOnClickListener(v ->
                startActivity(new Intent(this, PixabayActivity.class)
                        .putExtra(EXTRA_FOR_ALARM, forAlarm())));

        findViewById(R.id.back).setVisibility(forAlarm() ? View.VISIBLE : View.GONE);
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.nav).setVisibility(forAlarm() ? View.GONE : View.VISIBLE);
        findViewById(R.id.nav_audio).setSelected(true);
        findViewById(R.id.nav_alarms).setOnClickListener(v -> {
            finish();
            overridePendingTransition(0, 0);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        showSongs();
    }

    private void showSongs() {
        List<Song> songs = new Store(this).songs();
        list.removeAllViews();
        findViewById(R.id.empty).setVisibility(songs.isEmpty() ? View.VISIBLE : View.GONE);
        if (forAlarm()) {
            addRow(getString(R.string.default_sound), "", v -> EditActivity.useSong(this, 0));
        }
        for (Song song : songs) {
            addRow(song.name, getString(R.string.song_details,
                    Clip.format(song.durationMs), Ui.part(this, song)), v -> openCut(song.id));
        }
    }

    private void addRow(String name, String details, View.OnClickListener onClick) {
        View row = getLayoutInflater().inflate(R.layout.row_song, list, false);
        ((TextView) row.findViewById(R.id.name)).setText(name);
        TextView small = row.findViewById(R.id.details);
        small.setText(details);
        small.setVisibility(details.isEmpty() ? View.GONE : View.VISIBLE);
        row.setOnClickListener(onClick);
        list.addView(row);
    }

    @Override
    void onBusy(boolean busy) {
        addPhone.setEnabled(!busy);
        addPhone.setText(busy ? R.string.loading : R.string.add_from_phone);
    }

    @Override
    void onSongAdded() {
        // Stay open, so Back from Cut audio returns to the list.
    }
}
