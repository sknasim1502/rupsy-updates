package com.myapp.autoreply;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class SettingsActivity extends Activity {
    private EditText apiKey;
    private TextView aboutStatus, updateStatus;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        // no screenshots or screen recording of this page
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);

        root.addView(Ui.text(this, "Settings", 24, Ui.ACCENT));

        root.addView(Ui.text(this, "API", 14, Ui.INK), Ui.wide(this, 20));
        apiKey = new EditText(this);
        apiKey.setText(Store.ownKey(this));
        apiKey.setHint(Store.usingBuiltInKey(this) ? "Using the built-in key. Paste your own key here to use it instead." : "Paste your API key");
        apiKey.setHintTextColor(Ui.GREY);
        apiKey.setSingleLine(true);
        apiKey.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        apiKey.setTextColor(Ui.INK);
        apiKey.setBackground(Ui.round(this, 12, Ui.CARD));
        int p = Ui.dp(this, 14);
        apiKey.setPadding(p, p, p, p);
        root.addView(apiKey, Ui.wide(this, 6));

        // the text itself is on its own page, so nothing private shows here
        aboutStatus = Ui.text(this, "", 13, Ui.GREY);
        root.addView(row("About you", aboutStatus, () ->
                startActivity(new Intent(this, ProfileActivity.class))), Ui.wide(this, 12));

        if (Server.active()) {
            TextView share = Ui.text(this, "", 14, Ui.INK);
            share.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14));
            share.setBackground(Ui.round(this, 12, Ui.CARD));
            Runnable paint = () -> share.setText("Developer server: " + (Server.agreed(this) ? "ON" : "OFF")
                    + "\nTap to change. ON = built-in AI works and the developer sees your phone model.");
            paint.run();
            share.setOnClickListener(v -> { Server.setAgreed(this, !Server.agreed(this)); paint.run(); });
            root.addView(share, Ui.wide(this, 12));
        }

        root.addView(Ui.button(this, "Save", () -> {
            Store.setApiKey(this, apiKey.getText().toString().trim());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            finish();
        }, Ui.PURPLE, Ui.PINK), Ui.wide(this, 20));

        updateStatus = Ui.text(this, "", 13, Ui.GREY);
        root.addView(row("Keep running guide", Ui.text(this, "If Rupsy stops when the app is closed", 13, Ui.GREY), () ->
                startActivity(new Intent(this, KeepAliveActivity.class))), Ui.wide(this, 24));
        root.addView(row("Check problems", Ui.text(this, "See what happened to recent messages", 13, Ui.GREY), () ->
                startActivity(new Intent(this, DiagnosticsActivity.class))), Ui.wide(this, 12));
        root.addView(row("App update", updateStatus, () ->
                startActivity(new Intent(this, UpdateActivity.class))), Ui.wide(this, 12));

        root.addView(Ui.button(this, "Clear chat memory", () -> {
            Memory.clear(this);
            ReplyService.forget();
            Toast.makeText(this, "Memory cleared", Toast.LENGTH_SHORT).show();
        }, Ui.NEUTRAL), Ui.wide(this, 28));
        root.addView(Ui.text(this, "Rupsy  \u2022  Version " + UpdateChecker.currentName(this) + "  \u2022  Developed by SHEIKH MD NASIM", 13, Ui.GREY), Ui.wide(this, 16));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        aboutStatus.setText(Store.notes(this).isEmpty() ? "Not added yet" : "Saved, tap to edit");
        updateStatus.setText(UpdateChecker.hasUpdate(this) ? "New version available" : "Check for updates");
    }

    /** Keeps the key if you press back without Save. */
    @Override protected void onPause() {
        super.onPause();
        Store.setApiKey(this, apiKey.getText().toString().trim());
    }

    private TextView chip(String text) {
        TextView t = Ui.text(this, text, 14, Ui.INK);
        t.setGravity(Gravity.CENTER);
        int p = Ui.dp(this, 12);
        t.setPadding(p, p, p, p);
        return t;
    }

    private void paint(TextView t, boolean selected) {
        t.setTextColor(selected ? Color.WHITE : Ui.INK);
        t.setBackground(selected ? Ui.round(this, 12, Ui.PURPLE, Ui.PINK) : Ui.round(this, 12, Ui.CARD));
    }

    private LinearLayout row(String title, TextView subtitle, Runnable click) {
        int p = Ui.dp(this, 14);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(p, p, p, p);
        row.setBackground(Ui.round(this, 12, Ui.CARD));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(Ui.text(this, title, 16, Ui.INK));
        labels.addView(subtitle);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(this, "\u203A", 26, Ui.GREY));
        row.setOnClickListener(v -> click.run());
        return row;
    }
}
