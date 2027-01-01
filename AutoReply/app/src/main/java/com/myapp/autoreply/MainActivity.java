package com.myapp.autoreply;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Home: one ON/OFF circle with a time, one health line, and the list of people. */
public class MainActivity extends Activity {
    private TextView power, title, sub, ledHint;
    private LinearLayout chips, list, banner, leds, apps;
    private LedRing ledRing;
    private Boolean ringOn;
    // apps whose people are shown (everything starts closed)
    private final Set<String> openApps = new java.util.HashSet<>();
    private android.widget.EditText search;
    private LinearLayout peopleBox;
    private String query = "";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int ticks;
    // looks again quickly for a few seconds after opening (the reply service needs a moment to reconnect)
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if ((ticks == 0 || ticks == 6) && !ReplyService.connected()) ReplyService.forceRebind(MainActivity.this);
            refresh();
            ticks++;
            handler.postDelayed(this, ticks < 10 ? 1500 : 30_000);
        }
    };
    // refreshes the screen the moment a new chat is saved or a setting changes
    private final SharedPreferences.OnSharedPreferenceChangeListener live =
            (prefs, key) -> runOnUiThread(this::refresh);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        WatchDog.schedule(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        // ---- header
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(18), dp(16), dp(6));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setPadding(dp(8), dp(8), dp(8), dp(8));
        logo.setBackground(Ui.round(this, 15, Ui.PURPLE, Ui.PINK));
        logo.setElevation(dp(4));
        header.addView(logo, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(dp(14), 0, 0, 0);
        titles.addView(Ui.text(this, "Rupsy", 26, Ui.INK));
        titles.addView(Ui.text(this, "Always There to Reply", 12, Ui.GREY));
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        TextView menu = Ui.text(this, "\u22EE", 24, Ui.INK);
        menu.setGravity(Gravity.CENTER);
        menu.setBackground(Ui.round(this, 15, Ui.CARD));
        menu.setElevation(dp(2));
        menu.setContentDescription("Settings");
        menu.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        header.addView(menu, new LinearLayout.LayoutParams(dp(44), dp(44)));
        root.addView(header);

        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(16), dp(16), dp(20));

        banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        body.addView(banner);

        // ---- ON / OFF circle and how long
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18), dp(18), dp(18), dp(18));
        hero.setBackground(Ui.round(this, 24, Ui.CARD));
        hero.setElevation(dp(3));
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        power = Ui.text(this, "", 34, Color.WHITE);
        power.setGravity(Gravity.CENTER);
        power.setContentDescription("Turn Rupsy auto reply on or off");
        power.setElevation(dp(6));
        power.setOnClickListener(v -> {
            Store.setEnabled(this, !Store.enabled(this));
            power.animate().scaleX(1.12f).scaleY(1.12f).setDuration(120)
                    .withEndAction(() -> power.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
            if (Store.enabled(this)) askBatteryPermission();
            refresh();
        });
        FrameLayout holder = new FrameLayout(this);
        ledRing = new LedRing(this);
        holder.addView(ledRing, new FrameLayout.LayoutParams(-1, -1));
        holder.addView(power, new FrameLayout.LayoutParams(dp(168), dp(168), Gravity.CENTER));
        LinearLayout.LayoutParams circle = new LinearLayout.LayoutParams(dp(248), dp(248));
        circle.topMargin = dp(4);
        hero.addView(holder, circle);
        title = Ui.text(this, "", 22, Ui.INK);
        title.setGravity(Gravity.CENTER);
        hero.addView(title, Ui.wide(this, 18));
        sub = Ui.text(this, "", 13, Ui.GREY);
        sub.setGravity(Gravity.CENTER);
        hero.addView(sub, Ui.wide(this, 4));
        TextView reply = Ui.text(this, "Reply for me:", 13, Ui.GREY);
        reply.setGravity(Gravity.CENTER);
        hero.addView(reply, Ui.wide(this, 16));
        chips = new LinearLayout(this);
        hero.addView(chips, Ui.wide(this, 6));
        body.addView(hero, Ui.wide(this, 4));

        // ---- lights: one for each permission, lit when it is OK
        LinearLayout ledCard = new LinearLayout(this);
        ledCard.setOrientation(LinearLayout.VERTICAL);
        ledCard.setPadding(dp(12), dp(14), dp(12), dp(12));
        ledCard.setBackground(Ui.round(this, 20, Ui.CARD));
        leds = new LinearLayout(this);
        ledCard.addView(leds);
        ledHint = Ui.text(this, "", 12, Ui.GREY);
        ledHint.setGravity(Gravity.CENTER);
        ledCard.addView(ledHint, Ui.wide(this, 10));
        body.addView(ledCard, Ui.wide(this, 12));

        // ---- quick access to AI profile, local reply history, and settings
        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.VERTICAL);
        quick.setPadding(dp(14), dp(14), dp(14), dp(14));
        quick.setBackground(Ui.round(this, 18, Ui.CARD));
        quick.addView(Ui.text(this, "Quick access", 16, Ui.INK));
        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        quickRow.addView(quickAction("AI Studio", "Your profile & style", ProfileActivity.class),
                new LinearLayout.LayoutParams(0, -2, 1));
        quickRow.addView(quickAction("Activity", "Recent replies", ActivityActivity.class),
                new LinearLayout.LayoutParams(0, -2, 1));
        quickRow.addView(quickAction("Settings", "App preferences", SettingsActivity.class),
                new LinearLayout.LayoutParams(0, -2, 1));
        quick.addView(quickRow, Ui.wide(this, 10));
        quick.addView(quickAction("Rupsy Connect", "Personal WhatsApp assistant", ConnectActivity.class), Ui.wide(this, 8));
        body.addView(quick, Ui.wide(this, 12));

        // ---- which apps Rupsy replies on
        apps = new LinearLayout(this);
        apps.setOrientation(LinearLayout.VERTICAL);
        apps.setPadding(dp(16), dp(12), dp(16), dp(14));
        apps.setBackground(Ui.round(this, 16, Ui.CARD));
        body.addView(apps, Ui.wide(this, 12));

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list, Ui.wide(this, 20));
        root.addView(body);

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);

        // fixed footer with the developer's name, fades in when the app opens
        TextView footer = Ui.text(this, "Developed by SHEIKH MD NASIM", 12, Ui.GREY);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(8), 0, dp(10));
        footer.setBackgroundColor(Ui.PAGE);
        footer.setAlpha(0f);
        footer.animate().alpha(1f).setStartDelay(300).setDuration(900).start();
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        page.addView(footer, new LinearLayout.LayoutParams(-1, -2));
        setContentView(page);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (Ui.wantDark(this) != Ui.dark) { recreate(); return; }
        Store.prefs(this).registerOnSharedPreferenceChangeListener(live);
        // after an update Android sometimes forgets to reconnect the reply service
        try {
            ReplyService.forceRebind(this);
        } catch (Exception ignored) { }
        // look for a new version in the background
        android.content.Context app = getApplicationContext();
        new Thread(() -> {
            try {
                UpdateChecker.checkIfDue(app);
                Server.ping(app);
                runOnUiThread(this::refresh);
            } catch (Throwable ignored) { }
        }).start();
        askAboutServer();
        ticks = 0;
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(live);
    }

    /** Without this Android may stop the app after a while. */
    /** First time only: tells the person what the developer's server gets, and lets them say no. */
    private void askAboutServer() {
        if (!Server.active() || Server.asked(this)) return;
        new android.app.AlertDialog.Builder(this)
                .setTitle("Before you start")
                .setMessage("Rupsy keeps in touch with the developer's server:\n\n"
                        + "\u2022 The developer sees a random ID, your phone model and name, the app version and when you last used Rupsy. "
                        + "Nothing else about you.\n"
                        + "\u2022 If you do not add your own AI key in Settings, the built-in AI is used. The messages Rupsy answers and your "
                        + "About you text pass through the server on their way to Google Gemini. The server does not save them. "
                        + "If you add your own key, your key is used.\n"
                        + "\u2022 The developer can stop Rupsy on a phone.")
                .setCancelable(false)
                .setPositiveButton("OK", (d, w) -> {
                    Server.noticeSeen(this);
                    new Thread(() -> { Server.ping(getApplicationContext()); runOnUiThread(this::refresh); }).start();
                    refresh();
                })
                .show();
    }

    private android.app.AlertDialog noteDialog;

    /** A message for everyone: a small pop-up at the top, shown until you press OK. */
    private void paintNote() {
        String text = Server.announcement(this);
        if (isFinishing() || text.isEmpty() || (noteDialog != null && noteDialog.isShowing())) return;
        noteDialog = Ui.dialog(this).setMessage(text).setCancelable(false)
                .setPositiveButton("OK", (d, w) -> Server.announcementSeen(this)).create();
        noteDialog.getWindow().setGravity(Gravity.TOP);
        noteDialog.show();
    }

    private void askBatteryPermission() {
        try {
            if (!getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            }
        } catch (Exception ignored) { }
    }

    private LinearLayout quickAction(String title, String subtitle, Class<?> target) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        int p = dp(8);
        cell.setPadding(p, p, p, p);
        cell.setBackground(Ui.round(this, 12, Ui.PAGE));
        TextView name = Ui.text(this, title, 13, Ui.ACCENT);
        name.setGravity(Gravity.CENTER);
        TextView detail = Ui.text(this, subtitle, 12, Ui.GREY);
        detail.setGravity(Gravity.CENTER);
        cell.addView(name);
        cell.addView(detail, Ui.wide(this, 3));
        cell.setContentDescription(title + ". " + subtitle);
        cell.setOnClickListener(v -> startActivity(new Intent(this, target)));
        return cell;
    }

    private int dp(int v) { return Ui.dp(this, v); }

    private void refresh() {
        boolean on = Store.enabled(this);
        paintNote();
        power.setText(on ? "ON" : "OFF");
        ledRing.setColors(Ui.PINK, Ui.dark ? 0x33FFFFFF : 0x26000000);
        if (ringOn == null || ringOn != on) { ledRing.setOn(on, true); ringOn = on; }
        GradientDrawable ring = on ? Ui.round(this, 90, Ui.PURPLE, Ui.PINK) : Ui.round(this, 90, Ui.NEUTRAL, 0xFF554B4E);
        ring.setStroke(dp(8), on ? ((Ui.PURPLE & 0x00FFFFFF) | 0x44000000) : 0x337A6E71);
        power.setBackground(ring);
        title.setText(Server.blocked(this) ? "Rupsy is stopped" : on ? "Rupsy is ON" : "Rupsy is OFF");
        if (Server.blocked(this)) {
            sub.setText(Server.blockMessage(this));
        } else sub.setText(on ? "Replying " + Store.awayText(this) : Store.awayExpired(this)
                ? "The time you picked is over. Tap the circle to start again" : "Pick how long below, or tap the circle");

        // time choices
        chips.removeAllViews();
        for (int i = 0; i < Store.AWAY_NAMES.length; i++) {
            final int choice = i;
            boolean selected = on && Store.awayChoice(this) == i;
            TextView c = Ui.text(this, Store.AWAY_NAMES[i], 13, selected ? Color.WHITE : Ui.INK);
            c.setGravity(Gravity.CENTER);
            c.setPadding(dp(2), dp(11), dp(2), dp(11));
            c.setBackground(selected ? Ui.round(this, 12, Ui.PURPLE, Ui.PINK) : Ui.round(this, 12, Ui.PAGE));
            c.setOnClickListener(v -> {
                Store.startAway(this, choice);
                askBatteryPermission();
                refresh();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i < Store.AWAY_NAMES.length - 1) lp.rightMargin = dp(6);
            chips.addView(c, lp);
        }

        paintLeds();
        paintApps();

        // update banner
        banner.removeAllViews();
        if (UpdateChecker.hasUpdate(this)) {
            TextView b = Ui.text(this, "\u2B07  New version available - tap to update", 14, Color.WHITE);
            b.setPadding(dp(16), dp(14), dp(16), dp(14));
            b.setBackground(Ui.round(this, 16, Ui.GOLD, 0xFFE8590C));
            b.setOnClickListener(v -> startActivity(new Intent(this, UpdateActivity.class)));
            banner.addView(b, Ui.wide(this, 0));
            ((LinearLayout.LayoutParams) b.getLayoutParams()).bottomMargin = dp(12);
        }

        // people, in one slot for each app
        if (search == null) {
            search = new android.widget.EditText(this);
            search.setHint("Search people");
            search.setContentDescription("Search contacts and groups");
            search.setSingleLine(true);
            search.setTextSize(14);
            search.setTextColor(Ui.INK);
            search.setHintTextColor(Ui.GREY);
            search.setPadding(dp(16), dp(12), dp(16), dp(12));
            search.setBackground(Ui.round(this, 16, Ui.CARD));
            search.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
                public void onTextChanged(CharSequence a, int b, int c, int d) { }
                public void afterTextChanged(android.text.Editable e) { query = e.toString().trim().toLowerCase(); paintPeople(); }
            });
            list.addView(search, Ui.wide(this, 8));
            peopleBox = new LinearLayout(this);
            peopleBox.setOrientation(LinearLayout.VERTICAL);
            list.addView(peopleBox, new LinearLayout.LayoutParams(-1, -2));
        }
        paintPeople();
    }

    private void paintPeople() {
        LinearLayout list = peopleBox;
        list.removeAllViews();
        Set<String> chats = new TreeSet<>(Store.chats(this));
        chats.removeIf(key -> !Store.handles(this, Store.pkgOf(key)) || !Store.appOn(this, Store.groupOf(Store.pkgOf(key))));
        Map<String, List<String>> byApp = new LinkedHashMap<>();
        if (Store.appOn(this, "whatsapp")) byApp.put("whatsapp", new ArrayList<>());
        if (Store.appOn(this, "messenger")) byApp.put("messenger", new ArrayList<>());
        for (String key : chats) if (query.isEmpty() || key.toLowerCase().contains(query)) byApp.computeIfAbsent(Store.groupOf(Store.pkgOf(key)), k -> new ArrayList<>()).add(key);
        list.addView(Ui.text(this, "Tap an app to see its people. VIP = replies even when Rupsy is OFF.", 13, Ui.GREY));
        for (Map.Entry<String, List<String>> slot : byApp.entrySet()) {
            final String id = slot.getKey();
            final boolean open = openApps.contains(id) || !query.isEmpty();
            String appTitle = id.equals("whatsapp") ? "WhatsApp" : id.equals("messenger") ? "Messenger" : Store.label(this, id);
            LinearLayout head = new LinearLayout(this);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setPadding(dp(16), dp(16), dp(16), dp(16));
            head.setBackground(Ui.round(this, 16, Ui.CARD));
            head.setElevation(dp(2));
            TextView dot = new TextView(this);
            GradientDrawable d = new GradientDrawable();
            d.setShape(GradientDrawable.OVAL);
            d.setColor(id.equals("whatsapp") ? 0xFF25D366 : id.equals("messenger") ? 0xFF0A84FF : Ui.ACCENT);
            dot.setBackground(d);
            head.addView(dot, new LinearLayout.LayoutParams(dp(14), dp(14)));
            TextView t = Ui.text(this, appTitle, 17, Ui.INK);
            t.setPadding(dp(12), 0, 0, 0);
            head.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
            head.addView(Ui.text(this, slot.getValue().size() + (open ? "   \u25B4" : "   \u25BE"), 15, Ui.GREY));
            head.setOnClickListener(v -> {
                if (!openApps.remove(id)) openApps.add(id);
                refresh();
            });
            list.addView(head, Ui.wide(this, 12));
            if (!open) continue;
            if (slot.getValue().isEmpty()) {
                list.addView(Ui.text(this, "Nobody yet. Names appear here after their first message.", 13, Ui.GREY),
                        Ui.wide(this, 8));
            }
            for (String key : slot.getValue()) list.addView(card(key, appTitle), Ui.wide(this, 8));
        }
    }

    // ---------- lights ----------
    private boolean alertsAllowed() {
        return Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
    }

    private void paintLeds() {
        String access = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        boolean[] ok = {
                access != null && access.contains(getPackageName()),
                alertsAllowed(),
                getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),
                Store.aiReady(this),
                ReplyService.connected()};
        String[] names = {"Access", "Alerts", "Battery", "AI key", "Connected"};
        leds.removeAllViews();
        boolean all = true;
        for (int i = 0; i < ok.length; i++) {
            final int index = i;
            all &= ok[i];
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(0, dp(4), 0, dp(4));
            TextView bulb = new TextView(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.RECTANGLE);
            g.setCornerRadius(dp(5));
            g.setColor(ok[i] ? 0xFF22C55E : (Ui.dark ? 0xFF4A4144 : 0xFFCFC5C7));
            // a soft glow around a lit light
            g.setStroke(dp(3), ok[i] ? 0x6622C55E : 0x00000000);
            bulb.setBackground(g);
            cell.addView(bulb, new LinearLayout.LayoutParams(dp(20), dp(20)));
            TextView label = Ui.text(this, names[i], 12, ok[i] ? Ui.INK : Ui.GREY);
            label.setGravity(Gravity.CENTER);
            cell.addView(label, Ui.wide(this, 6));
            cell.setOnClickListener(v -> fixLed(index, ok[index]));
            leds.addView(cell, new LinearLayout.LayoutParams(0, -2, 1));
        }
        ledHint.setText(all ? "\u2714  Everything is on" : "A grey light is off. Tap it to fix.");
        ledHint.setTextColor(all ? 0xFF0B8A62 : Ui.GREY);
    }

    private void fixLed(int index, boolean ok) {
        if (ok) {
            String[] says = {"Notification access is on", "Alerts are allowed", "Battery is not limiting Rupsy",
                    "API key is saved", "Rupsy is connected and listening"};
            Toast.makeText(this, says[index], Toast.LENGTH_SHORT).show();
            return;
        }
        switch (index) {
            case 0:
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
                break;
            case 1:
                if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
                break;
            case 2:
                askBatteryPermission();
                break;
            case 3:
                startActivity(new Intent(this, SettingsActivity.class));
                break;
            default:
                try {
                    ReplyService.forceRebind(this);
                } catch (Exception ignored) { }
                Toast.makeText(this, "Reconnecting, wait a few seconds. Still grey? Settings > Keep running guide",
                        Toast.LENGTH_LONG).show();
        }
    }

    // ---------- apps Rupsy replies on ----------
    private void paintApps() {
        apps.removeAllViews();
        apps.addView(Ui.text(this, "Reply on", 14, Ui.GREY));
        addSwitch("whatsapp", "WhatsApp", null);
        addSwitch("messenger", "Messenger", null);
        for (String pkg : new TreeSet<>(Store.customApps(this))) addSwitch(pkg, Store.label(this, pkg), pkg);
        apps.addView(Ui.button(this, "+ Add app", this::pickApp, Ui.PURPLE, Ui.PINK), Ui.wide(this, 14));
    }

    /** removablePkg is set for apps you added yourself: long-press removes them. */
    private void addSwitch(String id, String name, String removablePkg) {
        Switch toggle = new Switch(this);
        toggle.setText(name);
        toggle.setTextColor(Ui.INK);
        toggle.setChecked(Store.appOn(this, id));
        toggle.setOnCheckedChangeListener((v, checked) -> Store.setAppOn(this, id, checked));
        if (removablePkg != null) {
            toggle.setOnLongClickListener(v -> {
                Ui.dialog(this)
                        .setTitle("Remove " + name + "?")
                        .setPositiveButton("Remove", (d, i) -> Store.removeCustomApp(this, removablePkg))
                        .setNegativeButton("Cancel", null)
                        .show();
                return true;
            });
        }
        apps.addView(toggle, Ui.wide(this, 10));
    }

    private void pickApp() {
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Set<String> added = Store.customApps(this);
        List<String[]> rows = new ArrayList<>();
        for (ResolveInfo r : getPackageManager().queryIntentActivities(launcher, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || Store.handles(this, pkg) || added.contains(pkg)) continue;
            rows.add(new String[]{r.loadLabel(getPackageManager()).toString(), pkg});
        }
        Collections.sort(rows, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        String[] names = new String[rows.size()];
        for (int i = 0; i < names.length; i++) names[i] = rows.get(i)[0];
        Ui.dialog(this)
                .setTitle("Choose an app")
                .setItems(names, (d, i) -> {
                    Store.addCustomApp(this, rows.get(i)[1]);
                    Toast.makeText(this, "Added. It only works if the app's notifications have a Reply button.",
                            Toast.LENGTH_LONG).show();
                })
                .show();
    }

    private LinearLayout card(String key, String appTitle) {
        String[] parts = key.split("\\|", 2);
        boolean group = Store.isGroup(key);
        String label = group ? parts[1].substring("group:".length()) : parts[1];
        int mode = Store.mode(this, key);
        String style = Store.style(this, key);
        boolean paused = Store.paused(this, key);

        LinearLayout card = new LinearLayout(this);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(16), dp(14), dp(12), dp(14));
        card.setBackground(Ui.round(this, 16, Ui.CARD));
        card.setElevation(dp(2));

        List<String> notes = new ArrayList<>();
        if (group) notes.add("Group");
        String appName = Store.appName(this, key);
        if (!appName.equals(appTitle)) notes.add(appName);
        if (!style.isEmpty()) notes.add("Mood: " + (style.length() > 28 ? style.substring(0, 28) + "..." : style));
        card.addView(Ui.text(this, label + (notes.isEmpty() ? "" : "\n" + String.join("  \u2022  ", notes)), 15, Ui.INK),
                new LinearLayout.LayoutParams(0, -2, 1));

        TextView chip = Ui.text(this, paused ? "Paused" : mode == Store.OFF ? "Off" : mode == Store.PARTNER ? "Partner"
                : mode == Store.VIP ? "VIP" : mode == Store.ASK ? "Approval" : "Auto", 13, Color.WHITE);
        chip.setPadding(dp(14), dp(6), dp(14), dp(6));
        chip.setBackground(Ui.round(this, 20,
                paused || mode == Store.OFF ? Ui.NEUTRAL : mode == Store.PARTNER ? Ui.ROSE
                        : mode == Store.VIP ? Ui.GOLD : Ui.PURPLE));
        card.addView(chip);

        // codes: 0+ = the mode to set, -1 = mood page, -2 = remove, -3 = pause 1 hour, -4 = resume
        String pauseText = paused ? "Resume now" : "Pause for 1 hour";
        int pauseCode = paused ? -4 : -3;
        String[] items = group
                ? new String[]{"Auto reply", "Ask me first (approve before sending)", "Turn off (never reply)", "Mood / how to talk", pauseText, "Remove from list"}
                : new String[]{"Auto reply", "Ask me first (approve before sending)", "VIP (replies even when Rupsy is OFF)", "Partner",
                        "Turn off (never reply)", "Mood / how to talk", pauseText, "Remove from list"};
        int[] codes = group
                ? new int[]{Store.NORMAL, Store.ASK, Store.OFF, -1, pauseCode, -2}
                : new int[]{Store.NORMAL, Store.ASK, Store.VIP, Store.PARTNER, Store.OFF, -1, pauseCode, -2};
        card.setOnClickListener(v -> Ui.dialog(this)
                .setTitle(label)
                .setItems(items, (d, i) -> {
                    if (codes[i] == -1) {
                        startActivity(new Intent(this, MoodActivity.class).putExtra("key", key).putExtra("label", label));
                    } else if (codes[i] == -2) {
                        Store.removeChat(this, key);
                    } else if (codes[i] == -3) {
                        Store.pause(this, key, 3_600_000L);
                    } else if (codes[i] == -4) {
                        Store.pause(this, key, 0);
                    } else {
                        Store.setMode(this, key, codes[i]);
                    }
                    refresh();
                })
                .show());
        return card;
    }
}
