package com.emon.keyboard;

import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.emon.keyboard.KeyboardLayouts.Mode;

import java.util.ArrayList;
import java.util.List;

/**
 * EMON KEYBOARD System IME Service.
 * Features:
 * - EN (QWERTY + auto-cap), বাংলা (Fixed Bengali), and Avro (Real-time Phonetic)
 * - Real-time 3-slot Suggestion Bar with bold center best-match and next-word prediction
 * - Gboard-like key popup preview, key press scale/color animation, and toggleable haptic feedback
 * - Long-press fast backspace with word-by-word deletion after 1 second
 * - Double-tap space for ". " and spacebar left/right swipe for cursor movement
 */
public class MyKeyboardService extends InputMethodService {

    private static final long BACKSPACE_INITIAL_DELAY_MS = 350L;
    private static final long BACKSPACE_CHAR_INTERVAL_MS = 55L;
    private static final long BACKSPACE_WORD_THRESHOLD_MS = 1000L;
    private static final long BACKSPACE_WORD_INTERVAL_MS = 130L;
    private static final long DOUBLE_TAP_SPACE_MS = 380L;

    private Mode currentMode = Mode.EN;
    private boolean isShifted = false;
    private boolean isCapsLocked = false;
    private boolean isSymbolsPanel = false;
    private boolean isEmojiPanel = false;
    private boolean hapticEnabled = true;

    private long lastShiftClickTimeMs = 0L;
    private long lastSpaceTapTimeMs = 0L;

    private final StringBuilder avroComposingBuffer = new StringBuilder();
    private boolean hasActiveComposing = false;

    private final Handler repeatHandler = new Handler(Looper.getMainLooper());
    private boolean isBackspaceRepeating = false;
    private long backspaceDownTimeMs = 0L;

    private LinearLayout rootContainer;
    private LinearLayout keysContainer;
    private LinearLayout emojiContainer;

    private TextView chipEn;
    private TextView chipBangla;
    private TextView chipAvro;
    private TextView avroPreviewChip;
    private TextView btnSymbolsToggle;

    private final TextView[] suggestionViews = new TextView[3];
    private final String[] currentSuggestions = new String[]{"", "", ""};

    private final List<KeySlot> activeLetterSlots = new ArrayList<>();
    private TextView activeShiftBtn;

    private PopupWindow keyPopupWindow;
    private TextView keyPopupText;
    private final int[] popupAnchorLoc = new int[2];
    private final int[] rootLoc = new int[2];

    private int colorBg;
    private int colorStripBg;
    private int colorKeyNormal;
    private int colorKeyNormalPressed;
    private int colorKeySpecial;
    private int colorKeySpecialPressed;
    private int colorKeyEnter;
    private int colorKeyEnterPressed;
    private int colorKeyText;
    private int colorKeyHint;
    private int colorChipActive;
    private int colorChipInactive;

    private final SharedPreferences.OnSharedPreferenceChangeListener prefsListener =
            (prefs, key) -> {
                if (KeyboardPrefs.KEY_HAPTIC_ENABLED.equals(key)) {
                    hapticEnabled = prefs.getBoolean(KeyboardPrefs.KEY_HAPTIC_ENABLED, true);
                }
            };

    private final Runnable backspaceRepeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (!isBackspaceRepeating) {
                return;
            }
            long heldMs = System.currentTimeMillis() - backspaceDownTimeMs;
            if (heldMs >= BACKSPACE_WORD_THRESHOLD_MS) {
                handleWordBackspace();
                repeatHandler.postDelayed(this, BACKSPACE_WORD_INTERVAL_MS);
            } else {
                handleBackspace(false);
                repeatHandler.postDelayed(this, BACKSPACE_CHAR_INTERVAL_MS);
            }
        }
    };

    private static final class KeySlot {
        final TextView view;
        final String lower;
        final String upper;

        KeySlot(TextView view, String lower, String upper) {
            this.view = view;
            this.lower = lower;
            this.upper = upper;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        initColors();
        hapticEnabled = KeyboardPrefs.isHapticEnabled(this);
        KeyboardPrefs.getPrefs(this).registerOnSharedPreferenceChangeListener(prefsListener);
    }

    @Override
    public void onDestroy() {
        KeyboardPrefs.getPrefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener);
        dismissKeyPopup();
        stopBackspaceRepeat();
        super.onDestroy();
    }

    private void initColors() {
        colorBg = ContextCompat.getColor(this, R.color.kb_background);
        colorStripBg = ContextCompat.getColor(this, R.color.kb_strip_background);
        colorKeyNormal = ContextCompat.getColor(this, R.color.kb_key_normal);
        colorKeyNormalPressed = ContextCompat.getColor(this, R.color.kb_key_normal_pressed);
        colorKeySpecial = ContextCompat.getColor(this, R.color.kb_key_special);
        colorKeySpecialPressed = ContextCompat.getColor(this, R.color.kb_key_special_pressed);
        colorKeyEnter = ContextCompat.getColor(this, R.color.kb_key_enter);
        colorKeyEnterPressed = ContextCompat.getColor(this, R.color.kb_key_enter_pressed);
        colorKeyText = ContextCompat.getColor(this, R.color.kb_key_text);
        colorKeyHint = ContextCompat.getColor(this, R.color.kb_key_hint);
        colorChipActive = ContextCompat.getColor(this, R.color.kb_chip_active);
        colorChipInactive = ContextCompat.getColor(this, R.color.kb_chip_inactive);
    }

    @Override
    public View onCreateInputView() {
        rootContainer = new LinearLayout(this);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(colorBg);
        rootContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer, (v, insets) -> {
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            v.setPadding(0, 0, 0, Math.max(bottomInset, dp(4)));
            return insets;
        });

        initKeyPopup();
        buildTopToolbar();
        buildSuggestionBar();

        keysContainer = new LinearLayout(this);
        keysContainer.setOrientation(LinearLayout.VERTICAL);
        keysContainer.setPadding(dp(4), dp(4), dp(4), dp(4));
        rootContainer.addView(keysContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        emojiContainer = new LinearLayout(this);
        emojiContainer.setOrientation(LinearLayout.VERTICAL);
        emojiContainer.setPadding(dp(6), dp(6), dp(6), dp(6));
        emojiContainer.setVisibility(View.GONE);
        rootContainer.addView(emojiContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        rebuildKeyboardBody();
        refreshSuggestions();
        return rootContainer;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        hapticEnabled = KeyboardPrefs.isHapticEnabled(this);
        clearAvroBufferWithoutCommit();
        lastSpaceTapTimeMs = 0L;
        if (rootContainer != null) {
            updateAutoCapitalization(false);
            updateToolbarState();
            rebuildKeyboardBody();
            refreshSuggestions();
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        dismissKeyPopup();
        stopBackspaceRepeat();
        commitPendingAvro();
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd,
                                  int newSelStart, int newSelEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        if (avroComposingBuffer.length() > 0 && candidatesStart == -1 && candidatesEnd == -1) {
            clearAvroBufferWithoutCommit();
            updateAvroPreview();
        }
        if (rootContainer != null) {
            refreshSuggestions();
        }
    }

    private void initKeyPopup() {
        keyPopupText = new TextView(this);
        keyPopupText.setTextColor(Color.parseColor("#FFF8FAFC"));
        keyPopupText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        keyPopupText.setTypeface(Typeface.DEFAULT_BOLD);
        keyPopupText.setGravity(Gravity.CENTER);
        keyPopupText.setBackground(createRoundedDrawable(
                Color.parseColor("#FF374151"),
                Color.parseColor("#FF2DD4BF"),
                dp(12)
        ));
        keyPopupText.setElevation(dp(8));

        keyPopupWindow = new PopupWindow(keyPopupText, dp(54), dp(62), false);
        keyPopupWindow.setTouchable(false);
        keyPopupWindow.setClippingEnabled(false);
        keyPopupWindow.setAnimationStyle(0);
    }

    private void showKeyPopup(View anchor, String label) {
        if (keyPopupWindow == null || rootContainer == null || rootContainer.getWindowToken() == null) {
            return;
        }
        if (label == null || label.isEmpty()) {
            return;
        }
        keyPopupText.setText(label);
        anchor.getLocationInWindow(popupAnchorLoc);
        rootContainer.getLocationInWindow(rootLoc);

        int popupW = dp(54);
        int popupH = dp(62);
        int x = popupAnchorLoc[0] + (anchor.getWidth() - popupW) / 2;
        int y = popupAnchorLoc[1] - popupH - dp(6);

        if (keyPopupWindow.isShowing()) {
            keyPopupWindow.update(x, y, popupW, popupH);
        } else {
            keyPopupWindow.showAtLocation(rootContainer, Gravity.NO_GRAVITY, x, y);
        }
    }

    private void dismissKeyPopup() {
        if (keyPopupWindow != null && keyPopupWindow.isShowing()) {
            keyPopupWindow.dismiss();
        }
    }

    private void buildTopToolbar() {
        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        toolbar.setBackgroundColor(colorStripBg);
        toolbar.setPadding(dp(8), dp(5), dp(8), dp(5));

        HorizontalScrollView scrollView = new HorizontalScrollView(this);
        scrollView.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        toolbar.addView(scrollView, scrollParams);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        scrollView.addView(chipRow);

        chipEn = createModeChip("EN", () -> switchToMode(Mode.EN));
        chipBangla = createModeChip("বাংলা", () -> switchToMode(Mode.BANGLA));
        chipAvro = createModeChip("Avro", () -> switchToMode(Mode.AVRO));

        chipRow.addView(chipEn);
        chipRow.addView(chipBangla);
        chipRow.addView(chipAvro);

        avroPreviewChip = new TextView(this);
        avroPreviewChip.setTextColor(Color.parseColor("#FF2DD4BF"));
        avroPreviewChip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        avroPreviewChip.setTypeface(Typeface.DEFAULT_BOLD);
        avroPreviewChip.setSingleLine(true);
        avroPreviewChip.setEllipsize(TextUtils.TruncateAt.START);
        avroPreviewChip.setPadding(dp(10), dp(4), dp(10), dp(4));
        avroPreviewChip.setBackground(createRoundedDrawable(Color.parseColor("#FF1F2937"), Color.parseColor("#FF2D3748"), dp(12)));
        avroPreviewChip.setVisibility(View.GONE);
        avroPreviewChip.setOnClickListener(v -> {
            performTapHaptic(v);
            commitPendingAvro();
            refreshSuggestions();
        });
        LinearLayout.LayoutParams previewParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        previewParams.setMargins(dp(8), 0, dp(6), 0);
        chipRow.addView(avroPreviewChip, previewParams);

        btnSymbolsToggle = new TextView(this);
        btnSymbolsToggle.setText("?123");
        btnSymbolsToggle.setTextColor(colorKeyText);
        btnSymbolsToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnSymbolsToggle.setTypeface(Typeface.DEFAULT_BOLD);
        btnSymbolsToggle.setGravity(Gravity.CENTER);
        btnSymbolsToggle.setMinWidth(dp(52));
        btnSymbolsToggle.setMinHeight(dp(34));
        btnSymbolsToggle.setPadding(dp(10), dp(5), dp(10), dp(5));
        btnSymbolsToggle.setBackground(createKeyDrawable(colorKeySpecial, colorKeySpecialPressed, dp(10)));
        btnSymbolsToggle.setContentDescription(getString(R.string.cd_symbols));
        btnSymbolsToggle.setOnClickListener(v -> {
            performTapHaptic(v);
            commitPendingAvro();
            isEmojiPanel = false;
            isSymbolsPanel = !isSymbolsPanel;
            updateToolbarState();
            rebuildKeyboardBody();
        });
        toolbar.addView(btnSymbolsToggle);

        rootContainer.addView(toolbar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#FF242A36"));
        rootContainer.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        ));

        updateToolbarState();
    }

    private void buildSuggestionBar() {
        LinearLayout suggestionBar = new LinearLayout(this);
        suggestionBar.setOrientation(LinearLayout.HORIZONTAL);
        suggestionBar.setGravity(Gravity.CENTER_VERTICAL);
        suggestionBar.setBackgroundColor(Color.parseColor("#FF151922"));
        suggestionBar.setPadding(dp(4), dp(2), dp(4), dp(2));

        for (int i = 0; i < 3; i++) {
            final int slotIndex = i;
            TextView tv = new TextView(this);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setMinHeight(dp(38));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, i == 1 ? 15 : 14);
            tv.setTypeface(i == 1 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setTextColor(i == 1 ? Color.parseColor("#FF2DD4BF") : Color.parseColor("#FFCBD5E1"));
            tv.setBackground(createKeyDrawable(
                    Color.TRANSPARENT,
                    Color.parseColor("#FF283040"),
                    dp(8)
            ));
            tv.setContentDescription(getString(R.string.cd_suggestion));
            tv.setOnClickListener(v -> onSuggestionClicked(slotIndex, v));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            suggestionBar.addView(tv, lp);
            suggestionViews[i] = tv;

            if (i < 2) {
                View sep = new View(this);
                sep.setBackgroundColor(Color.parseColor("#FF262D3B"));
                LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(dp(1), dp(20));
                suggestionBar.addView(sep, sepLp);
            }
        }

        rootContainer.addView(suggestionBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        View divider = new View(this);
        divider.setBackgroundColor(Color.parseColor("#FF202632"));
        rootContainer.addView(divider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        ));
    }

    private void onSuggestionClicked(int index, View view) {
        if (index < 0 || index >= currentSuggestions.length) {
            return;
        }
        String word = currentSuggestions[index];
        if (word == null || word.isEmpty()) {
            return;
        }
        performTapHaptic(view);

        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }

        ic.beginBatchEdit();
        if (currentMode == Mode.AVRO && (avroComposingBuffer.length() > 0 || hasActiveComposing)) {
            ic.commitText(word + " ", 1);
            ic.finishComposingText();
            avroComposingBuffer.setLength(0);
            hasActiveComposing = false;
            updateAvroPreview();
        } else {
            String activeWord = extractCurrentWordBeforeCursor(ic);
            if (!activeWord.isEmpty()) {
                ic.deleteSurroundingText(activeWord.length(), 0);
            }
            ic.commitText(word + " ", 1);
        }
        ic.endBatchEdit();

        lastSpaceTapTimeMs = 0L;
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void refreshSuggestions() {
        InputConnection ic = getCurrentInputConnection();
        String currentWord = "";
        String previousWord = "";

        if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
            currentWord = avroComposingBuffer.toString();
        } else if (ic != null) {
            CharSequence beforeSeq = ic.getTextBeforeCursor(48, 0);
            if (beforeSeq != null && beforeSeq.length() > 0) {
                String before = beforeSeq.toString();
                char lastChar = before.charAt(before.length() - 1);
                if (Character.isWhitespace(lastChar)) {
                    previousWord = extractLastCompletedWord(before);
                } else {
                    currentWord = extractTrailingWord(before);
                }
            }
        }

        String[] next = SuggestionEngine.getSuggestions(currentMode, currentWord, previousWord);
        for (int i = 0; i < 3; i++) {
            String text = (next != null && i < next.length && next[i] != null) ? next[i] : "";
            currentSuggestions[i] = text;
            if (suggestionViews[i] != null) {
                suggestionViews[i].setText(text);
                suggestionViews[i].setEnabled(!text.isEmpty());
            }
        }
    }

    private String extractCurrentWordBeforeCursor(InputConnection ic) {
        if (ic == null) {
            return "";
        }
        CharSequence before = ic.getTextBeforeCursor(48, 0);
        if (before == null || before.length() == 0) {
            return "";
        }
        return extractTrailingWord(before.toString());
    }

    private String extractTrailingWord(String text) {
        int end = text.length();
        int start = end;
        while (start > 0) {
            char c = text.charAt(start - 1);
            if (isWordChar(c)) {
                start--;
            } else {
                break;
            }
        }
        return text.substring(start, end);
    }

    private String extractLastCompletedWord(String textWithTrailingSpace) {
        int end = textWithTrailingSpace.length();
        while (end > 0 && Character.isWhitespace(textWithTrailingSpace.charAt(end - 1))) {
            end--;
        }
        int start = end;
        while (start > 0 && isWordChar(textWithTrailingSpace.charAt(start - 1))) {
            start--;
        }
        return textWithTrailingSpace.substring(start, end);
    }

    private boolean isWordChar(char c) {
        if (Character.isLetterOrDigit(c) || c == '\'') {
            return true;
        }
        // Bengali Unicode block (0980–09FF), including vowel signs (kar), hasant, anusvara, etc.
        return c >= '\u0980' && c <= '\u09FF';
    }

    private TextView createModeChip(String label, Runnable onClick) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setMinWidth(dp(54));
        chip.setMinHeight(dp(34));
        chip.setPadding(dp(12), dp(5), dp(12), dp(5));
        chip.setContentDescription(getString(R.string.cd_mode_switch) + " " + label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, dp(6), 0);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            performTapHaptic(v);
            onClick.run();
        });
        return chip;
    }

    private void updateToolbarState() {
        styleModeChip(chipEn, currentMode == Mode.EN && !isSymbolsPanel && !isEmojiPanel);
        styleModeChip(chipBangla, currentMode == Mode.BANGLA && !isSymbolsPanel && !isEmojiPanel);
        styleModeChip(chipAvro, currentMode == Mode.AVRO && !isSymbolsPanel && !isEmojiPanel);

        if (btnSymbolsToggle != null) {
            btnSymbolsToggle.setText(isSymbolsPanel ? "ABC" : "?123");
            btnSymbolsToggle.setBackground(createKeyDrawable(
                    isSymbolsPanel ? colorChipActive : colorKeySpecial,
                    isSymbolsPanel ? colorKeyEnterPressed : colorKeySpecialPressed,
                    dp(10)
            ));
            btnSymbolsToggle.setTextColor(isSymbolsPanel ? Color.parseColor("#FF0B111A") : colorKeyText);
        }
        updateAvroPreview();
    }

    private void styleModeChip(TextView chip, boolean active) {
        if (chip == null) {
            return;
        }
        if (active) {
            chip.setBackground(createKeyDrawable(colorChipActive, colorKeyEnterPressed, dp(16)));
            chip.setTextColor(Color.parseColor("#FF0B111A"));
        } else {
            chip.setBackground(createKeyDrawable(colorChipInactive, colorKeyNormalPressed, dp(16)));
            chip.setTextColor(colorKeyHint);
        }
    }

    private void switchToMode(Mode newMode) {
        commitPendingAvro();
        currentMode = newMode;
        isShifted = false;
        isCapsLocked = false;
        isSymbolsPanel = false;
        isEmojiPanel = false;
        updateAutoCapitalization(false);
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    private void cycleMode() {
        switch (currentMode) {
            case EN:
                switchToMode(Mode.BANGLA);
                break;
            case BANGLA:
                switchToMode(Mode.AVRO);
                break;
            case AVRO:
            default:
                switchToMode(Mode.EN);
                break;
        }
    }

    private void rebuildKeyboardBody() {
        if (keysContainer == null || emojiContainer == null) {
            return;
        }

        dismissKeyPopup();

        if (isEmojiPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiContainer.setVisibility(View.VISIBLE);
            buildEmojiPanel();
            return;
        }

        emojiContainer.setVisibility(View.GONE);
        keysContainer.setVisibility(View.VISIBLE);
        keysContainer.removeAllViews();
        activeLetterSlots.clear();
        activeShiftBtn = null;

        if (isSymbolsPanel) {
            buildSymbolsLayout();
        } else {
            switch (currentMode) {
                case EN:
                    buildQwertyLayout(false);
                    break;
                case AVRO:
                    buildQwertyLayout(true);
                    break;
                case BANGLA:
                    buildBanglaFixedLayout();
                    break;
            }
        }
    }

    private void buildQwertyLayout(boolean isAvro) {
        keysContainer.addView(createCharRow(KeyboardLayouts.NUMBERS_ROW, null, 40, 15, isAvro, true));

        keysContainer.addView(createCharRow(
                KeyboardLayouts.EN_ROW_1_LOWER,
                KeyboardLayouts.EN_ROW_1_UPPER,
                46, 18, isAvro, false
        ));
        keysContainer.addView(createPaddingCharRow(
                KeyboardLayouts.EN_ROW_2_LOWER,
                KeyboardLayouts.EN_ROW_2_UPPER,
                46, 18, isAvro
        ));
        keysContainer.addView(createShiftRow(
                KeyboardLayouts.EN_ROW_3_LOWER,
                KeyboardLayouts.EN_ROW_3_UPPER,
                isAvro
        ));
        keysContainer.addView(createBottomCommonRow());
    }

    private void buildBanglaFixedLayout() {
        if (!isShifted) {
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_KAR_ROW, null, 42, 16, false, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P1_ROW_1, null, 46, 17, false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P1_ROW_2, null, 46, 17, false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.BN_P1_ROW_3, null, false));
        } else {
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_DIGITS_ROW, null, 42, 15, false, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_1, null, 46, 17, false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_2, null, 46, 17, false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.BN_P2_ROW_3, null, false));
        }
        keysContainer.addView(createBottomCommonRow());
    }

    private void buildSymbolsLayout() {
        keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_0, null, 40, 15, false, true));
        keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_1, null, 46, 17, false, false));
        keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_2, null, 46, 17, false, false));
        keysContainer.addView(createShiftRow(KeyboardLayouts.SYM_ROW_3, null, false));
        keysContainer.addView(createBottomCommonRow());
    }

    private LinearLayout createCharRow(String[] lowerKeys, String[] upperKeys,
                                       int heightDp, int textSp, boolean isAvro, boolean compactTone) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        int bgColor = compactTone ? colorKeySpecial : colorKeyNormal;
        int pressedColor = compactTone ? colorKeySpecialPressed : colorKeyNormalPressed;
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            TextView keyBtn = createKeyButton(display, heightDp, textSp, bgColor, pressedColor, colorKeyText);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro, true);
            row.addView(keyBtn);
        }
        return row;
    }

    private LinearLayout createPaddingCharRow(String[] lowerKeys, String[] upperKeys,
                                              int heightDp, int textSp, boolean isAvro) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.45f));

        boolean upper = isShifted || isCapsLocked;
        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            TextView keyBtn = createKeyButton(display, heightDp, textSp, colorKeyNormal, colorKeyNormalPressed, colorKeyText);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(heightDp), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro, true);
            row.addView(keyBtn);
        }

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.45f));
        return row;
    }

    private LinearLayout createShiftRow(String[] lowerKeys, String[] upperKeys, boolean isAvro) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        TextView shiftBtn = createKeyButton(
                resolveShiftLabel(),
                46,
                currentMode == Mode.BANGLA && !isSymbolsPanel ? 13 : 18,
                colorKeySpecial,
                colorKeySpecialPressed,
                colorKeyText
        );
        shiftBtn.setContentDescription(getString(R.string.cd_shift));
        LinearLayout.LayoutParams shiftLp = new LinearLayout.LayoutParams(0, dp(46), 1.45f);
        shiftLp.setMargins(dp(2), 0, dp(3), 0);
        shiftBtn.setLayoutParams(shiftLp);
        activeShiftBtn = shiftBtn;
        updateShiftButtonVisualsInPlace();

        shiftBtn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    onShiftPressed();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
        row.addView(shiftBtn);

        boolean upper = isShifted || isCapsLocked;
        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            TextView keyBtn = createKeyButton(display, 46, 17, colorKeyNormal, colorKeyNormalPressed, colorKeyText);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro, true);
            row.addView(keyBtn);
        }

        TextView backspaceBtn = createKeyButton("⌫", 46, 18, colorKeySpecial, colorKeySpecialPressed, colorKeyText);
        backspaceBtn.setContentDescription(getString(R.string.cd_backspace));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(0, dp(46), 1.45f);
        backLp.setMargins(dp(3), 0, dp(2), 0);
        backspaceBtn.setLayoutParams(backLp);
        attachBackspaceTouchListener(backspaceBtn);
        row.addView(backspaceBtn);

        return row;
    }

    private LinearLayout createBottomCommonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(3), 0, dp(2));
        row.setLayoutParams(rowLp);

        String switchLabel = currentMode == Mode.EN ? "🌐" : (currentMode == Mode.BANGLA ? "বাং" : "Av");
        TextView modeBtn = createKeyButton(switchLabel, 48, 13, colorKeySpecial, colorKeySpecialPressed, colorKeyText);
        modeBtn.setContentDescription(getString(R.string.cd_mode_switch));
        LinearLayout.LayoutParams modeLp = new LinearLayout.LayoutParams(0, dp(48), 1.15f);
        modeLp.setMargins(dp(2), 0, dp(2), 0);
        modeBtn.setLayoutParams(modeLp);
        attachActionKeyTouch(modeBtn, this::cycleMode);
        row.addView(modeBtn);

        TextView emojiBtn = createKeyButton("😊", 48, 17, colorKeySpecial, colorKeySpecialPressed, colorKeyText);
        emojiBtn.setContentDescription(getString(R.string.cd_emoji));
        LinearLayout.LayoutParams emojiLp = new LinearLayout.LayoutParams(0, dp(48), 1.0f);
        emojiLp.setMargins(dp(2), 0, dp(2), 0);
        emojiBtn.setLayoutParams(emojiLp);
        attachActionKeyTouch(emojiBtn, () -> {
            commitPendingAvro();
            isSymbolsPanel = false;
            isEmojiPanel = true;
            updateToolbarState();
            rebuildKeyboardBody();
        });
        row.addView(emojiBtn);

        row.addView(createPunctuationKey(",", 0.85f));

        final String spaceLabel = getSpacebarLabel();
        TextView spaceBtn = createKeyButton(spaceLabel, 48, 13, colorKeyNormal, colorKeyNormalPressed, colorKeyHint);
        spaceBtn.setContentDescription(getString(R.string.cd_space));
        LinearLayout.LayoutParams spaceLp = new LinearLayout.LayoutParams(0, dp(48), 3.3f);
        spaceLp.setMargins(dp(2), 0, dp(2), 0);
        spaceBtn.setLayoutParams(spaceLp);
        attachSpacebarTouchListener(spaceBtn, spaceLabel);
        row.addView(spaceBtn);

        row.addView(createPunctuationKey(".", 0.85f));
        row.addView(createPunctuationKey("?", 0.85f));
        row.addView(createPunctuationKey("!", 0.85f));

        TextView enterBtn = createKeyButton("↵", 48, 19, colorKeyEnter, colorKeyEnterPressed, Color.parseColor("#FF0B111A"));
        enterBtn.setContentDescription(getString(R.string.cd_enter));
        LinearLayout.LayoutParams enterLp = new LinearLayout.LayoutParams(0, dp(48), 1.45f);
        enterLp.setMargins(dp(2), 0, dp(2), 0);
        enterBtn.setLayoutParams(enterLp);
        attachActionKeyTouch(enterBtn, this::onEnterPressed);
        row.addView(enterBtn);

        return row;
    }

    private String getSpacebarLabel() {
        if (currentMode == Mode.EN) {
            return "English";
        } else if (currentMode == Mode.BANGLA) {
            return "বাংলা";
        } else {
            return "Avro • বাংলা";
        }
    }

    private TextView createPunctuationKey(String symbol, float weight) {
        TextView btn = createKeyButton(symbol, 48, 16, colorKeySpecial, colorKeySpecialPressed, colorKeyText);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(48), weight);
        lp.setMargins(dp(1), 0, dp(1), 0);
        btn.setLayoutParams(lp);
        attachSmoothPunctuationTouch(btn, symbol);
        return btn;
    }

    private void attachSmoothCharKeyTouch(TextView btn, boolean isAvro, boolean showPopup) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    if (showPopup) {
                        showKeyPopup(v, btn.getText().toString());
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    dismissKeyPopup();
                    onCharacterKeyPressed(btn.getText().toString(), isAvro);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    dismissKeyPopup();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void attachSmoothPunctuationTouch(TextView btn, String symbol) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, symbol);
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    dismissKeyPopup();
                    onPunctuationPressed(symbol);
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    dismissKeyPopup();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void attachActionKeyTouch(TextView btn, Runnable action) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    action.run();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
    }

    private void attachSpacebarTouchListener(TextView spaceBtn, String defaultLabel) {
        final float[] downX = new float[1];
        final float[] lastStepX = new float[1];
        final boolean[] swiped = new boolean[1];
        final float swipeStartThreshold = dp(16);
        final float cursorStepPx = dp(14);

        spaceBtn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    downX[0] = event.getX();
                    lastStepX[0] = event.getX();
                    swiped[0] = false;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getX() - downX[0];
                    if (!swiped[0] && Math.abs(dx) >= swipeStartThreshold) {
                        swiped[0] = true;
                        lastStepX[0] = event.getX();
                        spaceBtn.setText("◀   ▶");
                    }
                    if (swiped[0]) {
                        float stepDx = event.getX() - lastStepX[0];
                        while (stepDx >= cursorStepPx) {
                            moveCursor(1);
                            lastStepX[0] += cursorStepPx;
                            stepDx = event.getX() - lastStepX[0];
                            performTapHaptic(v);
                        }
                        while (stepDx <= -cursorStepPx) {
                            moveCursor(-1);
                            lastStepX[0] -= cursorStepPx;
                            stepDx = event.getX() - lastStepX[0];
                            performTapHaptic(v);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    animateKeyUp(v);
                    spaceBtn.setText(defaultLabel);
                    if (!swiped[0]) {
                        onSpacePressed();
                    } else {
                        lastSpaceTapTimeMs = 0L;
                        refreshSuggestions();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    spaceBtn.setText(defaultLabel);
                    return true;
                default:
                    return false;
            }
        });
    }

    private void moveCursor(int direction) {
        commitPendingAvro();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        int keyCode = direction > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
    }

    private void animateKeyDown(View v) {
        v.setPressed(true);
        v.animate().cancel();
        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(40).start();
    }

    private void animateKeyUp(View v) {
        v.setPressed(false);
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).setDuration(65).start();
    }

    private void buildEmojiPanel() {
        emojiContainer.removeAllViews();

        int columns = 8;
        int total = KeyboardLayouts.EMOJIS.length;
        int rows = (int) Math.ceil(total / (double) columns);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, dp(2), 0, dp(2));
            row.setLayoutParams(rowLp);

            for (int c = 0; c < columns; c++) {
                int idx = r * columns + c;
                if (idx < total) {
                    String emoji = KeyboardLayouts.EMOJIS[idx];
                    TextView btn = createKeyButton(emoji, 46, 22, colorKeyNormal, colorKeyNormalPressed, colorKeyText);
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(46), 1f);
                    lp.setMargins(dp(2), 0, dp(2), 0);
                    btn.setLayoutParams(lp);
                    attachActionKeyTouch(btn, () -> commitDirectText(emoji));
                    row.addView(btn);
                } else {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(46), 1f));
                }
            }
            emojiContainer.addView(row);
        }

        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams bottomLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        bottomLp.setMargins(0, dp(4), 0, dp(2));
        bottomRow.setLayoutParams(bottomLp);

        TextView backBtn = createKeyButton("ABC", 46, 14, colorChipActive, colorKeyEnterPressed, Color.parseColor("#FF0B111A"));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(0, dp(46), 1.5f);
        backLp.setMargins(dp(2), 0, dp(4), 0);
        backBtn.setLayoutParams(backLp);
        attachActionKeyTouch(backBtn, () -> {
            isEmojiPanel = false;
            updateToolbarState();
            rebuildKeyboardBody();
        });
        bottomRow.addView(backBtn);

        bottomRow.addView(new View(this), new LinearLayout.LayoutParams(0, dp(46), 3f));

        TextView backspaceBtn = createKeyButton("⌫", 46, 18, colorKeySpecial, colorKeySpecialPressed, colorKeyText);
        backspaceBtn.setContentDescription(getString(R.string.cd_backspace));
        LinearLayout.LayoutParams delLp = new LinearLayout.LayoutParams(0, dp(46), 1.5f);
        delLp.setMargins(dp(4), 0, dp(2), 0);
        backspaceBtn.setLayoutParams(delLp);
        attachBackspaceTouchListener(backspaceBtn);
        bottomRow.addView(backspaceBtn);

        emojiContainer.addView(bottomRow);
    }

    private void onCharacterKeyPressed(String keyLabel, boolean isAvro) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        lastSpaceTapTimeMs = 0L;

        if (isAvro && !isSymbolsPanel) {
            avroComposingBuffer.append(keyLabel);
            String bengali = AvroParser.parse(avroComposingBuffer.toString());
            ic.beginBatchEdit();
            if (!bengali.isEmpty()) {
                ic.setComposingText(bengali, 1);
                hasActiveComposing = true;
            } else if (hasActiveComposing) {
                ic.commitText("", 1);
                ic.finishComposingText();
                hasActiveComposing = false;
            }
            ic.endBatchEdit();
            updateAvroPreview();

            if (isShifted && !isCapsLocked) {
                isShifted = false;
                updateLetterCaseInPlace();
            }
        } else {
            ic.commitText(keyLabel, 1);

            if (currentMode == Mode.EN && !isSymbolsPanel && isShifted && !isCapsLocked) {
                isShifted = false;
                updateLetterCaseInPlace();
            }
        }
        refreshSuggestions();
    }

    private void onShiftPressed() {
        if (isSymbolsPanel) {
            isSymbolsPanel = false;
            updateToolbarState();
            rebuildKeyboardBody();
            return;
        }

        if (currentMode == Mode.BANGLA) {
            isShifted = !isShifted;
            isCapsLocked = false;
            rebuildKeyboardBody();
            return;
        }

        long now = System.currentTimeMillis();
        if (isCapsLocked) {
            isCapsLocked = false;
            isShifted = false;
        } else if (isShifted && (now - lastShiftClickTimeMs) < 350L) {
            isCapsLocked = true;
        } else {
            isShifted = !isShifted;
        }
        lastShiftClickTimeMs = now;
        updateLetterCaseInPlace();
    }

    private void updateLetterCaseInPlace() {
        boolean upper = isShifted || isCapsLocked;
        for (KeySlot slot : activeLetterSlots) {
            slot.view.setText(upper ? slot.upper : slot.lower);
        }
        updateShiftButtonVisualsInPlace();
    }

    private String resolveShiftLabel() {
        if (isSymbolsPanel) {
            return "ABC";
        } else if (currentMode == Mode.BANGLA) {
            return isShifted ? "⇧ ১/২" : "⇧ ২/২";
        } else if (isCapsLocked) {
            return "⇪";
        } else {
            return "⇧";
        }
    }

    private void updateShiftButtonVisualsInPlace() {
        if (activeShiftBtn == null) {
            return;
        }
        boolean shiftActive = !isSymbolsPanel && (isShifted || isCapsLocked);
        activeShiftBtn.setText(resolveShiftLabel());
        activeShiftBtn.setBackground(createKeyDrawable(
                shiftActive ? colorChipActive : colorKeySpecial,
                shiftActive ? colorKeyEnterPressed : colorKeySpecialPressed,
                dp(8)
        ));
        activeShiftBtn.setTextColor(shiftActive ? Color.parseColor("#FF0B111A") : colorKeyText);
    }

    private void onSpacePressed() {
        InputConnection ic = getCurrentInputConnection();
        long now = System.currentTimeMillis();

        // Double tap space = ". " (full stop + space)
        if (ic != null
                && avroComposingBuffer.length() == 0
                && !hasActiveComposing
                && (now - lastSpaceTapTimeMs) <= DOUBLE_TAP_SPACE_MS) {
            CharSequence before = ic.getTextBeforeCursor(2, 0);
            if (before != null && before.length() == 2) {
                char prevNonSpace = before.charAt(0);
                char lastSpace = before.charAt(1);
                if (lastSpace == ' '
                        && !Character.isWhitespace(prevNonSpace)
                        && prevNonSpace != '.' && prevNonSpace != '?'
                        && prevNonSpace != '!' && prevNonSpace != '।') {
                    ic.beginBatchEdit();
                    ic.deleteSurroundingText(1, 0);
                    ic.commitText(". ", 1);
                    ic.endBatchEdit();
                    lastSpaceTapTimeMs = 0L;
                    updateAutoCapitalization(true);
                    refreshSuggestions();
                    return;
                }
            }
        }

        commitPendingAvro();
        commitDirectText(" ");
        lastSpaceTapTimeMs = now;
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void onPunctuationPressed(String punctuation) {
        commitPendingAvro();
        commitDirectText(punctuation);
        lastSpaceTapTimeMs = 0L;
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void onEnterPressed() {
        commitPendingAvro();
        lastSpaceTapTimeMs = 0L;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }

        EditorInfo editorInfo = getCurrentInputEditorInfo();
        if (editorInfo != null && (editorInfo.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            int action = editorInfo.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (action == EditorInfo.IME_ACTION_SEARCH
                    || action == EditorInfo.IME_ACTION_GO
                    || action == EditorInfo.IME_ACTION_SEND
                    || action == EditorInfo.IME_ACTION_DONE
                    || action == EditorInfo.IME_ACTION_NEXT) {
                ic.performEditorAction(action);
                return;
            }
        }

        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void handleBackspace(boolean playHaptic) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }

        if (playHaptic && rootContainer != null) {
            performTapHaptic(rootContainer);
        }

        lastSpaceTapTimeMs = 0L;

        if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
            avroComposingBuffer.deleteCharAt(avroComposingBuffer.length() - 1);
            ic.beginBatchEdit();
            if (avroComposingBuffer.length() == 0) {
                if (hasActiveComposing) {
                    ic.commitText("", 1);
                    ic.finishComposingText();
                    hasActiveComposing = false;
                }
            } else {
                String bengali = AvroParser.parse(avroComposingBuffer.toString());
                if (!bengali.isEmpty()) {
                    ic.setComposingText(bengali, 1);
                    hasActiveComposing = true;
                } else if (hasActiveComposing) {
                    ic.commitText("", 1);
                    ic.finishComposingText();
                    hasActiveComposing = false;
                }
            }
            ic.endBatchEdit();
            updateAvroPreview();
            refreshSuggestions();
            return;
        }

        CharSequence selectedText = ic.getSelectedText(0);
        if (!TextUtils.isEmpty(selectedText)) {
            ic.commitText("", 1);
        } else {
            CharSequence before = ic.getTextBeforeCursor(1, 0);
            if (before != null && before.length() > 0) {
                ic.deleteSurroundingText(1, 0);
            }
        }
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void handleWordBackspace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }

        lastSpaceTapTimeMs = 0L;

        if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
            ic.beginBatchEdit();
            if (hasActiveComposing) {
                ic.commitText("", 1);
                ic.finishComposingText();
                hasActiveComposing = false;
            }
            ic.endBatchEdit();
            avroComposingBuffer.setLength(0);
            updateAvroPreview();
            refreshSuggestions();
            return;
        }

        CharSequence selectedText = ic.getSelectedText(0);
        if (!TextUtils.isEmpty(selectedText)) {
            ic.commitText("", 1);
            updateAutoCapitalization(true);
            refreshSuggestions();
            return;
        }

        CharSequence beforeSeq = ic.getTextBeforeCursor(64, 0);
        if (beforeSeq == null || beforeSeq.length() == 0) {
            return;
        }

        String before = beforeSeq.toString();
        int idx = before.length();
        // Skip trailing spaces/tabs/newlines first
        while (idx > 0 && Character.isWhitespace(before.charAt(idx - 1))) {
            idx--;
        }
        // Delete one full word token
        while (idx > 0 && !Character.isWhitespace(before.charAt(idx - 1))) {
            idx--;
        }
        int deleteLen = before.length() - idx;
        if (deleteLen > 0) {
            ic.deleteSurroundingText(deleteLen, 0);
        }
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void attachBackspaceTouchListener(TextView backspaceBtn) {
        backspaceBtn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    backspaceDownTimeMs = System.currentTimeMillis();
                    handleBackspace(false);
                    isBackspaceRepeating = true;
                    repeatHandler.removeCallbacks(backspaceRepeatRunnable);
                    repeatHandler.postDelayed(backspaceRepeatRunnable, BACKSPACE_INITIAL_DELAY_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    animateKeyUp(v);
                    stopBackspaceRepeat();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void stopBackspaceRepeat() {
        isBackspaceRepeating = false;
        repeatHandler.removeCallbacks(backspaceRepeatRunnable);
    }

    private void updateAutoCapitalization(boolean updateUiInPlace) {
        if (currentMode != Mode.EN || isSymbolsPanel || isEmojiPanel || isCapsLocked) {
            return;
        }
        boolean shouldCap = shouldAutoCapitalizeSentence();
        if (isShifted != shouldCap) {
            isShifted = shouldCap;
            if (updateUiInPlace) {
                updateLetterCaseInPlace();
            }
        }
    }

    private boolean shouldAutoCapitalizeSentence() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return true;
        }
        CharSequence beforeSeq = ic.getTextBeforeCursor(24, 0);
        if (beforeSeq == null || beforeSeq.length() == 0) {
            return true;
        }
        String before = beforeSeq.toString();
        char last = before.charAt(before.length() - 1);
        if (last == '\n') {
            return true;
        }
        if (last == ' ') {
            int i = before.length() - 1;
            while (i >= 0 && before.charAt(i) == ' ') {
                i--;
            }
            if (i < 0) {
                return true;
            }
            char terminator = before.charAt(i);
            return terminator == '.' || terminator == '?' || terminator == '!' || terminator == '।';
        }
        return false;
    }

    private void commitPendingAvro() {
        if (avroComposingBuffer.length() == 0 && !hasActiveComposing) {
            return;
        }
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            String bengali = AvroParser.parse(avroComposingBuffer.toString());
            ic.beginBatchEdit();
            if (!bengali.isEmpty()) {
                ic.commitText(bengali, 1);
            } else if (hasActiveComposing) {
                ic.commitText("", 1);
            }
            ic.finishComposingText();
            ic.endBatchEdit();
        }
        hasActiveComposing = false;
        avroComposingBuffer.setLength(0);
        updateAvroPreview();
    }

    private void clearAvroBufferWithoutCommit() {
        avroComposingBuffer.setLength(0);
        if (hasActiveComposing) {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                ic.finishComposingText();
            }
            hasActiveComposing = false;
        }
    }

    private void commitDirectText(String text) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.commitText(text, 1);
        }
    }

    private void updateAvroPreview() {
        if (avroPreviewChip == null) {
            return;
        }
        if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
            String raw = avroComposingBuffer.toString();
            String converted = AvroParser.parse(raw);
            avroPreviewChip.setText(raw + " → " + converted);
            avroPreviewChip.setVisibility(View.VISIBLE);
        } else {
            avroPreviewChip.setVisibility(View.GONE);
        }
    }

    private TextView createKeyButton(String text, int minHeightDp, int textSizeSp,
                                     int normalColor, int pressedColor, int textColor) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        btn.setMinHeight(dp(minHeightDp));
        btn.setMinimumHeight(dp(minHeightDp));
        btn.setBackground(createKeyDrawable(normalColor, pressedColor, dp(8)));
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private Drawable createKeyDrawable(int normalColor, int pressedColor, int radiusPx) {
        GradientDrawable normal = new GradientDrawable();
        normal.setShape(GradientDrawable.RECTANGLE);
        normal.setCornerRadius(radiusPx);
        normal.setColor(normalColor);
        if (normalColor != Color.TRANSPARENT) {
            normal.setStroke(dp(1), Color.parseColor("#22FFFFFF"));
        }

        GradientDrawable pressed = new GradientDrawable();
        pressed.setShape(GradientDrawable.RECTANGLE);
        pressed.setCornerRadius(radiusPx);
        pressed.setColor(pressedColor);

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{}, normal);

        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#332DD4BF")), states, pressed);
    }

    private Drawable createRoundedDrawable(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radiusPx);
        drawable.setColor(fillColor);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private void performTapHaptic(View view) {
        if (hapticEnabled && view != null) {
            view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            );
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
