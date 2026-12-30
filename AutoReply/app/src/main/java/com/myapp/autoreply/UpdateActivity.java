package com.myapp.autoreply;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.FileProvider;

/** Shows if a new version exists, downloads it and starts the install. */
public class UpdateActivity extends Activity {
    private TextView status, notes, download, install;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            refresh();
            handler.postDelayed(this, 1000);
        }
    };
    private String message = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        root.setPadding(pad, pad, pad, pad);
        root.addView(Ui.text(this, "App update", 28, Ui.INK));\n        root.addView(Ui.label(this, "VERSION & INSTALLATION"), Ui.wide(this, 6));
        status = Ui.text(this, "", 17, Ui.INK);
        int p = Ui.dp(this, 16);
        status.setPadding(p, p, p, p);
        status.setBackground(Ui.round(this, Ui.RADIUS_CARD, Ui.CARD));\n        status.setElevation(Ui.dp(this, 1));\n        status.setMinHeight(Ui.dp(this, 92));
        root.addView(status, Ui.wide(this, 14));
        notes = Ui.text(this, "", 14, Ui.GREY);
        root.addView(notes, Ui.wide(this, 12));
        download = Ui.button(this, "Download update", () -> {
            UpdateChecker.download(this);
            refresh();
        }, Ui.PURPLE, Ui.PINK);
        root.addView(download, Ui.wide(this, 18));
        install = Ui.button(this, "Install update", this::install, Ui.GREEN, 0xFF3BC9DB);
        root.addView(install, Ui.wide(this, 12));
        root.addView(Ui.button(this, "Check again", () -> {
            message = "Checking...";
            refresh();
            new Thread(() -> {
                String result = UpdateChecker.check(getApplicationContext());
                runOnUiThread(() -> { message = result; refresh(); });
            }).start();
        }, Ui.NEUTRAL), Ui.wide(this, 12));
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.PAGE);
        scroll.addView(root);
        setContentView(scroll);
    }

    @Override protected void onResume() {
        super.onResume();
        handler.post(tick);
    }

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(tick);
    }

    private void refresh() {
        boolean update = UpdateChecker.hasUpdate(this);
        int[] d = UpdateChecker.progress(this);
        String name = Store.prefs(this).getString("update_name", "");
        if (!update) {
            status.setText("Rupsy is up to date.\nYour version: " + UpdateChecker.currentName(this)
                    + (message.isEmpty() ? "" : "\n" + message));
        } else {
            status.setText("New version available: " + name + "\nYour version: " + UpdateChecker.currentName(this)
                    + (d[0] == 1 ? "\nDownloading... " + d[1] + "%" : d[0] == 2 ? "\nDownloaded. Ready to install."
                    : d[0] == 3 ? "\nDownload failed, try again." : ""));
        }
        notes.setText("");
        download.setVisibility(update && d[0] != 1 && d[0] != 2 ? android.view.View.VISIBLE : android.view.View.GONE);
        install.setVisibility(update && d[0] == 2 ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    private void install() {
        if (!getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(this, "Allow Rupsy to install apps, then press Install update again", Toast.LENGTH_LONG).show();
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        if (!UpdateChecker.apkMatches(this)) {
            UpdateChecker.apkFile(this).delete();
            Toast.makeText(this, "The downloaded file is not the new version. Tap Download update again", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".files", UpdateChecker.apkFile(this));
            startActivity(new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (Exception e) {
            Toast.makeText(this, "Could not start the install: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
