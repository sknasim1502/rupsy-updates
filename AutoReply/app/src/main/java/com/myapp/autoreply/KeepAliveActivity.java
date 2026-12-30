package com.myapp.autoreply;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Step by step help to stop the phone (Realme / ColorOS) from killing Rupsy in the background. */
public class KeepAliveActivity extends Activity {
    private LinearLayout box;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        root.addView(Ui.text(this, "Keep Rupsy running", 28, Ui.INK));\n        root.addView(Ui.label(this, "BACKGROUND RELIABILITY GUIDE"), Ui.wide(this, 6));
        root.addView(Ui.text(this, "Realme phones close background apps aggressively. Do these steps once. "
                + "The most important one is step 3: never swipe Rupsy away from recent apps.", 14, Ui.GREY), Ui.wide(this, 8));
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        root.addView(box, Ui.wide(this, 8));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        box.removeAllViews();
        long seen = Store.lastSeen(this);
        String ago = seen == 0 ? "never yet" : Math.max(1, (System.currentTimeMillis() - seen) / 60000) + " min ago";
        card("Status", (ReplyService.connected() ? "\u2714 Reply service is connected" : "\u2716 Reply service is NOT connected")
                + "\nLast chat notification seen: " + ago, null, null);

        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        card("1. Battery: no restriction", battery ? "\u2714 Done" : "Not done yet",
                "Allow", () -> startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName()))));
        card("2. Background activity and auto start",
                "Open App info, then Battery usage: turn on Allow background activity. "
                        + "Also turn on Auto launch (Autostart) for Rupsy.",
                "Open App info", () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));
        card("   Auto start page", "Tries to open the Realme / Oppo auto start list directly.", "Try to open", this::autoStart);
        card("3. Lock Rupsy in recent apps",
                "Open recent apps. Pull the Rupsy card down (or tap its menu) and choose Lock. "
                        + "A locked app is not closed by Clear all, and never swipe it away.", null, null);
        card("4. Allow restricted settings",
                "Android 13+ blocks notification access and Pop-up mode for apps installed outside Play Store. "
                        + "Open App info, tap the three dots (top right) and choose Allow restricted settings. "
                        + "Then turn on notification access again.",
                "Open App info", () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName()))));
        card("5. Reconnect now", "If Check problems says the service is not connected.", "Reconnect", () -> {
            try {
                ReplyService.forceRebind(this);
            } catch (Exception ignored) { }
            Toast.makeText(this, "Reconnecting, wait a few seconds", Toast.LENGTH_SHORT).show();
        });
    }

    private void autoStart() {
        String[][] pages = {
                {"com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"},
                {"com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"},
                {"com.oplus.battery", "com.oplus.powermanager.fuelgaue.PowerUsageModelActivity"},
                {"com.coloros.oppoguardelf", "com.coloros.powermanager.fuelgaue.PowerUsageModelActivity"}};
        for (String[] p : pages) {
            try {
                startActivity(new Intent().setComponent(new ComponentName(p[0], p[1])));
                return;
            } catch (Exception ignored) { }
        }
        Toast.makeText(this, "Could not open it. Use step 2 instead.", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }

    private void card(String title, String text, String button, Runnable click) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 16);
        c.setPadding(p, p, p, p);
        c.setBackground(Ui.round(this, Ui.RADIUS_CARD, Ui.CARD));\n        c.setElevation(Ui.dp(this, 1));
        c.addView(Ui.text(this, title, 17, Ui.INK));
        TextView t = Ui.text(this, text, 14, Ui.GREY);
        c.addView(t, Ui.wide(this, 4));
        if (button != null) c.addView(Ui.button(this, button, click, Ui.PURPLE, Ui.PINK), Ui.wide(this, 10));
        box.addView(c, Ui.wide(this, 10));
    }
}
