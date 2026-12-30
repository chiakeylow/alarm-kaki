package dev.kokaki.alarm;

import org.json.JSONException;
import org.json.JSONObject;

final class Alarm {
    int id;
    int hour = 7;
    int minute = 0;
    /** Bits, see NextTime. 0 means ring once. */
    int days = 0;
    boolean enabled = true;

    /** A song from the Audio page. 0 means the phone's default alarm sound. */
    int songId = 0;

    /** When it is due to ring. Used after a restart to spot a one-time alarm that was missed. */
    long nextAt = 0;
    long snoozeAt = 0;

    boolean isOn() {
        return enabled || snoozeAt > System.currentTimeMillis();
    }

    JSONObject toJson() {
        try {
            return new JSONObject()
                    .put("id", id)
                    .put("hour", hour)
                    .put("minute", minute)
                    .put("days", days)
                    .put("enabled", enabled)
                    .put("songId", songId)
                    .put("nextAt", nextAt)
                    .put("snoozeAt", snoozeAt);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static Alarm fromJson(JSONObject o) {
        Alarm a = new Alarm();
        a.id = o.optInt("id");
        a.hour = o.optInt("hour");
        a.minute = o.optInt("minute");
        a.days = o.optInt("days");
        a.enabled = o.optBoolean("enabled");
        a.songId = o.optInt("songId");
        a.nextAt = o.optLong("nextAt");
        a.snoozeAt = o.optLong("snoozeAt");
        return a;
    }
}
