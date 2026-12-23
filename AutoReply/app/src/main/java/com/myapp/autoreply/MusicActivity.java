package com.myapp.autoreply;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** YouTube Music inside Rupsy. It is the normal YouTube Music website, nothing is changed or blocked. */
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
        bar.setPadding(dp(8), dp(8), dp(8), dp(8));
        TextView close = Ui.text(this, "\u2715", 20, Ui.INK);
        close.setPadding(dp(14), dp(8), dp(14), dp(8));
        close.setContentDescription("Close music");
        close.setOnClickListener(v -> finish());
        bar.addView(close);
        TextView title = Ui.text(this, "\u266B  Music", 18, Ui.INK);
        bar.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        TextView app = Ui.text(this, "Open app", 14, Ui.ACCENT);
        app.setPadding(dp(14), dp(8), dp(14), dp(8));
        app.setOnClickListener(v -> openOfficialApp());
        bar.addView(app);
        root.addView(bar);

        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        root.addView(progress, new LinearLayout.LayoutParams(-1, dp(3)));

        web = new WebView(this);
        web.setBackgroundColor(Color.BLACK);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String host = r.getUrl().getHost() == null ? "" : r.getUrl().getHost();
                boolean inside = host.endsWith("youtube.com") || host.endsWith("google.com")
                        || host.endsWith("gstatic.com") || host.endsWith("googlevideo.com");
                if (inside) return false;
                // other websites open in the browser, not inside Rupsy
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception ignored) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView v, int p) {
                progress.setProgress(p);
                progress.setVisibility(p >= 100 ? View.GONE : View.VISIBLE);
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        if (state != null) web.restoreState(state); else web.loadUrl("https://music.youtube.com/");
    }

    private void openOfficialApp() {
        try {
            Intent open = getPackageManager().getLaunchIntentForPackage("com.google.android.apps.youtube.music");
            if (open == null) open = new Intent(Intent.ACTION_VIEW, Uri.parse("https://music.youtube.com/"));
            startActivity(open);
        } catch (Exception ignored) { }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        // leaving with the close button or back stops the music
        web.destroy();
        super.onDestroy();
    }
}
