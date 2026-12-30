package dev.kokaki.alarm;

import java.util.Calendar;
import java.util.TimeZone;

/** Works out when an alarm should ring next. Days are bits: Monday = 1, Tuesday = 2 ... Sunday = 64. */
final class NextTime {
    private NextTime() {}

    static long after(long now, int hour, int minute, int days, TimeZone zone) {
        for (int i = 0; i <= 7; i++) {
            Calendar c = Calendar.getInstance(zone);
            c.setTimeInMillis(now);
            c.add(Calendar.DAY_OF_MONTH, i);
            c.set(Calendar.HOUR_OF_DAY, hour);
            c.set(Calendar.MINUTE, minute);
            c.set(Calendar.SECOND, 0);
            c.set(Calendar.MILLISECOND, 0);
            long time = c.getTimeInMillis();
            int bit = 1 << ((c.get(Calendar.DAY_OF_WEEK) + 5) % 7);
            if (time > now && (days == 0 || (days & bit) != 0)) return time;
        }
        throw new IllegalArgumentException("Bad days value: " + days);
    }
}
