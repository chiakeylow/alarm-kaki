package dev.kokaki.alarm;

import org.json.JSONException;
import org.json.JSONObject;

/** A sound on the Audio page, with the part of it to play. */
final class Song {
    int id;
    /** File name inside the app's sounds folder. */
    String file = "";
    String name = "";
    int durationMs = 0;
    int startMs = 0;
    int endMs = 0;
    /** True repeats the part until Stop. False plays it once, then the phone only vibrates. */
    boolean loop = true;

    JSONObject toJson() {
        try {
            return new JSONObject()
                    .put("id", id)
                    .put("file", file)
                    .put("name", name)
                    .put("durationMs", durationMs)
                    .put("startMs", startMs)
                    .put("endMs", endMs)
                    .put("loop", loop);
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    static Song fromJson(JSONObject o) {
        Song s = new Song();
        s.id = o.optInt("id");
        s.file = o.optString("file");
        s.name = o.optString("name");
        s.durationMs = o.optInt("durationMs");
        s.startMs = o.optInt("startMs");
        s.endMs = o.optInt("endMs");
        s.loop = o.optBoolean("loop", true);
        return s;
    }
}
