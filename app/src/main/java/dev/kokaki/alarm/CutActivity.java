package dev.kokaki.alarm;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** Choose which seconds of a song to play, and whether they loop. Changes are saved when you leave. */
public class CutActivity extends Activity {
    static final String EXTRA_SONG = "song";

    private final ClipPlayer preview = new ClipPlayer();
    private Song song;
    private RangeBar range;
    private EditText from;
    private EditText to;
    private TextView play;
    private boolean fillingFields;
    private boolean previewing;
    private boolean deleted;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        song = new Store(this).song(getIntent().getIntExtra(EXTRA_SONG, 0));
        if (song == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_cut);
        Ui.fitSystemBars(findViewById(R.id.root));
        range = findViewById(R.id.range);
        from = findViewById(R.id.from);
        to = findViewById(R.id.to);
        play = findViewById(R.id.play);

        ((TextView) findViewById(R.id.name)).setText(song.name);
        ((TextView) findViewById(R.id.length)).setText(
                getString(R.string.sound_length, Clip.format(song.durationMs)));
        showPart();

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                if (!fillingFields) readFields(false);
            }
        };
        from.addTextChangedListener(watcher);
        to.addTextChangedListener(watcher);
        range.setListener(this::setPart);

        findViewById(R.id.from_minus).setOnClickListener(v -> nudge(-1, 0));
        findViewById(R.id.from_plus).setOnClickListener(v -> nudge(1, 0));
        findViewById(R.id.to_minus).setOnClickListener(v -> nudge(0, -1));
        findViewById(R.id.to_plus).setOnClickListener(v -> nudge(0, 1));

        Switch loop = findViewById(R.id.loop);
        loop.setChecked(song.loop);
        showLoop();
        loop.setOnCheckedChangeListener((button, on) -> {
            stopPreview();
            song.loop = on;
            showLoop();
        });

        play.setOnClickListener(v -> togglePreview());
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.delete).setOnClickListener(v -> askDelete());
        TextView use = findViewById(R.id.use);
        boolean forAlarm = getIntent().getBooleanExtra(AudioImportActivity.EXTRA_FOR_ALARM, false);
        use.setText(forAlarm ? R.string.use_for_this_alarm : R.string.use_for_alarm);
        use.setOnClickListener(v -> {
            if (!readFields(true)) return;
            new Store(this).saveSong(song);
            if (forAlarm) {
                EditActivity.useSong(this, song.id);
            } else {
                startActivity(new Intent(this, ApplyActivity.class).putExtra(EXTRA_SONG, song.id));
            }
        });
    }

    @Override
    protected void onPause() {
        if (song != null) {
            stopPreview();
            if (!deleted) new Store(this).saveSong(song);
        }
        super.onPause();
    }

    // ---- From and To ----

    private void showPart() {
        range.setRange(song.startMs, song.endMs, song.durationMs);
        fillingFields = true;
        from.setText(Clip.format(song.startMs));
        to.setText(Clip.format(song.endMs));
        from.setError(null);
        to.setError(null);
        fillingFields = false;
    }

    private void setPart(int startMs, int endMs) {
        stopPreview();
        song.startMs = startMs;
        song.endMs = endMs;
        showPart();
    }

    private void nudge(int startSeconds, int endSeconds) {
        int start = (song.startMs / 1000 + startSeconds) * 1000;
        int end = endSeconds == 0 ? song.endMs
                : Clip.endMs(song.endMs / 1000 + endSeconds, song.durationMs);
        if (Clip.isValid(start, end, song.durationMs)) setPart(start, end);
    }

    /** Takes the typed times. Returns false if they do not work, and can mark the problem. */
    private boolean readFields(boolean showProblem) {
        stopPreview();
        from.setError(null);
        to.setError(null);
        int start = Clip.parseSeconds(from.getText().toString());
        int end = Clip.parseSeconds(to.getText().toString());
        if (start < 0) return bad(showProblem, from, getString(R.string.error_time));
        if (end < 0) return bad(showProblem, to, getString(R.string.error_time));
        if (end > song.durationMs / 1000) {
            return bad(showProblem, to,
                    getString(R.string.error_too_long, Clip.format(song.durationMs)));
        }
        int endMs = Clip.endMs(end, song.durationMs);
        if (!Clip.isValid(start * 1000, endMs, song.durationMs)) {
            return bad(showProblem, to, getString(R.string.error_order));
        }
        song.startMs = start * 1000;
        song.endMs = endMs;
        range.setRange(song.startMs, song.endMs, song.durationMs);
        return true;
    }

    private boolean bad(boolean show, EditText field, String message) {
        if (show) field.setError(message);
        return false;
    }

    private void showLoop() {
        ((TextView) findViewById(R.id.loop_help)).setText(
                song.loop ? R.string.loop_on : R.string.loop_off);
    }

    // ---- Preview ----

    private void togglePreview() {
        if (previewing) {
            stopPreview();
            return;
        }
        if (!readFields(true)) return;
        previewing = true;
        play.setText(R.string.stop);
        Uri sound = Uri.fromFile(new Store(this).soundFile(song.file));
        preview.play(this, sound, song.startMs, song.endMs, song.loop, 1f, new ClipPlayer.Listener() {
            @Override public void onPosition(int ms) { range.setPosition(ms); }
            @Override public void onFinished() { stopPreview(); }
            @Override public void onError() {
                stopPreview();
                Toast.makeText(CutActivity.this, R.string.error_audio, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void stopPreview() {
        preview.stop();
        previewing = false;
        play.setText(R.string.play);
        range.setPosition(-1);
    }

    private void askDelete() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_song)
                .setMessage(R.string.delete_song_help)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    deleted = true;
                    new Store(this).deleteSong(song.id);
                    finish();
                })
                .show();
    }
}
