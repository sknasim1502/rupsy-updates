package com.myapp.autoreply;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Opening animation: typing dots, then the logo pops in, then the name. About 2 seconds. */
public class SplashActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean gone;

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xFFC8102E);
        getWindow().setNavigationBarColor(0xFFB00E28);

        FrameLayout root = new FrameLayout(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFFF5A5F, 0xFFB00E28});
        root.setBackground(bg);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));

        FrameLayout stage = new FrameLayout(this);
        col.addView(stage, new LinearLayout.LayoutParams(dp(150), dp(150)));

        // 1) three typing dots
        LinearLayout dots = new LinearLayout(this);
        dots.setGravity(Gravity.CENTER);
        View[] d = new View[3];
        for (int i = 0; i < 3; i++) {
            d[i] = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(Color.WHITE);
            d[i].setBackground(g);
            d[i].setAlpha(0f);
            d[i].setScaleX(0.3f);
            d[i].setScaleY(0.3f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(16), dp(16));
            lp.setMargins(dp(6), 0, dp(6), 0);
            dots.addView(d[i], lp);
        }
        stage.addView(dots, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));

        // 2) the logo
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAlpha(0f);
        logo.setScaleX(0.2f);
        logo.setScaleY(0.2f);
        stage.addView(logo, new FrameLayout.LayoutParams(-1, -1));

        // 3) name and slogan
        TextView name = new TextView(this);
        name.setText("Rupsy");
        name.setTextColor(Color.WHITE);
        name.setTextSize(34);
        name.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        name.setAlpha(0f);
        name.setTranslationY(dp(14));
        col.addView(name, new LinearLayout.LayoutParams(-2, -2));
        TextView slogan = new TextView(this);
        slogan.setText("Always There to Reply");
        slogan.setTextColor(0xFFFFE3E3);
        slogan.setTextSize(15);
        slogan.setAlpha(0f);
        slogan.setTranslationY(dp(14));
        col.addView(slogan, new LinearLayout.LayoutParams(-2, -2));

        setContentView(root);
        root.setOnClickListener(v -> go());

        for (int i = 0; i < 3; i++) {
            d[i].animate().alpha(1f).scaleX(1f).scaleY(1f).setStartDelay(150 + i * 200L)
                    .setDuration(260).setInterpolator(new OvershootInterpolator()).start();
        }
        handler.postDelayed(() -> {
            dots.animate().alpha(0f).setDuration(180).start();
            logo.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(520)
                    .setInterpolator(new OvershootInterpolator(2.2f)).start();
        }, 950);
        handler.postDelayed(() -> {
            name.animate().alpha(1f).translationY(0).setDuration(380).start();
            slogan.animate().alpha(1f).translationY(0).setStartDelay(150).setDuration(380).start();
        }, 1450);
        handler.postDelayed(this::go, 2500);
    }

    private void go() {
        if (gone) return;
        gone = true;
        startActivity(new Intent(this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
