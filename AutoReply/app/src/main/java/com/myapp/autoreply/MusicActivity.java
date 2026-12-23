package com.myapp.autoreply;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** YouTube Music inside Rupsy. The normal website, nothing is changed or blocked. Minimize keeps the music playing. */
public class MusicActivity extends Activity {
    private WebView web;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.init(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.PAGE);

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(6), dp(8), dp(6), dp(8));
        TextView minimize = Ui.text(this, "\u2304", 26, Ui.INK);
        minimize.setPadding(dp(14), 0, dp(14), 0);
        minimize.setContentDescription("Minimize, the music keeps playing");
        minimize.setOnClickListener(v -> finish());
        bar.addView(minimize);
        bar.addView(Ui.text(this, "\u266B  Music", 18, Ui.INK), new LinearLayout.LayoutParams(0, -2, 1));
        TextView app = Ui.text(this, "App", 14, Ui.ACCENT);
        app.setPadding(dp(12), dp(8), dp(12), dp(8));
        app.setOnClickListener(v -> openOfficialApp());
        bar.addView(app);
        TextView stop = Ui.text(this, "\u25A0 Stop", 14, Ui.ACCENT);
        stop.setPadding(dp(12), dp(8), dp(12), dp(8));
        stop.setOnClickListener(v -> { MusicPlayer.stop(); finish(); });
        bar.addView(stop);
        root.addView(bar);

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        LinearLayout slot = new LinearLayout(this);
        root.addView(slot, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);

        web = MusicPlayer.get(this, new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String host = r.getUrl().getHost() == null ? "" : r.getUrl().getHost();
                boolean inside = host.endsWith("youtube.com") || host.endsWith("google.com")
                        || host.endsWith("gstatic.com") || host.endsWith("googlevideo.com");
                if (inside) return false;
                // other websites open in the browser, not inside Rupsy
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) { }
                return true;
            }
        }, new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                progress.setProgress(p);
                progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
        });
        MusicPlayer.attach(this, slot, new LinearLayout.LayoutParams(-1, -1));
    }

    private void openOfficialApp() {
        try {
            Intent open = getPackageManager().getLaunchIntentForPackage("com.google.android.apps.youtube.music");
            if (open == null) open = new Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/"));
            startActivity(open);
        } catch (Exception ignored) { }
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        // only take the page off the screen: the music keeps playing until you press Stop
        MusicPlayer.detach();
        super.onDestroy();
    }
}
