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
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Ui.PAGE);

        root.addView(Ui.text(this, "Settings", 28, Ui.INK));\n        root.addView(Ui.label(this, "MAKE RUPSY YOURS"), Ui.wide(this, 6));
        root.addView(Ui.text(this, "Make Rupsy work the way you prefer.", 14, Ui.GREY), Ui.wide(this, 5));

        root.addView(Ui.text(this, "Appearance", 18, Ui.INK), Ui.wide(this, 22));
        root.addView(Ui.text(this, "Choose how Rupsy looks.", 13, Ui.GREY), Ui.wide(this, 4));
        LinearLayout themes = new LinearLayout(this);
        themes.setOrientation(LinearLayout.HORIZONTAL);
        themes.setWeightSum(3);
        String[] themeNames = {"System", "Light", "Dark"};
        for (int i = 0; i < themeNames.length; i++) {
            final int selected = i;
            TextView option = Ui.text(this, themeNames[i], 14, Store.theme(this) == i ? Color.WHITE : Ui.INK);
            option.setGravity(Gravity.CENTER);
            option.setPadding(Ui.dp(this, 4), Ui.dp(this, 15), Ui.dp(this, 4), Ui.dp(this, 15));\n            option.setMinHeight(Ui.dp(this, Ui.MIN_TOUCH));
            option.setBackground(Ui.round(this, 12, Store.theme(this) == i ? Ui.PURPLE : Ui.CARD));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) lp.leftMargin = Ui.dp(this, 8);
            themes.addView(option, lp);
            option.setOnClickListener(v -> {
                Store.setTheme(this, selected);
                Ui.init(this);
                recreate();
            });
        }
        root.addView(themes, Ui.wide(this, 10));

        root.addView(Ui.text(this, "AI provider · Gemini", 16, Ui.INK), Ui.wide(this, 24));
        root.addView(Ui.text(this, "Use your own Gemini API key, or the built-in server option if available.", 13, Ui.GREY), Ui.wide(this, 4));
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
        root.addView(apiKey, Ui.wide(this, 8));

        aboutStatus = Ui.text(this, "", 13, Ui.GREY);
        root.addView(row("About you", aboutStatus, () ->
                startActivity(new Intent(this, ProfileActivity.class))), Ui.wide(this, 12));

        root.addView(Ui.button(this, "Save AI settings", () -> {
            Store.setApiKey(this, apiKey.getText().toString().trim());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        }, Ui.PURPLE, Ui.PINK), Ui.wide(this, 16));

        updateStatus = Ui.text(this, "", 13, Ui.GREY);
        root.addView(row("Keep running guide", Ui.text(this, "If Rupsy stops when the app is closed", 13, Ui.GREY), () ->
                startActivity(new Intent(this, KeepAliveActivity.class))), Ui.wide(this, 24));
        root.addView(row("Check problems", Ui.text(this, "See what happened to recent messages", 13, Ui.GREY), () ->
                startActivity(new Intent(this, DiagnosticsActivity.class))), Ui.wide(this, 12));
        root.addView(row("App update", updateStatus, () ->
                startActivity(new Intent(this, UpdateActivity.class))), Ui.wide(this, 12));

        root.addView(Ui.button(this, "Clear chat memory", () -> {
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Clear chat memory?")
                    .setMessage("This removes the conversation context stored locally on this phone. This cannot be undone.")
                    .setNegativeButton("Cancel", null)
                    .setPositiveButton("Clear memory", (d, w) -> {
                        Memory.clear(this);
                        ReplyService.forget();
                        Toast.makeText(this, "Memory cleared", Toast.LENGTH_SHORT).show();
                    }).show();
        }, Ui.NEUTRAL), Ui.wide(this, 28));
        root.addView(Ui.text(this, "Rupsy  •  Version " + UpdateChecker.currentName(this) + "  •  Developed by SHEIKH MD NASIM", 12, Ui.GREY), Ui.wide(this, 16));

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

    @Override protected void onPause() {
        super.onPause();
        if (apiKey != null) Store.setApiKey(this, apiKey.getText().toString().trim());
    }

    private LinearLayout row(String title, TextView subtitle, Runnable click) {
        int p = Ui.dp(this, 14);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(p, p, p, p);
        row.setBackground(Ui.round(this, Ui.RADIUS_CONTROL, Ui.CARD));\n        row.setElevation(Ui.dp(this, 1));\n        row.setMinimumHeight(Ui.dp(this, 68));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.addView(Ui.text(this, title, 16, Ui.INK));
        labels.addView(subtitle);
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        TextView arrow = Ui.text(this, "›", 26, Ui.GREY);\n        arrow.setContentDescription("Open " + title);\n        row.addView(arrow);
        row.setOnClickListener(v -> click.run());
        return row;
    }
}
