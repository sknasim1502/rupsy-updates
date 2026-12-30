package com.myapp.autoreply;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.text.format.DateFormat;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.json.JSONArray;

/** Shows why replies may not be going out. No private text is shown here. */
public class DiagnosticsActivity extends Activity {
    private LinearLayout checks, events;
    private TextView testResult;
    private final SharedPreferences.OnSharedPreferenceChangeListener live =
            (prefs, key) -> runOnUiThread(this::refresh);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);

        root.addView(Ui.text(this, "Check problems", 28, Ui.INK));\n        root.addView(Ui.text(this, "A quick health check for Rupsy services and permissions.", 14, Ui.GREY), Ui.wide(this, 6));
        checks = new LinearLayout(this);
        checks.setOrientation(LinearLayout.VERTICAL);
        root.addView(checks, Ui.wide(this, 14));

        root.addView(Ui.button(this, "Allow notification access", () ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)), Ui.PURPLE), Ui.wide(this, 16));
        root.addView(Ui.button(this, "Reconnect", () -> {
            try {
                ReplyService.forceRebind(this);
            } catch (Exception ignored) { }
            Toast.makeText(this, "Reconnecting, wait a few seconds", Toast.LENGTH_SHORT).show();
        }, Ui.PURPLE), Ui.wide(this, 10));
        root.addView(Ui.button(this, "Test AI", this::testAi, Ui.GREEN, 0xFF3BC9DB), Ui.wide(this, 10));
        testResult = Ui.text(this, "", 14, Ui.INK);
        root.addView(testResult, Ui.wide(this, 10));

        root.addView(Ui.label(this, "RECENT DIAGNOSTIC EVENTS"), Ui.wide(this, 26));
        events = new LinearLayout(this);
        events.setOrientation(LinearLayout.VERTICAL);
        root.addView(events, Ui.wide(this, 6));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        Store.prefs(this).registerOnSharedPreferenceChangeListener(live);
        refresh();
    }

    @Override protected void onPause() {
        super.onPause();
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(live);
    }

    private void line(boolean ok, String text) {
        TextView t = Ui.text(this, (ok ? "\u2714  " : "\u2716  ") + text, 15, ok ? 0xFF0B8A62 : 0xFFD6336C);
        t.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));\n        t.setBackground(Ui.round(this, Ui.RADIUS_CONTROL, Ui.CARD));\n        t.setMinHeight(Ui.dp(this, Ui.MIN_TOUCH));
        checks.addView(t);
    }

    private void refresh() {
        String access = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        boolean allowed = access != null && access.contains(getPackageName());
        checks.removeAllViews();
        line(allowed, allowed ? "Notification access is allowed" : "Notification access is NOT allowed");
        line(ReplyService.connected(), ReplyService.connected() ? "Reply service is connected"
                : "Reply service is not connected (tap Reconnect, or switch notification access off and on)");
        line(Store.enabled(this), Store.enabled(this) ? "Main button is ON" : "Main button is OFF");
        line(!Store.apiKey(this).isEmpty(), Store.apiKey(this).isEmpty() ? "API key is missing" : (Store.usingBuiltInKey(this) ? "Using the built-in key" : "API key is saved"));
        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        line(battery, battery ? "Battery: no restriction" : "Battery is restricted (tap Settings, Keep running in background)");

        events.removeAllViews();
        JSONArray log = Store.debugLog(this);
        if (log.length() == 0) {
            events.addView(Ui.text(this, "Nothing yet. Ask someone to send you a message.", 14, Ui.INK));
        }
        for (int i = 0; i < log.length(); i++) {
            String[] parts = log.optString(i).split("\\|", 2);
            if (parts.length < 2) continue;
            long time = 0;
            try { time = Long.parseLong(parts[0]); } catch (NumberFormatException ignored) { }
            TextView row = Ui.text(this, DateFormat.getTimeFormat(this).format(new Date(time)) + "   " + parts[1],
                    13, Ui.INK);
            row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
            row.setBackground(Ui.round(this, 12, Ui.CARD));
            events.addView(row, Ui.wide(this, 8));
        }
    }

    private void testAi() {
        String key = Store.apiKey(this);
        if (!Store.aiReady(this)) {
            testResult.setText("Add your API key in Settings first.");
            return;
        }
        testResult.setText("Testing...");
        new Thread(() -> {
            String result;
            try {
                List<String[]> turns = new ArrayList<>();
                turns.add(new String[]{"user", "Hi, how are you?", null});
                result = "AI works. Test reply: " + Brain.reply(this, key, Store.notes(this), false, false, "", turns);
            } catch (Throwable e) {
                result = "AI problem: " + e.getMessage();
            }
            String shown = result;
            runOnUiThread(() -> testResult.setText(shown));
        }).start();
    }
}
