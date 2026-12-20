package com.myapp.autoreply;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;

/** Recent messages of every chat, saved on the phone. A turn is {role, text, photo}. */
final class Memory {
    static final int LIMIT = 40;

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("memory", Context.MODE_PRIVATE);
    }

    static List<String[]> load(Context c, String key) {
        List<String[]> turns = new ArrayList<>();
        try {
            JSONArray all = new JSONArray(prefs(c).getString(key, "[]"));
            for (int i = 0; i < all.length(); i++) {
                JSONArray t = all.getJSONArray(i);
                turns.add(new String[]{t.getString(0), t.getString(1), null});
            }
        } catch (Exception e) {
            turns.clear();
        }
        return turns;
    }

    /** Photos are not saved, only the words. */
    static void save(Context c, String key, List<String[]> turns) {
        JSONArray all = new JSONArray();
        for (String[] t : turns) all.put(new JSONArray().put(t[0]).put(t[1]));
        prefs(c).edit().putString(key, all.toString()).apply();
    }

    static void clear(Context c) {
        prefs(c).edit().clear().apply();
    }
}
