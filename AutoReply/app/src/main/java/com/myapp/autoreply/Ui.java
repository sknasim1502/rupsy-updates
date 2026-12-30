package com.myapp.autoreply;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Window;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small helpers for the colourful look. */
final class Ui {
    // the colours change with light / dark mode; call Ui.init(this) first thing in every screen
    static final int GREEN = 0xFF12B886, ROSE = 0xFF8E44AD, GOLD = 0xFFF59F00, NEUTRAL = 0xFF7A6E71;
    /** deep, light, and the lighter shade used for text in dark mode */
    static final int[][] ACCENTS = {
            {0xFFC8102E, 0xFFFF5A5F, 0xFFFF6B74}, {0xFF1C6DD0, 0xFF4DABF7, 0xFF6CB6FF},
            {0xFF0B8A62, 0xFF38D9A9, 0xFF4CD7A8}, {0xFF7B2CBF, 0xFFB388EB, 0xFFC39BFF},
            {0xFFE8590C, 0xFFFFA94D, 0xFFFFA45C}};
    static final String[] ACCENT_NAMES = {"Red", "Blue", "Green", "Purple", "Orange"};
    static int PURPLE = 0xFFC8102E, PINK = 0xFFFF5A5F;
    static boolean dark;
    static int ACCENT = 0xFFC8102E, PAGE = 0xFFFFF6F5, CARD = 0xFFFFFFFF, INK = 0xFF2B1517, GREY = 0xFF9A8F92;

    static boolean wantDark(Context c) {
        int t = Store.theme(c);
        if (t == 1) return false;
        if (t == 2) return true;
        return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
    }

    static void init(Activity a) {
        dark = wantDark(a);
        int[] pal = ACCENTS[Math.min(Math.max(Store.accent(a), 0), ACCENTS.length - 1)];
        PURPLE = pal[0];
        PINK = pal[1];
        if (dark) {
            ACCENT = pal[2]; PAGE = 0xFF140C0D; CARD = 0xFF241618; INK = 0xFFF6EBEC; GREY = 0xFFB3A4A7;
        } else {
            ACCENT = pal[0]; PAGE = 0xFFFFF6F5; CARD = 0xFFFFFFFF; INK = 0xFF2B1517; GREY = 0xFF9A8F92;
        }
        bars(a, PAGE, !dark);
    }

    /** Red status bar with white icons, for the home screen. */
    static void redBar(Activity a) { bars(a, PURPLE, false); }

    private static void bars(Activity a, int color, boolean lightIcons) {
        try {
            Window w = a.getWindow();
            w.setStatusBarColor(color);
            w.setNavigationBarColor(PAGE);
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                int flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                int navLight = dark ? 0 : WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                w.getInsetsController().setSystemBarsAppearance(
                        (lightIcons ? WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS : 0) | navLight, flags);
            } else {
                int v = 0;
                if (lightIcons) v |= android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                if (!dark) v |= android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                w.getDecorView().setSystemUiVisibility(v);
            }
        } catch (Throwable ignored) { }
    }

    static AlertDialog.Builder dialog(Context c) {
        return new AlertDialog.Builder(c, dark ? android.R.style.Theme_DeviceDefault_Dialog_Alert
                : android.R.style.Theme_DeviceDefault_Light_Dialog_Alert);
    }

    static int dp(Context c, int v) { return (int) (v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable round(Context c, int radius, int... colors) {
        GradientDrawable d = new GradientDrawable();
        d.setOrientation(GradientDrawable.Orientation.TL_BR);
        if (colors.length == 1) d.setColor(colors[0]); else d.setColors(colors);
        d.setCornerRadius(dp(c, radius));
        return d;
    }

    /** Rounded only at the bottom, for the header. */
    static GradientDrawable roundBottom(Context c, int radius, int... colors) {
        GradientDrawable d = round(c, 0, colors);
        float r = dp(c, radius);
        d.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        return d;
    }

    static TextView text(Context c, String value, int size, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    static LinearLayout.LayoutParams wide(Context c, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(c, top);
        return p;
    }

    static TextView button(Context c, String value, Runnable click, int... colors) {
        TextView b = text(c, value, 16, Color.WHITE);
        b.setGravity(android.view.Gravity.CENTER);
        b.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 14));
        b.setBackground(round(c, 28, colors));
        b.setOnClickListener(v -> click.run());
        return b;
    }
}
