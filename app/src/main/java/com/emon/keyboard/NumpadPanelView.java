package com.emon.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.emon.keyboard.KeyboardLayouts.Mode;

/**
 * Portrait-first calculator-style numpad panel with large, tall thumb-friendly keys.
 * Layout:
 *   [১/1] [২/2] [৩/3] [⌫]
 *   [৪/4] [৫/5] [৬/6] [-]
 *   [৭/7] [৮/8] [৯/9] [+]
 *   [।/.] [০/0] [,]   [Enter]
 *   [ABC] [   Space   ] [?123]
 */
public class NumpadPanelView extends LinearLayout {

    private static final long LONG_PRESS_MS = 400L;

    public interface Listener {
        void onDigitPressed(String digit);
        void onSymbolPressed(String symbol);
        void onSpacePressed();
        void onEnterPressed();
        void onCloseRequested();
        void onOpenSymbols();
        void onAttachBackspace(TextView backspaceBtn);
        void onShowPopup(View anchor, String label);
        void onDismissPopup();
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable pendingLongPress;
    private boolean longPressTriggered = false;

    private final int colorBg;
    private final int colorKeyNormal;
    private final int colorKeyNormalPressed;
    private final int colorKeySpecial;
    private final int colorKeySpecialPressed;
    private final int colorKeyEnter;
    private final int colorKeyEnterPressed;
    private final int colorKeyText;
    private final int colorKeyHint;
    private final int colorAccent;

    private Mode currentMode = Mode.EN;
    private int heightPercent = KeyboardPrefs.DEFAULT_HEIGHT_PERCENT;
    private int keySizePercent = KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT;

    public NumpadPanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);

        colorBg = ContextCompat.getColor(context, R.color.kb_background);
        colorKeyNormal = ContextCompat.getColor(context, R.color.kb_key_normal);
        colorKeyNormalPressed = ContextCompat.getColor(context, R.color.kb_key_normal_pressed);
        colorKeySpecial = ContextCompat.getColor(context, R.color.kb_key_special);
        colorKeySpecialPressed = ContextCompat.getColor(context, R.color.kb_key_special_pressed);
        colorKeyEnter = ContextCompat.getColor(context, R.color.kb_key_enter);
        colorKeyEnterPressed = ContextCompat.getColor(context, R.color.kb_key_enter_pressed);
        colorKeyText = ContextCompat.getColor(context, R.color.kb_key_text);
        colorKeyHint = ContextCompat.getColor(context, R.color.kb_key_hint);
        colorAccent = ContextCompat.getColor(context, R.color.kb_chip_active);

        setBackgroundColor(colorBg);
        setPadding(dp(4), dp(4), dp(4), dp(4));
    }

    public void updateModeAndScale(Mode mode, int heightPercent, int keySizePercent) {
        this.currentMode = mode != null ? mode : Mode.EN;
        this.heightPercent = heightPercent;
        this.keySizePercent = keySizePercent;
        rebuild();
    }

    public void cancelPendingLongPress() {
        if (pendingLongPress != null) {
            handler.removeCallbacks(pendingLongPress);
            pendingLongPress = null;
        }
        longPressTriggered = false;
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelPendingLongPress();
        super.onDetachedFromWindow();
    }

    private void rebuild() {
        cancelPendingLongPress();
        removeAllViews();

        boolean useBn = KeyboardLayouts.usesBanglaDigits(currentMode);
        int rowHeightPx = scaledHeightPx(56);
        int bottomBarHeightPx = scaledHeightPx(42);
        float digitSp = scaledTextSp(22);
        float symbolSp = scaledTextSp(20);
        float hintSp = Math.max(8.5f, scaledTextSp(10));

        // Row 1: [1/১] [2/২] [3/৩] [⌫]
        LinearLayout row1 = createRow();
        row1.addView(createDigitKey('1', rowHeightPx, digitSp, hintSp));
        row1.addView(createDigitKey('2', rowHeightPx, digitSp, hintSp));
        row1.addView(createDigitKey('3', rowHeightPx, digitSp, hintSp));
        TextView backspaceBtn = createSimpleKey("⌫", rowHeightPx, symbolSp,
                colorKeySpecial, colorKeySpecialPressed, colorKeyText, 1f);
        backspaceBtn.setContentDescription(getContext().getString(R.string.cd_backspace));
        listener.onAttachBackspace(backspaceBtn);
        row1.addView(backspaceBtn);
        addView(row1);

        // Row 2: [4/৪] [5/৫] [6/৬] [-]
        LinearLayout row2 = createRow();
        row2.addView(createDigitKey('4', rowHeightPx, digitSp, hintSp));
        row2.addView(createDigitKey('5', rowHeightPx, digitSp, hintSp));
        row2.addView(createDigitKey('6', rowHeightPx, digitSp, hintSp));
        row2.addView(createSymbolActionKey("-", rowHeightPx, scaledTextSp(24),
                colorKeySpecial, colorKeySpecialPressed, colorKeyText));
        addView(row2);

        // Row 3: [7/৭] [8/৮] [9/৯] [+]
        LinearLayout row3 = createRow();
        row3.addView(createDigitKey('7', rowHeightPx, digitSp, hintSp));
        row3.addView(createDigitKey('8', rowHeightPx, digitSp, hintSp));
        row3.addView(createDigitKey('9', rowHeightPx, digitSp, hintSp));
        row3.addView(createSymbolActionKey("+", rowHeightPx, scaledTextSp(24),
                colorKeySpecial, colorKeySpecialPressed, colorKeyText));
        addView(row3);

        // Row 4: [।/.] [0/০] [,] [Enter]
        LinearLayout row4 = createRow();
        String primaryStop = useBn ? "।" : ".";
        String altStop = useBn ? "." : "।";
        row4.addView(createHintedSymbolKey(primaryStop, altStop, rowHeightPx, symbolSp, hintSp));
        row4.addView(createDigitKey('0', rowHeightPx, digitSp, hintSp));
        row4.addView(createSymbolActionKey(",", rowHeightPx, symbolSp,
                colorKeyNormal, colorKeyNormalPressed, colorKeyText));
        TextView enterBtn = createSimpleKey("↵", rowHeightPx, scaledTextSp(22),
                colorKeyEnter, colorKeyEnterPressed, Color.parseColor("#FF0B111A"), 1f);
        enterBtn.setContentDescription(getContext().getString(R.string.cd_enter));
        attachSimpleTouch(enterBtn, null, listener::onEnterPressed);
        row4.addView(enterBtn);
        addView(row4);

        // Compact bottom row: [ABC] [Space] [?123]
        LinearLayout bottomRow = createRow();
        TextView abcBtn = createSimpleKey("ABC", bottomBarHeightPx, scaledTextSp(14),
                colorKeySpecial, colorKeySpecialPressed, colorAccent, 1.25f);
        abcBtn.setContentDescription(getContext().getString(R.string.cd_numpad_abc));
        attachSimpleTouch(abcBtn, null, listener::onCloseRequested);
        bottomRow.addView(abcBtn);

        String spaceLabel = currentMode == Mode.EN ? "English"
                : (currentMode == Mode.BANGLA ? "বাংলা" : "Avro • বাংলা");
        TextView spaceBtn = createSimpleKey(spaceLabel, bottomBarHeightPx, scaledTextSp(13),
                colorKeyNormal, colorKeyNormalPressed, colorKeyHint, 1.75f);
        spaceBtn.setContentDescription(getContext().getString(R.string.cd_space));
        attachSimpleTouch(spaceBtn, null, listener::onSpacePressed);
        bottomRow.addView(spaceBtn);

        TextView symBtn = createSimpleKey("?123", bottomBarHeightPx, scaledTextSp(14),
                colorKeySpecial, colorKeySpecialPressed, colorKeyText, 1f);
        symBtn.setContentDescription(getContext().getString(R.string.cd_symbols));
        attachSimpleTouch(symBtn, null, listener::onOpenSymbols);
        bottomRow.addView(symBtn);

        addView(bottomRow);
    }

    private LinearLayout createRow() {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(3), 0, dp(3));
        row.setLayoutParams(lp);
        return row;
    }

    private View createDigitKey(char enDigit, int heightPx, float textSp, float hintSp) {
        String primary = KeyboardLayouts.getDigitForMode(enDigit, currentMode);
        String alt = KeyboardLayouts.getOppositeDigit(primary);
        return createHintedKey(primary, alt, heightPx, textSp, hintSp,
                colorKeyNormal, colorKeyNormalPressed, true);
    }

    private View createHintedSymbolKey(String primary, String alt, int heightPx, float textSp, float hintSp) {
        return createHintedKey(primary, alt, heightPx, textSp, hintSp,
                colorKeyNormal, colorKeyNormalPressed, false);
    }

    private View createHintedKey(String primary, String alt, int heightPx,
                                 float textSp, float hintSp,
                                 int normalColor, int pressedColor, boolean isDigit) {
        FrameLayout container = new FrameLayout(getContext());
        container.setBackground(createKeyDrawable(normalColor, pressedColor, dp(10)));
        container.setClickable(true);
        container.setFocusable(true);
        container.setContentDescription(primary + (alt != null ? ", " + alt : ""));
        LayoutParams lp = new LayoutParams(0, heightPx, 1f);
        lp.setMargins(dp(3), 0, dp(3), 0);
        container.setLayoutParams(lp);

        TextView tvPrimary = new TextView(getContext());
        tvPrimary.setText(primary);
        tvPrimary.setTextColor(colorKeyText);
        tvPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        tvPrimary.setTypeface(Typeface.DEFAULT_BOLD);
        tvPrimary.setGravity(Gravity.CENTER);
        container.addView(tvPrimary, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        if (alt != null && !alt.isEmpty()) {
            TextView tvHint = new TextView(getContext());
            tvHint.setText(alt);
            tvHint.setTextColor(colorKeyHint);
            tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, hintSp);
            tvHint.setTypeface(Typeface.DEFAULT_BOLD);
            tvHint.setPadding(0, dp(4), dp(8), 0);
            FrameLayout.LayoutParams hintLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.TOP | Gravity.END
            );
            container.addView(tvHint, hintLp);
        }

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    longPressTriggered = false;
                    animateKeyDown(v);
                    listener.onHapticFeedback(v);
                    listener.onShowPopup(v, primary);
                    if (alt != null && !alt.isEmpty()) {
                        cancelPendingLongPress();
                        pendingLongPress = () -> {
                            longPressTriggered = true;
                            listener.onHapticFeedback(v);
                            listener.onShowPopup(v, alt);
                        };
                        handler.postDelayed(pendingLongPress, LONG_PRESS_MS);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean firedLong = longPressTriggered;
                    cancelPendingLongPress();
                    animateKeyUp(v);
                    listener.onDismissPopup();
                    String toCommit = (firedLong && alt != null && !alt.isEmpty()) ? alt : primary;
                    if (isDigit || KeyboardLayouts.isDigitKey(toCommit)) {
                        listener.onDigitPressed(toCommit);
                    } else {
                        listener.onSymbolPressed(toCommit);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingLongPress();
                    animateKeyUp(v);
                    listener.onDismissPopup();
                    return true;
                default:
                    return false;
            }
        });

        return container;
    }

    private TextView createSymbolActionKey(String symbol, int heightPx, float textSp,
                                           int normalColor, int pressedColor, int textColor) {
        TextView btn = createSimpleKey(symbol, heightPx, textSp, normalColor, pressedColor, textColor, 1f);
        attachSimpleTouch(btn, symbol, () -> listener.onSymbolPressed(symbol));
        return btn;
    }

    private TextView createSimpleKey(String label, int heightPx, float textSp,
                                     int normalColor, int pressedColor, int textColor, float weight) {
        TextView btn = new TextView(getContext());
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        btn.setMinHeight(heightPx);
        btn.setMinimumHeight(heightPx);
        btn.setBackground(createKeyDrawable(normalColor, pressedColor, dp(10)));
        btn.setClickable(true);
        btn.setFocusable(true);
        LayoutParams lp = new LayoutParams(0, heightPx, weight);
        lp.setMargins(dp(3), 0, dp(3), 0);
        btn.setLayoutParams(lp);
        return btn;
    }

    private void attachSimpleTouch(TextView btn, String popupLabel, Runnable onTap) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    listener.onHapticFeedback(v);
                    if (popupLabel != null) {
                        listener.onShowPopup(v, popupLabel);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    if (popupLabel != null) {
                        listener.onDismissPopup();
                    }
                    onTap.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    if (popupLabel != null) {
                        listener.onDismissPopup();
                    }
                    return true;
                default:
                    return false;
            }
        });
    }

    private void animateKeyDown(View v) {
        v.setPressed(true);
        v.animate().cancel();
        v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(35).start();
    }

    private void animateKeyUp(View v) {
        v.setPressed(false);
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).setDuration(60).start();
    }

    private Drawable createKeyDrawable(int normalColor, int pressedColor, int radiusPx) {
        GradientDrawable normal = new GradientDrawable();
        normal.setShape(GradientDrawable.RECTANGLE);
        normal.setCornerRadius(radiusPx);
        normal.setColor(normalColor);
        normal.setStroke(dp(1), Color.parseColor("#22FFFFFF"));

        GradientDrawable pressed = new GradientDrawable();
        pressed.setShape(GradientDrawable.RECTANGLE);
        pressed.setCornerRadius(radiusPx);
        pressed.setColor(pressedColor);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{}, normal);

        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#332DD4BF")), states, pressed);
    }

    private int scaledHeightPx(int baseDp) {
        return Math.max(dp(36), Math.round(dp(baseDp) * (heightPercent / 100f)));
    }

    private float scaledTextSp(int baseSp) {
        return Math.max(10f, baseSp * (keySizePercent / 100f));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
