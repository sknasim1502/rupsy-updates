package com.myapp.autoreply;

import android.app.Activity;
import android.os.Bundle;
import java.text.DateFormat;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.Date;

/** Local reply history. Message content is shown only to the phone owner on this screen. */
public class ActivityActivity extends Activity {
    private LinearLayout entries;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 18);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Ui.PAGE);

        root.addView(Ui.text(this, "Reply activity", 28, Ui.INK));\n        root.addView(Ui.label(this, "YOUR RECENT ACTIVITY"), Ui.wide(this, 6));
        root.addView(Ui.text(this, "Recent replies saved on this phone.", 14, Ui.GREY), Ui.wide(this, 5));
        root.addView(Ui.button(this, "Clear activity history", () ->
                new android.app.AlertDialog.Builder(this)
                        .setTitle("Clear activity history?")
                        .setMessage("This deletes the locally saved reply log. It does not clear conversation memory.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Clear", (d, w) -> {
                            Store.clearLogs(this);
                            paint();
                            Toast.makeText(this, "Activity history cleared", Toast.LENGTH_SHORT).show();
                        }).show(), Ui.NEUTRAL), Ui.wide(this, 18));

        entries = new LinearLayout(this);
        entries.setOrientation(LinearLayout.VERTICAL);
        root.addView(entries, Ui.wide(this, 16));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
        paint();
    }

    private void paint() {
        entries.removeAllViews();
        JSONArray logs = Store.logs(this);
        if (logs.length() == 0) {
            entries.addView(Ui.text(this, "No replies recorded yet. Your recent activity will appear here.", 14, Ui.GREY));
            return;
        }
        for (int i = 0; i < logs.length(); i++) {
            JSONObject item = logs.optJSONObject(i);
            if (item == null) continue;
            long time = item.optLong("t", 0);
            String chat = item.optString("chat", "Chat");
            String incoming = item.optString("in", "");
            String outgoing = item.optString("out", "");
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            int p = Ui.dp(this, 14);
            card.setPadding(p, p, p, p);
            card.setBackground(Ui.round(this, Ui.RADIUS_CARD, Ui.CARD));\n            card.setElevation(Ui.dp(this, 1));
            card.addView(Ui.text(this, chat, 16, Ui.INK));
            card.addView(Ui.text(this, DateFormat.getDateTimeInstance().format(new Date(time)), 11, Ui.GREY),
                    Ui.wide(this, 3));
            card.addView(Ui.text(this, "Incoming message", 12, Ui.ACCENT), Ui.wide(this, 12));
            card.addView(Ui.text(this, incoming, 14, Ui.INK), Ui.wide(this, 3));
            card.addView(Ui.text(this, "Rupsy reply", 12, Ui.ACCENT), Ui.wide(this, 10));
            card.addView(Ui.text(this, outgoing, 14, Ui.INK), Ui.wide(this, 3));
            entries.addView(card, Ui.wide(this, 10));
        }
    }
}
