package dev.kokaki.alarm;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.UUID;

/** Shared by the two pages that add a song: pick a file, copy it into the app, then open Cut audio. */
abstract class AudioImportActivity extends Activity {
    /** Set when the page was opened from Edit alarm, to choose a sound for that one alarm. */
    static final String EXTRA_FOR_ALARM = "forAlarm";

    private static final int PICK_AUDIO = 1;
    private static final int FIRST_CLIP_MS = 30_000;

    /** Called when copying starts and ends, so the page can show it. */
    abstract void onBusy(boolean busy);

    /** Called after Cut audio has been opened for the new song. */
    abstract void onSongAdded();

    final boolean forAlarm() {
        return getIntent().getBooleanExtra(EXTRA_FOR_ALARM, false);
    }

    final void openCut(int songId) {
        startActivity(new Intent(this, CutActivity.class)
                .putExtra(CutActivity.EXTRA_SONG, songId)
                .putExtra(EXTRA_FOR_ALARM, forAlarm()));
    }

    final void pickAudio() {
        try {
            startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("audio/*"), PICK_AUDIO);
        } catch (ActivityNotFoundException e) {
            toast(R.string.error_picker);
        }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_AUDIO && result == RESULT_OK && data != null && data.getData() != null) {
            importAudio(data.getData());
        }
    }

    /** Copies the file into the app, so alarms still work if the original is moved or deleted. */
    private void importAudio(Uri uri) {
        onBusy(true);
        Store store = new Store(this);
        String fileName = UUID.randomUUID().toString();
        File file = store.soundFile(fileName);
        new Thread(() -> {
            String name = displayName(uri);
            int duration = 0;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in != null) {
                    Files.copy(in, file.toPath());
                    duration = duration(file);
                }
            } catch (IOException | RuntimeException e) {
                duration = 0;
            }
            int length = duration;
            if (length <= 0) file.delete();
            runOnUiThread(() -> {
                if (length > 0) {
                    Song song = new Song();
                    song.file = fileName;
                    song.name = name;
                    song.durationMs = length;
                    song.endMs = Math.min(FIRST_CLIP_MS, length);
                    store.saveSong(song);
                    if (isDestroyed()) return;
                    onBusy(false);
                    openCut(song.id);
                    onSongAdded();
                } else if (!isDestroyed()) {
                    onBusy(false);
                    toast(R.string.error_audio);
                }
            });
        }).start();
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getString(0).replaceFirst("\\.[A-Za-z0-9]{2,4}$", "");
            }
        } catch (RuntimeException e) {
            // Use the plain name below.
        }
        return getString(R.string.my_sound);
    }

    private static int duration(File file) throws IOException {
        MediaMetadataRetriever reader = new MediaMetadataRetriever();
        try {
            reader.setDataSource(file.getPath());
            String ms = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return ms == null ? 0 : Integer.parseInt(ms);
        } finally {
            reader.release();
        }
    }

    final void toast(int text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
