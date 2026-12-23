package com.myapp.rupsyadmin;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Scanner;
import org.json.JSONArray;
import org.json.JSONObject;

/** Rupsy Admin: see every phone that uses Rupsy, and stop or restart any of them. */
public class MainActivity extends Activity {
    private static final String SERVER = "https://rupsy.sknasim1502.workers.dev";
    private static final int RED = 0xFFC8102E, CORAL = 0xFFFF5A5F, PAGE = 0xFFFFF6F5, INK = 0xFF2B1517, GREY = 0xFF8F8386;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private String password = "";

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private SharedPreferences prefs() { return getSharedPreferences("admin", Context.MODE_PRIVATE); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window w = getWindow();
        w.setStatusBarColor(PAGE);
        w.setNavigationBarColor(PAGE);
        // nobody can screenshot the list of users
        w.setFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE, android.view.WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(PAGE);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(30));
        scroll.addView(root);
        setContentView(scroll);
        // light status bar icons (the controller only exists after the content is set)
        try {
            android.view.WindowInsetsController c = w.getInsetsController();
            if (c != null) c.setSystemBarsAppearance(
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                    android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
        } catch (Throwable ignored) { }
        password = prefs().getString("pw", "");
        if (password.isEmpty()) login(""); else load();
    }

    // ---------- small helpers
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable shape(int radius, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radius));
        g.setColor(color);
        return g;
    }

    private TextView button(String label, int color, Runnable click) {
        TextView t = text(label, 14, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(10), dp(16), dp(10));
        t.setBackground(shape(12, color));
        t.setOnClickListener(v -> click.run());
        return t;
    }

    private LinearLayout.LayoutParams wide(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private String ago(long ms) {
        long s = (System.currentTimeMillis() - ms) / 1000;
        if (s < 90) return "now";
        if (s < 5400) return (s / 60) + " min ago";
        if (s < 172800) return (s / 3600) + " hours ago";
        return (s / 86400) + " days ago";
    }

    // ---------- server calls
    private interface Done { void ok(JSONObject r); }

    private void call(String path, JSONObject body, Done done) {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(SERVER + path).openConnection();
                c.setConnectTimeout(10_000);
                c.setReadTimeout(15_000);
                c.setRequestProperty("x-admin", password);
                c.setRequestProperty("Content-Type", "application/json");
                if (body != null) {
                    c.setRequestMethod("POST");
                    c.setDoOutput(true);
                    try (OutputStream o = c.getOutputStream()) { o.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
                }
                int code = c.getResponseCode();
                if (code == 401) {
                    ui.post(() -> { prefs().edit().remove("pw").apply(); password = ""; login("Wrong password"); });
                    return;
                }
                InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                String text = in == null ? "{}" : new Scanner(in, "UTF-8").useDelimiter("\\A").next();
                JSONObject r = new JSONObject(text);
                ui.post(() -> done.ok(r));
            } catch (Exception e) {
                ui.post(() -> toast("No connection: " + e.getMessage()));
            }
        }).start();
    }

    // ---------- screens
    private void login(String message) {
        root.removeAllViews();
        root.addView(text("Rupsy Admin", 28, INK, true));
        root.addView(text(message.isEmpty() ? "Type the admin password" : message, 14, message.isEmpty() ? GREY : RED, false), wide(8));
        EditText pw = new EditText(this);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pw.setSingleLine(true);
        pw.setTextColor(INK);
        pw.setBackground(shape(12, Color.WHITE));
        pw.setPadding(dp(14), dp(14), dp(14), dp(14));
        root.addView(pw, wide(18));
        root.addView(button("Open", RED, () -> {
            password = pw.getText().toString().trim();
            if (password.isEmpty()) return;
            prefs().edit().putString("pw", password).apply();
            load();
        }), wide(14));
    }

    private JSONObject config = new JSONObject();

    private void load() {
        call("/admin/list", null, r -> {
            JSONArray arr = r.optJSONArray("devices");
            if (arr == null) { toast("Could not read the list"); return; }
            call("/admin/config", null, c -> { config = c; show(arr); });
        });
    }

    /** A card with a text box and buttons for the announcement and the AI model. */
    private LinearLayout settingsCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(shape(20, Color.WHITE));
        card.setElevation(dp(2));
        card.addView(text("Message to everyone", 16, INK, true));
        String current = config.optString("announce");
        card.addView(text(current.isEmpty() ? "No message is showing now." : "Showing now: " + current, 12, GREY, false), wide(2));
        EditText msg = new EditText(this);
        msg.setHint("Write a message for all phones");
        msg.setMinLines(2);
        msg.setGravity(Gravity.TOP);
        msg.setBackground(shape(12, PAGE));
        msg.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.addView(msg, wide(8));
        LinearLayout row = new LinearLayout(this);
        row.addView(button("Send to all", RED, () -> {
            String t = msg.getText().toString().trim();
            if (t.isEmpty()) { toast("Write a message first"); return; }
            saveConfig("announce", t);
        }));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = dp(8);
        row.addView(button("Clear", 0xFF8F8386, () -> saveConfig("announce", "")), lp);
        card.addView(row, wide(8));

        card.addView(text("AI model", 16, INK, true), wide(18));
        card.addView(text("Empty = the app decides. Example: gemini-3.5-flash-lite", 12, GREY, false), wide(2));
        EditText model = new EditText(this);
        model.setSingleLine(true);
        model.setText(config.optString("model"));
        model.setBackground(shape(12, PAGE));
        model.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.addView(model, wide(8));
        card.addView(button("Save model", RED, () -> saveConfig("model", model.getText().toString().trim())), wide(8));
        return card;
    }

    private void saveConfig(String key, String value) {
        try {
            call("/admin/config", new JSONObject().put(key, value), r -> {
                if (r.has("error")) toast(r.optString("error")); else { toast("Saved"); load(); }
            });
        } catch (Exception ignored) { }
    }

    private void askLimit(String id, int current) {
        EditText n = new EditText(this);
        n.setInputType(InputType.TYPE_CLASS_NUMBER);
        n.setHint("Empty = normal limit");
        if (current >= 0) n.setText(String.valueOf(current));
        n.setPadding(dp(20), dp(12), dp(20), dp(12));
        new AlertDialog.Builder(this).setTitle("AI replies per day for this phone")
                .setView(n)
                .setPositiveButton("Save", (d, w) -> {
                    String v = n.getText().toString().trim();
                    try {
                        call("/admin/limit", new JSONObject().put("id", id).put("limit", v.isEmpty() ? JSONObject.NULL : Integer.parseInt(v)), r -> load());
                    } catch (Exception ignored) { }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void show(JSONArray arr) {
        root.removeAllViews();
        long now = System.currentTimeMillis();
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) list.add(arr.optJSONObject(i));

        // a number for every phone, in the order they joined: User 1, User 2...
        List<JSONObject> byJoin = new ArrayList<>(list);
        Collections.sort(byJoin, (a, b) -> Long.compare(a.optLong("first_seen"), b.optLong("first_seen")));

        int d1 = 0, d7 = 0, blocked = 0, calls = 0;
        for (JSONObject x : list) {
            long age = now - x.optLong("last_seen");
            if (age < 86_400_000L) d1++;
            if (age < 7 * 86_400_000L) d7++;
            if (x.optInt("blocked") == 1) blocked++;
            calls += x.optInt("today");
        }

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(text("Rupsy Admin", 26, INK, true), new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(button("Refresh", CORAL, this::load));
        root.addView(top);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.VERTICAL);
        stats.setPadding(dp(16), dp(14), dp(16), dp(14));
        stats.setBackground(shape(20, Color.WHITE));
        stats.setElevation(dp(2));
        stats.addView(text(String.valueOf(list.size()), 38, RED, true));
        stats.addView(text("phones use Rupsy", 13, GREY, false));
        stats.addView(text(d1 + " active in 24 hours   \u2022   " + d7 + " in 7 days", 14, INK, false), wide(10));
        stats.addView(text(blocked + " stopped   \u2022   " + calls + " AI replies today", 14, INK, false), wide(2));
        root.addView(stats, wide(16));
        root.addView(settingsCard(), wide(12));

        for (JSONObject x : list) {
            final String id = x.optString("id");
            final boolean stopped = x.optInt("blocked") == 1;
            int number = byJoin.indexOf(x) + 1;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(16), dp(14), dp(16), dp(14));
            card.setBackground(shape(18, stopped ? 0xFFFFE3E3 : Color.WHITE));
            card.setElevation(dp(1));
            String model = x.optString("model");
            String name = x.optString("name");
            card.addView(text("User " + number + "  \u2022  " + (model.isEmpty() ? "Unknown phone" : model), 16, INK, true));
            if (!name.isEmpty()) card.addView(text(name, 13, GREY, false));
            long last = x.optLong("last_seen");
            boolean online = now - last < 30 * 60_000L;
            card.addView(text((online ? "\u25CF Active now" : "Last seen " + ago(last)) + "   \u2022   v" + x.optString("ver"),
                    13, online ? 0xFF0B8A62 : GREY, false), wide(4));
            card.addView(text("Joined " + DateFormat.getDateInstance().format(new Date(x.optLong("first_seen")))
                    + "   \u2022   AI today " + x.optInt("today") + ", total " + x.optInt("total_calls"), 12, GREY, false), wide(2));
            final int lim = x.isNull("limit_override") ? -1 : x.optInt("limit_override");
            card.addView(text("ID " + id.substring(0, Math.min(8, id.length())) + "   \u2022   limit "
                    + (lim < 0 ? "normal" : lim + " a day"), 12, GREY, false), wide(2));
            if (stopped) {
                String m = x.optString("msg");
                card.addView(text("Stopped" + (m.isEmpty() ? "" : ": " + m), 13, RED, true), wide(6));
            }
            LinearLayout row = new LinearLayout(this);
            row.addView(button(stopped ? "Start again" : "Stop this phone", stopped ? 0xFF12B886 : RED, () -> toggle(id, stopped)));
            TextView limit = button("Limit", CORAL, () -> askLimit(id, lim));
            LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(-2, -2);
            lp0.leftMargin = dp(8);
            row.addView(limit, lp0);
            TextView del = button("Remove", 0xFF8F8386, () -> remove(id));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.leftMargin = dp(8);
            row.addView(del, lp);
            card.addView(row, wide(10));
            root.addView(card, wide(12));
        }
        if (list.isEmpty()) root.addView(text("No phones yet. They appear here after they open Rupsy and agree.", 14, GREY, false), wide(20));

        root.addView(button("Log out", 0xFF8F8386, () -> { prefs().edit().remove("pw").apply(); password = ""; login(""); }), wide(24));
    }

    private void toggle(String id, boolean stopped) {
        if (stopped) {
            send(id, false, "");
            return;
        }
        EditText msg = new EditText(this);
        msg.setText("The developer has stopped this app.");
        msg.setPadding(dp(20), dp(12), dp(20), dp(12));
        new AlertDialog.Builder(this).setTitle("Stop this phone?")
                .setMessage("This message will show on their phone:")
                .setView(msg)
                .setPositiveButton("Stop", (d, w) -> send(id, true, msg.getText().toString().trim()))
                .setNegativeButton("Cancel", null).show();
    }

    private void send(String id, boolean block, String message) {
        try {
            call("/admin/set", new JSONObject().put("id", id).put("blocked", block).put("msg", message), r -> load());
        } catch (Exception ignored) { }
    }

    private void remove(String id) {
        new AlertDialog.Builder(this).setTitle("Remove from the list?")
                .setMessage("If this phone opens Rupsy again it will appear again.")
                .setPositiveButton("Remove", (d, w) -> {
                    try { call("/admin/delete", new JSONObject().put("id", id), r -> load()); } catch (Exception ignored) { }
                })
                .setNegativeButton("Cancel", null).show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!password.isEmpty() && root.getChildCount() > 0) load();
    }
}
