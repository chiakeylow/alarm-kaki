package dev.kokaki.alarm;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.TimeZone;

public class LogicTest {
    private static final String SG = "Asia/Singapore";

    private static long at(String zone, String time) {
        return LocalDateTime.parse(time).atZone(ZoneId.of(zone)).toInstant().toEpochMilli();
    }

    private static void next(String zone, String now, int hour, int minute, int days, String expected) {
        assertEquals(at(zone, expected),
                NextTime.after(at(zone, now), hour, minute, days, TimeZone.getTimeZone(zone)));
    }

    @Test public void onceRingsTodayOrTomorrow() {
        next(SG, "2026-12-28T06:00:00", 7, 0, 0, "2026-12-28T07:00:00");
        next(SG, "2026-12-28T08:00:00", 7, 0, 0, "2026-12-29T07:00:00");
    }

    @Test public void ringingNowMovesToNextTime() {
        next(SG, "2026-12-28T07:00:00", 7, 0, 127, "2026-12-29T07:00:00");
    }

    @Test public void repeatsOnChosenDays() {
        // 28 December 2026 is a Monday.
        next(SG, "2026-12-28T08:00:00", 7, 0, 1, "2027-01-04T07:00:00");
        next(SG, "2027-01-01T08:00:00", 7, 0, 31, "2027-01-04T07:00:00");
        next(SG, "2026-12-28T08:00:00", 9, 30, 64, "2027-01-03T09:30:00");
    }

    @Test public void keepsLocalTimeWhenClocksChange() {
        next("Europe/London", "2027-03-27T08:00:00", 7, 0, 0, "2027-03-28T07:00:00");
    }

    @Test public void readsTypedTimes() {
        assertEquals(75, Clip.parseSeconds("75"));
        assertEquals(75, Clip.parseSeconds(" 1:15 "));
        assertEquals(3723, Clip.parseSeconds("1:02:03"));
        for (String bad : new String[]{"", "abc", "1:75", "-5", "1:", ":30", "999999"}) {
            assertEquals(bad, -1, Clip.parseSeconds(bad));
        }
    }

    @Test public void showsTimes() {
        assertEquals("0:05", Clip.format(5000));
        assertEquals("1:15", Clip.format(75_900));
        assertEquals("1:02:03", Clip.format(3_723_000));
    }

    @Test public void lastSecondMeansTheVeryEnd() {
        assertEquals(200_400, Clip.endMs(200, 200_400));
        assertEquals(75_000, Clip.endMs(75, 200_400));
    }

    @Test public void checksTheRange() {
        assertTrue(Clip.isValid(45_000, 75_000, 200_000));
        assertTrue(Clip.isValid(0, 600, 600));
        assertFalse(Clip.isValid(75_000, 45_000, 200_000));
        assertFalse(Clip.isValid(45_000, 45_000, 200_000));
        assertFalse(Clip.isValid(0, 201_000, 200_000));
    }
}
