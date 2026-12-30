package com.myapp.autoreply;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
    /** Give this to ChatGPT or any AI: it interviews the person and writes the profile. */
    private static final String HELPER_PROMPT =
            "You are helping me write a short 'About me' profile for an app that replies to my chat messages "
            + "for me (WhatsApp, Messenger). Ask me questions in the language I use (English, Bangla or Banglish), "
            + "3 or 4 questions at a time, and wait for my answers. Find out:\n"
            + "- my name, nickname, and what people call me\n"
            + "- my age range, my work or study, the area I live in (no full address)\n"
            + "- my hobbies, likes and dislikes, and my work or business if I have one\n"
            + "- how I write: language, short or long messages, emoji use, humour, formal or casual, favourite words\n"
            + "- how I talk to close friends, to family, and to strangers\n"
            + "- what I never talk about or want to avoid\n"
            + "- what I usually say when someone asks me for money, to meet, for photos, or for something important\n"
            + "Then ask me for at least 8 real examples: 'someone writes this, I usually reply this', "
            + "in my own spelling and style.\n"
            + "Never ask for passwords, OTP, PIN, ID, passport, card or bank numbers, or my full home address. "
            + "If I give them, refuse and leave them out.\n"
            + "When you have everything, write the word Ready and then give ONLY the final profile as plain text "
            + "(no bold, no headings, no markdown), under 300 words, written in English except my examples, "
            + "which stay in my own words. Use exactly this format:\n"
            + "I am [name] (people call me [nickname]). [age range, work or study, area, hobbies in 2-3 sentences.]\n"
            + "How I write: [language, message length, emoji, humour, favourite words.]\n"
            + "With close friends: [...]\n"
            + "With family: [...]\n"
            + "With strangers and formal people: [...]\n"
            + "Things I avoid: [...]\n"
            + "When someone asks for money, a meeting, photos or something important: [what I say.]\n"
            + "Examples of how I really reply:\n"
            + "They: ... / Me: ...\n"
            + "(at least 8)";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);

        root.addView(Ui.text(this, "AI Studio", 28, Ui.INK));\n        root.addView(Ui.label(this, "ABOUT YOU · YOUR REPLY STYLE"), Ui.wide(this, 6));
        root.addView(Ui.text(this, "Your name, work, free time and a few example replies in your own style. "
                + "Do not write passwords or secrets.", 14, Ui.GREY), Ui.wide(this, 8));

        root.addView(Ui.text(this, "Not sure what to write? Tap the button, paste the prompt into ChatGPT or any AI "
                + "app, answer its questions, then copy its final answer and tap Paste here.", 13, Ui.GREY), Ui.wide(this, 8));
        root.addView(Ui.button(this, "Copy helper prompt for AI", () -> {
            ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("Rupsy prompt", HELPER_PROMPT));
            Toast.makeText(this, "Copied. Paste it into ChatGPT or any AI app", Toast.LENGTH_LONG).show();
        }, Ui.PURPLE, Ui.PINK), Ui.wide(this, 10));

        EditText notes = new EditText(this);
        notes.setText(Store.notes(this));
        notes.setMinLines(12);
        notes.setGravity(Gravity.TOP);
        notes.setTextColor(Ui.INK);
        notes.setHint("Example:\nMy name is Nasim. I work in ...\nWhen friends ask what I am doing, I say ...");
        notes.setHintTextColor(Ui.GREY);
        notes.setBackground(Ui.round(this, Ui.RADIUS_CONTROL, Ui.CARD));\n        notes.setMinHeight(Ui.dp(this, 220));
        int p = Ui.dp(this, 14);
        notes.setPadding(p, p, p, p);
        root.addView(notes, Ui.wide(this, 16));

        root.addView(Ui.button(this, "Paste from clipboard", () -> {
            ClipData clip = ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0 || clip.getItemAt(0).getText() == null) {
                Toast.makeText(this, "Nothing copied yet", Toast.LENGTH_SHORT).show();
                return;
            }
            notes.setText(clip.getItemAt(0).getText().toString().trim());
            Toast.makeText(this, "Pasted. Check it, then tap Save", Toast.LENGTH_LONG).show();
        }, Ui.GREEN, 0xFF3BC9DB), Ui.wide(this, 12));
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
