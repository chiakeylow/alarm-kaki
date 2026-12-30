package dev.kokaki.alarm;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Saves alarms and songs in storage that can be read even before the phone is unlocked. */
final class Store {
    private final Context context;
    private final SharedPreferences prefs;

    Store(Context c) {
        context = c.createDeviceProtectedStorageContext();
        prefs = context.getSharedPreferences("alarms", Context.MODE_PRIVATE);
    }

    List<Alarm> all() {
        List<Alarm> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString("list", "[]"));
            for (int i = 0; i < array.length(); i++) {
                list.add(Alarm.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            throw new IllegalStateException("Saved alarms are damaged", e);
        }
        list.sort((a, b) -> (a.hour * 60 + a.minute) - (b.hour * 60 + b.minute));
        return list;
    }

    Alarm get(int id) {
        for (Alarm a : all()) if (a.id == id) return a;
        return null;
    }

    /** Adds the alarm, or replaces the one with the same id. */
    void save(Alarm alarm) {
        if (alarm.id == 0) {
            alarm.id = prefs.getInt("lastId", 0) + 1;
            prefs.edit().putInt("lastId", alarm.id).commit();
        }
        List<Alarm> list = all();
        list.removeIf(a -> a.id == alarm.id);
        list.add(alarm);
        write(list);
    }

    void delete(int id) {
        List<Alarm> list = all();
        list.removeIf(a -> a.id == id);
        write(list);
    }

    private void write(List<Alarm> list) {
        JSONArray array = new JSONArray();
        for (Alarm a : list) array.put(a.toJson());
        prefs.edit().putString("list", array.toString()).commit();
    }

    // ---- Songs ----

    List<Song> songs() {
        List<Song> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(prefs.getString("songs", "[]"));
            for (int i = 0; i < array.length(); i++) {
                list.add(Song.fromJson(array.getJSONObject(i)));
            }
        } catch (JSONException e) {
            throw new IllegalStateException("Saved songs are damaged", e);
        }
        return list;
    }

    /** Returns null for 0 or a song that no longer exists. */
    Song song(int id) {
        for (Song s : songs()) if (s.id == id) return s;
        return null;
    }

    /** Changes the song in place, or adds it to the end. */
    void saveSong(Song song) {
        List<Song> list = songs();
        if (song.id == 0) {
            song.id = prefs.getInt("lastSongId", 0) + 1;
            prefs.edit().putInt("lastSongId", song.id).commit();
            list.add(song);
        } else {
            list.replaceAll(s -> s.id == song.id ? song : s);
        }
        writeSongs(list);
    }

    /** Alarms that used the song go back to the phone's alarm sound. */
    void deleteSong(int id) {
        List<Alarm> alarms = all();
        for (Alarm a : alarms) if (a.songId == id) a.songId = 0;
        write(alarms);
        List<Song> list = songs();
        for (Song s : list) if (s.id == id) soundFile(s.file).delete();
        list.removeIf(s -> s.id == id);
        writeSongs(list);
    }

    private void writeSongs(List<Song> list) {
        JSONArray array = new JSONArray();
        for (Song s : list) array.put(s.toJson());
        prefs.edit().putString("songs", array.toString()).commit();
    }

    File soundFile(String name) {
        return new File(soundsDir(), name);
    }

    private File soundsDir() {
        File dir = new File(context.getFilesDir(), "sounds");
        dir.mkdirs();
        return dir;
    }

    /** Removes files left by a copy that was cut short. New ones are kept a day, as a copy may be running. */
    void deleteUnusedSounds() {
        Set<String> used = new HashSet<>();
        for (Song s : songs()) used.add(s.file);
        File[] files = soundsDir().listFiles();
        if (files == null) return;
        long yesterday = System.currentTimeMillis() - 24 * 60 * 60 * 1000L;
        for (File f : files) {
            if (!used.contains(f.getName()) && f.lastModified() < yesterday) f.delete();
        }
    }
}
