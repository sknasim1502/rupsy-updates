package com.myapp.autoreply;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** A ring of small lights around the ON button. A bright light runs around and the whole ring stays lit. */
final class LedRing extends View {
    private static final int N = 72;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress;      // 0 = dark, 1 = whole ring lit
    private boolean running;
    private int color = 0xFFFF5A5F;
    private int dim = 0x33888888;
    private ValueAnimator anim;

    LedRing(Context c) {
        super(c);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    void setColors(int lit, int off) { color = lit; dim = off; invalidate(); }

    void setOn(boolean on, boolean animate) {
        if (anim != null) anim.cancel();
        if (!animate) { progress = on ? 1f : 0f; running = false; invalidate(); return; }
        anim = ValueAnimator.ofFloat(progress, on ? 1f : 0f);
        anim.setDuration(on ? 1200 : 450);
        anim.setInterpolator(new DecelerateInterpolator(1.4f));
        running = true;
        anim.addUpdateListener(a -> { progress = (float) a.getAnimatedValue(); invalidate(); });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) { running = false; invalidate(); }
        });
        anim.start();
    }

    @Override protected void onDetachedFromWindow() {
        if (anim != null) anim.cancel();
        super.onDetachedFromWindow();
    }

    @Override protected void onDraw(Canvas cv) {
        float d = getResources().getDisplayMetrics().density;
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        float outer = Math.min(cx, cy) - 6 * d, len = 13 * d;
        int headIndex = (int) (progress * N);
        for (int i = 0; i < N; i++) {
            double a = Math.toRadians(-90 + 360.0 * i / N);
            float x1 = cx + (float) Math.cos(a) * (outer - len), y1 = cy + (float) Math.sin(a) * (outer - len);
            float x2 = cx + (float) Math.cos(a) * outer, y2 = cy + (float) Math.sin(a) * outer;
            boolean lit = i < headIndex;
            if (lit) {
                // soft glow under each lit light
                paint.setStrokeWidth(8 * d);
                paint.setColor((color & 0x00FFFFFF) | 0x2E000000);
                cv.drawLine(x1, y1, x2, y2, paint);
            }
            paint.setStrokeWidth(4 * d);
            int c = lit ? color : dim;
            if (running && lit) {
                // the running light is white hot and fades into the colour behind it
                int behind = headIndex - 1 - i;
                if (behind < 6) c = mix(0xFFFFFFFF, color, behind / 6f);
            }
            paint.setColor(c);
            cv.drawLine(x1, y1, x2, y2, paint);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }
}
