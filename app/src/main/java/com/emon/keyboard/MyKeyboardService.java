package com.emon.keyboard;

import android.Manifest;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.ExtractedText;
import android.view.inputmethod.ExtractedTextRequest;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.emon.keyboard.KeyboardLayouts.Mode;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

/**
 * EMON KEYBOARD System IME Service (Ridmik-style layout + Premium dark design).
 * - Toolbar: [EN] [বাংলা] [Avro]  ...  [clipboard outline] [mic outline] [?123]
 * - Suggestion bar: 3 suggestions, center bold teal, thin dividers, height 46dp
 * - Main rows: QWERTY with subtle corner digits (long-press), centered home row, wider shift & backspace
 * - Bottom row: [?123] [emoji outline] [,] [◀ SPACE ▶] [.] [⏎]
 *   - Spacebar mathematically centered (40.8% width)
 *   - Swipe spacebar left/right switches EN/বাংলা/Avro (120ms fade)
 *   - Hold + drag spacebar moves cursor
 *   - Long-press '.' opens selectable popup strip: । ? ! : ;
 *   - Long-press ',' opens Settings
 * - Long-press clipboard opens Text Edit Panel (Select All, Copy, Cut, Paste, Undo)
 * - Long-press mic opens quick options strip (Voice language বাংলা/EN + Incognito toggle)
 */
public class MyKeyboardService extends InputMethodService {

    public static final String[] PERIOD_POPUP_OPTIONS = {"/", "।", "?", "!", ":"};
    public static final String[] COMMA_POPUP_OPTIONS = {"'", "।", "⚙"};

    private static final long BACKSPACE_INITIAL_DELAY_MS = 350L;
    private static final long BACKSPACE_CHAR_INTERVAL_MS = 55L;
    private static final long BACKSPACE_WORD_THRESHOLD_MS = 1000L;
    private static final long BACKSPACE_WORD_INTERVAL_MS = 130L;
    private static final long DOUBLE_TAP_SPACE_MS = 380L;
    private static final long COMMA_SETTINGS_LONG_PRESS_MS = 380L;
    private static final long PERIOD_POPUP_LONG_PRESS_MS = 320L;
    private static final long LETTER_SYMBOL_LONG_PRESS_MS = 400L;
    private static final long DIGIT_LONG_PRESS_MS = 380L;
    private static final long SYMBOLS_LONG_PRESS_MS = 380L;
    private static final long CLIPBOARD_EDIT_LONG_PRESS_MS = 420L;
    private static final long MIC_OPTIONS_LONG_PRESS_MS = 420L;
    private static final long ENTER_ONE_HAND_LONG_PRESS_MS = 500L;
    private static final long SPACE_CURSOR_HOLD_MS = 260L;
    private static final long MODE_FADE_MS = 120L;
    private static final long SUGGESTION_FADE_MS = 100L;
    private static final long KEY_GLOW_DURATION_MS = 70L;
    private static final long CVX_LONG_PRESS_MS = 500L;
    private static final long VOLUME_CURSOR_INITIAL_DELAY_MS = 350L;
    private static final long VOLUME_CURSOR_NORMAL_INTERVAL_MS = 90L;
    private static final long VOLUME_CURSOR_FAST_THRESHOLD_MS = 1000L;
    private static final long VOLUME_CURSOR_FAST_INTERVAL_MS = 40L;
    private static final long VOICE_SILENCE_COMMIT_MS = 2500L;
    private static final long VOICE_RESTART_DELAY_MS = 180L;
    private static final long VOICE_RESTART_AFTER_FINAL_MS = 220L;
    private static final long VOICE_RESTART_BUSY_MS = 450L;
    private static final int VOICE_MAX_SILENT_RETRIES = 3;

    private static volatile WeakReference<MyKeyboardService> activeServiceRef;

    private Mode currentMode = Mode.EN;
    private boolean isShifted = false;
    private boolean isCapsLocked = false;
    private boolean isSymbolsPanel = false;
    private boolean isSymbolsPage2 = false;
    private boolean isNumpadPanel = false;
    private boolean isEmojiPanel = false;
    private boolean isClipboardPanel = false;
    private boolean isTextEditPanel = false;
    private boolean isVoicePanel = false;
    private boolean isPasswordField = false;

    private boolean hapticEnabled = true;
    private int vibrationStrength = KeyboardPrefs.DEFAULT_VIBRATION_STRENGTH;
    private boolean soundEnabled = KeyboardPrefs.DEFAULT_SOUND_ENABLED;
    private boolean suggestionsEnabled = KeyboardPrefs.DEFAULT_SUGGESTIONS_ENABLED;
    private boolean autoCapitalEnabled = KeyboardPrefs.DEFAULT_AUTO_CAPITAL_ENABLED;
    private boolean doubleSpacePeriodEnabled = KeyboardPrefs.DEFAULT_DOUBLE_SPACE_PERIOD_ENABLED;
    private boolean volumeCursorEnabled = KeyboardPrefs.DEFAULT_VOLUME_CURSOR_ENABLED;
    private boolean cvxLongPressEnabled = KeyboardPrefs.DEFAULT_CVX_LONG_PRESS_ENABLED;
    private boolean letterSymbolLongPressEnabled = KeyboardPrefs.DEFAULT_LETTER_SYMBOL_LONG_PRESS;
    private boolean incognitoEnabled = false;
    private boolean showNumberRow = KeyboardPrefs.DEFAULT_SHOW_NUMBER_ROW;
    private boolean oneHandEnabled = false;
    private String oneHandSide = KeyboardPrefs.ONE_HAND_SIDE_RIGHT;
    private int heightPercent = KeyboardPrefs.DEFAULT_HEIGHT_PERCENT;
    private int keySizePercent = KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT;
    private int keyGapDp = KeyboardPrefs.DEFAULT_KEY_GAP_DP;
    private int fontSizeSp = KeyboardPrefs.DEFAULT_FONT_SIZE_SP;
    private int bottomPaddingDp = KeyboardPrefs.DEFAULT_BOTTOM_PADDING_DP;
    private int lastNavBarBottomInsetPx = 0;

    private long lastShiftClickTimeMs = 0L;
    private long lastSpaceTapTimeMs = 0L;

    private final StringBuilder avroComposingBuffer = new StringBuilder();
    private boolean hasActiveComposing = false;

    private final Handler repeatHandler = new Handler(Looper.getMainLooper());
    private boolean isBackspaceRepeating = false;
    private long backspaceDownTimeMs = 0L;
    private boolean commaPopupActive = false;
    private int commaPopupSelectedIndex = 1;
    private Runnable pendingCommaLongPress;
    private boolean symbolsLongPressTriggered = false;
    private boolean clipboardLongPressTriggered = false;
    private boolean micLongPressTriggered = false;
    private boolean enterLongPressTriggered = false;
    private boolean periodPopupActive = false;
    private int periodPopupSelectedIndex = 0;
    private boolean keyLongPressTriggered = false;
    private Runnable pendingKeyLongPress;
    private Runnable pendingSpaceHold;
    private boolean volumeCursorRepeating = false;
    private int volumeCursorDirection = 0;
    private long volumeCursorDownTimeMs = 0L;

    private SpeechRecognizer speechRecognizer;
    private boolean voiceListening = false;
    private boolean voiceUserStopped = false;
    private boolean voiceHasComposing = false;
    private int voiceNoMatchRetries = 0;
    private String voiceCurrentPartial = "";
    private String voiceLastFinal = "";

    private Vibrator vibrator;
    private AudioManager audioManager;
    private ClipboardManager clipboardManager;
    private final ClipboardManager.OnPrimaryClipChangedListener clipChangedListener =
            this::captureCurrentClipboardItem;

    private KeyboardBackgroundContainer rootFrame;
    private LinearLayout oneHandRow;
    private LinearLayout oneHandLeftRail;
    private LinearLayout oneHandRightRail;
    private TextView btnLeftSwitchSide;
    private TextView btnLeftExit;
    private TextView btnRightSwitchSide;
    private TextView btnRightExit;
    private LinearLayout rootContainer;
    private LinearLayout toolbarLayout;
    private LinearLayout micOptionsStrip;
    private TextView tvVoiceLangOption;
    private TextView tvIncognitoOption;
    private View toolbarDividerView;
    private LinearLayout suggestionBar;
    private View suggestionDivider;
    private final List<View> suggestionSeparators = new ArrayList<>();
    private LinearLayout keysContainer;
    private NumpadPanelView numpadPanelView;
    private EmojiPanelView emojiPanelView;
    private ClipboardPanelView clipboardPanelView;
    private TextEditPanelView textEditPanelView;
    private VoicePanelView voicePanelView;
    private EditorInfo currentEditorInfo;
    private boolean consumedBackDownForPanel = false;

    private TextView chipEn;
    private TextView chipBangla;
    private TextView chipAvro;
    private FrameLayout btnClipboardToggle;
    private ImageView ivClipboardIcon;
    private FrameLayout btnMicToggle;
    private ImageView ivMicIcon;
    private ImageView ivIncognitoBadge;
    private TextView btnSymbolsToggle;

    private final TextView[] suggestionViews = new TextView[3];
    private final String[] currentSuggestions = new String[]{"", "", ""};

    private final List<KeySlot> activeLetterSlots = new ArrayList<>();
    private FrameLayout activeShiftBtn;
    private TextView activeShiftText;
    private ImageView activeShiftIcon;

    private PopupWindow keyPopupWindow;
    private TextView keyPopupText;
    private PopupWindow stripPopupWindow;
    private LinearLayout stripPopupContainer;
    private final List<TextView> stripPopupItems = new ArrayList<>();
    private final int[] popupAnchorLoc = new int[2];

    private KeyboardTheme activeTheme = KeyboardTheme.DARK_TEAL;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private boolean borderEnabled = KeyboardPrefs.DEFAULT_BORDER_ENABLED;
    private int keyOpacityPercent = 100;
    private int bgBlurRadius = KeyboardPrefs.DEFAULT_BG_BLUR;
    private int bgDarknessPercent = KeyboardPrefs.DEFAULT_BG_DARKNESS;
    private boolean hasPhotoBg = false;

    private final SharedPreferences.OnSharedPreferenceChangeListener prefsListener =
            (prefs, key) -> {
                if (KeyboardPrefs.KEY_HAPTIC_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_VIBRATION_STRENGTH.equals(key)
                        || KeyboardPrefs.KEY_SOUND_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_AUTO_CAPITAL_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_DOUBLE_SPACE_PERIOD_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_VOLUME_CURSOR_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_INCOGNITO_ENABLED.equals(key)) {
                    repeatHandler.post(() -> {
                        loadTypingFeelPrefs();
                        updateToolbarState();
                    });
                } else if (KeyboardPrefs.KEY_CVX_LONG_PRESS_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_LETTER_SYMBOL_LONG_PRESS.equals(key)) {
                    repeatHandler.post(() -> {
                        loadTypingFeelPrefs();
                        if (rootContainer != null) {
                            rebuildKeyboardBody();
                        }
                    });
                } else if (KeyboardPrefs.KEY_SUGGESTIONS_ENABLED.equals(key)) {
                    repeatHandler.post(() -> {
                        loadTypingFeelPrefs();
                        updateToolbarState();
                        refreshSuggestions();
                    });
                } else if (KeyboardPrefs.KEY_HEIGHT_PERCENT.equals(key)
                        || KeyboardPrefs.KEY_SIZE_PERCENT.equals(key)
                        || KeyboardPrefs.KEY_KEY_GAP_DP.equals(key)
                        || KeyboardPrefs.KEY_FONT_SIZE_SP.equals(key)
                        || KeyboardPrefs.KEY_BOTTOM_PADDING_DP.equals(key)
                        || KeyboardPrefs.KEY_SHOW_NUMBER_ROW.equals(key)
                        || KeyboardPrefs.KEY_ONE_HAND_ENABLED.equals(key)
                        || KeyboardPrefs.KEY_ONE_HAND_SIDE.equals(key)) {
                    repeatHandler.post(() -> {
                        loadSizePrefs();
                        applyOneHandLayout();
                        applyRootBottomPadding();
                        if (rootContainer != null) {
                            rebuildKeyboardBody();
                            applyPanelHeights();
                        }
                    });
                } else if (KeyboardPrefs.isThemePrefKey(key)) {
                    repeatHandler.post(() -> {
                        loadThemePrefs();
                        applyThemeToAllViews();
                    });
                }
            };

    private final Runnable volumeCursorRepeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (!volumeCursorRepeating || volumeCursorDirection == 0) {
                return;
            }
            moveCursorFromVolume(volumeCursorDirection);
            long heldMs = System.currentTimeMillis() - volumeCursorDownTimeMs;
            repeatHandler.postDelayed(this, volumeRepeatIntervalMs(heldMs));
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

    private void cancelPendingCommaLongPress() {
        if (pendingCommaLongPress != null) {
            repeatHandler.removeCallbacks(pendingCommaLongPress);
            pendingCommaLongPress = null;
        }
        commaPopupActive = false;
    }

    private final Runnable symbolsLongPressRunnable = () -> {
        symbolsLongPressTriggered = true;
        if (rootContainer != null) {
            performTapHaptic(rootContainer);
        }
        openNumpadPanel();
    };

    private final Runnable clipboardLongPressRunnable = () -> {
        clipboardLongPressTriggered = true;
        if (rootContainer != null) {
            performTapHaptic(rootContainer);
        }
        openTextEditPanel();
    };

    private final Runnable micLongPressRunnable = () -> {
        micLongPressTriggered = true;
        if (rootContainer != null) {
            performTapHaptic(rootContainer);
        }
        toggleMicOptionsStrip();
    };

    private final Runnable enterLongPressRunnable = () -> {
        enterLongPressTriggered = true;
        if (rootContainer != null) {
            performTapHaptic(rootContainer);
        }
        toggleOneHandMode();
    };

    // ---- Static helpers (also exercised by unit tests) ----

    public static String getSpacebarLabelForMode(Mode mode) {
        if (mode == Mode.EN) {
            return "English";
        } else if (mode == Mode.BANGLA) {
            return "বাংলা";
        } else {
            return "অভ্র";
        }
    }

    public static Mode nextModeForSwipe(Mode current, int direction) {
        Mode[] order = {Mode.EN, Mode.BANGLA, Mode.AVRO};
        int idx = 0;
        for (int i = 0; i < order.length; i++) {
            if (order[i] == current) {
                idx = i;
                break;
            }
        }
        if (direction >= 0) {
            return order[(idx + 1) % order.length];
        } else {
            return order[(idx + order.length - 1) % order.length];
        }
    }

    public static String getDoubleSpaceTextForMode(Mode mode) {
        return mode == Mode.EN ? ". " : "। ";
    }

    public static int cursorDirectionForVolumeKey(int keyCode) {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            return 1;
        } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            return -1;
        }
        return 0;
    }

    public static long volumeRepeatIntervalMs(long heldMs) {
        return heldMs >= VOLUME_CURSOR_FAST_THRESHOLD_MS
                ? VOLUME_CURSOR_FAST_INTERVAL_MS
                : VOLUME_CURSOR_NORMAL_INTERVAL_MS;
    }

    public static String getCvxHintLabel(String keyLower) {
        if (keyLower == null) {
            return null;
        }
        switch (keyLower.toLowerCase(java.util.Locale.US)) {
            case "c":
                return "C";
            case "v":
                return "V";
            case "x":
                return "X";
            default:
                return null;
        }
    }

    public static final String[] ROW_2_SYMBOLS = {"@", "#", "৳", "%", "&", "-", "+", "(", ")"};
    public static final String[] ROW_3_SYMBOLS = {"*", null, null, null, ";", "!", "?"};

    public static String getLetterSymbol(String keyLower) {
        if (keyLower == null) {
            return null;
        }
        switch (keyLower.toLowerCase(java.util.Locale.US)) {
            case "a":
                return "@";
            case "s":
                return "#";
            case "d":
                return "৳";
            case "f":
                return "%";
            case "g":
                return "&";
            case "h":
                return "-";
            case "j":
                return "+";
            case "k":
                return "(";
            case "l":
                return ")";
            case "z":
                return "*";
            case "b":
                return ";";
            case "n":
                return "!";
            case "m":
                return "?";
            default:
                return null;
        }
    }

    public static String getBanglaRowSymbol(int rowNumber, int keyIndex) {
        if (keyIndex < 0) {
            return null;
        }
        if (rowNumber == 2 && keyIndex < ROW_2_SYMBOLS.length) {
            return ROW_2_SYMBOLS[keyIndex];
        }
        if (rowNumber == 3 && keyIndex < ROW_3_SYMBOLS.length) {
            return ROW_3_SYMBOLS[keyIndex];
        }
        return null;
    }

    private void cancelPendingKeyLongPress() {
        if (pendingKeyLongPress != null) {
            repeatHandler.removeCallbacks(pendingKeyLongPress);
            pendingKeyLongPress = null;
        }
        keyLongPressTriggered = false;
    }

    private void cancelPendingSpaceHold() {
        if (pendingSpaceHold != null) {
            repeatHandler.removeCallbacks(pendingSpaceHold);
            pendingSpaceHold = null;
        }
    }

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
        activeServiceRef = new WeakReference<>(this);
        final Context appContext = getApplicationContext();
        new Thread(() -> EnglishDictionary.init(appContext), "emon-dict-init").start();
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        audioManager = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        loadThemePrefs();
        loadSizePrefs();
        loadTypingFeelPrefs();
        KeyboardPrefs.getPrefs(this).registerOnSharedPreferenceChangeListener(prefsListener);

        clipboardManager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboardManager != null) {
            clipboardManager.addPrimaryClipChangedListener(clipChangedListener);
            captureCurrentClipboardItem();
        }
    }

    @Override
    public void onDestroy() {
        KeyboardPrefs.getPrefs(this).unregisterOnSharedPreferenceChangeListener(prefsListener);
        if (clipboardManager != null) {
            clipboardManager.removePrimaryClipChangedListener(clipChangedListener);
        }
        cancelPendingCommaLongPress();
        repeatHandler.removeCallbacks(symbolsLongPressRunnable);
        repeatHandler.removeCallbacks(clipboardLongPressRunnable);
        repeatHandler.removeCallbacks(micLongPressRunnable);
        repeatHandler.removeCallbacks(enterLongPressRunnable);
        cancelPendingKeyLongPress();
        cancelPendingSpaceHold();
        if (activeServiceRef != null && activeServiceRef.get() == this) {
            activeServiceRef.clear();
        }
        if (numpadPanelView != null) {
            numpadPanelView.cancelPendingLongPress();
        }
        dismissKeyPopup();
        dismissStripPopup();
        stopBackspaceRepeat();
        stopVolumeCursorRepeat();
        stopVoiceListeningAndDestroy();
        if (emojiPanelView != null) {
            emojiPanelView.dismissSkinTonePopup();
        }
        super.onDestroy();
    }

    private void loadTypingFeelPrefs() {
        hapticEnabled = KeyboardPrefs.isHapticEnabled(this);
        vibrationStrength = KeyboardPrefs.getVibrationStrength(this);
        soundEnabled = KeyboardPrefs.isSoundEnabled(this);
        suggestionsEnabled = KeyboardPrefs.isSuggestionsEnabled(this);
        autoCapitalEnabled = KeyboardPrefs.isAutoCapitalEnabled(this);
        doubleSpacePeriodEnabled = KeyboardPrefs.isDoubleSpacePeriodEnabled(this);
        volumeCursorEnabled = KeyboardPrefs.isVolumeCursorEnabled(this);
        cvxLongPressEnabled = KeyboardPrefs.isCvxLongPressEnabled(this);
        letterSymbolLongPressEnabled = KeyboardPrefs.isLetterSymbolLongPressEnabled(this);
        incognitoEnabled = KeyboardPrefs.isIncognitoEnabled(this);
    }

    private void loadSizePrefs() {
        showNumberRow = KeyboardPrefs.isShowNumberRow(this);
        oneHandEnabled = KeyboardPrefs.isOneHandEnabled(this);
        oneHandSide = KeyboardPrefs.getOneHandSide(this);
        heightPercent = KeyboardPrefs.getHeightPercent(this);
        keySizePercent = KeyboardPrefs.getKeySizePercent(this);
        keyGapDp = KeyboardPrefs.getKeyGapDp(this);
        fontSizeSp = KeyboardPrefs.getFontSizeSp(this);
        bottomPaddingDp = KeyboardPrefs.getBottomPaddingDp(this);
    }

    private void loadThemePrefs() {
        activeTheme = KeyboardPrefs.getActiveTheme(this);
        cornerRadiusDp = KeyboardPrefs.getKeyCornerRadiusDp(this);
        borderEnabled = KeyboardPrefs.isKeyBorderEnabled(this);
        keyOpacityPercent = KeyboardPrefs.getKeyOpacityPercent(this);
        bgBlurRadius = KeyboardPrefs.getBgBlur(this);
        bgDarknessPercent = KeyboardPrefs.getBgDarkness(this);
        hasPhotoBg = KeyboardBackgroundHelper.hasSavedPhoto(this);
    }

    private int resolvedKeyOpacity() {
        // Keep keys semi-transparent dark and readable over custom photo themes
        return hasPhotoBg ? Math.max(58, Math.min(82, keyOpacityPercent)) : keyOpacityPercent;
    }

    private void applyThemeToAllViews() {
        if (rootFrame == null || rootContainer == null) {
            return;
        }
        hasPhotoBg = KeyboardBackgroundHelper.hasSavedPhoto(this);
        int topRadius = dp(18);
        rootFrame.setTopCornerRadiusPx(topRadius);
        rootFrame.setBackground(KeyboardTheme.createKeyboardShellDrawable(activeTheme, topRadius, dp(1)));
        rootContainer.setBackgroundColor(Color.TRANSPARENT);

        if (hasPhotoBg) {
            Bitmap bmp = KeyboardBackgroundHelper.loadBackgroundBitmap(this, bgBlurRadius);
            if (bmp != null) {
                rootFrame.applyBackgroundPhoto(bmp, Math.max(bgDarknessPercent, 35));
            } else {
                hasPhotoBg = false;
                rootFrame.clearBackgroundPhoto();
            }
        } else {
            rootFrame.clearBackgroundPhoto();
        }

        if (toolbarLayout != null) {
            toolbarLayout.setBackgroundColor(hasPhotoBg
                    ? KeyboardTheme.applyOpacity(activeTheme.stripBgColor, 65)
                    : activeTheme.stripBgColor);
        }
        if (micOptionsStrip != null) {
            micOptionsStrip.setBackgroundColor(hasPhotoBg
                    ? KeyboardTheme.applyOpacity(activeTheme.keySpecialColor, 85)
                    : activeTheme.keySpecialColor);
        }
        if (toolbarDividerView != null) {
            toolbarDividerView.setBackgroundColor(
                    KeyboardTheme.applyOpacity(activeTheme.dividerColor, hasPhotoBg ? 50 : 100)
            );
        }
        if (suggestionBar != null) {
            suggestionBar.setBackgroundColor(hasPhotoBg
                    ? KeyboardTheme.applyOpacity(activeTheme.suggestionBgColor, 60)
                    : activeTheme.suggestionBgColor);
        }
        if (suggestionDivider != null) {
            suggestionDivider.setBackgroundColor(
                    KeyboardTheme.applyOpacity(activeTheme.dividerColor, hasPhotoBg ? 50 : 100)
            );
        }
        int sepColor = KeyboardTheme.applyOpacity(activeTheme.dividerColor, hasPhotoBg ? 55 : 100);
        for (View sep : suggestionSeparators) {
            sep.setBackgroundColor(sepColor);
        }
        for (int i = 0; i < 3; i++) {
            TextView tv = suggestionViews[i];
            if (tv != null) {
                tv.setTextColor(i == 1 ? activeTheme.accentColor : activeTheme.keyTextColor);
                tv.setBackground(createKeyDrawable(
                        Color.TRANSPARENT,
                        activeTheme.keyNormalPressedColor,
                        dp(Math.min(12, cornerRadiusDp))
                ));
            }
        }
        if (keyPopupText != null) {
            keyPopupText.setTextColor(activeTheme.popupTextColor);
            keyPopupText.setBackground(createRoundedDrawable(
                    activeTheme.popupBgColor,
                    activeTheme.accentColor,
                    dp(Math.min(16, cornerRadiusDp + 2))
            ));
        }
        if (stripPopupContainer != null) {
            stripPopupContainer.setBackground(createRoundedDrawable(
                    activeTheme.popupBgColor,
                    activeTheme.accentColor,
                    dp(14)
            ));
        }

        int panelOpacity = resolvedKeyOpacity();
        if (emojiPanelView != null) {
            emojiPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, panelOpacity, hasPhotoBg);
        }
        if (clipboardPanelView != null) {
            clipboardPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, panelOpacity, hasPhotoBg);
        }
        if (numpadPanelView != null) {
            numpadPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, panelOpacity, hasPhotoBg);
        }
        if (textEditPanelView != null) {
            textEditPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, panelOpacity, hasPhotoBg);
        }
        if (voicePanelView != null) {
            voicePanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, panelOpacity, hasPhotoBg);
        }
        applyOneHandThemeColors();
        updateToolbarState();
        rebuildKeyboardBody();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public View onCreateInputView() {
        loadThemePrefs();
        loadSizePrefs();
        loadTypingFeelPrefs();

        rootFrame = new KeyboardBackgroundContainer(this);
        rootFrame.setTopCornerRadiusPx(dp(18));
        rootFrame.setBackground(KeyboardTheme.createKeyboardShellDrawable(activeTheme, dp(18), dp(1)));
        rootFrame.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        oneHandRow = new LinearLayout(this);
        oneHandRow.setOrientation(LinearLayout.HORIZONTAL);
        oneHandRow.setBaselineAligned(false);
        oneHandRow.setBackgroundColor(Color.TRANSPARENT);
        rootFrame.setContentView(oneHandRow);

        oneHandLeftRail = buildOneHandSideRail(true);
        oneHandRow.addView(oneHandLeftRail, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 0.20f
        ));

        rootContainer = new LinearLayout(this);
        rootContainer.setOrientation(LinearLayout.VERTICAL);
        rootContainer.setBackgroundColor(Color.TRANSPARENT);
        oneHandRow.addView(rootContainer, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        oneHandRightRail = buildOneHandSideRail(false);
        oneHandRow.addView(oneHandRightRail, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 0.20f
        ));

        ViewCompat.setOnApplyWindowInsetsListener(rootFrame, (v, insets) -> {
            lastNavBarBottomInsetPx = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            applyRootBottomPadding();
            return insets;
        });

        initKeyPopup();
        initStripPopup();
        buildTopToolbar();
        buildMicOptionsStrip();
        buildSuggestionBar();

        keysContainer = new LinearLayout(this);
        keysContainer.setOrientation(LinearLayout.VERTICAL);
        keysContainer.setPadding(dp(4), dp(4), dp(4), dp(2));
        rootContainer.addView(keysContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        emojiPanelView = new EmojiPanelView(this, new EmojiPanelView.Listener() {
            @Override
            public void onEmojiSelected(String emoji) {
                commitDirectText(emoji);
            }

            @Override
            public void onKaomojiStickerSelected(String kaomoji) {
                commitPendingAvro();
                boolean sent = KaomojiStickerHelper.sendKaomojiSticker(
                        MyKeyboardService.this,
                        getCurrentInputConnection(),
                        currentEditorInfo,
                        kaomoji
                );
                if (!sent) {
                    commitDirectText(kaomoji);
                }
            }

            @Override
            public void onKaomojiTextSelected(String kaomoji) {
                commitPendingAvro();
                commitDirectText(kaomoji);
            }

            @Override
            public void onCloseRequested() {
                isEmojiPanel = false;
                updateToolbarState();
                rebuildKeyboardBody();
                refreshSuggestions();
            }

            @Override
            public void onAttachBackspace(TextView backspaceBtn) {
                attachBackspaceTouchListener(backspaceBtn);
            }

            @Override
            public void onHapticFeedback(View view) {
                performTapHaptic(view);
            }
        });
        emojiPanelView.setVisibility(View.GONE);
        rootContainer.addView(emojiPanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                computePanelHeightPx()
        ));

        clipboardPanelView = new ClipboardPanelView(this, new ClipboardPanelView.Listener() {
            @Override
            public void onPasteText(String text) {
                commitPendingAvro();
                commitDirectText(text);
                refreshSuggestions();
            }

            @Override
            public void onCloseRequested() {
                isClipboardPanel = false;
                updateToolbarState();
                rebuildKeyboardBody();
                refreshSuggestions();
            }

            @Override
            public void onHapticFeedback(View view) {
                performTapHaptic(view);
            }
        });
        clipboardPanelView.setVisibility(View.GONE);
        rootContainer.addView(clipboardPanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                computePanelHeightPx()
        ));

        textEditPanelView = new TextEditPanelView(this, new TextEditPanelView.Listener() {
            @Override
            public void onAction(TextEditPanelView.Action action) {
                performTextEditAction(action);
            }

            @Override
            public void onCloseRequested() {
                isTextEditPanel = false;
                updateToolbarState();
                rebuildKeyboardBody();
                refreshSuggestions();
            }

            @Override
            public void onHapticFeedback(View view) {
                performTapHaptic(view);
            }
        });
        textEditPanelView.setVisibility(View.GONE);
        rootContainer.addView(textEditPanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                computePanelHeightPx()
        ));

        voicePanelView = new VoicePanelView(this, new VoicePanelView.Listener() {
            @Override
            public void onMicCircleTapped() {
                if (voiceListening) {
                    closeVoicePanel(true);
                } else {
                    if (hasRecordAudioPermission()) {
                        voiceNoMatchRetries = 0;
                        voiceUserStopped = false;
                        startVoiceListening(true);
                    } else if (voicePanelView != null) {
                        voicePanelView.showPermissionDeniedState();
                    }
                }
            }

            @Override
            public void onDoneTapped() {
                closeVoicePanel(true);
            }

            @Override
            public void onCloseTapped() {
                closeVoicePanel(true);
            }

            @Override
            public void onDeleteLastWordTapped() {
                clearVoiceComposingInField(false);
                handleWordBackspace();
            }

            @Override
            public void onLanguageSelected(String langCode) {
                KeyboardPrefs.setVoiceLanguage(MyKeyboardService.this, langCode);
                voicePanelView.setActiveLanguage(langCode);
                voiceNoMatchRetries = 0;
                if (isVoicePanel && hasRecordAudioPermission()) {
                    commitCurrentVoicePartialIfAny();
                    voiceUserStopped = false;
                    stopVoiceListeningOnly(false);
                    startVoiceListening(true);
                }
            }

            @Override
            public void onRetryTapped() {
                if (!hasRecordAudioPermission()) {
                    voicePanelView.showPermissionDeniedState();
                    return;
                }
                voiceNoMatchRetries = 0;
                voiceUserStopped = false;
                startVoiceListening(true);
            }

            @Override
            public void onOpenPermissionSettingsTapped() {
                openAppPermissionSettings();
            }

            @Override
            public void onHapticFeedback(View view) {
                performTapHaptic(view);
            }
        });
        voicePanelView.setVisibility(View.GONE);
        rootContainer.addView(voicePanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                computePanelHeightPx()
        ));

        numpadPanelView = new NumpadPanelView(this, new NumpadPanelView.Listener() {
            @Override public void onDigitPressed(String digit) { commitDigitText(digit); }
            @Override public void onSymbolPressed(String symbol) { onPunctuationPressed(symbol); }
            @Override public void onSpacePressed() { MyKeyboardService.this.onSpacePressed(); }
            @Override public void onEnterPressed() { MyKeyboardService.this.onEnterPressed(); }
            @Override
            public void onCloseRequested() {
                isNumpadPanel = false;
                updateToolbarState();
                rebuildKeyboardBody();
                refreshSuggestions();
            }
            @Override
            public void onOpenSymbols() {
                isNumpadPanel = false;
                isSymbolsPanel = true;
                isSymbolsPage2 = false;
                updateToolbarState();
                rebuildKeyboardBody();
            }
            @Override public void onAttachBackspace(TextView backspaceBtn) { attachBackspaceTouchListener(backspaceBtn); }
            @Override public void onShowPopup(View anchor, String label) { showKeyPopup(anchor, label); }
            @Override public void onDismissPopup() { dismissKeyPopup(); }
            @Override public void onHapticFeedback(View view) { performTapHaptic(view); }
        });
        numpadPanelView.setVisibility(View.GONE);
        rootContainer.addView(numpadPanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        applyOneHandLayout();
        applyRootBottomPadding();
        applyThemeToAllViews();
        refreshSuggestions();
        return rootFrame;
    }

    private LinearLayout buildOneHandSideRail(boolean isLeftRail) {
        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setGravity(Gravity.CENTER);
        rail.setPadding(dp(4), dp(8), dp(4), dp(8));
        rail.setVisibility(View.GONE);

        TextView btnSwitch = new TextView(this);
        btnSwitch.setTag(isLeftRail ? "one_hand_switch_left" : "one_hand_switch_right");
        btnSwitch.setText(isLeftRail ? "◀" : "▶");
        btnSwitch.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        btnSwitch.setTypeface(Typeface.DEFAULT_BOLD);
        btnSwitch.setGravity(Gravity.CENTER);
        btnSwitch.setMinWidth(dp(48));
        btnSwitch.setMinHeight(dp(48));
        btnSwitch.setContentDescription(getString(R.string.cd_one_hand_switch_side));
        btnSwitch.setOnClickListener(v -> {
            performTapHaptic(v);
            KeyboardPrefs.toggleOneHandSide(this);
            oneHandSide = KeyboardPrefs.getOneHandSide(this);
            applyOneHandLayout();
        });
        LinearLayout.LayoutParams switchLp = new LinearLayout.LayoutParams(dp(48), dp(52));
        switchLp.setMargins(0, 0, 0, dp(12));
        rail.addView(btnSwitch, switchLp);

        TextView btnExit = new TextView(this);
        btnExit.setTag(isLeftRail ? "one_hand_exit_left" : "one_hand_exit_right");
        btnExit.setText("⤢");
        btnExit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        btnExit.setTypeface(Typeface.DEFAULT_BOLD);
        btnExit.setGravity(Gravity.CENTER);
        btnExit.setMinWidth(dp(48));
        btnExit.setMinHeight(dp(48));
        btnExit.setContentDescription(getString(R.string.cd_one_hand_exit));
        btnExit.setOnClickListener(v -> {
            performTapHaptic(v);
            setOneHandModeEnabled(false, true);
        });
        rail.addView(btnExit, new LinearLayout.LayoutParams(dp(48), dp(48)));

        if (isLeftRail) {
            btnLeftSwitchSide = btnSwitch;
            btnLeftExit = btnExit;
        } else {
            btnRightSwitchSide = btnSwitch;
            btnRightExit = btnExit;
        }
        return rail;
    }

    private void applyOneHandLayout() {
        if (rootContainer == null || oneHandLeftRail == null || oneHandRightRail == null) {
            return;
        }
        LinearLayout.LayoutParams contentLp = (LinearLayout.LayoutParams) rootContainer.getLayoutParams();
        if (oneHandEnabled) {
            boolean dockRight = !KeyboardPrefs.ONE_HAND_SIDE_LEFT.equals(oneHandSide);
            oneHandLeftRail.setVisibility(dockRight ? View.VISIBLE : View.GONE);
            oneHandRightRail.setVisibility(dockRight ? View.GONE : View.VISIBLE);
            if (contentLp != null) {
                contentLp.weight = 0.80f;
                contentLp.width = 0;
                rootContainer.setLayoutParams(contentLp);
            }
        } else {
            oneHandLeftRail.setVisibility(View.GONE);
            oneHandRightRail.setVisibility(View.GONE);
            if (contentLp != null) {
                contentLp.weight = 1f;
                contentLp.width = 0;
                rootContainer.setLayoutParams(contentLp);
            }
        }
        applyOneHandThemeColors();
    }

    private void applyOneHandThemeColors() {
        int railBg = hasPhotoBg
                ? KeyboardTheme.applyOpacity(activeTheme.stripBgColor, 55)
                : activeTheme.stripBgColor;
        int radius = dp(Math.min(18, Math.max(cornerRadiusDp, 10)));
        if (oneHandLeftRail != null) {
            oneHandLeftRail.setBackgroundColor(railBg);
        }
        if (oneHandRightRail != null) {
            oneHandRightRail.setBackgroundColor(railBg);
        }
        TextView[] buttons = {btnLeftSwitchSide, btnLeftExit, btnRightSwitchSide, btnRightExit};
        for (TextView btn : buttons) {
            if (btn != null) {
                btn.setBackground(createKeyDrawable(
                        activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, radius
                ));
                btn.setTextColor(activeTheme.keyTextColor);
            }
        }
    }

    private void toggleOneHandMode() {
        setOneHandModeEnabled(!oneHandEnabled, true);
    }

    private void setOneHandModeEnabled(boolean enabled, boolean showToast) {
        oneHandEnabled = enabled;
        KeyboardPrefs.setOneHandEnabled(this, enabled);
        applyOneHandLayout();
        if (showToast) {
            Toast.makeText(
                    this,
                    enabled ? R.string.one_hand_on_toast : R.string.one_hand_off_toast,
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void applyRootBottomPadding() {
        if (oneHandRow != null) {
            int customBottomPx = dp(bottomPaddingDp);
            oneHandRow.setPadding(0, dp(3), 0, Math.max(lastNavBarBottomInsetPx, dp(2)) + customBottomPx);
        }
    }

    private int computePanelHeightPx() {
        return Math.max(dp(220), scaledHeightPx(264));
    }

    private void applyPanelHeights() {
        int panelH = computePanelHeightPx();
        View[] panels = {emojiPanelView, clipboardPanelView, textEditPanelView, voicePanelView};
        for (View panel : panels) {
            if (panel != null) {
                ViewGroup.LayoutParams lp = panel.getLayoutParams();
                if (lp != null) {
                    lp.height = panelH;
                    panel.setLayoutParams(lp);
                }
            }
        }
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        this.currentEditorInfo = attribute;
        isPasswordField = KeyboardPrefs.isPasswordEditorInfo(attribute);
        consumedBackDownForPanel = false;
        resetComposingForExternalCursorMove(true);
        closeAllPanelsToLetters(true);
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        this.currentEditorInfo = info;
        isPasswordField = KeyboardPrefs.isPasswordEditorInfo(info);
        consumedBackDownForPanel = false;
        loadThemePrefs();
        loadSizePrefs();
        loadTypingFeelPrefs();
        captureCurrentClipboardItem();
        resetComposingForExternalCursorMove(true);
        closeAllPanelsToLetters(false);
        if (rootContainer != null) {
            applyOneHandLayout();
            applyRootBottomPadding();
            applyPanelHeights();
            updateAutoCapitalization(false);
            updateToolbarState();
            rebuildKeyboardBody();
            applyThemeToAllViews();
            refreshSuggestions();
        }
        commitPendingVoiceTextIfReady();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        commitPendingVoiceTextIfReady();
    }

    @Override
    public void onFinishInput() {
        super.onFinishInput();
        consumedBackDownForPanel = false;
        resetComposingForExternalCursorMove(true);
        closeAllPanelsToLetters(true);
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        consumedBackDownForPanel = false;
        cancelPendingCommaLongPress();
        repeatHandler.removeCallbacks(symbolsLongPressRunnable);
        repeatHandler.removeCallbacks(clipboardLongPressRunnable);
        repeatHandler.removeCallbacks(micLongPressRunnable);
        repeatHandler.removeCallbacks(enterLongPressRunnable);
        cancelPendingKeyLongPress();
        cancelPendingSpaceHold();
        if (numpadPanelView != null) {
            numpadPanelView.cancelPendingLongPress();
        }
        dismissKeyPopup();
        dismissStripPopup();
        stopBackspaceRepeat();
        stopVolumeCursorRepeat();
        resetComposingForExternalCursorMove(true);
        closeAllPanelsToLetters(true);
    }

    @Override
    public void onWindowHidden() {
        super.onWindowHidden();
        consumedBackDownForPanel = false;
        stopVolumeCursorRepeat();
        resetComposingForExternalCursorMove(true);
        closeAllPanelsToLetters(true);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && isInputViewShown() && hasAnyOpenOverlayPanel()) {
            consumedBackDownForPanel = true;
            if (event == null || event.getRepeatCount() == 0) {
                closeAllPanelsToLetters(true);
            }
            return true;
        }
        int dir = cursorDirectionForVolumeKey(keyCode);
        if (dir != 0 && volumeCursorEnabled && isInputViewShown()) {
            if (event == null || event.getRepeatCount() == 0) {
                startVolumeCursorRepeat(dir);
            }
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && consumedBackDownForPanel) {
            consumedBackDownForPanel = false;
            return true;
        }
        int dir = cursorDirectionForVolumeKey(keyCode);
        if (dir != 0 && (volumeCursorRepeating || (volumeCursorEnabled && isInputViewShown()))) {
            stopVolumeCursorRepeat();
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd,
                                  int newSelStart, int newSelEnd,
                                  int candidatesStart, int candidatesEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        boolean cursorOutsideComposing =
                isCursorOutsideComposing(newSelStart, newSelEnd, candidatesStart, candidatesEnd);
        boolean selectionMoved = (oldSelStart != newSelStart || oldSelEnd != newSelEnd);

        if (cursorOutsideComposing) {
            if (avroComposingBuffer.length() > 0 || hasActiveComposing
                    || (!voiceListening && (voiceHasComposing || !voiceCurrentPartial.isEmpty()))) {
                resetComposingForExternalCursorMove(false);
            } else if (selectionMoved) {
                lastSpaceTapTimeMs = 0L;
                clearSuggestionsUi();
            }
        }
        if (rootContainer != null) {
            refreshSuggestions();
        }
    }

    static boolean isCursorOutsideComposing(int newSelStart, int newSelEnd,
                                            int candidatesStart, int candidatesEnd) {
        if (candidatesStart == -1 && candidatesEnd == -1) {
            return true;
        }
        if (newSelStart != newSelEnd) {
            return true;
        }
        return newSelStart < candidatesStart || newSelEnd > candidatesEnd;
    }

    boolean hasAnyOpenOverlayPanel() {
        return isEmojiPanel || isClipboardPanel || isVoicePanel
                || isTextEditPanel || isNumpadPanel || isSymbolsPanel;
    }

    void closeAllPanelsToLetters(boolean rebuildIfReady) {
        boolean hadVoice = isVoicePanel || voiceListening;
        isEmojiPanel = false;
        isClipboardPanel = false;
        isTextEditPanel = false;
        isNumpadPanel = false;
        isSymbolsPanel = false;
        isSymbolsPage2 = false;
        isVoicePanel = false;
        if (hadVoice) {
            stopVoiceListeningAndDestroy();
        }
        if (emojiPanelView != null) {
            emojiPanelView.dismissSkinTonePopup();
            if (emojiPanelView.isInSearchMode()) {
                emojiPanelView.exitSearchMode();
            }
        }
        if (micOptionsStrip != null) {
            micOptionsStrip.setVisibility(View.GONE);
        }
        if (rebuildIfReady && rootContainer != null) {
            updateToolbarState();
            rebuildKeyboardBody();
            refreshSuggestions();
        }
    }

    private void resetComposingForExternalCursorMove(boolean clearVoiceAlways) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            ic.finishComposingText();
        }
        avroComposingBuffer.setLength(0);
        hasActiveComposing = false;
        if (clearVoiceAlways || !voiceListening) {
            voiceHasComposing = false;
            voiceCurrentPartial = "";
        }
        lastSpaceTapTimeMs = 0L;
        clearSuggestionsUi();
    }

    private void clearSuggestionsUi() {
        for (int i = 0; i < 3; i++) {
            currentSuggestions[i] = "";
            if (suggestionViews[i] != null) {
                suggestionViews[i].setText("");
                suggestionViews[i].setEnabled(false);
            }
        }
    }

    private void captureCurrentClipboardItem() {
        if (clipboardManager == null) {
            return;
        }
        try {
            if (!clipboardManager.hasPrimaryClip()) {
                return;
            }
            ClipData clip = clipboardManager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            if (text != null && text.length() > 0) {
                KeyboardPrefs.addClipboardText(this, text.toString());
                if (isClipboardPanel && clipboardPanelView != null) {
                    clipboardPanelView.post(() -> clipboardPanelView.refresh());
                }
            }
        } catch (Exception ignored) {
        }
    }

    // ---- Popups (single letter preview + long-press options strip) ----

    private void initKeyPopup() {
        keyPopupText = new TextView(this);
        keyPopupText.setTextColor(activeTheme.popupTextColor);
        keyPopupText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        keyPopupText.setTypeface(Typeface.DEFAULT_BOLD);
        keyPopupText.setGravity(Gravity.CENTER);
        keyPopupText.setBackground(createRoundedDrawable(
                activeTheme.popupBgColor,
                activeTheme.accentColor,
                dp(Math.min(16, cornerRadiusDp + 2))
        ));
        keyPopupText.setElevation(dp(8));

        keyPopupWindow = new PopupWindow(keyPopupText, dp(52), dp(60), false);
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

        int popupW = dp(52);
        int popupH = dp(60);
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

    private void initStripPopup() {
        stripPopupContainer = new LinearLayout(this);
        stripPopupContainer.setOrientation(LinearLayout.HORIZONTAL);
        stripPopupContainer.setGravity(Gravity.CENTER_VERTICAL);
        stripPopupContainer.setPadding(dp(6), dp(4), dp(6), dp(4));
        stripPopupContainer.setElevation(dp(10));
        stripPopupContainer.setBackground(createRoundedDrawable(
                activeTheme.popupBgColor,
                activeTheme.accentColor,
                dp(14)
        ));

        stripPopupWindow = new PopupWindow(stripPopupContainer,
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48), false);
        stripPopupWindow.setTouchable(false);
        stripPopupWindow.setClippingEnabled(false);
        stripPopupWindow.setAnimationStyle(0);
    }

    private void showStripPopup(View anchor, String[] options, int initialSelected) {
        if (stripPopupWindow == null || stripPopupContainer == null
                || rootContainer == null || rootContainer.getWindowToken() == null) {
            return;
        }
        stripPopupContainer.removeAllViews();
        stripPopupItems.clear();
        for (int i = 0; i < options.length; i++) {
            TextView tv = new TextView(this);
            tv.setText(options[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setMinimumWidth(dp(40));
            tv.setMinimumHeight(dp(40));
            stripPopupContainer.addView(tv, new LinearLayout.LayoutParams(dp(40), dp(40)));
            stripPopupItems.add(tv);
        }
        highlightStripPopupIndex(initialSelected);

        stripPopupContainer.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int popupW = stripPopupContainer.getMeasuredWidth();
        int popupH = dp(48);
        anchor.getLocationInWindow(popupAnchorLoc);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int x = popupAnchorLoc[0] + (anchor.getWidth() - popupW) / 2;
        x = Math.max(dp(8), Math.min(screenW - popupW - dp(8), x));
        int y = popupAnchorLoc[1] - popupH - dp(8);

        if (stripPopupWindow.isShowing()) {
            stripPopupWindow.update(x, y, popupW, popupH);
        } else {
            stripPopupWindow.showAtLocation(rootContainer, Gravity.NO_GRAVITY, x, y);
        }
    }

    private void highlightStripPopupIndex(int index) {
        for (int i = 0; i < stripPopupItems.size(); i++) {
            TextView tv = stripPopupItems.get(i);
            boolean sel = (i == index);
            if (sel) {
                tv.setBackground(createRoundedDrawable(activeTheme.accentColor, Color.TRANSPARENT, dp(10)));
                tv.setTextColor(activeTheme.accentTextColor);
            } else {
                tv.setBackground(null);
                tv.setTextColor(activeTheme.popupTextColor);
            }
        }
    }

    private void dismissStripPopup() {
        if (stripPopupWindow != null && stripPopupWindow.isShowing()) {
            stripPopupWindow.dismiss();
        }
    }

    // ---- Top Toolbar: [EN] [বাংলা] [Avro] .... [clipboard] [mic] [?123] ----

    private void buildTopToolbar() {
        toolbarLayout = new LinearLayout(this);
        toolbarLayout.setOrientation(LinearLayout.HORIZONTAL);
        toolbarLayout.setGravity(Gravity.CENTER_VERTICAL);
        toolbarLayout.setBackgroundColor(activeTheme.stripBgColor);
        toolbarLayout.setPadding(dp(6), dp(6), dp(6), dp(5));

        chipEn = createModeChip("EN", () -> switchToMode(Mode.EN));
        chipBangla = createModeChip("বাংলা", () -> switchToMode(Mode.BANGLA));
        chipAvro = createModeChip("Avro", () -> switchToMode(Mode.AVRO));

        toolbarLayout.addView(chipEn);
        toolbarLayout.addView(chipBangla);
        toolbarLayout.addView(chipAvro);

        // Flexible spacer pushes action icons to the right
        toolbarLayout.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        // Incognito active indicator icon (visible only when ON)
        ivIncognitoBadge = new ImageView(this);
        ivIncognitoBadge.setImageResource(R.drawable.ic_outline_incognito);
        ivIncognitoBadge.setColorFilter(activeTheme.accentColor, PorterDuff.Mode.SRC_IN);
        ivIncognitoBadge.setContentDescription(getString(R.string.cd_incognito_active));
        ivIncognitoBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams incLp = new LinearLayout.LayoutParams(dp(20), dp(20));
        incLp.setMargins(0, 0, dp(4), 0);
        toolbarLayout.addView(ivIncognitoBadge, incLp);

        // Clipboard outline icon (tap = clipboard, long-press = Text Edit Panel)
        btnClipboardToggle = createToolbarIconButton(R.drawable.ic_outline_clipboard,
                getString(R.string.cd_clipboard));
        btnClipboardToggle.setTag("toolbar_clipboard_button");
        ivClipboardIcon = (ImageView) btnClipboardToggle.getChildAt(0);
        btnClipboardToggle.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    clipboardLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    repeatHandler.removeCallbacks(clipboardLongPressRunnable);
                    repeatHandler.postDelayed(clipboardLongPressRunnable, CLIPBOARD_EDIT_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(clipboardLongPressRunnable);
                    animateKeyUp(v);
                    if (!clipboardLongPressTriggered) {
                        commitPendingAvro();
                        captureCurrentClipboardItem();
                        isEmojiPanel = false;
                        isSymbolsPanel = false;
                        isNumpadPanel = false;
                        isTextEditPanel = false;
                        closeVoiceIfOpenNoRebuild();
                        isClipboardPanel = !isClipboardPanel;
                        updateToolbarState();
                        rebuildKeyboardBody();
                        refreshSuggestions();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(clipboardLongPressRunnable);
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
        toolbarLayout.addView(btnClipboardToggle);

        // Mic outline icon (tap = voice typing, long-press = language & incognito strip)
        btnMicToggle = createToolbarIconButton(R.drawable.ic_outline_mic,
                getString(R.string.cd_voice_mic));
        btnMicToggle.setTag("toolbar_voice_mic_button");
        ivMicIcon = (ImageView) btnMicToggle.getChildAt(0);
        btnMicToggle.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    micLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    repeatHandler.removeCallbacks(micLongPressRunnable);
                    repeatHandler.postDelayed(micLongPressRunnable, MIC_OPTIONS_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(micLongPressRunnable);
                    animateKeyUp(v);
                    if (!micLongPressTriggered) {
                        onMicButtonTapped();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(micLongPressRunnable);
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
        toolbarLayout.addView(btnMicToggle);

        // ?123 button (tap = symbols, long-press = numpad)
        btnSymbolsToggle = new TextView(this);
        btnSymbolsToggle.setText("?123");
        btnSymbolsToggle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        btnSymbolsToggle.setTypeface(Typeface.DEFAULT_BOLD);
        btnSymbolsToggle.setGravity(Gravity.CENTER);
        btnSymbolsToggle.setSingleLine(true);
        btnSymbolsToggle.setPadding(dp(8), dp(4), dp(8), dp(4));
        btnSymbolsToggle.setMinWidth(dp(44));
        btnSymbolsToggle.setMinHeight(dp(34));
        btnSymbolsToggle.setContentDescription(getString(R.string.cd_symbols));
        LinearLayout.LayoutParams symLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
        symLp.setMargins(dp(3), 0, 0, 0);
        btnSymbolsToggle.setLayoutParams(symLp);
        btnSymbolsToggle.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    symbolsLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    repeatHandler.removeCallbacks(symbolsLongPressRunnable);
                    repeatHandler.postDelayed(symbolsLongPressRunnable, SYMBOLS_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(symbolsLongPressRunnable);
                    animateKeyUp(v);
                    if (!symbolsLongPressTriggered) {
                        toggleSymbolsPanel();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(symbolsLongPressRunnable);
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
        toolbarLayout.addView(btnSymbolsToggle);

        rootContainer.addView(toolbarLayout, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        toolbarDividerView = new View(this);
        toolbarDividerView.setBackgroundColor(activeTheme.dividerColor);
        rootContainer.addView(toolbarDividerView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        ));

        updateToolbarState();
    }

    private void buildMicOptionsStrip() {
        micOptionsStrip = new LinearLayout(this);
        micOptionsStrip.setOrientation(LinearLayout.HORIZONTAL);
        micOptionsStrip.setGravity(Gravity.CENTER_VERTICAL);
        micOptionsStrip.setPadding(dp(8), dp(5), dp(8), dp(5));
        micOptionsStrip.setVisibility(View.GONE);

        tvVoiceLangOption = new TextView(this);
        tvVoiceLangOption.setTag("mic_opt_voice_lang");
        tvVoiceLangOption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvVoiceLangOption.setTypeface(Typeface.DEFAULT_BOLD);
        tvVoiceLangOption.setGravity(Gravity.CENTER);
        tvVoiceLangOption.setMinHeight(dp(34));
        tvVoiceLangOption.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvVoiceLangOption.setOnClickListener(v -> {
            performTapHaptic(v);
            toggleVoiceLanguage();
            refreshMicOptionsStrip();
        });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, dp(34), 1f);
        l1.setMargins(0, 0, dp(4), 0);
        micOptionsStrip.addView(tvVoiceLangOption, l1);

        tvIncognitoOption = new TextView(this);
        tvIncognitoOption.setTag("mic_opt_incognito");
        tvIncognitoOption.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvIncognitoOption.setTypeface(Typeface.DEFAULT_BOLD);
        tvIncognitoOption.setGravity(Gravity.CENTER);
        tvIncognitoOption.setMinHeight(dp(34));
        tvIncognitoOption.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvIncognitoOption.setOnClickListener(v -> {
            performTapHaptic(v);
            incognitoEnabled = KeyboardPrefs.toggleIncognito(this);
            Toast.makeText(this,
                    incognitoEnabled ? R.string.incognito_on_toast : R.string.incognito_off_toast,
                    Toast.LENGTH_SHORT).show();
            refreshMicOptionsStrip();
            updateToolbarState();
        });
        LinearLayout.LayoutParams l2 = new LinearLayout.LayoutParams(0, dp(34), 1f);
        l2.setMargins(dp(4), 0, dp(4), 0);
        micOptionsStrip.addView(tvIncognitoOption, l2);

        TextView btnCloseStrip = new TextView(this);
        btnCloseStrip.setText("✕");
        btnCloseStrip.setTextColor(activeTheme.keyHintColor);
        btnCloseStrip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnCloseStrip.setGravity(Gravity.CENTER);
        btnCloseStrip.setMinWidth(dp(34));
        btnCloseStrip.setMinHeight(dp(34));
        btnCloseStrip.setOnClickListener(v -> micOptionsStrip.setVisibility(View.GONE));
        micOptionsStrip.addView(btnCloseStrip, new LinearLayout.LayoutParams(dp(34), dp(34)));

        rootContainer.addView(micOptionsStrip, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
    }

    private void toggleMicOptionsStrip() {
        if (micOptionsStrip == null) {
            return;
        }
        if (micOptionsStrip.getVisibility() == View.VISIBLE) {
            micOptionsStrip.setVisibility(View.GONE);
        } else {
            refreshMicOptionsStrip();
            micOptionsStrip.setVisibility(View.VISIBLE);
        }
    }

    private void refreshMicOptionsStrip() {
        if (tvVoiceLangOption == null || tvIncognitoOption == null) {
            return;
        }
        boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(KeyboardPrefs.getVoiceLanguage(this));
        tvVoiceLangOption.setText(isBn ? R.string.voice_menu_lang_bn : R.string.voice_menu_lang_en);
        tvVoiceLangOption.setTextColor(activeTheme.keyTextColor);
        tvVoiceLangOption.setBackground(createKeyDrawable(
                activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, dp(10)));

        tvIncognitoOption.setText(incognitoEnabled ? R.string.incognito_menu_on : R.string.incognito_menu_off);
        tvIncognitoOption.setTextColor(incognitoEnabled ? activeTheme.accentTextColor : activeTheme.keyTextColor);
        tvIncognitoOption.setBackground(createKeyDrawable(
                incognitoEnabled ? activeTheme.accentColor : activeTheme.keyNormalColor,
                incognitoEnabled ? activeTheme.accentPressedColor : activeTheme.keyNormalPressedColor,
                dp(10)));
    }

    private TextView createModeChip(String label, Runnable onClick) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setMinHeight(dp(32));
        chip.setPadding(dp(11), dp(4), dp(11), dp(4));
        chip.setContentDescription(getString(R.string.cd_mode_switch) + " " + label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(32));
        lp.setMargins(0, 0, dp(4), 0);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            performTapHaptic(v);
            onClick.run();
        });
        return chip;
    }

    private FrameLayout createToolbarIconButton(int drawableRes, String contentDesc) {
        FrameLayout frame = new FrameLayout(this);
        frame.setContentDescription(contentDesc);
        frame.setClickable(true);
        frame.setFocusable(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(40), dp(34));
        lp.setMargins(dp(2), 0, dp(2), 0);
        frame.setLayoutParams(lp);

        ImageView iv = new ImageView(this);
        iv.setImageResource(drawableRes);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        FrameLayout.LayoutParams iconLp = new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER);
        frame.addView(iv, iconLp);
        return frame;
    }

    private void buildSuggestionBar() {
        suggestionBar = new LinearLayout(this);
        suggestionBar.setOrientation(LinearLayout.HORIZONTAL);
        suggestionBar.setGravity(Gravity.CENTER_VERTICAL);
        suggestionBar.setBackgroundColor(activeTheme.suggestionBgColor);
        suggestionBar.setPadding(dp(4), dp(2), dp(4), dp(2));
        suggestionSeparators.clear();

        for (int i = 0; i < 3; i++) {
            final int slotIndex = i;
            TextView tv = new TextView(this);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setEllipsize(TextUtils.TruncateAt.END);
            tv.setMinHeight(dp(42));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, i == 1 ? 15 : 14);
            tv.setTypeface(i == 1 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setTextColor(i == 1 ? activeTheme.accentColor : activeTheme.keyTextColor);
            tv.setBackground(createKeyDrawable(
                    Color.TRANSPARENT,
                    activeTheme.keyNormalPressedColor,
                    dp(Math.min(12, cornerRadiusDp))
            ));
            tv.setContentDescription(getString(R.string.cd_suggestion));
            tv.setOnClickListener(v -> onSuggestionClicked(slotIndex, v));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(42), 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            suggestionBar.addView(tv, lp);
            suggestionViews[i] = tv;

            if (i < 2) {
                View sep = new View(this);
                sep.setBackgroundColor(activeTheme.dividerColor);
                suggestionBar.addView(sep, new LinearLayout.LayoutParams(dp(1), dp(20)));
                suggestionSeparators.add(sep);
            }
        }

        // Exact 46dp suggestion row height
        rootContainer.addView(suggestionBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
        ));

        suggestionDivider = new View(this);
        suggestionDivider.setBackgroundColor(activeTheme.dividerColor);
        rootContainer.addView(suggestionDivider, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(1)
        ));
    }

    private void onSuggestionClicked(int index, View view) {
        if (index < 0 || index >= currentSuggestions.length) {
            return;
        }
        String word = AvroParser.stripTrailingHasant(currentSuggestions[index]);
        if (word.isEmpty()) {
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
        if (!suggestionsEnabled || isPasswordField) {
            for (int i = 0; i < 3; i++) {
                currentSuggestions[i] = "";
                if (suggestionViews[i] != null) {
                    suggestionViews[i].setText("");
                    suggestionViews[i].setEnabled(false);
                }
            }
            return;
        }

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

        List<KeyboardPrefs.LearnedWord> learnedWords = KeyboardPrefs.getLearnedWords(this);
        String[] next = SuggestionEngine.getSuggestions(currentMode, currentWord, previousWord, learnedWords);
        boolean changed = false;
        for (int i = 0; i < 3; i++) {
            String text = (next != null && i < next.length && next[i] != null) ? next[i] : "";
            if (!text.equals(currentSuggestions[i])) {
                changed = true;
            }
            currentSuggestions[i] = text;
            if (suggestionViews[i] != null) {
                suggestionViews[i].setText(text);
                suggestionViews[i].setEnabled(!text.isEmpty());
            }
        }
        if (changed && suggestionBar != null && suggestionBar.getVisibility() == View.VISIBLE) {
            suggestionBar.animate().cancel();
            suggestionBar.setAlpha(0.7f);
            suggestionBar.animate().alpha(1f).setDuration(SUGGESTION_FADE_MS).start();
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
        while (start > 0 && isWordChar(text.charAt(start - 1))) {
            start--;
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
        return Character.isLetterOrDigit(c) || c == '\'' || (c >= '\u0980' && c <= '\u09FF');
    }

    private void updateToolbarState() {
        boolean anyOverlay = isSymbolsPanel || isEmojiPanel || isClipboardPanel || isTextEditPanel || isVoicePanel;
        styleModeChip(chipEn, currentMode == Mode.EN && !anyOverlay);
        styleModeChip(chipBangla, currentMode == Mode.BANGLA && !anyOverlay);
        styleModeChip(chipAvro, currentMode == Mode.AVRO && !anyOverlay);

        int iconTint = activeTheme.isLight ? Color.parseColor("#FF0F172A") : Color.WHITE;
        if (ivClipboardIcon != null) {
            ivClipboardIcon.setColorFilter((isClipboardPanel || isTextEditPanel) ? activeTheme.accentColor : iconTint,
                    PorterDuff.Mode.SRC_IN);
        }
        if (ivMicIcon != null) {
            ivMicIcon.setColorFilter((isVoicePanel || incognitoEnabled) ? activeTheme.accentColor : iconTint,
                    PorterDuff.Mode.SRC_IN);
        }
        if (ivIncognitoBadge != null) {
            ivIncognitoBadge.setColorFilter(activeTheme.accentColor, PorterDuff.Mode.SRC_IN);
            ivIncognitoBadge.setVisibility(incognitoEnabled ? View.VISIBLE : View.GONE);
        }
        if (btnClipboardToggle != null) {
            btnClipboardToggle.setBackground(createKeyDrawable(
                    (isClipboardPanel || isTextEditPanel) ? KeyboardTheme.applyOpacity(activeTheme.accentColor, 24) : Color.TRANSPARENT,
                    activeTheme.keySpecialPressedColor, dp(10)));
        }
        if (btnMicToggle != null) {
            btnMicToggle.setBackground(createKeyDrawable(
                    isVoicePanel ? KeyboardTheme.applyOpacity(activeTheme.accentColor, 24) : Color.TRANSPARENT,
                    activeTheme.keySpecialPressedColor, dp(10)));
        }

        boolean symOrNumpad = isSymbolsPanel || isNumpadPanel;
        if (btnSymbolsToggle != null) {
            btnSymbolsToggle.setText(symOrNumpad ? "ABC" : "?123");
            btnSymbolsToggle.setTextColor(symOrNumpad ? activeTheme.accentTextColor : activeTheme.keyTextColor);
            btnSymbolsToggle.setBackground(createKeyDrawable(
                    symOrNumpad ? activeTheme.accentColor : activeTheme.keySpecialColor,
                    symOrNumpad ? activeTheme.accentPressedColor : activeTheme.keySpecialPressedColor,
                    dp(14)));
        }

        boolean showSuggestions = suggestionsEnabled && !isPasswordField && !isEmojiPanel
                && !isClipboardPanel && !isTextEditPanel && !isNumpadPanel && !isVoicePanel;
        if (suggestionBar != null) {
            suggestionBar.setVisibility(showSuggestions ? View.VISIBLE : View.GONE);
        }
        if (suggestionDivider != null) {
            suggestionDivider.setVisibility(showSuggestions ? View.VISIBLE : View.GONE);
        }
    }

    private void styleModeChip(TextView chip, boolean active) {
        if (chip == null) {
            return;
        }
        int radius = dp(16);
        if (active) {
            chip.setBackground(createKeyDrawable(activeTheme.accentColor, activeTheme.accentPressedColor, radius));
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackground(createKeyDrawable(Color.TRANSPARENT, activeTheme.keySpecialPressedColor, radius));
            chip.setTextColor(activeTheme.keyHintColor);
        }
    }

    private void toggleSymbolsPanel() {
        commitPendingAvro();
        closeVoiceIfOpenNoRebuild();
        isEmojiPanel = false;
        isClipboardPanel = false;
        isTextEditPanel = false;
        if (isNumpadPanel || isSymbolsPanel) {
            isNumpadPanel = false;
            isSymbolsPanel = false;
            isSymbolsPage2 = false;
        } else {
            isSymbolsPanel = true;
            isSymbolsPage2 = false;
        }
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    private void openNumpadPanel() {
        commitPendingAvro();
        closeVoiceIfOpenNoRebuild();
        isEmojiPanel = false;
        isClipboardPanel = false;
        isTextEditPanel = false;
        isSymbolsPanel = false;
        isSymbolsPage2 = false;
        isNumpadPanel = true;
        updateToolbarState();
        rebuildKeyboardBody();
    }

    private void openTextEditPanel() {
        commitPendingAvro();
        closeVoiceIfOpenNoRebuild();
        isEmojiPanel = false;
        isClipboardPanel = false;
        isSymbolsPanel = false;
        isNumpadPanel = false;
        isTextEditPanel = !isTextEditPanel;
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    private void performTextEditAction(TextEditPanelView.Action action) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        switch (action) {
            case SELECT_ALL:
                ic.performContextMenuAction(android.R.id.selectAll);
                break;
            case COPY:
                ic.performContextMenuAction(android.R.id.copy);
                Toast.makeText(this, R.string.clipboard_copied_toast, Toast.LENGTH_SHORT).show();
                break;
            case CUT:
                ic.performContextMenuAction(android.R.id.cut);
                break;
            case PASTE:
                ic.performContextMenuAction(android.R.id.paste);
                break;
            case UNDO:
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    ic.performContextMenuAction(android.R.id.undo);
                } else {
                    ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON));
                    ic.sendKeyEvent(new KeyEvent(0, 0, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_Z, 0, KeyEvent.META_CTRL_ON));
                }
                break;
        }
    }

    private void switchToMode(Mode newMode) {
        commitPendingAvro();
        closeVoiceIfOpenNoRebuild();
        currentMode = newMode;
        isShifted = false;
        isCapsLocked = false;
        isSymbolsPanel = false;
        isSymbolsPage2 = false;
        isEmojiPanel = false;
        isClipboardPanel = false;
        isTextEditPanel = false;
        updateAutoCapitalization(false);
        updateToolbarState();
        rebuildKeyboardBody();
        if (keysContainer != null) {
            keysContainer.animate().cancel();
            keysContainer.setAlpha(0.55f);
            keysContainer.animate().alpha(1f).setDuration(MODE_FADE_MS).start();
        }
        refreshSuggestions();
    }

    // ---- Voice Typing (Continuous Live SpeechRecognizer + RecognizerIntent Fallback) ----

    private final Runnable voiceSilenceCommitRunnable = () -> {
        if (!isVoicePanel || !voiceListening) {
            return;
        }
        if (voiceCurrentPartial != null && !voiceCurrentPartial.trim().isEmpty()) {
            commitVoiceUtterance(voiceCurrentPartial);
            if (voicePanelView != null) {
                voicePanelView.setSlowPulse(true);
            }
        } else if (voicePanelView != null) {
            voicePanelView.setSlowPulse(true);
        }
    };

    private final Runnable voiceRestartRunnable = () -> {
        if (!isVoicePanel || voiceUserStopped || !isInputViewShown()) {
            return;
        }
        startVoiceListening(false);
    };

    static void deliverVoiceResultIfActive() {
        WeakReference<MyKeyboardService> ref = activeServiceRef;
        MyKeyboardService service = ref != null ? ref.get() : null;
        if (service != null) {
            service.repeatHandler.post(service::commitPendingVoiceTextIfReady);
        }
    }

    private void commitPendingVoiceTextIfReady() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        String spoken = KeyboardPrefs.consumePendingVoiceText(this);
        if (spoken == null || spoken.isEmpty()) {
            return;
        }
        commitPendingAvro();
        commitVoiceUtterance(spoken);
        refreshSuggestions();
    }

    private boolean hasRecordAudioPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void onMicButtonTapped() {
        if (isVoicePanel) {
            closeVoicePanel(true);
            return;
        }
        commitPendingAvro();
        if (micOptionsStrip != null) {
            micOptionsStrip.setVisibility(View.GONE);
        }
        openVoicePanel();
    }

    private void openVoicePanel() {
        // Fallback to RecognizerIntent screen if device lacks SpeechRecognizer service
        boolean recognizerAvailable = false;
        try {
            recognizerAvailable = SpeechRecognizer.isRecognitionAvailable(this);
        } catch (Exception ignored) {
            recognizerAvailable = false;
        }
        if (!recognizerAvailable && hasRecordAudioPermission()) {
            launchFallbackVoiceIntent();
            return;
        }
        if (!recognizerAvailable && !hasRecordAudioPermission()) {
            // Still allow opening panel with clear permission button if permission missing
            showVoicePanelUi();
            if (voicePanelView != null) {
                voicePanelView.showPermissionDeniedState();
            }
            return;
        }

        showVoicePanelUi();
        voiceNoMatchRetries = 0;
        voiceUserStopped = false;
        voiceCurrentPartial = "";
        voiceLastFinal = "";
        if (voicePanelView != null) {
            voicePanelView.setActiveLanguage(KeyboardPrefs.getVoiceLanguage(this));
            voicePanelView.setPartialPreview("");
        }

        if (!hasRecordAudioPermission()) {
            if (voicePanelView != null) {
                voicePanelView.showPermissionDeniedState();
            }
            return;
        }
        startVoiceListening(true);
    }

    private void showVoicePanelUi() {
        isEmojiPanel = false;
        isClipboardPanel = false;
        isTextEditPanel = false;
        isSymbolsPanel = false;
        isNumpadPanel = false;
        isVoicePanel = true;
        updateToolbarState();
        rebuildKeyboardBody();
    }

    private void launchFallbackVoiceIntent() {
        try {
            Intent intent = new Intent(this, VoiceInputActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.voice_activity_not_found, Toast.LENGTH_LONG).show();
        }
    }

    private void openAppPermissionSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.voice_status_permission_needed, Toast.LENGTH_LONG).show();
        }
    }

    private void setVoiceKeepAwake(boolean awake) {
        if (rootFrame != null) {
            rootFrame.setKeepScreenOn(awake);
        }
        if (voicePanelView != null) {
            voicePanelView.setKeepScreenOn(awake);
        }
    }

    private void startVoiceListening(boolean resetUi) {
        if (!isVoicePanel || !hasRecordAudioPermission()) {
            return;
        }
        repeatHandler.removeCallbacks(voiceRestartRunnable);
        repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
        voiceUserStopped = false;

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
                speechRecognizer.setRecognitionListener(voiceRecognitionListener);
            }
        } catch (Exception e) {
            closeVoicePanel(false);
            launchFallbackVoiceIntent();
            return;
        }

        String lang = KeyboardPrefs.getVoiceLanguage(this);
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
        intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);

        try {
            voiceListening = true;
            setVoiceKeepAwake(true);
            if (voicePanelView != null) {
                voicePanelView.setActiveLanguage(lang);
                voicePanelView.setListeningState(true);
                voicePanelView.setSlowPulse(false);
                if (resetUi) {
                    voicePanelView.clearActionPill();
                }
            }
            speechRecognizer.startListening(intent);
        } catch (Exception e) {
            voiceListening = false;
            setVoiceKeepAwake(false);
            destroySpeechRecognizer();
            if (voicePanelView != null) {
                voicePanelView.showRetryError(getString(R.string.voice_status_audio_error));
            }
        }
    }

    private void stopVoiceListeningOnly(boolean showStopped) {
        repeatHandler.removeCallbacks(voiceRestartRunnable);
        repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
        voiceListening = false;
        setVoiceKeepAwake(false);
        if (speechRecognizer != null) {
            try {
                speechRecognizer.stopListening();
            } catch (Exception ignored) {
            }
            try {
                speechRecognizer.cancel();
            } catch (Exception ignored) {
            }
        }
        if (showStopped && voicePanelView != null) {
            voicePanelView.showStoppedState();
        }
    }

    private void destroySpeechRecognizer() {
        if (speechRecognizer != null) {
            try {
                speechRecognizer.cancel();
            } catch (Exception ignored) {
            }
            try {
                speechRecognizer.destroy();
            } catch (Exception ignored) {
            }
            speechRecognizer = null;
        }
    }

    private void stopVoiceListeningAndDestroy() {
        voiceUserStopped = true;
        stopVoiceListeningOnly(false);
        destroySpeechRecognizer();
    }

    private void closeVoiceIfOpenNoRebuild() {
        if (isVoicePanel || voiceListening) {
            voiceUserStopped = true;
            commitCurrentVoicePartialIfAny();
            stopVoiceListeningAndDestroy();
            isVoicePanel = false;
        }
    }

    private void closeVoicePanel(boolean commitPartial) {
        voiceUserStopped = true;
        if (commitPartial) {
            commitCurrentVoicePartialIfAny();
        } else {
            clearVoiceComposingInField(false);
        }
        stopVoiceListeningAndDestroy();
        isVoicePanel = false;
        if (voicePanelView != null) {
            voicePanelView.showStoppedState();
        }
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    private void commitCurrentVoicePartialIfAny() {
        repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
        if (voiceCurrentPartial != null && !voiceCurrentPartial.trim().isEmpty()) {
            String pending = voiceCurrentPartial;
            voiceCurrentPartial = "";
            commitVoiceUtterance(pending);
        } else {
            clearVoiceComposingInField(true);
        }
    }

    private void clearVoiceComposingInField(boolean finishOnly) {
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && voiceHasComposing) {
            if (finishOnly) {
                ic.finishComposingText();
            } else {
                ic.commitText("", 1);
                ic.finishComposingText();
            }
        }
        voiceHasComposing = false;
        voiceCurrentPartial = "";
    }

    private void scheduleVoiceRestart(long delayMs) {
        if (!isVoicePanel || voiceUserStopped || !isInputViewShown()) {
            return;
        }
        repeatHandler.removeCallbacks(voiceRestartRunnable);
        repeatHandler.postDelayed(voiceRestartRunnable, delayMs);
    }

    private void commitVoiceUtterance(String rawText) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || rawText == null || rawText.trim().isEmpty()) {
            voiceCurrentPartial = "";
            return;
        }

        String lang = KeyboardPrefs.getVoiceLanguage(this);
        boolean isBangla = KeyboardPrefs.isBanglaVoiceLanguage(lang);

        ic.beginBatchEdit();
        if (voiceHasComposing) {
            ic.commitText("", 1);
            ic.finishComposingText();
            voiceHasComposing = false;
        }
        voiceCurrentPartial = "";

        CharSequence before = ic.getTextBeforeCursor(32, 0);
        boolean capStart = !isBangla && autoCapitalEnabled && VoiceTextProcessor.shouldCapitalizeAfter(before);
        List<VoiceTextProcessor.Action> actions =
                VoiceTextProcessor.processUtterance(rawText, isBangla, capStart);

        StringBuilder previewSb = new StringBuilder();
        for (VoiceTextProcessor.Action action : actions) {
            switch (action.type) {
                case COMMIT_TEXT: {
                    CharSequence curBefore = ic.getTextBeforeCursor(16, 0);
                    String prefix = VoiceTextProcessor.computeCommitPrefixSpace(curBefore);
                    ic.commitText(prefix + action.text + " ", 1);
                    if (previewSb.length() > 0) {
                        previewSb.append(' ');
                    }
                    previewSb.append(action.text);
                    break;
                }
                case COMMIT_PUNCTUATION: {
                    CharSequence curBefore = ic.getTextBeforeCursor(2, 0);
                    if (curBefore != null && curBefore.length() > 0
                            && curBefore.charAt(curBefore.length() - 1) == ' ') {
                        ic.deleteSurroundingText(1, 0);
                    }
                    ic.commitText(action.text + " ", 1);
                    previewSb.append(action.text);
                    break;
                }
                case NEW_LINE:
                    ic.commitText("\n", 1);
                    break;
                case SPACE:
                    ic.commitText(" ", 1);
                    break;
                case DELETE_LAST_WORD:
                    ic.endBatchEdit();
                    handleWordBackspace();
                    ic.beginBatchEdit();
                    break;
                case CLEAR_ALL:
                    clearAllTextInField(ic);
                    previewSb.setLength(0);
                    break;
            }
        }
        ic.endBatchEdit();

        String shown = previewSb.toString().trim();
        if (!shown.isEmpty()) {
            voiceLastFinal = shown;
            if (voicePanelView != null) {
                voicePanelView.setFinalPreview(shown);
            }
        } else if (voicePanelView != null) {
            voicePanelView.setPartialPreview("");
        }
        lastSpaceTapTimeMs = 0L;
        updateAutoCapitalization(false);
    }

    private void clearAllTextInField(InputConnection ic) {
        if (ic == null) {
            return;
        }
        try {
            ExtractedText extracted = ic.getExtractedText(new ExtractedTextRequest(), 0);
            if (extracted != null && extracted.text != null) {
                ic.setSelection(0, extracted.text.length());
                ic.commitText("", 1);
                return;
            }
        } catch (Exception ignored) {
        }
        try {
            ic.performContextMenuAction(android.R.id.selectAll);
            ic.commitText("", 1);
        } catch (Exception ignored) {
        }
    }

    private final RecognitionListener voiceRecognitionListener = new RecognitionListener() {
        @Override
        public void onReadyForSpeech(Bundle params) {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            voiceListening = true;
            setVoiceKeepAwake(true);
            if (voicePanelView != null) {
                voicePanelView.setListeningState(true);
            }
        }

        @Override
        public void onBeginningOfSpeech() {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            if (voicePanelView != null) {
                voicePanelView.setSlowPulse(false);
            }
        }

        @Override
        public void onRmsChanged(float rmsdB) {
            if (isVoicePanel && voiceListening && voicePanelView != null) {
                voicePanelView.updateRms(rmsdB);
            }
        }

        @Override
        public void onBufferReceived(byte[] buffer) {
        }

        @Override
        public void onEndOfSpeech() {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            if (voicePanelView != null) {
                voicePanelView.setSlowPulse(true);
            }
        }

        @Override
        public void onError(int error) {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
            voiceListening = false;

            if (error == SpeechRecognizer.ERROR_CLIENT) {
                // Usually caused by intentional cancel/restart — ignore silently
                return;
            }

            if (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                if (voiceCurrentPartial != null && !voiceCurrentPartial.trim().isEmpty()) {
                    commitVoiceUtterance(voiceCurrentPartial);
                    voiceNoMatchRetries = 0;
                    scheduleVoiceRestart(VOICE_RESTART_DELAY_MS);
                    return;
                }
                if (voiceNoMatchRetries < VOICE_MAX_SILENT_RETRIES) {
                    voiceNoMatchRetries++;
                    scheduleVoiceRestart(VOICE_RESTART_DELAY_MS);
                } else {
                    setVoiceKeepAwake(false);
                    destroySpeechRecognizer();
                    if (voicePanelView != null) {
                        voicePanelView.showRetryError(getString(R.string.voice_status_not_understood));
                    }
                }
                return;
            }

            if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                setVoiceKeepAwake(false);
                destroySpeechRecognizer();
                if (voicePanelView != null) {
                    voicePanelView.showPermissionDeniedState();
                }
                return;
            }

            if (error == SpeechRecognizer.ERROR_NETWORK || error == SpeechRecognizer.ERROR_NETWORK_TIMEOUT) {
                setVoiceKeepAwake(false);
                destroySpeechRecognizer();
                if (voicePanelView != null) {
                    voicePanelView.showRetryError(getString(R.string.voice_status_network_error));
                }
                return;
            }

            if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) {
                destroySpeechRecognizer();
                if (voiceNoMatchRetries < VOICE_MAX_SILENT_RETRIES) {
                    voiceNoMatchRetries++;
                    scheduleVoiceRestart(VOICE_RESTART_BUSY_MS);
                } else {
                    setVoiceKeepAwake(false);
                    if (voicePanelView != null) {
                        voicePanelView.showRetryError(getString(R.string.voice_status_busy_error));
                    }
                }
                return;
            }

            setVoiceKeepAwake(false);
            destroySpeechRecognizer();
            int msgRes = (error == SpeechRecognizer.ERROR_AUDIO)
                    ? R.string.voice_status_audio_error
                    : R.string.voice_status_server_error;
            if (voicePanelView != null) {
                voicePanelView.showRetryError(getString(msgRes));
            }
        }

        @Override
        public void onResults(Bundle results) {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
            voiceListening = false;
            voiceNoMatchRetries = 0;

            ArrayList<String> matches = results != null
                    ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    : null;
            if (matches != null && !matches.isEmpty() && matches.get(0) != null
                    && !matches.get(0).trim().isEmpty()) {
                commitVoiceUtterance(matches.get(0));
            } else if (voiceCurrentPartial != null && !voiceCurrentPartial.trim().isEmpty()) {
                commitVoiceUtterance(voiceCurrentPartial);
            } else {
                clearVoiceComposingInField(true);
            }

            // Automatically restart listening for continuous paragraph dictation
            if (voicePanelView != null) {
                voicePanelView.setSlowPulse(false);
            }
            scheduleVoiceRestart(VOICE_RESTART_AFTER_FINAL_MS);
        }

        @Override
        public void onPartialResults(Bundle partialResults) {
            if (!isVoicePanel || voiceUserStopped) {
                return;
            }
            ArrayList<String> matches = partialResults != null
                    ? partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    : null;
            if (matches == null || matches.isEmpty() || matches.get(0) == null) {
                return;
            }
            String partial = matches.get(0).trim();
            if (partial.isEmpty()) {
                return;
            }
            voiceCurrentPartial = partial;
            voiceNoMatchRetries = 0;

            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                CharSequence curBefore = ic.getTextBeforeCursor(16, 0);
                boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(KeyboardPrefs.getVoiceLanguage(MyKeyboardService.this));
                String displayPartial = (!isBn && autoCapitalEnabled && VoiceTextProcessor.shouldCapitalizeAfter(curBefore))
                        ? VoiceTextProcessor.applySmartCapitalization(partial, true)
                        : partial;
                ic.setComposingText(displayPartial, 1);
                voiceHasComposing = true;
                if (voicePanelView != null) {
                    voicePanelView.setPartialPreview(displayPartial);
                    voicePanelView.setSlowPulse(false);
                }
            } else if (voicePanelView != null) {
                voicePanelView.setPartialPreview(partial);
                voicePanelView.setSlowPulse(false);
            }

            // Reset 2.5s silence timer on every live partial update
            repeatHandler.removeCallbacks(voiceSilenceCommitRunnable);
            repeatHandler.postDelayed(voiceSilenceCommitRunnable, VOICE_SILENCE_COMMIT_MS);
        }

        @Override
        public void onEvent(int eventType, Bundle params) {
        }
    };

    private void toggleVoiceLanguage() {
        String nextLang = KeyboardPrefs.toggleVoiceLanguage(this);
        boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(nextLang);
        Toast.makeText(
                this,
                isBn ? R.string.voice_lang_switched_bn : R.string.voice_lang_switched_en,
                Toast.LENGTH_SHORT
        ).show();
        if (voicePanelView != null) {
            voicePanelView.setActiveLanguage(nextLang);
        }
        if (isVoicePanel && hasRecordAudioPermission()) {
            commitCurrentVoicePartialIfAny();
            voiceNoMatchRetries = 0;
            stopVoiceListeningOnly(false);
            startVoiceListening(true);
        }
    }

    // ---- Body builder ----

    private void rebuildKeyboardBody() {
        if (keysContainer == null || emojiPanelView == null
                || clipboardPanelView == null || numpadPanelView == null
                || textEditPanelView == null || voicePanelView == null) {
            return;
        }

        cancelPendingKeyLongPress();
        numpadPanelView.cancelPendingLongPress();
        dismissKeyPopup();
        dismissStripPopup();

        if (isVoicePanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            textEditPanelView.setVisibility(View.GONE);
            voicePanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            return;
        }

        if (isTextEditPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            voicePanelView.setVisibility(View.GONE);
            textEditPanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            return;
        }

        if (isClipboardPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            textEditPanelView.setVisibility(View.GONE);
            voicePanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            clipboardPanelView.refresh();
            return;
        }

        if (isEmojiPanel) {
            keysContainer.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            textEditPanelView.setVisibility(View.GONE);
            voicePanelView.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            emojiPanelView.openAndRefresh();
            return;
        }

        if (isNumpadPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            textEditPanelView.setVisibility(View.GONE);
            voicePanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.VISIBLE);
            numpadPanelView.updateModeAndScale(currentMode, heightPercent, keySizePercent);
            return;
        }

        emojiPanelView.setVisibility(View.GONE);
        clipboardPanelView.setVisibility(View.GONE);
        textEditPanelView.setVisibility(View.GONE);
        numpadPanelView.setVisibility(View.GONE);
        voicePanelView.setVisibility(View.GONE);
        keysContainer.setVisibility(View.VISIBLE);
        keysContainer.removeAllViews();
        activeLetterSlots.clear();
        activeShiftBtn = null;
        activeShiftText = null;
        activeShiftIcon = null;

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
        if (showNumberRow) {
            keysContainer.addView(createDigitsRowForMode(40, Math.max(15, fontSizeSp - 4), true));
        }
        keysContainer.addView(createHintedLetterRow(
                KeyboardLayouts.EN_ROW_1_LOWER,
                KeyboardLayouts.EN_ROW_1_UPPER,
                KeyboardLayouts.getDigitsRowForMode(currentMode),
                48, fontSizeSp, isAvro
        ));
        keysContainer.addView(createPaddingCharRow(
                KeyboardLayouts.EN_ROW_2_LOWER, KeyboardLayouts.EN_ROW_2_UPPER, 48, fontSizeSp, isAvro
        ));
        keysContainer.addView(createShiftRow(
                KeyboardLayouts.EN_ROW_3_LOWER, KeyboardLayouts.EN_ROW_3_UPPER, isAvro
        ));
        keysContainer.addView(createBottomCommonRow());
    }

    private void buildBanglaFixedLayout() {
        if (!isShifted) {
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_KAR_ROW, null, 40, Math.max(15, fontSizeSp - 3), false, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P1_ROW_1, null, 48, Math.max(16, fontSizeSp - 2), false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P1_ROW_2, null, 48, Math.max(16, fontSizeSp - 2), false, false, 2));
            keysContainer.addView(createShiftRow(KeyboardLayouts.BN_P1_ROW_3, null, false));
        } else {
            if (showNumberRow) {
                keysContainer.addView(createBanglaDigitsRow(40, Math.max(15, fontSizeSp - 4)));
            }
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_1, null, 48, Math.max(16, fontSizeSp - 2), false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_2, null, 48, Math.max(16, fontSizeSp - 2), false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.BN_P2_ROW_3, null, false));
        }
        keysContainer.addView(createBottomCommonRow());
    }

    private void buildSymbolsLayout() {
        if (!isSymbolsPage2) {
            keysContainer.addView(createDigitsRowForMode(40, Math.max(15, fontSizeSp - 4), true));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_1, null, 48, Math.max(16, fontSizeSp - 2), false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_2, null, 48, Math.max(16, fontSizeSp - 2), false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.SYM_ROW_3, null, false));
        } else {
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_0, null, 40, Math.max(15, fontSizeSp - 4), false, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_1, null, 48, Math.max(14, fontSizeSp - 4), false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_2, null, 48, Math.max(15, fontSizeSp - 3), false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.SYM2_ROW_3, null, false));
        }
        keysContainer.addView(createBottomCommonRow());
    }

    private int hGapPx() {
        return Math.max(1, dp(keyGapDp) / 2);
    }

    private int vGapPx() {
        return Math.max(dp(2), dp(keyGapDp) / 2 + 1);
    }

    private LinearLayout createDigitsRowForMode(int baseHeightDp, int baseTextSp, boolean compactTone) {
        String[] digits = KeyboardLayouts.getDigitsRowForMode(currentMode);
        String[] hints = KeyboardLayouts.getOppositeDigitsRowForMode(currentMode);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        int bgColor = compactTone ? activeTheme.keySpecialColor : activeTheme.keyNormalColor;
        int pressedColor = compactTone ? activeTheme.keySpecialPressedColor : activeTheme.keyNormalPressedColor;
        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);

        for (int i = 0; i < digits.length; i++) {
            final String primary = digits[i];
            final String alt = hints[i];
            row.addView(createHintedKeyView(
                    primary, alt, hPx, textSp, 8.5f, bgColor, pressedColor,
                    () -> commitDigitText(primary),
                    () -> commitDigitText(alt),
                    null, null, false
            ));
        }
        return row;
    }

    private LinearLayout createBanglaDigitsRow(int baseHeightDp, int baseTextSp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);

        for (String key : KeyboardLayouts.BN_DIGITS_ROW) {
            if (KeyboardLayouts.isDigitKey(key)) {
                final String primary = key;
                final String alt = KeyboardLayouts.getOppositeDigit(key);
                row.addView(createHintedKeyView(
                        primary, alt, hPx, textSp, 8.5f, activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor,
                        () -> commitDigitText(primary),
                        () -> commitDigitText(alt),
                        null, null, false
                ));
            } else {
                TextView btn = createKeyButtonPx(key, hPx, textSp,
                        activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                btn.setLayoutParams(lp);
                attachSmoothPunctuationTouch(btn, key);
                row.addView(btn);
            }
        }
        return row;
    }

    private LinearLayout createHintedLetterRow(String[] lowerKeys, String[] upperKeys, String[] digitHints,
                                               int baseHeightDp, int baseTextSp, boolean isAvro) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            final String lower = lowerKeys[i];
            final String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            final String display = upper ? upperStr : lower;
            final String digitHint = (digitHints != null && i < digitHints.length) ? digitHints[i] : null;

            row.addView(createHintedKeyView(
                    display, digitHint, hPx, textSp, 9f,
                    activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor,
                    null,
                    digitHint != null ? () -> commitDigitText(digitHint) : null,
                    lower, upperStr, isAvro
            ));
        }
        return row;
    }

    private View createHintedKeyView(String primaryLabel, String hintLabel, int hPx,
                                     float textSp, float hintSp, int bgColor, int pressedColor,
                                     Runnable onPrimaryTap, Runnable onLongPressAlt,
                                     String slotLower, String slotUpper, boolean isAvroLetter) {
        FrameLayout container = new FrameLayout(this);
        container.setBackground(createKeyDrawable(bgColor, pressedColor, dp(cornerRadiusDp)));
        container.setElevation(dp(1));
        container.setClickable(true);
        container.setFocusable(true);
        container.setContentDescription(primaryLabel + (hintLabel != null ? ", " + hintLabel : ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
        lp.setMargins(hGapPx(), 0, hGapPx(), 0);
        container.setLayoutParams(lp);

        TextView tvPrimary = new TextView(this);
        tvPrimary.setText(primaryLabel);
        tvPrimary.setTextColor(activeTheme.keyTextColor);
        tvPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        tvPrimary.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        tvPrimary.setGravity(Gravity.CENTER);
        tvPrimary.setSingleLine(true);
        container.addView(tvPrimary, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        if (slotLower != null && slotUpper != null) {
            activeLetterSlots.add(new KeySlot(tvPrimary, slotLower, slotUpper));
        }

        if (hintLabel != null && !hintLabel.isEmpty()) {
            TextView tvHint = new TextView(this);
            tvHint.setText(hintLabel);
            // 35% opacity corner symbol
            tvHint.setTextColor(KeyboardTheme.applyOpacity(activeTheme.keyTextColor, 35));
            tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, hintSp);
            tvHint.setPadding(0, dp(2), dp(4), 0);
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
                    keyLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, tvPrimary.getText().toString());
                    if (onLongPressAlt != null && hintLabel != null && !hintLabel.isEmpty()) {
                        cancelPendingKeyLongPress();
                        pendingKeyLongPress = () -> {
                            keyLongPressTriggered = true;
                            performTapHaptic(v);
                            showKeyPopup(v, hintLabel);
                        };
                        repeatHandler.postDelayed(pendingKeyLongPress, DIGIT_LONG_PRESS_MS);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean firedLong = keyLongPressTriggered;
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (firedLong && onLongPressAlt != null) {
                        onLongPressAlt.run();
                    } else if (onPrimaryTap != null) {
                        onPrimaryTap.run();
                    } else {
                        onCharacterKeyPressed(tvPrimary.getText().toString(), isAvroLetter);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    return true;
                default:
                    return false;
            }
        });

        return container;
    }

    private void commitDigitText(String digit) {
        if (digit == null || digit.isEmpty()) {
            return;
        }
        commitPendingAvro();
        commitDirectText(digit);
        lastSpaceTapTimeMs = 0L;
        refreshSuggestions();
    }

    private LinearLayout createCharRow(String[] lowerKeys, String[] upperKeys,
                                       int baseHeightDp, int baseTextSp, boolean isAvro, boolean compactTone) {
        return createCharRow(lowerKeys, upperKeys, baseHeightDp, baseTextSp, isAvro, compactTone, 0);
    }

    private LinearLayout createCharRow(String[] lowerKeys, String[] upperKeys,
                                       int baseHeightDp, int baseTextSp, boolean isAvro, boolean compactTone,
                                       int banglaSymbolRow) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        int bgColor = compactTone ? activeTheme.keySpecialColor : activeTheme.keyNormalColor;
        int pressedColor = compactTone ? activeTheme.keySpecialPressedColor : activeTheme.keyNormalPressedColor;
        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;
            String symHint = (!isSymbolsPanel && letterSymbolLongPressEnabled && banglaSymbolRow > 0)
                    ? getBanglaRowSymbol(banglaSymbolRow, i)
                    : null;

            if (symHint != null) {
                FrameLayout symKey = createSymbolLongPressKeyView(
                        display, lower, upperStr, symHint, hPx, textSp,
                        bgColor, pressedColor, upperKeys != null, isAvro);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                row.addView(symKey, lp);
            } else {
                TextView keyBtn = createKeyButtonPx(display, hPx, textSp, bgColor, pressedColor, activeTheme.keyTextColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                keyBtn.setLayoutParams(lp);

                if (upperKeys != null) {
                    activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
                }
                attachSmoothCharKeyTouch(keyBtn, isAvro);
                row.addView(keyBtn);
            }
        }
        return row;
    }

    private LinearLayout createPaddingCharRow(String[] lowerKeys, String[] upperKeys,
                                              int baseHeightDp, int baseTextSp, boolean isAvro) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.50f));

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;
            String symHint = (!isSymbolsPanel && letterSymbolLongPressEnabled && (currentMode == Mode.EN || isAvro))
                    ? getLetterSymbol(lower)
                    : null;

            if (symHint != null) {
                FrameLayout symKey = createSymbolLongPressKeyView(
                        display, lower, upperStr, symHint, hPx, textSp,
                        activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor,
                        upperKeys != null, isAvro);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                row.addView(symKey, lp);
            } else {
                TextView keyBtn = createKeyButtonPx(display, hPx, textSp,
                        activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, activeTheme.keyTextColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                keyBtn.setLayoutParams(lp);

                if (upperKeys != null) {
                    activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
                }
                attachSmoothCharKeyTouch(keyBtn, isAvro);
                row.addView(keyBtn);
            }
        }

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.50f));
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
        rowLp.setMargins(0, vGapPx(), 0, vGapPx());
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(48);
        float sideWeight = (isSymbolsPanel && isSymbolsPage2) ? 1.25f : 1.55f;

        // Wider Shift key with crisp white outline vector icon (EN/Avro) or label (Bangla/Symbols)
        FrameLayout shiftBtn = new FrameLayout(this);
        shiftBtn.setClickable(true);
        shiftBtn.setFocusable(true);
        shiftBtn.setElevation(dp(1));
        shiftBtn.setContentDescription(isSymbolsPanel
                ? (isSymbolsPage2 ? "?123" : "=\\<")
                : getString(R.string.cd_shift));
        LinearLayout.LayoutParams shiftLp = new LinearLayout.LayoutParams(0, hPx, sideWeight);
        shiftLp.setMargins(hGapPx(), 0, hGapPx() + dp(1), 0);
        shiftBtn.setLayoutParams(shiftLp);

        activeShiftIcon = new ImageView(this);
        activeShiftIcon.setImageResource(R.drawable.ic_outline_shift);
        activeShiftIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        shiftBtn.addView(activeShiftIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));

        activeShiftText = new TextView(this);
        activeShiftText.setGravity(Gravity.CENTER);
        activeShiftText.setTypeface(Typeface.DEFAULT_BOLD);
        activeShiftText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        shiftBtn.addView(activeShiftText, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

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

        float keySp = scaledTextSp((isSymbolsPanel && isSymbolsPage2) ? Math.max(14, fontSizeSp - 4) : fontSizeSp);
        boolean upper = isShifted || isCapsLocked;
        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            String cvxHint = (!isSymbolsPanel && cvxLongPressEnabled && (currentMode == Mode.EN || isAvro))
                    ? getCvxHintLabel(lower)
                    : null;
            String symHint = null;
            if (cvxHint == null && !isSymbolsPanel && letterSymbolLongPressEnabled) {
                if (currentMode == Mode.BANGLA && lowerKeys == KeyboardLayouts.BN_P1_ROW_3) {
                    symHint = getBanglaRowSymbol(3, i);
                } else if (currentMode == Mode.EN || isAvro) {
                    symHint = getLetterSymbol(lower);
                }
            }
            if (cvxHint != null) {
                FrameLayout cvxKey = createCvxShortcutKeyView(display, lower, upperStr, cvxHint, hPx, keySp, upperKeys != null, isAvro);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                row.addView(cvxKey, lp);
            } else if (symHint != null) {
                FrameLayout symKey = createSymbolLongPressKeyView(
                        display, lower, upperStr, symHint, hPx, keySp,
                        activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor,
                        upperKeys != null, isAvro);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                row.addView(symKey, lp);
            } else {
                TextView keyBtn = createKeyButtonPx(display, hPx, keySp,
                        activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, activeTheme.keyTextColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(hGapPx(), 0, hGapPx(), 0);
                keyBtn.setLayoutParams(lp);

                if (upperKeys != null) {
                    activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
                }
                attachSmoothCharKeyTouch(keyBtn, isAvro);
                row.addView(keyBtn);
            }
        }

        // Wider Backspace key with crisp white outline vector icon
        FrameLayout backspaceBtn = new FrameLayout(this);
        backspaceBtn.setClickable(true);
        backspaceBtn.setFocusable(true);
        backspaceBtn.setElevation(dp(1));
        backspaceBtn.setBackground(createKeyDrawable(
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, dp(cornerRadiusDp)));
        backspaceBtn.setContentDescription(getString(R.string.cd_backspace));
        ImageView backIcon = new ImageView(this);
        backIcon.setImageResource(R.drawable.ic_outline_backspace);
        backIcon.setColorFilter(activeTheme.keyTextColor, PorterDuff.Mode.SRC_IN);
        backspaceBtn.addView(backIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(0, hPx, sideWeight);
        backLp.setMargins(hGapPx() + dp(1), 0, hGapPx(), 0);
        backspaceBtn.setLayoutParams(backLp);
        attachBackspaceTouchListener(backspaceBtn);
        row.addView(backspaceBtn);

        return row;
    }

    /**
     * Ridmik-style bottom row: [?123] [emoji outline] [,] [◀ SPACE ▶] [.] [⏎]
     * Weights: left = 1.15 + 0.95 + 0.80 = 2.90 | space = 4.00 (40.8%, exact center!) | right = 1.00 + 1.90 = 2.90
     */
    private LinearLayout createBottomCommonRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, vGapPx() + dp(1), 0, dp(2));
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(48);

        // 1. ?123 / ABC toggle
        String symLabel = (isSymbolsPanel || isNumpadPanel) ? "ABC" : "?123";
        TextView symBtn = createKeyButtonPx(symLabel, hPx, scaledTextSp(13),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        symBtn.setTag("bottom_symbols_button");
        symBtn.setContentDescription(getString(R.string.cd_symbols));
        LinearLayout.LayoutParams symLp = new LinearLayout.LayoutParams(0, hPx, 1.15f);
        symLp.setMargins(hGapPx(), 0, hGapPx(), 0);
        symBtn.setLayoutParams(symLp);
        attachActionKeyTouch(symBtn, this::toggleSymbolsPanel);
        row.addView(symBtn);

        // 2. Emoji outline vector icon
        FrameLayout emojiBtn = new FrameLayout(this);
        emojiBtn.setTag("bottom_emoji_button");
        emojiBtn.setClickable(true);
        emojiBtn.setFocusable(true);
        emojiBtn.setElevation(dp(1));
        emojiBtn.setBackground(createKeyDrawable(
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, dp(cornerRadiusDp)));
        emojiBtn.setContentDescription(getString(R.string.cd_emoji));
        ImageView emojiIcon = new ImageView(this);
        emojiIcon.setImageResource(R.drawable.ic_outline_emoji);
        emojiIcon.setColorFilter(activeTheme.keyTextColor, PorterDuff.Mode.SRC_IN);
        emojiBtn.addView(emojiIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams emojiLp = new LinearLayout.LayoutParams(0, hPx, 0.95f);
        emojiLp.setMargins(hGapPx(), 0, hGapPx(), 0);
        emojiBtn.setLayoutParams(emojiLp);
        attachActionKeyTouch(emojiBtn, () -> {
            commitPendingAvro();
            closeVoiceIfOpenNoRebuild();
            isSymbolsPanel = false;
            isClipboardPanel = false;
            isTextEditPanel = false;
            isEmojiPanel = true;
            updateToolbarState();
            rebuildKeyboardBody();
        });
        row.addView(emojiBtn);

        // 3. Comma key (long-press opens Settings)
        row.addView(createCommaSettingsKey(hPx, 0.80f));

        // 4. Center Spacebar: [◀  label  ▶] (40.8% width, exact center!)
        row.addView(createRidmikSpacebar(hPx, 4.00f));

        // 5. Period key (long-press shows popup strip । ? ! : ;)
        row.addView(createPeriodPopupKey(hPx, 1.00f));

        // 6. Enter key with teal gradient #14B8A6 -> #2DD4BF and white outline icon
        FrameLayout enterBtn = new FrameLayout(this);
        enterBtn.setTag("enter_key_button");
        enterBtn.setClickable(true);
        enterBtn.setFocusable(true);
        enterBtn.setElevation(dp(2));
        enterBtn.setBackground(KeyboardTheme.createEnterGradientDrawable(
                activeTheme, dp(cornerRadiusDp), resolvedKeyOpacity()));
        enterBtn.setContentDescription(getString(R.string.cd_enter));
        ImageView enterIcon = new ImageView(this);
        enterIcon.setImageResource(R.drawable.ic_outline_enter);
        enterIcon.setColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN);
        enterBtn.addView(enterIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams enterLp = new LinearLayout.LayoutParams(0, hPx, 1.90f);
        enterLp.setMargins(hGapPx(), 0, hGapPx(), 0);
        enterBtn.setLayoutParams(enterLp);
        enterBtn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    enterLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    repeatHandler.removeCallbacks(enterLongPressRunnable);
                    repeatHandler.postDelayed(enterLongPressRunnable, ENTER_ONE_HAND_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(enterLongPressRunnable);
                    animateKeyUp(v);
                    if (!enterLongPressTriggered) {
                        onEnterPressed();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(enterLongPressRunnable);
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });
        row.addView(enterBtn);

        return row;
    }

    private View createRidmikSpacebar(int hPx, float weight) {
        FrameLayout container = new FrameLayout(this);
        container.setTag("spacebar_key");
        container.setClickable(true);
        container.setFocusable(true);
        container.setElevation(dp(1));
        container.setBackground(createKeyDrawable(
                activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, dp(cornerRadiusDp)));
        container.setContentDescription(getString(R.string.cd_space));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, weight);
        lp.setMargins(hGapPx(), 0, hGapPx(), 0);
        container.setLayoutParams(lp);

        TextView leftArrow = new TextView(this);
        leftArrow.setText("◀");
        leftArrow.setTextColor(KeyboardTheme.applyOpacity(activeTheme.keyTextColor, 40));
        leftArrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        leftArrow.setPadding(dp(10), 0, 0, 0);
        container.addView(leftArrow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.START | Gravity.CENTER_VERTICAL));

        final String defaultLabel = getSpacebarLabelForMode(currentMode);
        TextView centerLabel = new TextView(this);
        centerLabel.setTag("spacebar_label");
        centerLabel.setText(defaultLabel);
        centerLabel.setTextColor(KeyboardTheme.applyOpacity(activeTheme.keyTextColor, 65));
        centerLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        centerLabel.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        centerLabel.setGravity(Gravity.CENTER);
        container.addView(centerLabel, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView rightArrow = new TextView(this);
        rightArrow.setText("▶");
        rightArrow.setTextColor(KeyboardTheme.applyOpacity(activeTheme.keyTextColor, 40));
        rightArrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        rightArrow.setPadding(0, 0, dp(10), 0);
        container.addView(rightArrow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.END | Gravity.CENTER_VERTICAL));

        final float[] downX = new float[1];
        final float[] lastStepX = new float[1];
        final boolean[] cursorDragMode = new boolean[1];
        final boolean[] modeSwiped = new boolean[1];
        final float swipeSwitchPx = dp(26);
        final float cursorStepPx = dp(14);

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    downX[0] = event.getX();
                    lastStepX[0] = event.getX();
                    cursorDragMode[0] = false;
                    modeSwiped[0] = false;
                    cancelPendingSpaceHold();
                    pendingSpaceHold = () -> {
                        if (!modeSwiped[0]) {
                            cursorDragMode[0] = true;
                            resetComposingForExternalCursorMove(false);
                            centerLabel.setText("◀  |  ▶");
                            performTapHaptic(v);
                        }
                    };
                    repeatHandler.postDelayed(pendingSpaceHold, SPACE_CURSOR_HOLD_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float totalDx = event.getX() - downX[0];
                    if (cursorDragMode[0]) {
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
                    } else if (Math.abs(totalDx) >= swipeSwitchPx) {
                        cancelPendingSpaceHold();
                        modeSwiped[0] = true;
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    cancelPendingSpaceHold();
                    animateKeyUp(v);
                    centerLabel.setText(defaultLabel);
                    if (cursorDragMode[0]) {
                        resetComposingForExternalCursorMove(false);
                        refreshSuggestions();
                    } else if (modeSwiped[0]) {
                        float dx = event.getX() - downX[0];
                        Mode next = nextModeForSwipe(currentMode, dx >= 0 ? 1 : -1);
                        switchToMode(next);
                    } else {
                        onSpacePressed();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingSpaceHold();
                    animateKeyUp(v);
                    centerLabel.setText(defaultLabel);
                    return true;
                default:
                    return false;
            }
        });

        return container;
    }

    private View createPeriodPopupKey(int hPx, float weight) {
        TextView btn = createKeyButtonPx(".", hPx, scaledTextSp(18),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        btn.setTag("period_popup_key");
        btn.setContentDescription(". (/ । ? ! :)");
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, weight);
        lp.setMargins(hGapPx(), 0, hGapPx(), 0);
        btn.setLayoutParams(lp);

        final Runnable periodLongRunnable = () -> {
            periodPopupActive = true;
            periodPopupSelectedIndex = 0;
            dismissKeyPopup();
            performTapHaptic(btn);
            showStripPopup(btn, PERIOD_POPUP_OPTIONS, periodPopupSelectedIndex);
        };

        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    periodPopupActive = false;
                    periodPopupSelectedIndex = 0;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, ".");
                    repeatHandler.removeCallbacks(periodLongRunnable);
                    repeatHandler.postDelayed(periodLongRunnable, PERIOD_POPUP_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (periodPopupActive && stripPopupWindow != null && stripPopupWindow.isShowing()) {
                        float relX = event.getX() - v.getWidth() / 2f;
                        int step = dp(38);
                        int idx = Math.round(relX / step) + 2;
                        idx = Math.max(0, Math.min(PERIOD_POPUP_OPTIONS.length - 1, idx));
                        if (idx != periodPopupSelectedIndex) {
                            periodPopupSelectedIndex = idx;
                            highlightStripPopupIndex(idx);
                            performTapHaptic(v);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(periodLongRunnable);
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (periodPopupActive) {
                        dismissStripPopup();
                        periodPopupActive = false;
                        onPunctuationPressed(PERIOD_POPUP_OPTIONS[periodPopupSelectedIndex]);
                    } else {
                        onPunctuationPressed(".");
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(periodLongRunnable);
                    animateKeyUp(v);
                    dismissKeyPopup();
                    dismissStripPopup();
                    periodPopupActive = false;
                    return true;
                default:
                    return false;
            }
        });
        return btn;
    }

    private View createCommaSettingsKey(int heightPx, float weight) {
        FrameLayout container = new FrameLayout(this);
        container.setTag("comma_settings_key");
        container.setBackground(createKeyDrawable(
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, dp(cornerRadiusDp)));
        container.setElevation(dp(1));
        container.setClickable(true);
        container.setFocusable(true);
        container.setContentDescription(getString(R.string.cd_comma_settings));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, heightPx, weight);
        lp.setMargins(hGapPx(), 0, hGapPx(), 0);
        container.setLayoutParams(lp);

        TextView tvComma = new TextView(this);
        tvComma.setText(",");
        tvComma.setTextColor(activeTheme.keyTextColor);
        tvComma.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledTextSp(18));
        tvComma.setTypeface(Typeface.DEFAULT_BOLD);
        tvComma.setGravity(Gravity.CENTER);
        container.addView(tvComma, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        TextView tvGearHint = new TextView(this);
        tvGearHint.setText("⚙");
        tvGearHint.setTextColor(KeyboardTheme.applyOpacity(activeTheme.keyTextColor, 35));
        tvGearHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        tvGearHint.setPadding(0, dp(2), dp(3), 0);
        container.addView(tvGearHint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END
        ));

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    cancelPendingCommaLongPress();
                    commaPopupSelectedIndex = 1;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, ",");
                    pendingCommaLongPress = () -> {
                        commaPopupActive = true;
                        commaPopupSelectedIndex = 1;
                        dismissKeyPopup();
                        performTapHaptic(container);
                        showStripPopup(container, COMMA_POPUP_OPTIONS, commaPopupSelectedIndex);
                    };
                    repeatHandler.postDelayed(pendingCommaLongPress, COMMA_SETTINGS_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (commaPopupActive && stripPopupWindow != null && stripPopupWindow.isShowing()) {
                        float relX = event.getX() - v.getWidth() / 2f;
                        int step = dp(40);
                        int idx = Math.round(relX / step) + 1;
                        idx = Math.max(0, Math.min(COMMA_POPUP_OPTIONS.length - 1, idx));
                        if (idx != commaPopupSelectedIndex) {
                            commaPopupSelectedIndex = idx;
                            highlightStripPopupIndex(idx);
                            performTapHaptic(v);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean wasPopup = commaPopupActive;
                    int chosenIdx = commaPopupSelectedIndex;
                    cancelPendingCommaLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (wasPopup) {
                        dismissStripPopup();
                        String chosen = COMMA_POPUP_OPTIONS[Math.max(0, Math.min(COMMA_POPUP_OPTIONS.length - 1, chosenIdx))];
                        if ("⚙".equals(chosen)) {
                            openKeyboardSettingsScreen();
                        } else {
                            onPunctuationPressed(chosen);
                        }
                    } else {
                        onPunctuationPressed(",");
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingCommaLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    dismissStripPopup();
                    return true;
                default:
                    return false;
            }
        });

        return container;
    }

    private void openKeyboardSettingsScreen() {
        try {
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void attachSmoothCharKeyTouch(TextView btn, boolean isAvro) {
        btn.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, btn.getText().toString());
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

    private void attachActionKeyTouch(View btn, Runnable action) {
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

    private void moveCursor(int direction) {
        resetComposingForExternalCursorMove(false);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        int keyCode = direction > 0 ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        refreshSuggestions();
    }

    private void startVolumeCursorRepeat(int direction) {
        stopVolumeCursorRepeat();
        volumeCursorRepeating = true;
        volumeCursorDirection = direction;
        volumeCursorDownTimeMs = System.currentTimeMillis();
        moveCursorFromVolume(direction);
        repeatHandler.postDelayed(volumeCursorRepeatRunnable, VOLUME_CURSOR_INITIAL_DELAY_MS);
    }

    private void stopVolumeCursorRepeat() {
        volumeCursorRepeating = false;
        volumeCursorDirection = 0;
        repeatHandler.removeCallbacks(volumeCursorRepeatRunnable);
    }

    private void moveCursorFromVolume(int direction) {
        resetComposingForExternalCursorMove(false);
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
        if (et != null && et.selectionStart >= 0 && et.selectionEnd >= 0
                && et.selectionStart != et.selectionEnd) {
            int collapsePos = direction > 0
                    ? Math.max(et.selectionStart, et.selectionEnd)
                    : Math.min(et.selectionStart, et.selectionEnd);
            ic.setSelection(collapsePos, collapsePos);
            refreshSuggestions();
            return;
        }
        moveCursor(direction);
    }

    private FrameLayout createCvxShortcutKeyView(String display, String lower, String upperStr,
                                                 String hintLabel, int hPx, float keySp,
                                                 boolean trackCase, boolean isAvro) {
        FrameLayout container = new FrameLayout(this);
        container.setTag("cvx_key_" + lower);
        container.setClickable(true);
        container.setFocusable(true);
        container.setElevation(dp(1));
        container.setBackground(createKeyDrawable(
                activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, dp(cornerRadiusDp)));

        TextView tvPrimary = new TextView(this);
        tvPrimary.setText(display);
        tvPrimary.setTextColor(activeTheme.keyTextColor);
        tvPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, keySp);
        tvPrimary.setTypeface(Typeface.DEFAULT);
        tvPrimary.setGravity(Gravity.CENTER);
        tvPrimary.setIncludeFontPadding(false);
        container.addView(tvPrimary, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        TextView tvHint = new TextView(this);
        tvHint.setTag("cvx_hint_" + lower);
        tvHint.setText(hintLabel);
        tvHint.setTextColor(KeyboardTheme.applyOpacity(activeTheme.accentColor, 50));
        tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        tvHint.setTypeface(Typeface.DEFAULT_BOLD);
        tvHint.setIncludeFontPadding(false);
        tvHint.setPadding(0, dp(2), dp(4), 0);
        container.addView(tvHint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END));

        if (trackCase) {
            activeLetterSlots.add(new KeySlot(tvPrimary, lower, upperStr));
        }

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    cancelPendingKeyLongPress();
                    keyLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, tvPrimary.getText().toString());
                    final String actionKey = lower;
                    pendingKeyLongPress = () -> {
                        keyLongPressTriggered = true;
                        dismissKeyPopup();
                        performCvxShortcut(actionKey);
                    };
                    repeatHandler.postDelayed(pendingKeyLongPress, CVX_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean handledLong = keyLongPressTriggered;
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (!handledLong) {
                        onCharacterKeyPressed(tvPrimary.getText().toString(), isAvro);
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    return true;
                default:
                    return false;
            }
        });
        return container;
    }

    private FrameLayout createSymbolLongPressKeyView(String display, String lower, String upperStr,
                                                     String symbolHint, int hPx, float keySp,
                                                     int bgColor, int pressedColor,
                                                     boolean trackCase, boolean isAvro) {
        FrameLayout container = new FrameLayout(this);
        container.setTag("sym_key_" + lower);
        container.setClickable(true);
        container.setFocusable(true);
        container.setElevation(dp(1));
        container.setContentDescription(display + ", " + symbolHint);
        container.setBackground(createKeyDrawable(bgColor, pressedColor, dp(cornerRadiusDp)));

        TextView tvPrimary = new TextView(this);
        tvPrimary.setText(display);
        tvPrimary.setTextColor(activeTheme.keyTextColor);
        tvPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, keySp);
        tvPrimary.setTypeface(Typeface.DEFAULT);
        tvPrimary.setGravity(Gravity.CENTER);
        tvPrimary.setIncludeFontPadding(false);
        container.addView(tvPrimary, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        TextView tvHint = new TextView(this);
        tvHint.setTag("sym_hint_" + lower);
        tvHint.setText(symbolHint);
        tvHint.setTextColor(KeyboardTheme.applyOpacity(activeTheme.accentColor, 45));
        tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        tvHint.setIncludeFontPadding(false);
        tvHint.setPadding(0, dp(2), dp(4), 0);
        container.addView(tvHint, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END));

        if (trackCase) {
            activeLetterSlots.add(new KeySlot(tvPrimary, lower, upperStr));
        }

        final boolean[] cancelledBySlide = new boolean[1];
        final float slideSlopPx = dp(18);

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    cancelledBySlide[0] = false;
                    cancelPendingKeyLongPress();
                    keyLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, tvPrimary.getText().toString());
                    pendingKeyLongPress = () -> {
                        if (!cancelledBySlide[0]) {
                            keyLongPressTriggered = true;
                            performTapHaptic(v);
                            showKeyPopup(v, symbolHint);
                        }
                    };
                    repeatHandler.postDelayed(pendingKeyLongPress, LETTER_SYMBOL_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (!cancelledBySlide[0]) {
                        float x = event.getX();
                        float y = event.getY();
                        if (x < -slideSlopPx || x > v.getWidth() + slideSlopPx
                                || y < -slideSlopPx || y > v.getHeight() + slideSlopPx) {
                            cancelledBySlide[0] = true;
                            cancelPendingKeyLongPress();
                            dismissKeyPopup();
                            animateKeyUp(v);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    boolean wasCancelled = cancelledBySlide[0];
                    boolean firedLong = keyLongPressTriggered;
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (!wasCancelled) {
                        if (firedLong) {
                            commitPendingAvro();
                            commitDirectText(symbolHint);
                            lastSpaceTapTimeMs = 0L;
                            refreshSuggestions();
                        } else {
                            onCharacterKeyPressed(tvPrimary.getText().toString(), isAvro);
                        }
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    cancelledBySlide[0] = true;
                    cancelPendingKeyLongPress();
                    animateKeyUp(v);
                    dismissKeyPopup();
                    return true;
                default:
                    return false;
            }
        });
        return container;
    }

    private void performCvxShortcut(String keyLower) {
        commitPendingAvro();
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || keyLower == null) {
            return;
        }
        if (rootContainer != null) {
            performTapHaptic(rootContainer);
        }
        switch (keyLower) {
            case "c": {
                CharSequence selected = ic.getSelectedText(0);
                String copiedText = selected != null ? selected.toString() : "";
                if (copiedText.isEmpty()) {
                    ic.performContextMenuAction(android.R.id.selectAll);
                    ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
                    if (et != null && et.text != null) {
                        copiedText = et.text.toString();
                    }
                }
                ic.performContextMenuAction(android.R.id.copy);
                if (!copiedText.isEmpty()) {
                    setSystemClipboardAndHistory(copiedText);
                }
                Toast.makeText(this, R.string.toast_copied, Toast.LENGTH_SHORT).show();
                break;
            }
            case "v": {
                String clipText = readSystemClipboardText();
                if (clipText == null || clipText.isEmpty()) {
                    Toast.makeText(this, R.string.toast_clipboard_empty, Toast.LENGTH_SHORT).show();
                    return;
                }
                ic.commitText(clipText, 1);
                if (!incognitoEnabled && !isPasswordField) {
                    KeyboardPrefs.addClipboardText(this, clipText);
                }
                break;
            }
            case "x": {
                CharSequence selected = ic.getSelectedText(0);
                String cutText = selected != null ? selected.toString() : "";
                boolean hadSelection = !cutText.isEmpty();
                if (!hadSelection) {
                    ic.performContextMenuAction(android.R.id.selectAll);
                    ExtractedText et = ic.getExtractedText(new ExtractedTextRequest(), 0);
                    if (et != null && et.text != null) {
                        cutText = et.text.toString();
                    }
                }
                if (!cutText.isEmpty()) {
                    setSystemClipboardAndHistory(cutText);
                }
                ic.performContextMenuAction(android.R.id.cut);
                if (!hadSelection && !cutText.isEmpty()) {
                    ExtractedText after = ic.getExtractedText(new ExtractedTextRequest(), 0);
                    if (after != null && after.text != null && after.text.length() > 0) {
                        int len = after.text.length();
                        ic.setSelection(len, len);
                        ic.deleteSurroundingText(len, 0);
                    }
                }
                Toast.makeText(this, R.string.toast_cut, Toast.LENGTH_SHORT).show();
                break;
            }
            default:
                break;
        }
    }

    private void setSystemClipboardAndHistory(String text) {
        if (clipboardManager != null) {
            try {
                clipboardManager.setPrimaryClip(ClipData.newPlainText("EMON", text));
            } catch (Exception ignored) {
            }
        }
        if (!incognitoEnabled && !isPasswordField) {
            KeyboardPrefs.addClipboardText(this, text);
        }
    }

    private String readSystemClipboardText() {
        if (clipboardManager == null) {
            return null;
        }
        try {
            if (!clipboardManager.hasPrimaryClip()) {
                return null;
            }
            ClipData clip = clipboardManager.getPrimaryClip();
            if (clip == null || clip.getItemCount() == 0) {
                return null;
            }
            CharSequence text = clip.getItemAt(0).coerceToText(this);
            return text != null ? text.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private void animateKeyDown(View v) {
        v.setPressed(true);
        v.animate().cancel();
        // Scale 0.95 + subtle teal glow
        v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(35).start();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && v instanceof FrameLayout) {
            GradientDrawable glow = new GradientDrawable();
            glow.setShape(GradientDrawable.RECTANGLE);
            glow.setCornerRadius(dp(cornerRadiusDp));
            glow.setColor(KeyboardTheme.applyOpacity(activeTheme.accentColor, 22));
            glow.setStroke(dp(1), KeyboardTheme.applyOpacity(activeTheme.accentColor, 65));
            ((FrameLayout) v).setForeground(glow);
        }
    }

    private void animateKeyUp(View v) {
        v.setPressed(false);
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).setDuration(KEY_GLOW_DURATION_MS).start();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && v instanceof FrameLayout) {
            v.postDelayed(() -> {
                if (!v.isPressed()) {
                    ((FrameLayout) v).setForeground(null);
                }
            }, KEY_GLOW_DURATION_MS);
        }
    }

    private void onCharacterKeyPressed(String keyLabel, boolean isAvro) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        lastSpaceTapTimeMs = 0L;

        if (isAvro && !isSymbolsPanel) {
            avroComposingBuffer.append(keyLabel);
            String bengali = AvroParser.parseForDisplay(avroComposingBuffer.toString());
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
            isSymbolsPage2 = !isSymbolsPage2;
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

    private void updateShiftButtonVisualsInPlace() {
        if (activeShiftBtn == null) {
            return;
        }
        boolean shiftActive = !isSymbolsPanel && (isShifted || isCapsLocked);
        activeShiftBtn.setBackground(createKeyDrawable(
                shiftActive ? activeTheme.accentColor : activeTheme.keySpecialColor,
                shiftActive ? activeTheme.accentPressedColor : activeTheme.keySpecialPressedColor,
                dp(cornerRadiusDp)
        ));

        boolean showTextMode = isSymbolsPanel || currentMode == Mode.BANGLA || isCapsLocked;
        if (activeShiftIcon != null && activeShiftText != null) {
            if (showTextMode) {
                activeShiftIcon.setVisibility(View.GONE);
                activeShiftText.setVisibility(View.VISIBLE);
                String label;
                if (isSymbolsPanel) {
                    label = isSymbolsPage2 ? "?123" : "=\\<";
                } else if (currentMode == Mode.BANGLA) {
                    label = isShifted ? "১/২" : "২/২";
                } else {
                    label = "⇪";
                }
                activeShiftText.setText(label);
                activeShiftText.setTextColor(shiftActive ? Color.WHITE : activeTheme.keyTextColor);
            } else {
                activeShiftText.setVisibility(View.GONE);
                activeShiftIcon.setVisibility(View.VISIBLE);
                activeShiftIcon.setColorFilter(shiftActive ? Color.WHITE : activeTheme.keyTextColor,
                        PorterDuff.Mode.SRC_IN);
            }
        }
    }

    private void onSpacePressed() {
        InputConnection ic = getCurrentInputConnection();
        long now = System.currentTimeMillis();

        // Double tap space = "। " in Bangla/Avro, ". " in EN (when enabled)
        if (doubleSpacePeriodEnabled
                && ic != null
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
                    ic.commitText(getDoubleSpaceTextForMode(currentMode), 1);
                    ic.endBatchEdit();
                    lastSpaceTapTimeMs = 0L;
                    updateAutoCapitalization(true);
                    refreshSuggestions();
                    return;
                }
            }
        }

        // Learn frequently typed words (blocked in password fields and incognito mode)
        if (!isPasswordField && !incognitoEnabled) {
            if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
                String romanKey = avroComposingBuffer.toString();
                String bnWord = AvroParser.parseForDisplay(romanKey);
                KeyboardPrefs.recordTypedWord(this, bnWord, romanKey);
            } else if (ic != null) {
                String typedWord = extractCurrentWordBeforeCursor(ic);
                KeyboardPrefs.recordTypedWord(this, typedWord, null);
            }
        }

        commitPendingAvro();
        commitDirectText(" ");
        lastSpaceTapTimeMs = now;
        updateAutoCapitalization(true);
        refreshSuggestions();
    }

    private void onPunctuationPressed(String punctuation) {
        if (currentMode == Mode.AVRO && !isSymbolsPanel) {
            if (":".equals(punctuation) || "^".equals(punctuation) || "`".equals(punctuation)) {
                onCharacterKeyPressed(punctuation, true);
                return;
            }
            if (",".equals(punctuation)) {
                InputConnection ic = getCurrentInputConnection();
                if (avroComposingBuffer.length() == 0 && !hasActiveComposing && ic != null) {
                    CharSequence before = ic.getTextBeforeCursor(1, 0);
                    if (before != null && before.length() == 1 && before.charAt(0) == ',') {
                        ic.deleteSurroundingText(1, 0);
                        ic.commitText(String.valueOf(AvroParser.HASANT), 1);
                        lastSpaceTapTimeMs = 0L;
                        refreshSuggestions();
                        return;
                    }
                }
            }
        }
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
                String bengali = AvroParser.parseForDisplay(avroComposingBuffer.toString());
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
            refreshSuggestions();
            return;
        }

        CharSequence selectedText = ic.getSelectedText(0);
        if (!TextUtils.isEmpty(selectedText)) {
            ic.commitText("", 1);
        } else {
            CharSequence before = ic.getTextBeforeCursor(2, 0);
            if (before != null && before.length() > 0) {
                if (before.length() >= 2 && before.charAt(0) == AvroParser.HASANT) {
                    ic.deleteSurroundingText(2, 0);
                } else {
                    ic.deleteSurroundingText(1, 0);
                }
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
        while (idx > 0 && Character.isWhitespace(before.charAt(idx - 1))) {
            idx--;
        }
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

    private void attachBackspaceTouchListener(View backspaceBtn) {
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
        if (!autoCapitalEnabled || currentMode != Mode.EN || isSymbolsPanel || isNumpadPanel
                || isEmojiPanel || isClipboardPanel || isTextEditPanel || isCapsLocked) {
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
            String bengali = AvroParser.parseForDisplay(avroComposingBuffer.toString());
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

    private TextView createKeyButtonPx(String text, int heightPx, float textSizeSp,
                                       int normalColor, int pressedColor, int textColor) {
        TextView btn = new TextView(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        btn.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        btn.setMinHeight(heightPx);
        btn.setMinimumHeight(heightPx);
        btn.setElevation(dp(1));
        btn.setBackground(createKeyDrawable(normalColor, pressedColor, dp(cornerRadiusDp)));
        btn.setClickable(true);
        btn.setFocusable(true);
        return btn;
    }

    private Drawable createKeyDrawable(int normalColor, int pressedColor, int radiusPx) {
        return KeyboardTheme.createKeyDrawable(
                activeTheme,
                normalColor,
                pressedColor,
                radiusPx,
                borderEnabled,
                dp(1),
                resolvedKeyOpacity()
        );
    }

    private Drawable createRoundedDrawable(int fillColor, int strokeColor, int radiusPx) {
        return KeyboardTheme.createRoundedDrawable(fillColor, strokeColor, dp(1), radiusPx);
    }

    private void performTapHaptic(View view) {
        if (soundEnabled && audioManager != null) {
            try {
                audioManager.playSoundEffect(SoundEffectConstants.CLICK, 0.35f);
            } catch (Exception ignored) {
            }
        }
        if (!hapticEnabled) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null && vibrator.hasVibrator()) {
                long durationMs = 10L + Math.round((vibrationStrength / 100f) * 28L);
                int amplitude = Math.max(20, Math.min(255, Math.round((vibrationStrength / 100f) * 255f)));
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude));
                return;
            }
        } catch (Exception ignored) {
        }
        if (view != null) {
            view.performHapticFeedback(
                    HapticFeedbackConstants.KEYBOARD_TAP,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            );
        }
    }

    private int scaledHeightPx(int baseDp) {
        return Math.max(dp(28), Math.round(dp(baseDp) * (heightPercent / 100f)));
    }

    private float scaledTextSp(int baseSp) {
        return Math.max(10f, baseSp * (keySizePercent / 100f));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
