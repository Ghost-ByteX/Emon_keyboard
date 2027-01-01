package com.emon.keyboard;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/**
 * Custom animated sound-wave & pulsing halo View for the live Voice Typing panel.
 * Responds dynamically to SpeechRecognizer.onRmsChanged() and slows its pulse after silence.
 */
public class VoiceWaveformView extends View {

    private static final int BAR_COUNT_PER_SIDE = 7;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outerRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF barRect = new RectF();

    private final float[] currentLevels = new float[BAR_COUNT_PER_SIDE];
    private final float[] barSeeds = {0.55f, 0.85f, 0.70f, 1.00f, 0.75f, 0.60f, 0.45f};

    private boolean listening = false;
    private boolean slowPulse = false;
    private float targetRms = 0f; // normalized 0..1
    private float smoothRms = 0f;
    private long animStartMs = SystemClock.uptimeMillis();
    private int accentColor = Color.parseColor("#FF14B8A6");
    private int accentBrightColor = Color.parseColor("#FF2DD4BF");

    public VoiceWaveformView(Context context) {
        super(context);
        ringPaint.setStyle(Paint.Style.FILL);
        outerRingPaint.setStyle(Paint.Style.STROKE);
        outerRingPaint.setStrokeWidth(dp(2f));
        barPaint.setStyle(Paint.Style.FILL);
    }

    public void setColors(int accent, int accentBright) {
        this.accentColor = accent;
        this.accentBrightColor = accentBright;
        invalidate();
    }

    public void setListening(boolean isListening) {
        if (this.listening != isListening) {
            this.listening = isListening;
            this.animStartMs = SystemClock.uptimeMillis();
            if (!isListening) {
                this.targetRms = 0f;
                this.slowPulse = false;
            }
            invalidate();
        }
    }

    public void setSlowPulse(boolean slow) {
        if (this.slowPulse != slow) {
            this.slowPulse = slow;
            invalidate();
        }
    }

    public boolean isListening() {
        return listening;
    }

    public boolean isSlowPulse() {
        return slowPulse;
    }

    /**
     * Converts Android SpeechRecognizer RMS dB (-2f .. 10f typical range) into normalized level 0..1.
     */
    public void onRmsChanged(float rmsDb) {
        float clamped = Math.max(-2f, Math.min(10f, rmsDb));
        this.targetRms = (clamped + 2f) / 12f;
        if (this.targetRms > 0.25f) {
            this.slowPulse = false;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0f || h <= 0f) {
            return;
        }

        float cx = w / 2f;
        float cy = h / 2f;
        float micRadius = dp(38f);
        long elapsed = SystemClock.uptimeMillis() - animStartMs;

        // Smooth RMS tracking
        float lerpRate = targetRms > smoothRms ? 0.35f : 0.14f;
        smoothRms += (targetRms - smoothRms) * lerpRate;
        targetRms *= 0.90f;

        if (listening) {
            float periodMs = slowPulse ? 2400f : 1250f;
            float phase = (elapsed % periodMs) / periodMs;
            float phase2 = ((elapsed + (long) (periodMs * 0.5f)) % periodMs) / periodMs;

            float voiceBoost = dp(18f) * smoothRms;

            // Inner glowing pulse circle
            float r1 = micRadius + dp(4f) + dp(18f) * phase + voiceBoost * 0.65f;
            int alpha1 = Math.max(0, Math.round((1f - phase) * (slowPulse ? 55f : 105f)));
            ringPaint.setColor(withAlpha(accentBrightColor, alpha1));
            canvas.drawCircle(cx, cy, r1, ringPaint);

            // Second staggered ring
            float r2 = micRadius + dp(2f) + dp(26f) * phase2 + voiceBoost * 0.45f;
            int alpha2 = Math.max(0, Math.round((1f - phase2) * (slowPulse ? 40f : 75f)));
            outerRingPaint.setColor(withAlpha(accentColor, alpha2));
            canvas.drawCircle(cx, cy, r2, outerRingPaint);

            // Sound wave bars on left & right of mic circle
            float barW = dp(3.5f);
            float barGap = dp(5.5f);
            float maxBarHalfH = Math.min(h * 0.38f, dp(34f));
            float minBarHalfH = dp(4f);
            float startOffset = micRadius + dp(20f);

            for (int i = 0; i < BAR_COUNT_PER_SIDE; i++) {
                float wave = (float) Math.abs(Math.sin(elapsed * (slowPulse ? 0.0028f : 0.0065f) + i * 0.72f));
                float idleAmp = slowPulse ? 0.14f : 0.24f;
                float targetLevel = Math.min(1f, (idleAmp + smoothRms * 0.95f) * barSeeds[i] * (0.45f + 0.55f * wave));
                currentLevels[i] += (targetLevel - currentLevels[i]) * 0.28f;

                float halfH = minBarHalfH + (maxBarHalfH - minBarHalfH) * currentLevels[i];
                float dist = startOffset + i * (barW + barGap);
                int barAlpha = Math.round(115 + 140 * currentLevels[i]);
                barPaint.setColor(withAlpha(accentBrightColor, Math.min(255, barAlpha)));

                // Right bar
                if (cx + dist + barW <= w - dp(4f)) {
                    barRect.set(cx + dist, cy - halfH, cx + dist + barW, cy + halfH);
                    canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
                }
                // Left bar (mirrored)
                if (cx - dist - barW >= dp(4f)) {
                    barRect.set(cx - dist - barW, cy - halfH, cx - dist, cy + halfH);
                    canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
                }
            }

            postInvalidateOnAnimation();
        } else {
            // Idle subtle static ring + tiny resting bars
            ringPaint.setColor(withAlpha(accentColor, 28));
            canvas.drawCircle(cx, cy, micRadius + dp(6f), ringPaint);

            float barW = dp(3.5f);
            float barGap = dp(5.5f);
            float startOffset = micRadius + dp(20f);
            float halfH = dp(3.5f);
            barPaint.setColor(withAlpha(Color.parseColor("#FF64748B"), 110));
            for (int i = 0; i < BAR_COUNT_PER_SIDE; i++) {
                float dist = startOffset + i * (barW + barGap);
                if (cx + dist + barW <= w - dp(4f)) {
                    barRect.set(cx + dist, cy - halfH, cx + dist + barW, cy + halfH);
                    canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
                }
                if (cx - dist - barW >= dp(4f)) {
                    barRect.set(cx - dist - barW, cy - halfH, cx - dist, cy + halfH);
                    canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint);
                }
            }
        }
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)), Color.red(color), Color.green(color), Color.blue(color));
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }
}
