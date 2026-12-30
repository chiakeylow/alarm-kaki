package dev.kokaki.alarm;

import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.text.format.DateFormat;
import android.view.View;
import android.view.WindowInsets;

import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.Date;

/** Small helpers shared by the screens. */
final class Ui {
    private static final int EVERY_DAY = 127;
    private static final int WEEKDAYS = 31;
    private static final int WEEKEND = 96;

    private Ui() {}

    static String time(Context c, Alarm a) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, a.hour);
        cal.set(Calendar.MINUTE, a.minute);
        return DateFormat.getTimeFormat(c).format(cal.getTime());
    }

    static String sound(Context c, Alarm a) {
        Song song = new Store(c).song(a.songId);
        if (song == null) return c.getString(R.string.default_sound);
        return c.getString(R.string.song_and_part, song.name, part(c, song));
    }

    static String part(Context c, Song s) {
        return c.getString(R.string.part, Clip.format(s.startMs), Clip.format(s.endMs));
    }

    static String days(Context c, Alarm a) {
        if (a.snoozeAt > System.currentTimeMillis()) {
            return c.getString(R.string.snoozed_until,
                    DateFormat.getTimeFormat(c).format(new Date(a.snoozeAt)));
        }
        if (a.days == 0) return c.getString(R.string.once);
        if (a.days == EVERY_DAY) return c.getString(R.string.every_day);
        if (a.days == WEEKDAYS) return c.getString(R.string.weekdays);
        if (a.days == WEEKEND) return c.getString(R.string.weekend);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            if ((a.days & (1 << i)) == 0) continue;
            if (text.length() > 0) text.append(' ');
            text.append(dayName(i, false));
        }
        return text.toString();
    }

    /** Day 0 is Monday. */
    static String dayName(int day, boolean full) {
        DateFormatSymbols symbols = DateFormatSymbols.getInstance();
        int index = (day + 1) % 7 + 1;
        return full ? symbols.getWeekdays()[index] : symbols.getShortWeekdays()[index];
    }

    static String ringsIn(Context c, long at) {
        long minutes = Math.max(1, (at - System.currentTimeMillis() + 59_999) / 60_000);
        if (minutes >= 24 * 60) {
            return c.getString(R.string.rings_in_days, minutes / (24 * 60), minutes / 60 % 24);
        }
        return c.getString(R.string.rings_in_hours, minutes / 60, minutes % 60);
    }

    /** Newer Android draws apps behind the status bar and keyboard, so leave room for them. */
    static void fitSystemBars(View root) {
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
    }
}
