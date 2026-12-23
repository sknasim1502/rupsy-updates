package com.myapp.autoreply;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.provider.Settings;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.UUID;
import org.json.JSONObject;

/** Talks to the developer's server: says hello, learns if the app is stopped, and carries the built-in AI. */
final class Server {
    /** The address of the Rupsy server. Empty = no server, the app only works with your own AI key. */
    static final String URL = "https://rupsy.sknasim1502.workers.dev";
    /** Store.apiKey starts with this when the built-in AI (through the server) is used. */
    static final String MARK = "@server:";

    static boolean active() { return !URL.isEmpty(); }

    private static SharedPreferences p(Context c) { return c.getSharedPreferences("server", Context.MODE_PRIVATE); }

    /** A random number made on this phone. It is not linked to your name, number or account. */
    static String id(Context c) {
        String id = p(c).getString("id", "");
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            p(c).edit().putString("id", id).apply();
        }
        return id;
    }

    /** The notice about what the developer sees has been shown once. */
    static boolean asked(Context c) { return p(c).getBoolean("notice_ok", false); }
    /** The server is always used: your own API key if you saved one, otherwise the built-in AI. */
    static boolean agreed(Context c) { return active(); }
    static void noticeSeen(Context c) {
        p(c).edit().putBoolean("notice_ok", true).putLong("last_ping", 0).apply();
    }

    static boolean blocked(Context c) { return p(c).getBoolean("blocked", false); }
    static String blockMessage(Context c) {
        String m = p(c).getString("block_msg", "");
        return m.isEmpty() ? "The developer has stopped this app." : m;
    }

    /** A message from the developer that this phone has not closed yet (empty = none). */
    static String announcement(Context c) {
        long id = p(c).getLong("announce_id", 0);
        if (id == 0 || id <= p(c).getLong("announce_seen", 0)) return "";
        return p(c).getString("announce", "");
    }
    static void announcementSeen(Context c) {
        p(c).edit().putLong("announce_seen", p(c).getLong("announce_id", 0)).apply();
    }

    /** Says hello to the server (at most once in 10 minutes). Call from a background thread. */
    static void ping(Context c) {
        if (!active() || !agreed(c)) return;
        long now = System.currentTimeMillis();
        if (now - p(c).getLong("last_ping", 0) < 10 * 60 * 1000L) return;
        try {
            String name = Settings.Global.getString(c.getContentResolver(), "device_name");
            JSONObject body = new JSONObject()
                    .put("id", id(c))
                    .put("model", Build.MANUFACTURER + " " + Build.MODEL)
                    .put("name", name == null ? "" : name)
                    .put("ver", UpdateChecker.currentName(c));
            HttpURLConnection h = (HttpURLConnection) new URL(URL + "/ping").openConnection();
            h.setConnectTimeout(8_000);
            h.setReadTimeout(8_000);
            h.setRequestMethod("POST");
            h.setDoOutput(true);
            h.setRequestProperty("Content-Type", "application/json");
            try (OutputStream out = h.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            if (h.getResponseCode() != 200) return;
            try (InputStream in = h.getInputStream(); Scanner s = new Scanner(in, "UTF-8").useDelimiter("\\A")) {
                JSONObject r = new JSONObject(s.next());
                p(c).edit().putBoolean("blocked", r.optBoolean("blocked"))
                        .putString("block_msg", r.optString("message"))
                        .putString("announce", r.optString("announce"))
                        .putLong("announce_id", r.optLong("announce_id"))
                        .putLong("last_ping", now).apply();
            }
        } catch (Exception ignored) {
            // no internet or server asleep: keep what we knew before
        }
    }
}
