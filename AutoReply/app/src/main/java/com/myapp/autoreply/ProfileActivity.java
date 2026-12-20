package com.myapp.autoreply;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.text.method.PasswordTransformationMethod;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

/** The "About you" page. */
public class ProfileActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);

        root.addView(Ui.text(this, "About you", 24, Ui.ACCENT));
        root.addView(Ui.text(this, "Your name, work, free time and a few example replies in your own style. "
                + "Do not write passwords or secrets.", 14, Ui.GREY), Ui.wide(this, 8));

        EditText notes = new EditText(this);
        notes.setText(Store.notes(this));
        notes.setMinLines(12);
        notes.setGravity(Gravity.TOP);
        notes.setTextColor(Ui.INK);
        notes.setHint("Example:\nMy name is Nasim. I work in ...\nWhen friends ask what I am doing, I say ...");
        notes.setHintTextColor(Ui.GREY);
        notes.setBackground(Ui.round(this, 12, Ui.CARD));
        int p = Ui.dp(this, 14);
        notes.setPadding(p, p, p, p);
        root.addView(notes, Ui.wide(this, 16));

        root.addView(Ui.button(this, "Show / hide text", () -> notes.setTransformationMethod(
                notes.getTransformationMethod() == null ? PasswordTransformationMethod.getInstance() : null),
                Ui.NEUTRAL), Ui.wide(this, 12));
        root.addView(Ui.button(this, "Save", () -> {
            Store.setNotes(this, notes.getText().toString().trim());
            Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
            finish();
        }, Ui.PURPLE, Ui.PINK), Ui.wide(this, 12));

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }
}
