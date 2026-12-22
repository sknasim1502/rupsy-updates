package com.myapp.autoreply;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/** Settings stored on the phone. Chat key = package|name (package ends with #2 for a cloned app). */
final class Store {
    static final int NORMAL = 0, OFF = 1, PARTNER = 2, VIP = 3, ASK = 4;

    /** id, name, then the Android packages that belong to it. */
    static final String[][] BUILT_IN = {
            {"whatsapp", "WhatsApp", "com.whatsapp", "com.whatsapp.w4b"},
            {"messenger", "Messenger", "com.facebook.orca", "com.facebook.mlite"}};

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("auto_reply", Context.MODE_PRIVATE);
    }

    // ---------- Away timer: Rupsy replies only until a time you choose ----------
    static final String[] AWAY_NAMES = {"1 hour", "3 hours", "Till morning", "Always"};
    static long awayUntil(Context c) { return prefs(c).getLong("away_until", 0); }
    static boolean enabled(Context c) { return awayUntil(c) > System.currentTimeMillis() && !Server.blocked(c); }
    static int awayChoice(Context c) { return prefs(c).getInt("away_choice", 3); }
    /** The time you picked has run out. */
    static boolean awayExpired(Context c) {
        long u = awayUntil(c);
        return u > 0 && u < System.currentTimeMillis();
    }
    /** choice: 0 = 1 hour, 1 = 3 hours, 2 = till 8 AM, 3 = until turned off. */
    static void startAway(Context c, int choice) {
        long now = System.currentTimeMillis(), until;
        if (choice == 0) until = now + 3_600_000L;
        else if (choice == 1) until = now + 3 * 3_600_000L;
        else if (choice == 2) {
            java.util.Calendar morning = java.util.Calendar.getInstance();
            morning.set(java.util.Calendar.HOUR_OF_DAY, 8);
            morning.set(java.util.Calendar.MINUTE, 0);
            morning.set(java.util.Calendar.SECOND, 0);
            if (morning.getTimeInMillis() <= now + 600_000L) morning.add(java.util.Calendar.DAY_OF_YEAR, 1);
            until = morning.getTimeInMillis();
        } else until = Long.MAX_VALUE;
        prefs(c).edit().putLong("away_until", until).putInt("away_choice", choice).apply();
    }
    /** Turning on uses the time you chose last. */
    static void setEnabled(Context c, boolean on) {
        if (on) startAway(c, awayChoice(c));
        else prefs(c).edit().putLong("away_until", 0).apply();
    }
    /** "until 5:30 PM" or "until you turn it off". */
    static String awayText(Context c) {
        long until = awayUntil(c);
        if (until == Long.MAX_VALUE) return "until you turn it off";
        return "until " + android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date(until));
    }

    // ---------- apps ----------
    static String pkgOf(String key) {
        String p = key.substring(0, key.indexOf('|'));
        return p.endsWith("#2") ? p.substring(0, p.length() - 2) : p;
    }
    /** "whatsapp", "messenger", or the package name of a custom app. */
    static String groupOf(String pkg) {
        for (String[] b : BUILT_IN) for (int i = 2; i < b.length; i++) if (b[i].equals(pkg)) return b[0];
        return pkg;
    }
    static Set<String> customApps(Context c) {
        return new HashSet<>(prefs(c).getStringSet("custom_apps", new HashSet<>()));
    }
    static void addCustomApp(Context c, String pkg) {
        Set<String> all = customApps(c);
        all.add(pkg);
        prefs(c).edit().putStringSet("custom_apps", all).apply();
    }
    static void removeCustomApp(Context c, String pkg) {
        Set<String> all = customApps(c);
        all.remove(pkg);
        prefs(c).edit().putStringSet("custom_apps", all).remove("app:" + pkg).apply();
    }
    /** WhatsApp and Messenger always, plus the apps you added. */
    static boolean handles(Context c, String pkg) {
        return !groupOf(pkg).equals(pkg) || customApps(c).contains(pkg);
    }
    static boolean appOn(Context c, String id) { return prefs(c).getBoolean("app:" + id, true); }
    static void setAppOn(Context c, String id, boolean on) { prefs(c).edit().putBoolean("app:" + id, on).apply(); }

    static String label(Context c, String pkg) {
        try {
            PackageManager pm = c.getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }
    static String appName(Context c, String key) {
        String pkg = pkgOf(key);
        boolean clone = key.substring(0, key.indexOf('|')).endsWith("#2");
        String id = groupOf(pkg);
        if (id.equals("whatsapp")) {
            return (pkg.equals("com.whatsapp.w4b") ? "WhatsApp Business" : "WhatsApp") + (clone ? " (2nd)" : "");
        }
        if (id.equals("messenger")) return "Messenger";
        return label(c, pkg) + (clone ? " (2nd)" : "");
    }

    // ---------- chats ----------
    static Set<String> chats(Context c) {
        return new HashSet<>(prefs(c).getStringSet("chats", new HashSet<>()));
    }
    static void addChat(Context c, String key) {
        Set<String> all = chats(c);
        if (all.add(key)) prefs(c).edit().putStringSet("chats", all).apply();
    }
    static void removeChat(Context c, String key) {
        Set<String> all = chats(c);
        all.remove(key);
        prefs(c).edit().putStringSet("chats", all).remove("mode:" + key).remove("style:" + key).remove("pause:" + key).apply();
    }

    static boolean isGroup(String key) { return key.contains("|group:"); }
    // groups stay off until you turn them on
    static int mode(Context c, String key) { return prefs(c).getInt("mode:" + key, isGroup(key) ? OFF : NORMAL); }
    static void setMode(Context c, String key, int mode) { prefs(c).edit().putInt("mode:" + key, mode).apply(); }
    static boolean isOn(Context c, String key) {
        int m = mode(c, key);
        // VIP people get replies even when Rupsy is OFF
        return (enabled(c) || m == VIP) && !Server.blocked(c) && appOn(c, groupOf(pkgOf(key))) && m != OFF && !paused(c, key);
    }

    // ---------- pause, schedule, and other reply rules ----------
    static boolean paused(Context c, String key) { return prefs(c).getLong("pause:" + key, 0) > System.currentTimeMillis(); }
    /** ms <= 0 resumes. */
    static void pause(Context c, String key, long ms) {
        SharedPreferences.Editor e = prefs(c).edit();
        if (ms <= 0) e.remove("pause:" + key); else e.putLong("pause:" + key, System.currentTimeMillis() + ms);
        e.apply();
    }
    static boolean scheduleOn(Context c) { return prefs(c).getBoolean("sched_on", false); }
    static int schedFrom(Context c) { return prefs(c).getInt("sched_from", 23 * 60); }
    static int schedTo(Context c) { return prefs(c).getInt("sched_to", 8 * 60); }
    static void setSchedule(Context c, boolean on, int from, int to) {
        prefs(c).edit().putBoolean("sched_on", on).putInt("sched_from", from).putInt("sched_to", to).apply();
    }
    /** True when no schedule is set, or the time now is inside it. */
    static boolean inSchedule(Context c) {
        if (!scheduleOn(c)) return true;
        java.util.Calendar now = java.util.Calendar.getInstance();
        int m = now.get(java.util.Calendar.HOUR_OF_DAY) * 60 + now.get(java.util.Calendar.MINUTE);
        int from = schedFrom(c), to = schedTo(c);
        return from <= to ? (m >= from && m < to) : (m >= from || m < to);
    }
    /** Minutes Rupsy stays quiet after you answer a chat yourself (0 = never pauses). */
    static int ownPause(Context c) { return prefs(c).getInt("own_pause", 10); }
    static void setOwnPause(Context c, int minutes) { prefs(c).edit().putInt("own_pause", minutes).apply(); }
    static boolean alertSensitive(Context c) { return prefs(c).getBoolean("alert_sensitive", true); }
    static void setAlertSensitive(Context c, boolean on) { prefs(c).edit().putBoolean("alert_sensitive", on).apply(); }
    static int accent(Context c) { return prefs(c).getInt("accent", 0); }
    static void setAccent(Context c, int i) { prefs(c).edit().putInt("accent", i).apply(); }
    static boolean setupDone(Context c) { return prefs(c).getBoolean("setup_done", false); }
    static void setSetupDone(Context c, boolean v) { prefs(c).edit().putBoolean("setup_done", v).apply(); }
    static boolean setupSeen(Context c) { return prefs(c).getBoolean("setup_seen", false); }
    static void setSetupSeen(Context c) { prefs(c).edit().putBoolean("setup_seen", true).apply(); }
    /** The last time any chat notification reached Rupsy. */
    static long lastSeen(Context c) { return prefs(c).getLong("last_seen", 0); }
    static void touchSeen(Context c) { prefs(c).edit().putLong("last_seen", System.currentTimeMillis()).apply(); }
    static boolean liveOn(Context c) { return prefs(c).getBoolean("live_on", false); }
    static void setLiveOn(Context c, boolean on) { prefs(c).edit().putBoolean("live_on", on).apply(); }

    // ---------- VIP only, theme, keyword replies ----------
    static boolean onlyVip(Context c) { return prefs(c).getBoolean("only_vip", false); }
    static void setOnlyVip(Context c, boolean on) { prefs(c).edit().putBoolean("only_vip", on).apply(); }
    /** 0 = follow the phone, 1 = light, 2 = dark. */
    static int theme(Context c) { return prefs(c).getInt("theme", 0); }
    static void setTheme(Context c, int t) { prefs(c).edit().putInt("theme", t).apply(); }
    static JSONArray keywords(Context c) {
        try { return new JSONArray(prefs(c).getString("keywords", "[]")); } catch (Exception e) { return new JSONArray(); }
    }
    static void setKeywords(Context c, JSONArray list) { prefs(c).edit().putString("keywords", list.toString()).apply(); }

    /** How to talk to this one person. */
    static String style(Context c, String key) { return prefs(c).getString("style:" + key, ""); }
    static void setStyle(Context c, String key, String text) {
        SharedPreferences.Editor e = prefs(c).edit();
        if (text.isEmpty()) e.remove("style:" + key); else e.putString("style:" + key, text);
        e.apply();
    }

    // ---------- log ----------
    /** Last 300 replies, newest first. */
    static void log(Context c, String chat, String in, String out) {
        try {
            JSONArray old = new JSONArray(prefs(c).getString("log", "[]"));
            JSONArray fresh = new JSONArray().put(new JSONObject().put("t", System.currentTimeMillis())
                    .put("chat", chat).put("in", in).put("out", out));
            for (int i = 0; i < old.length() && i < 299; i++) fresh.put(old.get(i));
            prefs(c).edit().putString("log", fresh.toString()).apply();
        } catch (Exception ignored) { }
    }
    static JSONArray logs(Context c) {
        try { return new JSONArray(prefs(c).getString("log", "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    // ---------- what happened to recent messages (shown on the Check problems page) ----------
    static void debug(Context c, String text) {
        try {
            JSONArray old = new JSONArray(prefs(c).getString("debug", "[]"));
            JSONArray fresh = new JSONArray().put(System.currentTimeMillis() + "|" + text);
            for (int i = 0; i < old.length() && i < 24; i++) fresh.put(old.get(i));
            prefs(c).edit().putString("debug", fresh.toString()).apply();
        } catch (Exception ignored) { }
    }
    static JSONArray debugLog(Context c) {
        try { return new JSONArray(prefs(c).getString("debug", "[]")); } catch (Exception e) { return new JSONArray(); }
    }

    /** Replies can be made when an API key is saved. */
    static boolean aiReady(Context c) { return !apiKey(c).isEmpty(); }

    // ---------- API key and personal notes ----------
    /** Your own key if you saved one, otherwise the built-in AI through the developer's server (if you agreed). */
    static String apiKey(Context c) {
        String own = ownKey(c);
        if (!own.isEmpty()) return own;
        return Server.active() && Server.agreed(c) ? Server.MARK + Server.id(c) : "";
    }
    static String ownKey(Context c) { return prefs(c).getString("api_key", ""); }
    static boolean usingBuiltInKey(Context c) { return ownKey(c).isEmpty() && !apiKey(c).isEmpty(); }
    static void setApiKey(Context c, String key) { prefs(c).edit().putString("api_key", key).apply(); }
    static String notes(Context c) {
        // drop the default line saved by older versions, it made every reply say "busy"
        return prefs(c).getString("notes", "").replace("Ami ekhon busy achi, pore nije kotha bolbo.", "").trim();
    }
    static void setNotes(Context c, String text) { prefs(c).edit().putString("notes", text).apply(); }
}
