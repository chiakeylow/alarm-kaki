package dev.kokaki.alarm;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;

/** Plays a sound from one point to another, once or in a loop, at the phone's alarm volume. */
final class ClipPlayer {
    interface Listener {
        void onPosition(int ms);
        void onFinished();
        void onError();
    }

    static final AudioAttributes ALARM_AUDIO = new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build();

    private static final int TICK_MS = 50;
    private static final int START_TIMEOUT_MS = 5000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private Listener listener;
    private int startMs;
    private int endMs;
    private boolean loop;
    private boolean seeking;

    /** An endMs of 0 means play to the end of the file. */
    void play(Context c, Uri sound, int startMs, int endMs, boolean loop, float volume, Listener listener) {
        stop();
        this.startMs = startMs;
        this.endMs = endMs;
        this.loop = loop;
        this.listener = listener;

        MediaPlayer p = new MediaPlayer();
        player = p;
        p.setAudioAttributes(ALARM_AUDIO);
        p.setVolume(volume, volume);
        p.setOnPreparedListener(mp -> seekToStart());
        p.setOnSeekCompleteListener(mp -> {
            if (player != mp) return;
            seeking = false;
            mp.start();
            handler.removeCallbacksAndMessages(null);
            handler.post(this::tick);
        });
        p.setOnCompletionListener(mp -> {
            if (player == mp) reachedEnd();
        });
        p.setOnErrorListener((mp, what, extra) -> {
            if (player == mp) fail();
            return true;
        });
        // If the file never starts, report it instead of staying silent.
        handler.postDelayed(this::fail, START_TIMEOUT_MS);
        try {
            p.setDataSource(c, sound);
            p.prepareAsync();
        } catch (IOException | RuntimeException e) {
            handler.removeCallbacksAndMessages(null);
            handler.post(this::fail);
        }
    }

    void setVolume(float volume) {
        if (player != null) player.setVolume(volume, volume);
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        listener = null;
        seeking = false;
        if (player != null) {
            player.release();
            player = null;
        }
    }

    private void seekToStart() {
        if (player == null) return;
        seeking = true;
        player.seekTo(startMs, MediaPlayer.SEEK_CLOSEST);
    }

    private void tick() {
        if (player == null || seeking) return;
        int position = player.getCurrentPosition();
        if (endMs > 0 && position >= endMs) {
            reachedEnd();
            return;
        }
        listener.onPosition(position);
        if (player != null) handler.postDelayed(this::tick, TICK_MS);
    }

    private void reachedEnd() {
        if (seeking) return;
        if (loop) {
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(this::fail, START_TIMEOUT_MS);
            seekToStart();
        } else {
            Listener l = listener;
            stop();
            if (l != null) l.onFinished();
        }
    }

    private void fail() {
        Listener l = listener;
        stop();
        if (l != null) l.onError();
    }
}
