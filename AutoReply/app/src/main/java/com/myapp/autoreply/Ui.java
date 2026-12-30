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

/** Shared visual system for Rupsy. Theme and accent are resolved from saved preferences. */
final class Ui {
    static final int GREEN = 0xFF12B886, ROSE = 0xFF8E44AD, GOLD = 0xFFF59F00, NEUTRAL = 0xFF7A6E71;
    // Index 0 is retained for users who selected the legacy red accent. New installs default to Azure (index 1).
    static final int[][] ACCENTS = {
            {0xFFC8102E, 0xFFFF5A5F, 0xFFFF6B74},
            {0xFF087BCB, 0xFF02A0F9, 0xFF69C5FF},
            {0xFF0B8A62, 0xFF38D9A9, 0xFF4CD7A8},
            {0xFF7B2CBF, 0xFFB388EB, 0xFFC39BFF},
            {0xFFE8590C, 0xFFFFA94D, 0xFFFFA45C}
    };
    static final String[] ACCENT_NAMES = {"Legacy Red", "Azure Blue", "Green", "Purple", "Orange"};
    static int PURPLE = 0xFF087BCB, PINK = 0xFF02A0F9;
    static boolean dark;
    static int ACCENT = 0xFF087BCB, PAGE = 0xFFF3F8FC, CARD = 0xFFFFFFFF, INK = 0xFF102331, GREY = 0xFF718391;
    // Shared semantic surfaces and layout tokens. Screens should use these instead of local colors.
    static int SURFACE_ALT = 0xFFE8F2F8, BORDER = 0xFFD6E3EC, SUCCESS = 0xFF16845B;
    static int WARNING = 0xFFB86B00, DANGER = 0xFFCC3D55;
    static final int SPACE_XS = 4, SPACE_SM = 8, SPACE_MD = 12, SPACE_LG = 16, SPACE_XL = 24;
    static final int RADIUS_CARD = 20, RADIUS_CONTROL = 14, MIN_TOUCH = 48;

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
            ACCENT = pal[2];
            PAGE = 0xFF08131D;
            CARD = 0xFF122331;
            INK = 0xFFEAF4FA;
            GREY = 0xFFA4B6C4;
            SURFACE_ALT = 0xFF1A3040;
            BORDER = 0xFF294456;
            SUCCESS = 0xFF45C99A;
            WARNING = 0xFFFFC078;
            DANGER = 0xFFFF7185;
        } else {
            ACCENT = pal[0];
            PAGE = 0xFFF2F8FC;
            CARD = 0xFFFFFFFF;
            INK = 0xFF102331;
            GREY = 0xFF718391;
            SURFACE_ALT = 0xFFE8F2F8;
            BORDER = 0xFFD6E3EC;
            SUCCESS = 0xFF16845B;
            WARNING = 0xFFB86B00;
            DANGER = 0xFFCC3D55;
        }
        bars(a, PAGE, !dark);
    }

    static void redBar(Activity a) { bars(a, PURPLE, false); }

    static LinearLayout panel(Context c, int radius) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = dp(c, 16);
        box.setPadding(p, p, p, p);
        box.setBackground(round(c, radius, CARD));
        box.setElevation(dp(c, 1));
        return box;
    }

    static TextView label(Context c, String value) {
        TextView t = text(c, value, 12, GREY);
        t.setLetterSpacing(0.08f);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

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
