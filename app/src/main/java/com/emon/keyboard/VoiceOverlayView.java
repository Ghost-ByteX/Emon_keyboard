package com.emon.keyboard;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * In-keyboard overlay displayed while SpeechRecognizer is listening or reporting a voice error.
 * Shows live partial transcripts, clear Bengali status, real error reasons in small text,
 * and a tap-to-switch language badge (বাংলা / EN).
 */
public class VoiceOverlayView extends FrameLayout {

    public interface Listener {
        void onCancelRequested();
        void onRetryRequested();
        void onToggleLanguageRequested();
        void onOpenSettingsRequested();
    }

    private final Listener listener;
    private final View pulseRing;
    private final TextView micIcon;
    private final TextView tvStatus;
    private final TextView tvPartial;
    private final TextView tvErrorDetail;
    private final TextView btnLangBadge;
    private final TextView btnClose;
    private final LinearLayout errorActionsRow;
    private final TextView btnRetry;
    private final TextView btnOpenSettings;

    private AnimatorSet pulseAnimator;
    private KeyboardTheme activeTheme = KeyboardTheme.DARK_TEAL;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private int keyOpacityPercent = 100;
    private boolean hasPhotoBg = false;
    private boolean isErrorState = false;

    public VoiceOverlayView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setClickable(true);
        setFocusable(true);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER);
        card.setPadding(dp(12), dp(8), dp(12), dp(10));

        // Top row: language toggle badge (default বাংলা) on left, close X button on right
        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        btnLangBadge = new TextView(context);
        btnLangBadge.setTag("voice_lang_badge");
        btnLangBadge.setText(R.string.voice_lang_badge_bn);
        btnLangBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnLangBadge.setTypeface(Typeface.DEFAULT_BOLD);
        btnLangBadge.setGravity(Gravity.CENTER);
        btnLangBadge.setMinHeight(dp(48));
        btnLangBadge.setMinWidth(dp(48));
        btnLangBadge.setPadding(dp(12), dp(4), dp(12), dp(4));
        btnLangBadge.setContentDescription(context.getString(R.string.cd_voice_language));
        btnLangBadge.setOnClickListener(v -> {
            if (listener != null) {
                listener.onToggleLanguageRequested();
            }
        });
        topRow.addView(btnLangBadge, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(36)
        ));

        View spacer = new View(context);
        topRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        btnClose = new TextView(context);
        btnClose.setTag("voice_cancel_button");
        btnClose.setText("✕");
        btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        btnClose.setTypeface(Typeface.DEFAULT_BOLD);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setMinWidth(dp(48));
        btnClose.setMinHeight(dp(48));
        btnClose.setContentDescription(context.getString(R.string.cd_voice_cancel));
        btnClose.setOnClickListener(v -> {
            if (listener != null) {
                listener.onCancelRequested();
            }
        });
        topRow.addView(btnClose, new LinearLayout.LayoutParams(dp(44), dp(36)));
        card.addView(topRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Center pulsing microphone circle
        FrameLayout micStack = new FrameLayout(context);
        LinearLayout.LayoutParams micStackLp = new LinearLayout.LayoutParams(dp(76), dp(76));
        micStackLp.setMargins(0, dp(2), 0, dp(4));

        pulseRing = new View(context);
        FrameLayout.LayoutParams ringLp = new FrameLayout.LayoutParams(dp(72), dp(72), Gravity.CENTER);
        micStack.addView(pulseRing, ringLp);

        micIcon = new TextView(context);
        micIcon.setTag("voice_mic_circle");
        micIcon.setText("🎤");
        micIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        micIcon.setGravity(Gravity.CENTER);
        micIcon.setContentDescription(context.getString(R.string.cd_voice_mic));
        micIcon.setOnClickListener(v -> {
            if (listener != null) {
                if (isErrorState) {
                    listener.onRetryRequested();
                } else {
                    listener.onCancelRequested();
                }
            }
        });
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(56), dp(56), Gravity.CENTER);
        micStack.addView(micIcon, iconLp);
        card.addView(micStack, micStackLp);

        tvStatus = new TextView(context);
        tvStatus.setTag("voice_status_text");
        tvStatus.setText(R.string.voice_listening);
        tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvStatus.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatus.setGravity(Gravity.CENTER);
        card.addView(tvStatus, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        tvPartial = new TextView(context);
        tvPartial.setTag("voice_partial_text");
        tvPartial.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvPartial.setGravity(Gravity.CENTER);
        tvPartial.setMaxLines(2);
        tvPartial.setEllipsize(TextUtils.TruncateAt.END);
        tvPartial.setPadding(dp(8), dp(2), dp(8), dp(2));
        card.addView(tvPartial, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        tvErrorDetail = new TextView(context);
        tvErrorDetail.setTag("voice_error_detail_text");
        tvErrorDetail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvErrorDetail.setTypeface(Typeface.MONOSPACE);
        tvErrorDetail.setGravity(Gravity.CENTER);
        tvErrorDetail.setMaxLines(2);
        tvErrorDetail.setEllipsize(TextUtils.TruncateAt.END);
        tvErrorDetail.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvErrorDetail.setVisibility(GONE);
        card.addView(tvErrorDetail, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        errorActionsRow = new LinearLayout(context);
        errorActionsRow.setOrientation(LinearLayout.HORIZONTAL);
        errorActionsRow.setGravity(Gravity.CENTER);
        errorActionsRow.setVisibility(GONE);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actionsLp.setMargins(0, dp(6), 0, 0);

        btnRetry = new TextView(context);
        btnRetry.setTag("voice_retry_button");
        btnRetry.setText(R.string.voice_retry);
        btnRetry.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnRetry.setTypeface(Typeface.DEFAULT_BOLD);
        btnRetry.setGravity(Gravity.CENTER);
        btnRetry.setMinHeight(dp(40));
        btnRetry.setPadding(dp(16), dp(6), dp(16), dp(6));
        btnRetry.setOnClickListener(v -> {
            if (listener != null) {
                listener.onRetryRequested();
            }
        });
        errorActionsRow.addView(btnRetry);

        btnOpenSettings = new TextView(context);
        btnOpenSettings.setTag("voice_open_settings_button");
        btnOpenSettings.setText(R.string.voice_btn_open_app_settings);
        btnOpenSettings.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnOpenSettings.setTypeface(Typeface.DEFAULT_BOLD);
        btnOpenSettings.setGravity(Gravity.CENTER);
        btnOpenSettings.setMinHeight(dp(40));
        btnOpenSettings.setPadding(dp(12), dp(6), dp(12), dp(6));
        btnOpenSettings.setVisibility(GONE);
        LinearLayout.LayoutParams settingsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        settingsLp.setMargins(dp(8), 0, 0, 0);
        btnOpenSettings.setOnClickListener(v -> {
            if (listener != null) {
                listener.onOpenSettingsRequested();
            }
        });
        errorActionsRow.addView(btnOpenSettings, settingsLp);

        card.addView(errorActionsRow, actionsLp);

        addView(card, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        applyThemeStyle(activeTheme, cornerRadiusDp, keyOpacityPercent, hasPhotoBg);
    }

    public void applyThemeStyle(KeyboardTheme theme, int cornerRadiusDp, int keyOpacityPercent, boolean hasPhotoBg) {
        this.activeTheme = theme;
        this.cornerRadiusDp = cornerRadiusDp;
        this.keyOpacityPercent = keyOpacityPercent;
        this.hasPhotoBg = hasPhotoBg;

        int overlayBg = hasPhotoBg
                ? KeyboardTheme.applyOpacity(theme.bgColor, Math.max(70, keyOpacityPercent))
                : theme.bgColor;
        setBackgroundColor(overlayBg);

        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(KeyboardTheme.applyOpacity(theme.accentColor, 28));
        pulseRing.setBackground(ring);

        GradientDrawable micBg = new GradientDrawable();
        micBg.setShape(GradientDrawable.OVAL);
        micBg.setColor(isErrorState ? Color.parseColor("#FFDC2626") : theme.accentColor);
        micIcon.setBackground(micBg);

        tvStatus.setTextColor(theme.keyTextColor);
        tvPartial.setTextColor(theme.accentColor);
        tvErrorDetail.setTextColor(theme.keyHintColor);

        int radius = dp(Math.min(18, Math.max(cornerRadiusDp, 10)));
        btnLangBadge.setBackground(KeyboardTheme.createRoundedDrawable(
                theme.keySpecialColor, theme.keyBorderColor, dp(1), radius
        ));
        btnLangBadge.setTextColor(theme.keyTextColor);

        btnClose.setBackground(KeyboardTheme.createRoundedDrawable(
                theme.keySpecialColor, theme.keyBorderColor, dp(1), radius
        ));
        btnClose.setTextColor(theme.keyTextColor);

        btnRetry.setBackground(KeyboardTheme.createRoundedDrawable(
                theme.accentColor, theme.accentColor, dp(1), radius
        ));
        btnRetry.setTextColor(theme.accentTextColor);

        btnOpenSettings.setBackground(KeyboardTheme.createRoundedDrawable(
                theme.keySpecialColor, theme.accentColor, dp(1), radius
        ));
        btnOpenSettings.setTextColor(theme.keyTextColor);
    }

    public void setLanguageLabel(String langCode) {
        boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(langCode);
        btnLangBadge.setText(isBn
                ? getContext().getString(R.string.voice_lang_badge_bn)
                : getContext().getString(R.string.voice_lang_badge_en));
    }

    public void showListening(String langCode, String subtitleHint) {
        isErrorState = false;
        setLanguageLabel(langCode);
        tvStatus.setText(R.string.voice_listening);
        tvPartial.setText("");
        if (subtitleHint != null && !subtitleHint.isEmpty()) {
            tvErrorDetail.setText(subtitleHint);
            tvErrorDetail.setVisibility(VISIBLE);
        } else {
            tvErrorDetail.setText("");
            tvErrorDetail.setVisibility(GONE);
        }
        errorActionsRow.setVisibility(GONE);
        btnOpenSettings.setVisibility(GONE);
        applyThemeStyle(activeTheme, cornerRadiusDp, keyOpacityPercent, hasPhotoBg);
        startPulseAnimation();
    }

    public void showListening(String langCode) {
        showListening(langCode, null);
    }

    public void updatePartialText(String text) {
        if (!isErrorState && text != null) {
            tvPartial.setText(text);
        }
    }

    public void showError(String message) {
        showError(message, null, false);
    }

    public void showError(String message, String detailReason, boolean showSettingsButton) {
        isErrorState = true;
        stopPulseAnimation();
        tvStatus.setText(message != null && !message.isEmpty()
                ? message
                : getContext().getString(R.string.voice_error_retry));
        tvPartial.setText("");
        if (detailReason != null && !detailReason.trim().isEmpty()) {
            tvErrorDetail.setText(detailReason.trim());
            tvErrorDetail.setVisibility(VISIBLE);
        } else {
            tvErrorDetail.setText("");
            tvErrorDetail.setVisibility(GONE);
        }
        btnOpenSettings.setVisibility(showSettingsButton ? VISIBLE : GONE);
        errorActionsRow.setVisibility(VISIBLE);
        applyThemeStyle(activeTheme, cornerRadiusDp, keyOpacityPercent, hasPhotoBg);
    }

    public void startPulseAnimation() {
        stopPulseAnimation();
        pulseRing.setScaleX(0.85f);
        pulseRing.setScaleY(0.85f);
        pulseRing.setAlpha(0.9f);

        ObjectAnimator sx = ObjectAnimator.ofFloat(pulseRing, View.SCALE_X, 0.85f, 1.18f);
        ObjectAnimator sy = ObjectAnimator.ofFloat(pulseRing, View.SCALE_Y, 0.85f, 1.18f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(pulseRing, View.ALPHA, 0.9f, 0.15f);
        sx.setRepeatCount(ValueAnimator.INFINITE);
        sx.setRepeatMode(ValueAnimator.RESTART);
        sy.setRepeatCount(ValueAnimator.INFINITE);
        sy.setRepeatMode(ValueAnimator.RESTART);
        alpha.setRepeatCount(ValueAnimator.INFINITE);
        alpha.setRepeatMode(ValueAnimator.RESTART);

        pulseAnimator = new AnimatorSet();
        pulseAnimator.playTogether(sx, sy, alpha);
        pulseAnimator.setDuration(1050L);
        pulseAnimator.start();
    }

    public void stopPulseAnimation() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
        pulseRing.setScaleX(1f);
        pulseRing.setScaleY(1f);
        pulseRing.setAlpha(0.4f);
    }

    @Override
    protected void onDetachedFromWindow() {
        stopPulseAnimation();
        super.onDetachedFromWindow();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
