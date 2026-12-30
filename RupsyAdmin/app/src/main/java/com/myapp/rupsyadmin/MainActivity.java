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
import android.widget.ImageView;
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

/** Rupsy Admin: see every phone that uses Rupsy, and control them. */
public class MainActivity extends Activity {
    private static final String SERVER = "https://rupsy.sknasim1502.workers.dev";
    private static final int RED = 0xFFC8102E, CORAL = 0xFFFF5A5F, PAGE = 0xFFFFF4F2, INK = 0xFF2B1517,
            GREY = 0xFF8F8386, GREEN = 0xFF12B886, SOFT = 0xFFFFE9E7;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout root;
    private String password = "";
    private JSONObject config = new JSONObject();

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
        scroll.setVerticalScrollBarEnabled(false);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(22), dp(18), dp(34));
        scroll.addView(root);
        setContentView(scroll);
        // light status bar icons (the controller only exists after the content is set)
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController c = w.getInsetsController();
                if (c != null) c.setSystemBarsAppearance(
                        android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS,
                        android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                                | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS);
            } else {
                w.getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
        } catch (Throwable ignored) { }
        password = prefs().getString("pw", "");
        if (password.isEmpty()) login(""); else load();
    }

    // ---------- building blocks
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

    private GradientDrawable gradient(int radius, int a, int b) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{a, b});
        g.setCornerRadius(dp(radius));
        return g;
    }

    private GradientDrawable outline(int radius, int color) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(radius));
        g.setColor(Color.TRANSPARENT);
        g.setStroke(dp(1), color);
        return g;
    }

    /** A rounded pill-shaped button. */
    private TextView pill(String label, int fill, int ink, boolean bordered, Runnable click) {
        TextView t = text(label, 13, ink, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(9), dp(16), dp(9));
        t.setBackground(bordered ? outline(20, fill) : shape(20, fill));
        t.setOnClickListener(v -> click.run());
        return t;
    }

    private LinearLayout card(int radius) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(16), dp(18), dp(16));
        c.setBackground(shape(radius, CARD));\n        c.setElevation(dp(2));
        c.setElevation(dp(3));
        return c;
    }

    private LinearLayout.LayoutParams wide(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(top);
        return p;
    }

    private LinearLayout.LayoutParams gap(int left) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(left);
        return p;
    }

    private TextView section(String s) {
        TextView t = text(s, 12, GREY, true);
        t.setLetterSpacing(0.12f);
        return t;
    }

    private View logoTile(int size) {
        ImageView i = new ImageView(this);
        i.setImageResource(R.drawable.ic_fg);
        i.setScaleType(ImageView.ScaleType.CENTER_CROP);
        i.setBackground(gradient(size / 3, CORAL, RED));
        i.setElevation(dp(4));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return i;
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private String ago(long ms) {
        long s = (System.currentTimeMillis() - ms) / 1000;
        if (s < 90) return "just now";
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
                if (code == 429) {
                    ui.post(() -> { password = ""; login(r.optString("error", "Too many tries. Wait a little.")); });
                    return;
                }
                ui.post(() -> done.ok(r));
            } catch (Exception e) {
                ui.post(() -> toast("No connection. Check the internet and tap refresh."));
            }
        }).start();
    }

    // ---------- login
    private void login(String message) {
        root.removeAllViews();
        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER_HORIZONTAL);
        center.setPadding(0, dp(70), 0, 0);
        center.addView(logoTile(84));
        TextView title = text("Rupsy Admin", 28, INK, true);
        title.setGravity(Gravity.CENTER);
        center.addView(title, wide(22));
        TextView sub = text(message.isEmpty() ? "Enter your password to continue" : message, 14, message.isEmpty() ? GREY : RED, false);
        sub.setGravity(Gravity.CENTER);
        center.addView(sub, wide(6));
        EditText pw = new EditText(this);
        pw.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        pw.setSingleLine(true);
        pw.setHint("Password");
        pw.setTextColor(INK);
        pw.setGravity(Gravity.CENTER);
        pw.setBackground(shape(18, CARD));
        pw.setElevation(dp(2));
        pw.setPadding(dp(16), dp(16), dp(16), dp(16));
        center.addView(pw, wide(30));
        TextView open = text("Open", 16, Color.WHITE, true);
        open.setGravity(Gravity.CENTER);
        open.setPadding(dp(16), dp(15), dp(16), dp(15));
        open.setBackground(gradient(18, CORAL, RED));
        open.setElevation(dp(4));
        Runnable go = () -> {
            password = pw.getText().toString().trim();
            if (password.isEmpty()) return;
            prefs().edit().putString("pw", password).apply();
            load();
        };
        open.setOnClickListener(v -> go.run());
        pw.setOnEditorActionListener((v, a, e) -> { go.run(); return true; });
        center.addView(open, wide(14));
        root.addView(center, new LinearLayout.LayoutParams(-1, -2));
    }

    // ---------- data
    private void load() {
        call("/admin/list", null, r -> {
            JSONArray arr = r.optJSONArray("devices");
            if (arr == null) { toast("Could not read the list"); return; }
            call("/admin/config", null, c -> { config = c; show(arr); });
        });
    }

    private void saveConfig(String key, String value) {
        try {
            call("/admin/config", new JSONObject().put(key, value), r -> {
                if (r.has("error")) toast(r.optString("error")); else { toast("Saved"); load(); }
            });
        } catch (Exception ignored) { }
    }

    // ---------- main screen
    private void show(JSONArray arr) {
        root.removeAllViews();
        long now = System.currentTimeMillis();
        List<JSONObject> list = new ArrayList<>();
        for (int i = 0; i < arr.length(); i++) list.add(arr.optJSONObject(i));
        // a number for every phone, in the order they joined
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

        // header
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(logoTile(46));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(text("Rupsy Admin", 22, INK, true));
        titles.addView(text("Control center", 12, GREY, false));
        top.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = text("\u21BB", 22, RED, true);
        refresh.setGravity(Gravity.CENTER);
        refresh.setBackground(shape(16, Color.WHITE));
        refresh.setElevation(dp(2));
        refresh.setOnClickListener(v -> load());
        top.addView(refresh, new LinearLayout.LayoutParams(dp(44), dp(44)));
        root.addView(top);

        // hero
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(22), dp(20), dp(22), dp(18));
        hero.setBackground(gradient(28, CORAL, RED));
        hero.setElevation(dp(6));
        hero.addView(text(String.valueOf(list.size()), 48, Color.WHITE, true));
        hero.addView(text(list.size() == 1 ? "phone uses Rupsy" : "phones use Rupsy", 14, 0xFFFFE3E3, false));
        LinearLayout tiles = new LinearLayout(this);
        tiles.addView(statTile(String.valueOf(d1), "Active\n24 hours"), new LinearLayout.LayoutParams(0, -2, 1));
        tiles.addView(statTile(String.valueOf(d7), "Active\n7 days"), tileLp());
        tiles.addView(statTile(String.valueOf(calls), "AI replies\ntoday"), tileLp());
        tiles.addView(statTile(String.valueOf(blocked), "Stopped"), tileLp());
        hero.addView(tiles, wide(16));
        root.addView(hero, wide(20));

        // controls
        root.addView(section("CONTROLS"), wide(26));
        root.addView(controlsCard(), wide(10));

        // phones
        root.addView(section("PHONES"), wide(26));
        for (JSONObject x : list) root.addView(phoneCard(x, byJoin.indexOf(x) + 1, now), wide(12));
        if (list.isEmpty()) {
            TextView empty = text("No phones yet.\nThey appear here after they open Rupsy.", 14, GREY, false);
            empty.setGravity(Gravity.CENTER);
            root.addView(empty, wide(24));
        }

        TextView out = text("Log out", 13, GREY, true);
        out.setGravity(Gravity.CENTER);
        out.setPadding(0, dp(14), 0, dp(14));
        out.setOnClickListener(v -> { prefs().edit().remove("pw").apply(); password = ""; login(""); });
        root.addView(out, wide(20));
    }

    private LinearLayout.LayoutParams tileLp() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.leftMargin = dp(8);
        return p;
    }

    private View statTile(String number, String label) {
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setPadding(dp(4), dp(10), dp(4), dp(10));
        t.setBackground(shape(16, 0x33FFFFFF));
        t.addView(text(number, 20, Color.WHITE, true));
        TextView l = text(label, 12, 0xFFFFE3E3, false);
        l.setGravity(Gravity.CENTER);
        t.addView(l);
        return t;
    }

    private View iconBadge(String glyph, int size) {
        TextView b = text(glyph, 18, RED, true);
        b.setGravity(Gravity.CENTER);
        b.setBackground(shape(14, SOFT));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        return b;
    }

    private EditText field(String hint, String value, boolean multiline) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(GREY);
        e.setTextColor(INK);
        e.setTextSize(15);
        e.setText(value);
        if (multiline) { e.setMinLines(2); e.setGravity(Gravity.TOP); } else e.setSingleLine(true);
        e.setBackground(shape(14, SOFT));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        return e;
    }

    private LinearLayout controlsCard() {
        LinearLayout card = card(24);

        LinearLayout h1 = new LinearLayout(this);
        h1.setGravity(Gravity.CENTER_VERTICAL);
        h1.addView(iconBadge("\u2709", 40));
        LinearLayout t1 = new LinearLayout(this);
        t1.setOrientation(LinearLayout.VERTICAL);
        t1.setPadding(dp(12), 0, 0, 0);
        t1.addView(text("Message to everyone", 16, INK, true));
        String current = config.optString("announce");
        t1.addView(text(current.isEmpty() ? "Nothing is showing now" : "Showing: " + current, 12, GREY, false));
        h1.addView(t1, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(h1);
        EditText msg = field("Write a message for all phones", "", true);
        card.addView(msg, wide(12));
        LinearLayout row = new LinearLayout(this);
        row.addView(pill("Send to all", RED, Color.WHITE, false, () -> {
            String t = msg.getText().toString().trim();
            if (t.isEmpty()) { toast("Write a message first"); return; }
            saveConfig("announce", t);
        }));
        row.addView(pill("Clear", GREY, GREY, true, () -> saveConfig("announce", "")), gap(8));
        card.addView(row, wide(12));

        View line = new View(this);
        line.setBackgroundColor(0xFFF1E4E2);
        card.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        ((LinearLayout.LayoutParams) line.getLayoutParams()).topMargin = dp(18);

        LinearLayout h2 = new LinearLayout(this);
        h2.setGravity(Gravity.CENTER_VERTICAL);
        h2.addView(iconBadge("\u2726", 40));
        LinearLayout t2 = new LinearLayout(this);
        t2.setOrientation(LinearLayout.VERTICAL);
        t2.setPadding(dp(12), 0, 0, 0);
        t2.addView(text("AI model", 16, INK, true));
        t2.addView(text("Empty = the app decides", 12, GREY, false));
        h2.addView(t2, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(h2, wide(18));
        EditText model = field("for example gemini-3.5-flash-lite", config.optString("model"), false);
        card.addView(model, wide(12));
        card.addView(pill("Save model", RED, Color.WHITE, false,
                () -> saveConfig("model", model.getText().toString().trim())), wide(12));
        return card;
    }

    private LinearLayout phoneCard(JSONObject x, int number, long now) {
        final String id = x.optString("id");
        final boolean stopped = x.optInt("blocked") == 1;
        final int lim = x.isNull("limit_override") ? -1 : x.optInt("limit_override");
        LinearLayout card = card(22);
        if (stopped) card.setBackground(shape(22, DANGER_BG));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView badge = text(String.valueOf(number), 16, Color.WHITE, true);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(stopped ? shape(15, GREY) : gradient(15, CORAL, RED));
        head.addView(badge, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout names = new LinearLayout(this);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(dp(14), 0, dp(8), 0);
        String model = x.optString("model");
        names.addView(text(model.isEmpty() ? "Unknown phone" : model, 16, INK, true));
        String name = x.optString("name");
        if (!name.isEmpty()) names.addView(text(name, 12, GREY, false));
        head.addView(names, new LinearLayout.LayoutParams(0, -2, 1));

        long last = x.optLong("last_seen");
        boolean online = now - last < 30 * 60_000L;
        TextView status = text(stopped ? "Stopped" : online ? "Active" : ago(last), 11, Color.WHITE, true);
        status.setPadding(dp(10), dp(4), dp(10), dp(4));
        status.setBackground(shape(12, stopped ? RED : online ? GREEN : 0xFFB9AEB1));
        head.addView(status);
        card.addView(head);

        card.addView(text("Version " + x.optString("ver") + "   \u2022   Joined "
                + DateFormat.getDateInstance().format(new Date(x.optLong("first_seen"))), 12, GREY, false), wide(12));
        card.addView(text("AI today " + x.optInt("today") + "   \u2022   Total " + x.optInt("total_calls")
                + "   \u2022   Limit " + (lim < 0 ? "normal" : lim + " a day"), 12, GREY, false), wide(2));
        String id8 = id.substring(0, Math.min(8, id.length()));
        card.addView(text("ID " + id8, 11, 0xFFB9AEB1, false), wide(2));
        if (stopped) {
            String m = x.optString("msg");
            if (!m.isEmpty()) card.addView(text("\u201C" + m + "\u201D", 13, RED, false), wide(8));
        }

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(pill(stopped ? "Start again" : "Stop", stopped ? GREEN : RED, Color.WHITE, false, () -> toggle(id, stopped)));
        row.addView(pill("Limit", CORAL, CORAL, true, () -> askLimit(id, lim)), gap(8));
        row.addView(pill("Remove", 0xFFB9AEB1, GREY, true, () -> remove(id)), gap(8));
        card.addView(row, wide(14));
        return card;
    }

    // ---------- actions
    private void toggle(String id, boolean stopped) {
        if (stopped) { send(id, false, ""); return; }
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
                        call("/admin/limit", new JSONObject().put("id", id)
                                .put("limit", v.isEmpty() ? JSONObject.NULL : Integer.parseInt(v)), r -> load());
                    } catch (Exception ignored) { }
                })
                .setNegativeButton("Cancel", null).show();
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
