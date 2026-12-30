package com.myapp.autoreply;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

/** How to talk to one person: pick a mood or write your own. */
public class MoodActivity extends Activity {
    private static final String[][] PRESETS = {
            {"Friendly", "Warm, friendly and casual. You may call them tumi."},
            {"Close friend", "Very casual, like a close friend of the same age. You may use tumi or tui."},
            {"Funny", "Playful and funny. Crack light jokes and tease gently."},
            {"Professional", "Polite, clear and professional. No slang."},
            {"Caring", "Gentle and caring. Comfort them when they feel low."},
            {"Short", "Very short replies, only a few words."},
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        String key = getIntent().getStringExtra("key");
        String who = getIntent().getStringExtra("label");
        if (key == null) { finish(); return; }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);

        root.addView(Ui.text(this, "Mood & style", 28, Ui.INK));\n        root.addView(Ui.label(this, "PERSONALIZE THIS CONTACT"), Ui.wide(this, 6));\n        root.addView(Ui.text(this, "For " + who, 15, Ui.ACCENT), Ui.wide(this, 16));
        root.addView(Ui.text(this, "Pick one, or write how you want to talk to this person.", 14, Ui.GREY),
                Ui.wide(this, 8));

        EditText custom = new EditText(this);
        custom.setText(Store.style(this, key));
        custom.setMinLines(4);
        custom.setGravity(Gravity.TOP);
        custom.setTextColor(Ui.INK);
        custom.setHint("Example: She is my sister. Tease her a little and call her Bubu.");
        custom.setHintTextColor(Ui.GREY);
        custom.setBackground(Ui.round(this, Ui.RADIUS_CONTROL, Ui.CARD));\n        custom.setMinHeight(Ui.dp(this, 112));
        int p = Ui.dp(this, 14);
        custom.setPadding(p, p, p, p);

        for (String[] preset : PRESETS) {
            root.addView(Ui.button(this, preset[0], () -> custom.setText(preset[1]), Ui.PURPLE, Ui.PINK),
                    Ui.wide(this, 10));
        }
        root.addView(custom, Ui.wide(this, 20));

        root.addView(Ui.button(this, "Save", () -> {
            Store.setStyle(this, key, custom.getText().toString().trim());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            finish();
        }, Ui.GREEN, 0xFF3BC9DB), Ui.wide(this, 16));
        root.addView(Ui.button(this, "Clear mood", () -> {
            Store.setStyle(this, key, "");
            finish();
        }, Ui.NEUTRAL), Ui.wide(this, 10));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }
}
