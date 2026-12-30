package dev.kokaki.alarm;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.RingtoneManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.format.DateFormat;

import java.io.File;
import java.util.Date;

/** Rings the alarm. Runs in the foreground so Android does not stop it. */
public class AlarmService extends Service {
    private static final String RING = "ring";
    private static final String STOP = "stop";
    private static final String SNOOZE = "snooze";
    private static final String CHANNEL_RING = "ringing";
    private static final String CHANNEL_MISSED = "missed";
    private static final int NOTE_RING = 1;
    private static final int NOTE_MISSED = 2;
    private static final long GIVE_UP_MS = 10 * 60 * 1000L;
    private static final int FADE_STEPS = 20;
    private static final int FADE_STEP_MS = 500;

    private static PowerManager.WakeLock wakeLock;

    /** The alarm ringing now, or null. */
    static Alarm ringing;
    /** Lets the ringing screen close itself when the alarm ends. */
    static Runnable onEnded;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ClipPlayer player = new ClipPlayer();
    private AudioFocusRequest focus;
    private ToneGenerator beeper;

    static void ring(Context c, int id) {
        // Keep the phone awake while the service starts.
        if (wakeLock == null) {
            wakeLock = c.getSystemService(PowerManager.class)
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "kokaki:alarm");
            wakeLock.setReferenceCounted(false);
        }
        wakeLock.acquire(GIVE_UP_MS + 60_000);
        c.startForegroundService(new Intent(c, AlarmService.class)
                .setAction(RING).putExtra(Scheduler.EXTRA_ID, id));
    }

    static void stop(Context c) {
        c.startService(new Intent(c, AlarmService.class).setAction(STOP));
    }

    static void snooze(Context c) {
        c.startService(new Intent(c, AlarmService.class).setAction(SNOOZE));
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? STOP : intent.getAction();
        if (RING.equals(action)) {
            Alarm alarm = new Store(this).get(intent.getIntExtra(Scheduler.EXTRA_ID, 0));
            // Android requires this call straight away, even if there is nothing to ring.
            goForeground();
            if (alarm == null) {
                end();
                return START_NOT_STICKY;
            }
            startRinging(alarm);
            return START_REDELIVER_INTENT;
        }
        if (SNOOZE.equals(action) && ringing != null) {
            Alarm alarm = new Store(this).get(ringing.id);
            if (alarm != null) {
                alarm.snoozeAt = System.currentTimeMillis() + Scheduler.SNOOZE_MINUTES * 60_000L;
                Scheduler.apply(this, alarm);
            }
        }
        end();
        return START_NOT_STICKY;
    }

    private void startRinging(Alarm alarm) {
        silence();
        ringing = alarm;
        focus = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                .setAudioAttributes(ClipPlayer.ALARM_AUDIO).build();
        getSystemService(AudioManager.class).requestAudioFocus(focus);

        Store store = new Store(this);
        Song song = store.song(alarm.songId);
        File file = song == null ? null : store.soundFile(song.file);
        if (file != null && file.isFile()) {
            play(Uri.fromFile(file), song.startMs, song.endMs, song.loop, this::playDefault);
        } else {
            playDefault();
        }

        Vibrator vibrator = getSystemService(Vibrator.class);
        vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 500, 1000}, 0),
                ClipPlayer.ALARM_AUDIO);
        handler.postDelayed(this::giveUp, GIVE_UP_MS);
    }

    /** With loop off the sound plays once, and the phone keeps vibrating until Stop or Snooze. */
    private void play(Uri sound, int startMs, int endMs, boolean loop, Runnable ifBroken) {
        // A sound that plays once may be short, so it starts at full volume.
        player.play(this, sound, startMs, endMs, loop, loop ? 1f / FADE_STEPS : 1f, new ClipPlayer.Listener() {
            @Override public void onPosition(int ms) {}
            @Override public void onFinished() {}
            @Override public void onError() { ifBroken.run(); }
        });
        if (!loop) return;
        // Get louder over 10 seconds.
        for (int i = 2; i <= FADE_STEPS; i++) {
            float volume = (float) i / FADE_STEPS;
            handler.postDelayed(() -> player.setVolume(volume), (long) i * FADE_STEP_MS);
        }
    }

    private void playDefault() {
        Uri sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
        if (sound == null) {
            beep();
        } else {
            play(sound, 0, 0, true, this::beep);
        }
    }

    /** Last resort, needs no sound file at all. */
    private void beep() {
        if (beeper == null) {
            try {
                beeper = new ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME);
            } catch (RuntimeException e) {
                return; // No audio available; the phone still vibrates.
            }
        }
        beeper.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600);
        handler.postDelayed(this::beep, 1200);
    }

    private void giveUp() {
        Notification note = new Notification.Builder(this, CHANNEL_MISSED)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.missed_alarm))
                .setContentText(DateFormat.getTimeFormat(this).format(new Date()))
                .setContentIntent(openApp())
                .setAutoCancel(true)
                .build();
        getSystemService(NotificationManager.class).notify(NOTE_MISSED, note);
        end();
    }

    private void silence() {
        handler.removeCallbacksAndMessages(null);
        player.stop();
        if (beeper != null) {
            beeper.release();
            beeper = null;
        }
        getSystemService(Vibrator.class).cancel();
        if (focus != null) {
            getSystemService(AudioManager.class).abandonAudioFocusRequest(focus);
            focus = null;
        }
    }

    private void end() {
        silence();
        ringing = null;
        if (onEnded != null) onEnded.run();
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
        if (wakeLock != null && wakeLock.isHeld()) wakeLock.release();
    }

    private void goForeground() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL_RING,
                getString(R.string.channel_ringing), NotificationManager.IMPORTANCE_HIGH);
        channel.setSound(null, null); // The service plays the sound itself.
        channel.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        manager.createNotificationChannel(channel);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL_MISSED,
                getString(R.string.channel_missed), NotificationManager.IMPORTANCE_DEFAULT));

        PendingIntent screen = PendingIntent.getActivity(this, 1,
                new Intent(this, RingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification note = new Notification.Builder(this, CHANNEL_RING)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(R.string.alarm))
                .setContentText(DateFormat.getTimeFormat(this).format(new Date()))
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setContentIntent(screen)
                .setFullScreenIntent(screen, true)
                .addAction(button(R.string.snooze, SNOOZE))
                .addAction(button(R.string.stop, STOP))
                .build();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTE_RING, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED);
        } else {
            startForeground(NOTE_RING, note);
        }
    }

    private Notification.Action button(int text, String action) {
        PendingIntent intent = PendingIntent.getService(this, 0,
                new Intent(this, AlarmService.class).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Action.Builder(null, getString(text), intent).build();
    }

    private PendingIntent openApp() {
        return PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override
    public void onDestroy() {
        silence();
        ringing = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
