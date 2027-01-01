package com.myapp.autoreply;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Personal WhatsApp connection guide.
 *
 * This does not log in to WhatsApp or expose its complete chat database.
 * It presents the existing Android NotificationListener + RemoteInput integration
 * and lets the user manage the WhatsApp app switch.
 */
public final class ConnectActivity extends Activity {
    private LinearLayout body;
    private TextView accessValue;
    private TextView serviceValue;
    private TextView aiValue;
    private Switch whatsappSwitch;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setBackgroundColor(Ui.PAGE);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 10));
        TextView back = Ui.text(this, "‹", 32, Ui.INK);
        back.setGravity(Gravity.CENTER);
        back.setContentDescription("Back");
        back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 44)));
        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setPadding(Ui.dp(this, 10), 0, 0, 0);
        heading.addView(Ui.text(this, "Rupsy Connect", 24, Ui.INK));
        heading.addView(Ui.text(this, "Personal WhatsApp assistant", 13, Ui.GREY));
        header.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        page.addView(header);

        ScrollView scroll = new ScrollView(this);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 10), Ui.dp(this, 16), Ui.dp(this, 24));

        LinearLayout intro = Ui.panel(this, Ui.RADIUS_CARD);
        intro.addView(Ui.text(this, "Connect your WhatsApp", 20, Ui.INK));
        TextView introText = Ui.text(this,
                "Rupsy can use WhatsApp notifications to suggest replies and, when a notification provides a supported Reply action, send a reply through Android.",
                14, Ui.GREY);
        introText.setPadding(0, Ui.dp(this, 8), 0, 0);
        body.addView(intro);
        intro.addView(introText);

        LinearLayout status = Ui.panel(this, Ui.RADIUS_CARD);
        status.addView(Ui.label(this, "CONNECTION STATUS"));
        accessValue = statusLine(status, "Notification access");
        serviceValue = statusLine(status, "Rupsy listener");
        aiValue = statusLine(status, "AI reply engine");
        body.addView(status, Ui.wide(this, 12));

        LinearLayout controls = Ui.panel(this, Ui.RADIUS_CARD);
        controls.addView(Ui.label(this, "WHATSAPP CONTROL"));
        whatsappSwitch = new Switch(this);
        whatsappSwitch.setText("Enable Rupsy for WhatsApp");
        whatsappSwitch.setTextColor(Ui.INK);
        whatsappSwitch.setTextSize(15);
        whatsappSwitch.setMinHeight(Ui.dp(this, Ui.MIN_TOUCH));
        whatsappSwitch.setOnCheckedChangeListener((button, checked) -> {
            Store.setAppOn(this, "whatsapp", checked);
            refreshStatus();
        });
        controls.addView(whatsappSwitch, Ui.wide(this, 8));
        controls.addView(Ui.button(this, "Enable notification access", () ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)),
                Ui.PURPLE, Ui.PINK), Ui.wide(this, 12));
        controls.addView(Ui.button(this, "Open WhatsApp", this::openWhatsApp,
                Ui.PURPLE, Ui.PINK), Ui.wide(this, 8));
        body.addView(controls, Ui.wide(this, 12));

        LinearLayout privacy = Ui.panel(this, Ui.RADIUS_CARD);
        privacy.addView(Ui.label(this, "IMPORTANT LIMITS"));
        addBullet(privacy, "No QR login or WhatsApp password is collected by Rupsy.");
        addBullet(privacy, "Rupsy only receives content Android exposes through WhatsApp notifications; it cannot browse your complete WhatsApp chat history.");
        addBullet(privacy, "Quick Reply works only when WhatsApp's notification includes a compatible Reply action.");
        addBullet(privacy, "Some notifications may hide message text or omit Reply. Those messages cannot be handled through this connection.");
        addBullet(privacy, "AI processing follows your existing Rupsy AI and privacy settings. Do not enable AI processing for content you do not want sent to the configured AI service.");
        body.addView(privacy, Ui.wide(this, 12));

        TextView note = Ui.text(this,
                "Rupsy Connect is an assistant layer for the official WhatsApp app, not a replacement WhatsApp client.",
                12, Ui.GREY);
        note.setGravity(Gravity.CENTER);
        note.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 8));
        body.addView(note);

        scroll.addView(body);
        page.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(page);
        refreshStatus();
    }

    @Override protected void onResume() {
        super.onResume();
        if (body != null) refreshStatus();
    }

    private TextView statusLine(LinearLayout parent, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 9));
        TextView name = Ui.text(this, label, 14, Ui.INK);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        TextView value = Ui.text(this, "Checking…", 13, Ui.GREY);
        value.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        row.addView(value);
        parent.addView(row);
        return value;
    }

    private void addBullet(LinearLayout parent, String text) {
        TextView item = Ui.text(this, "•  " + text, 13, Ui.GREY);
        item.setPadding(0, Ui.dp(this, 8), 0, 0);
        parent.addView(item);
    }

    private boolean hasNotificationAccess() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        if (enabled == null) return false;
        String component = new ComponentName(this, ReplyService.class).flattenToString();
        return enabled.contains(component) || enabled.contains(getPackageName());
    }

    private void refreshStatus() {
        boolean access = hasNotificationAccess();
        boolean running = ReplyService.connected();
        boolean ai = Store.aiReady(this);
        accessValue.setText(access ? "Enabled" : "Needs permission");
        accessValue.setTextColor(access ? Ui.SUCCESS : Ui.WARNING);
        serviceValue.setText(running ? "Listening" : "Not connected yet");
        serviceValue.setTextColor(running ? Ui.SUCCESS : Ui.WARNING);
        aiValue.setText(ai ? "Ready" : "Set up AI in Settings");
        aiValue.setTextColor(ai ? Ui.SUCCESS : Ui.WARNING);
        whatsappSwitch.setOnCheckedChangeListener(null);
        whatsappSwitch.setChecked(Store.appOn(this, "whatsapp"));
        whatsappSwitch.setOnCheckedChangeListener((button, checked) -> {
            Store.setAppOn(this, "whatsapp", checked);
            refreshStatus();
        });
    }

    private void openWhatsApp() {
        Intent launch = getPackageManager().getLaunchIntentForPackage("com.whatsapp");
        if (launch == null) {
            android.widget.Toast.makeText(this, "WhatsApp is not installed.", android.widget.Toast.LENGTH_LONG).show();
            return;
        }
        startActivity(launch);
    }
}
