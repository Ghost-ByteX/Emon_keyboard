package com.emon.keyboard;

import android.content.Context;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * In-keyboard live continuous Voice Typing panel (Gboard-style, dark teal premium design).
 * Contains:
 * - Top bar: বাংলা | EN toggle, Bangla status text, ✕ close
 * - Live text preview above mic (gray italic for partial, white for final)
 * - Center: RMS-reactive VoiceWaveformView + big pulsing mic circle
 * - Contextual action pill: Retry button or Open Permission Settings button
 * - Bottom bar: ⌫ delete last word, ✓ done
 */
public class VoicePanelView extends LinearLayout {

    public interface Listener {
        void onMicCircleTapped();
        void onDoneTapped();
        void onCloseTapped();
        void onDeleteLastWordTapped();
        void onLanguageSelected(String langCode);
        void onRetryTapped();
        void onOpenPermissionSettingsTapped();
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private KeyboardTheme theme = KeyboardTheme.getById(KeyboardTheme.ID_DARK_TEAL);
    private String activeLang = KeyboardPrefs.VOICE_LANG_BN;

    private TextView btnLangBn;
    private TextView btnLangEn;
    private TextView tvStatus;
    private TextView btnClose;
    private TextView tvPreview;
    private VoiceWaveformView waveformView;
    private FrameLayout micCircleBtn;
    private ImageView ivMicCircleIcon;
    private TextView btnActionPill;
    private TextView btnDeleteWord;
    private TextView btnDone;

    private int actionMode = 0; // 0 = none, 1 = retry, 2 = permission settings

    public VoicePanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setTag("voice_panel_root");
        setPadding(dp(12), dp(8), dp(12), dp(8));
        buildUi();
        applyThemeStyle(theme, 12, false, 100, false);
    }

    private void buildUi() {
        Context ctx = getContext();

        // ---- Top bar: [বাংলা | EN]  [Status]  [✕] ----
        LinearLayout topBar = new LinearLayout(ctx);
        topBar.setOrientation(HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout langToggle = new LinearLayout(ctx);
        langToggle.setTag("voice_lang_toggle");
        langToggle.setOrientation(HORIZONTAL);
        langToggle.setPadding(dp(2), dp(2), dp(2), dp(2));
        langToggle.setBackground(roundedRect(Color.parseColor("#FF16222B"), Color.parseColor("#332DD4BF"), dp(18)));

        btnLangBn = createLangChip(ctx, getStringSafe(R.string.voice_lang_bn_label), "voice_lang_bn_btn", KeyboardPrefs.VOICE_LANG_BN);
        btnLangEn = createLangChip(ctx, getStringSafe(R.string.voice_lang_en_label), "voice_lang_en_btn", KeyboardPrefs.VOICE_LANG_EN);
        langToggle.addView(btnLangBn, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        langToggle.addView(btnLangEn, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        topBar.addView(langToggle, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        tvStatus = new TextView(ctx);
        tvStatus.setTag("voice_status_text");
        tvStatus.setText(R.string.voice_status_listening);
        tvStatus.setTextColor(Color.parseColor("#FF5EEAD4"));
        tvStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatus.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatus.setGravity(Gravity.CENTER);
        tvStatus.setSingleLine(true);
        tvStatus.setPadding(dp(8), 0, dp(8), 0);
        topBar.addView(tvStatus, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnClose = createIconTextButton(ctx, getStringSafe(R.string.voice_btn_close),
                "voice_close_button", getStringSafe(R.string.cd_voice_panel_close), 18);
        btnClose.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHapticFeedback(v);
                listener.onCloseTapped();
            }
        });
        topBar.addView(btnClose, new LayoutParams(dp(48), dp(48)));
        addView(topBar, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- Live text preview above mic (partial = gray italic, final = white normal) ----
        tvPreview = new TextView(ctx);
        tvPreview.setTag("voice_preview_text");
        tvPreview.setText(R.string.voice_preview_placeholder);
        tvPreview.setTextColor(Color.parseColor("#FF94A3B8"));
        tvPreview.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
        tvPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvPreview.setGravity(Gravity.CENTER);
        tvPreview.setMaxLines(2);
        tvPreview.setEllipsize(android.text.TextUtils.TruncateAt.START);
        tvPreview.setPadding(dp(12), dp(2), dp(12), dp(2));
        addView(tvPreview, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // ---- Center waveform + big pulsing mic circle ----
        FrameLayout centerFrame = new FrameLayout(ctx);
        waveformView = new VoiceWaveformView(ctx);
        waveformView.setTag("voice_waveform_view");
        centerFrame.addView(waveformView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        micCircleBtn = new FrameLayout(ctx);
        micCircleBtn.setTag("voice_mic_circle_button");
        micCircleBtn.setClickable(true);
        micCircleBtn.setFocusable(true);
        micCircleBtn.setContentDescription(getStringSafe(R.string.cd_voice_panel_mic_toggle));
        micCircleBtn.setElevation(dp(4));
        micCircleBtn.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHapticFeedback(v);
                listener.onMicCircleTapped();
            }
        });

        ivMicCircleIcon = new ImageView(ctx);
        ivMicCircleIcon.setImageResource(R.drawable.ic_outline_mic);
        ivMicCircleIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ivMicCircleIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        micCircleBtn.addView(ivMicCircleIcon, new FrameLayout.LayoutParams(
                dp(34), dp(34), Gravity.CENTER));

        centerFrame.addView(micCircleBtn, new FrameLayout.LayoutParams(
                dp(76), dp(76), Gravity.CENTER));
        addView(centerFrame, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // ---- Bottom bar: [⌫]  [optional retry/permission pill]  [✓] ----
        LinearLayout bottomBar = new LinearLayout(ctx);
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);

        btnDeleteWord = createIconTextButton(ctx, getStringSafe(R.string.voice_btn_delete_word),
                "voice_backspace_button", getStringSafe(R.string.cd_voice_panel_delete_word), 20);
        btnDeleteWord.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHapticFeedback(v);
                listener.onDeleteLastWordTapped();
            }
        });
        bottomBar.addView(btnDeleteWord, new LayoutParams(dp(52), dp(48)));

        FrameLayout middleSlot = new FrameLayout(ctx);
        btnActionPill = new TextView(ctx);
        btnActionPill.setTag("voice_action_pill");
        btnActionPill.setTextColor(Color.WHITE);
        btnActionPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnActionPill.setTypeface(Typeface.DEFAULT_BOLD);
        btnActionPill.setGravity(Gravity.CENTER);
        btnActionPill.setMinHeight(dp(48));
        btnActionPill.setPadding(dp(18), dp(6), dp(18), dp(6));
        btnActionPill.setVisibility(View.GONE);
        btnActionPill.setClickable(true);
        btnActionPill.setFocusable(true);
        btnActionPill.setOnClickListener(v -> {
            if (listener == null) {
                return;
            }
            listener.onHapticFeedback(v);
            if (actionMode == 1) {
                listener.onRetryTapped();
            } else if (actionMode == 2) {
                listener.onOpenPermissionSettingsTapped();
            }
        });
        middleSlot.addView(btnActionPill, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48), Gravity.CENTER));
        bottomBar.addView(middleSlot, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnDone = new TextView(ctx);
        btnDone.setTag("voice_done_button");
        btnDone.setText(R.string.voice_btn_done);
        btnDone.setTextColor(Color.WHITE);
        btnDone.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        btnDone.setTypeface(Typeface.DEFAULT_BOLD);
        btnDone.setGravity(Gravity.CENTER);
        btnDone.setMinWidth(dp(52));
        btnDone.setMinHeight(dp(48));
        btnDone.setClickable(true);
        btnDone.setFocusable(true);
        btnDone.setContentDescription(getStringSafe(R.string.cd_voice_panel_done));
        btnDone.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHapticFeedback(v);
                listener.onDoneTapped();
            }
        });
        bottomBar.addView(btnDone, new LayoutParams(dp(56), dp(48)));
        addView(bottomBar, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private TextView createLangChip(Context ctx, String label, String tag, String langCode) {
        TextView tv = new TextView(ctx);
        tv.setTag(tag);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setMinimumWidth(dp(48));
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setContentDescription(label);
        tv.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHapticFeedback(v);
                listener.onLanguageSelected(langCode);
            }
        });
        return tv;
    }

    private TextView createIconTextButton(Context ctx, String symbol, String tag, String cd, float textSp) {
        TextView tv = new TextView(ctx);
        tv.setTag(tag);
        tv.setText(symbol);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setMinWidth(dp(48));
        tv.setMinHeight(dp(48));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setContentDescription(cd);
        return tv;
    }

    public void applyThemeStyle(KeyboardTheme activeTheme, int cornerRadiusDp, boolean borderEnabled,
                                int keyOpacityPercent, boolean hasPhotoBg) {
        this.theme = activeTheme != null ? activeTheme : KeyboardTheme.getById(KeyboardTheme.ID_DARK_TEAL);
        int bgBase = Color.parseColor("#FF0B141A");
        setBackground(roundedRect(hasPhotoBg ? KeyboardTheme.applyOpacity(bgBase, 88) : bgBase,
                Color.TRANSPARENT, 0));

        int accent = Color.parseColor("#FF14B8A6");
        int accentBright = Color.parseColor("#FF2DD4BF");
        if (waveformView != null) {
            waveformView.setColors(accent, accentBright);
        }
        if (micCircleBtn != null) {
            GradientDrawable micBg = new GradientDrawable();
            micBg.setShape(GradientDrawable.OVAL);
            micBg.setColor(waveformView != null && waveformView.isListening()
                    ? accent : Color.parseColor("#FF1E293B"));
            micBg.setStroke(dp(2), accentBright);
            micCircleBtn.setBackground(micBg);
        }
        if (btnDone != null) {
            btnDone.setBackground(roundedRect(accent, Color.TRANSPARENT, dp(24)));
        }
        if (btnClose != null) {
            btnClose.setTextColor(Color.parseColor("#FFCBD5E1"));
            btnClose.setBackground(roundedRect(Color.parseColor("#22FFFFFF"), Color.TRANSPARENT, dp(24)));
        }
        if (btnDeleteWord != null) {
            btnDeleteWord.setTextColor(Color.parseColor("#FFCBD5E1"));
            btnDeleteWord.setBackground(roundedRect(Color.parseColor("#22FFFFFF"), Color.TRANSPARENT, dp(24)));
        }
        if (btnActionPill != null) {
            btnActionPill.setBackground(roundedRect(accent, accentBright, dp(24)));
        }
        setActiveLanguage(activeLang);
    }

    public void setActiveLanguage(String langCode) {
        this.activeLang = KeyboardPrefs.VOICE_LANG_EN.equals(langCode)
                ? KeyboardPrefs.VOICE_LANG_EN
                : KeyboardPrefs.VOICE_LANG_BN;
        boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(this.activeLang);
        int activeBg = Color.parseColor("#FF14B8A6");
        if (btnLangBn != null) {
            btnLangBn.setBackground(isBn ? roundedRect(activeBg, Color.TRANSPARENT, dp(16)) : null);
            btnLangBn.setTextColor(isBn ? Color.WHITE : Color.parseColor("#FF94A3B8"));
        }
        if (btnLangEn != null) {
            btnLangEn.setBackground(!isBn ? roundedRect(activeBg, Color.TRANSPARENT, dp(16)) : null);
            btnLangEn.setTextColor(!isBn ? Color.WHITE : Color.parseColor("#FF94A3B8"));
        }
    }

    public void setListeningState(boolean listening) {
        if (waveformView != null) {
            waveformView.setListening(listening);
        }
        if (micCircleBtn != null) {
            GradientDrawable micBg = new GradientDrawable();
            micBg.setShape(GradientDrawable.OVAL);
            micBg.setColor(listening ? Color.parseColor("#FF14B8A6") : Color.parseColor("#FF1E293B"));
            micBg.setStroke(dp(2), listening ? Color.parseColor("#FF5EEAD4") : Color.parseColor("#FF64748B"));
            micCircleBtn.setBackground(micBg);
        }
        if (listening) {
            clearActionPill();
            setStatusText(getStringSafe(R.string.voice_status_listening), Color.parseColor("#FF5EEAD4"));
        }
    }

    public void setSlowPulse(boolean slow) {
        if (waveformView != null) {
            waveformView.setSlowPulse(slow);
        }
    }

    public void updateRms(float rmsDb) {
        if (waveformView != null) {
            waveformView.onRmsChanged(rmsDb);
        }
    }

    public void setStatusText(String status, int color) {
        if (tvStatus != null) {
            tvStatus.setText(status);
            tvStatus.setTextColor(color);
        }
    }

    public void showStoppedState() {
        setListeningState(false);
        clearActionPill();
        setStatusText(getStringSafe(R.string.voice_status_stopped), Color.parseColor("#FF94A3B8"));
    }

    public void showRetryError(String message) {
        setListeningState(false);
        setStatusText(message, Color.parseColor("#FFFBBF24"));
        if (btnActionPill != null) {
            actionMode = 1;
            btnActionPill.setTag("voice_retry_button");
            btnActionPill.setText(R.string.voice_btn_retry);
            btnActionPill.setVisibility(View.VISIBLE);
        }
    }

    public void showPermissionDeniedState() {
        setListeningState(false);
        setStatusText(getStringSafe(R.string.voice_status_permission_needed), Color.parseColor("#FFF87171"));
        if (btnActionPill != null) {
            actionMode = 2;
            btnActionPill.setTag("voice_permission_button");
            btnActionPill.setText(R.string.voice_btn_open_permission);
            btnActionPill.setVisibility(View.VISIBLE);
        }
    }

    public void clearActionPill() {
        actionMode = 0;
        if (btnActionPill != null) {
            btnActionPill.setVisibility(View.GONE);
        }
    }

    /** Gray italic for partial live words. */
    public void setPartialPreview(String partial) {
        if (tvPreview == null) {
            return;
        }
        String text = (partial == null || partial.trim().isEmpty())
                ? getStringSafe(R.string.voice_preview_placeholder)
                : partial.trim();
        tvPreview.setText(text);
        tvPreview.setTextColor(Color.parseColor("#FF94A3B8"));
        tvPreview.setTypeface(Typeface.DEFAULT, Typeface.ITALIC);
    }

    /** Crisp white normal text for finalized committed sentence. */
    public void setFinalPreview(String finalText) {
        if (tvPreview == null) {
            return;
        }
        if (finalText == null || finalText.trim().isEmpty()) {
            setPartialPreview("");
            return;
        }
        tvPreview.setText(finalText.trim());
        tvPreview.setTextColor(Color.WHITE);
        tvPreview.setTypeface(Typeface.DEFAULT, Typeface.NORMAL);
    }

    public TextView getPreviewTextView() {
        return tvPreview;
    }

    public TextView getStatusTextView() {
        return tvStatus;
    }

    public VoiceWaveformView getWaveformView() {
        return waveformView;
    }

    private GradientDrawable roundedRect(int fill, int stroke, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radiusPx);
        d.setColor(fill);
        if (stroke != Color.TRANSPARENT) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private String getStringSafe(int resId) {
        return getContext().getString(resId);
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }
}
