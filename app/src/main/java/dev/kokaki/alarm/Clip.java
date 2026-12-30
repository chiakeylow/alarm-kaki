package dev.kokaki.alarm;

import java.util.Locale;

/** Rules for the "from second / to second" part of a sound. No Android code, so it can be unit tested. */
final class Clip {
    static final int MIN_MS = 1000;

    private Clip() {}

    /** Reads "75", "1:15" or "1:02:03" as seconds. Returns -1 if it is not a time. */
    static int parseSeconds(String text) {
        String t = text.trim();
        if (!t.matches("\\d{1,5}(:\\d{1,2}){0,2}")) return -1;
        String[] parts = t.split(":");
        int total = 0;
        for (int i = 0; i < parts.length; i++) {
            int value = Integer.parseInt(parts[i]);
            if (i > 0 && value > 59) return -1;
            total = total * 60 + value;
        }
        return total;
    }

    static String format(int ms) {
        int s = ms / 1000;
        if (s >= 3600) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
        }
        return String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }

    /** The last whole second of a file means "to the very end", so the final part-second is not cut off. */
    static int endMs(int seconds, int durationMs) {
        return seconds == durationMs / 1000 ? durationMs : seconds * 1000;
    }

    static boolean isValid(int startMs, int endMs, int durationMs) {
        if (startMs < 0 || endMs > durationMs || startMs >= endMs) return false;
        return endMs - startMs >= MIN_MS || (startMs == 0 && endMs == durationMs);
    }
}
