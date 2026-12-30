package dev.kokaki.alarm;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;

/** Two steps: download a song in the browser, then pick it. Pixabay has no music API to do this in the app. */
public class PixabayActivity extends AudioImportActivity {
    private static final String PIXABAY_MUSIC = "https://pixabay.com/music/";

    private TextView pick;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_pixabay);
        Ui.fitSystemBars(findViewById(R.id.root));
        pick = findViewById(R.id.pick);
        pick.setOnClickListener(v -> pickAudio());
        findViewById(R.id.back).setOnClickListener(v -> finish());
        findViewById(R.id.open).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PIXABAY_MUSIC)));
            } catch (ActivityNotFoundException e) {
                toast(R.string.error_browser);
            }
        });
    }

    @Override
    void onBusy(boolean busy) {
        pick.setEnabled(!busy);
        pick.setText(busy ? R.string.loading : R.string.pick_song);
    }

    @Override
    void onSongAdded() {
        finish();
    }
}
