package com.myapp.autoreply;

import android.content.Context;
import android.content.MutableContextWrapper;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** One YouTube Music page for the whole app, so the music keeps playing while you use the other screens. */
final class MusicPlayer {
    private static WebView web;
    private static MutableContextWrapper holder;
    private static Context appContext;

    static boolean active() { return web != null; }

    /** The page. It is made once and stays alive until you press Stop. */
    static WebView get(Context any, WebViewClient client, WebChromeClient chrome) {
        if (web == null) {
            appContext = any.getApplicationContext();
            holder = new MutableContextWrapper(appContext);
            web = new WebView(holder);
            WebSettings s = web.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true);
            s.setMediaPlaybackRequiresUserGesture(false);
            s.setLoadWithOverviewMode(true);
            CookieManager.getInstance().setAcceptCookie(true);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);
            web.setBackgroundColor(0xFF000000);
            web.loadUrl("https://music.youtube.com/");
        }
        web.setWebViewClient(client);
        web.setWebChromeClient(chrome);
        return web;
    }

    static void attach(Context activity, ViewGroup parent, ViewGroup.LayoutParams lp) {
        if (web == null) return;
        detach();
        holder.setBaseContext(activity);
        parent.addView(web, lp);
    }

    /** Takes the page out of the screen but does not stop it. */
    static void detach() {
        if (web == null) return;
        if (web.getParent() instanceof ViewGroup) ((ViewGroup) web.getParent()).removeView(web);
        if (holder != null) holder.setBaseContext(appContext);
    }

    static void stop() {
        if (web == null) return;
        try {
            detach();
            web.loadUrl("about:blank");
            web.destroy();
        } catch (Exception ignored) { }
        web = null;
        holder = null;
    }
}
