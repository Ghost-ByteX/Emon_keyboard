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
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.inputmethodservice.InputMethodService;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.TextUtils;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.emon.keyboard.KeyboardLayouts.Mode;

import java.util.ArrayList;
import java.util.List;

/**
 * EMON KEYBOARD System IME Service.
 * - Top toolbar: [EN] [বাংলা] [Avro] [📋] [?123]
 * - Suggestion bar directly below toolbar: 3 suggestions, center bold, real-time EN/বাংলা/Avro
 * - Clipboard history panel (last 20 items, pin/delete, Clear All)
 * - Categorized scrollable Emoji panel (9 tabs, 400+ emojis, recent history)
 * - Bottom row: [।] [😊] [,] [Space] [.] [?] [!] [Enter] with 500ms comma long-press settings
 * - Live customizable height, key size, and bottom padding via SharedPreferences
 */
public class MyKeyboardService extends InputMethodService {

    private static final long BACKSPACE_INITIAL_DELAY_MS = 350L;
    private static final long BACKSPACE_CHAR_INTERVAL_MS = 55L;
    private static final long BACKSPACE_WORD_THRESHOLD_MS = 1000L;
    private static final long BACKSPACE_WORD_INTERVAL_MS = 130L;
    private static final long DOUBLE_TAP_SPACE_MS = 380L;
    private static final long COMMA_SETTINGS_LONG_PRESS_MS = 500L;
    private static final long DIGIT_LONG_PRESS_MS = 400L;
    private static final long SYMBOLS_LONG_PRESS_MS = 400L;
    private static final long VOICE_LONG_PRESS_MS = 650L;
    private static final long ENTER_ONE_HAND_LONG_PRESS_MS = 500L;
    private static final long VOICE_SILENCE_MS = 3000L;
    private static final long VOICE_RESTART_DELAY_MS = 350L;
    private static final String VOICE_LOG_TAG = "EMON_VOICE";

    private Mode currentMode = Mode.EN;
    private boolean isShifted = false;
    private boolean isCapsLocked = false;
    private boolean isSymbolsPanel = false;
    private boolean isSymbolsPage2 = false;
    private boolean isNumpadPanel = false;
    private boolean isEmojiPanel = false;
    private boolean isClipboardPanel = false;
    private boolean isVoicePanel = false;
    private boolean isPasswordField = false;

    private boolean hapticEnabled = true;
    private boolean showNumberRow = KeyboardPrefs.DEFAULT_SHOW_NUMBER_ROW;
    private boolean oneHandEnabled = false;
    private String oneHandSide = KeyboardPrefs.ONE_HAND_SIDE_RIGHT;
    private int heightPercent = KeyboardPrefs.DEFAULT_HEIGHT_PERCENT;
    private int keySizePercent = KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT;
    private int bottomPaddingDp = KeyboardPrefs.DEFAULT_BOTTOM_PADDING_DP;
    private int lastNavBarBottomInsetPx = 0;

    private long lastShiftClickTimeMs = 0L;
    private long lastSpaceTapTimeMs = 0L;

    private final StringBuilder avroComposingBuffer = new StringBuilder();
    private boolean hasActiveComposing = false;

    private final Handler repeatHandler = new Handler(Looper.getMainLooper());
    private boolean isBackspaceRepeating = false;
    private long backspaceDownTimeMs = 0L;
    private boolean commaLongPressTriggered = false;
    private boolean symbolsLongPressTriggered = false;
    private boolean micLongPressTriggered = false;
    private boolean enterLongPressTriggered = false;
    private boolean keyLongPressTriggered = false;
    private Runnable pendingKeyLongPress;

    private SpeechRecognizer speechRecognizer;
    private VoiceOverlayView voiceOverlayView;
    private boolean triedBnInFallback = false;
    private int voiceSessionId = 0;
    private String lastPartialTranscript = "";
    private Runnable pendingVoiceStartRunnable;
    private String activeSpeechLanguage = KeyboardPrefs.VOICE_LANG_BN;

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
    private View toolbarDividerView;
    private LinearLayout suggestionBar;
    private View suggestionDivider;
    private final List<View> suggestionSeparators = new ArrayList<>();
    private LinearLayout keysContainer;
    private NumpadPanelView numpadPanelView;
    private EmojiPanelView emojiPanelView;
    private ClipboardPanelView clipboardPanelView;

    private TextView chipEn;
    private TextView chipBangla;
    private TextView chipAvro;
    private TextView btnClipboardToggle;
    private TextView btnMicToggle;
    private TextView btnSymbolsToggle;

    private final TextView[] suggestionViews = new TextView[3];
    private final String[] currentSuggestions = new String[]{"", "", ""};

    private final List<KeySlot> activeLetterSlots = new ArrayList<>();
    private TextView activeShiftBtn;

    private PopupWindow keyPopupWindow;
    private TextView keyPopupText;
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
                if (KeyboardPrefs.KEY_HAPTIC_ENABLED.equals(key)) {
                    hapticEnabled = prefs.getBoolean(KeyboardPrefs.KEY_HAPTIC_ENABLED, true);
                } else if (KeyboardPrefs.KEY_HEIGHT_PERCENT.equals(key)
                        || KeyboardPrefs.KEY_SIZE_PERCENT.equals(key)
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

    private final Runnable commaLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            commaLongPressTriggered = true;
            dismissKeyPopup();
            if (rootContainer != null) {
                performTapHaptic(rootContainer);
            }
            openKeyboardSettingsScreen();
        }
    };

    private final Runnable symbolsLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            symbolsLongPressTriggered = true;
            if (rootContainer != null) {
                performTapHaptic(rootContainer);
            }
            openNumpadPanel();
        }
    };

    private final Runnable micLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            micLongPressTriggered = true;
            if (rootContainer != null) {
                performTapHaptic(rootContainer);
            }
            toggleVoiceLanguage();
        }
    };

    private final Runnable enterLongPressRunnable = new Runnable() {
        @Override
        public void run() {
            enterLongPressTriggered = true;
            if (rootContainer != null) {
                performTapHaptic(rootContainer);
            }
            toggleOneHandMode();
        }
    };

    private void cancelPendingKeyLongPress() {
        if (pendingKeyLongPress != null) {
            repeatHandler.removeCallbacks(pendingKeyLongPress);
            pendingKeyLongPress = null;
        }
        keyLongPressTriggered = false;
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
        loadThemePrefs();
        loadSizePrefs();
        hapticEnabled = KeyboardPrefs.isHapticEnabled(this);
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
        repeatHandler.removeCallbacks(commaLongPressRunnable);
        repeatHandler.removeCallbacks(symbolsLongPressRunnable);
        repeatHandler.removeCallbacks(micLongPressRunnable);
        repeatHandler.removeCallbacks(enterLongPressRunnable);
        cancelPendingKeyLongPress();
        cancelPendingVoiceStart();
        voiceSessionId++;
        destroySpeechRecognizer();
        if (numpadPanelView != null) {
            numpadPanelView.cancelPendingLongPress();
        }
        dismissKeyPopup();
        stopBackspaceRepeat();
        super.onDestroy();
    }

    private void loadSizePrefs() {
        showNumberRow = KeyboardPrefs.isShowNumberRow(this);
        oneHandEnabled = KeyboardPrefs.isOneHandEnabled(this);
        oneHandSide = KeyboardPrefs.getOneHandSide(this);
        heightPercent = KeyboardPrefs.getHeightPercent(this);
        keySizePercent = KeyboardPrefs.getKeySizePercent(this);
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

    private void applyThemeToAllViews() {
        if (rootFrame == null || rootContainer == null) {
            return;
        }
        hasPhotoBg = KeyboardBackgroundHelper.hasSavedPhoto(this);
        rootFrame.setBackgroundColor(activeTheme.bgColor);
        rootContainer.setBackgroundColor(Color.TRANSPARENT);

        if (hasPhotoBg) {
            Bitmap bmp = KeyboardBackgroundHelper.loadBackgroundBitmap(this, bgBlurRadius);
            if (bmp != null) {
                rootFrame.applyBackgroundPhoto(bmp, bgDarknessPercent);
            } else {
                hasPhotoBg = false;
                rootFrame.clearBackgroundPhoto();
            }
        } else {
            rootFrame.clearBackgroundPhoto();
        }

        if (toolbarLayout != null) {
            toolbarLayout.setBackgroundColor(hasPhotoBg
                    ? KeyboardTheme.applyOpacity(activeTheme.stripBgColor, Math.max(25, keyOpacityPercent / 2))
                    : activeTheme.stripBgColor);
        }
        if (toolbarDividerView != null) {
            toolbarDividerView.setBackgroundColor(
                    KeyboardTheme.applyOpacity(activeTheme.dividerColor, hasPhotoBg ? 50 : 100)
            );
        }
        if (suggestionBar != null) {
            suggestionBar.setBackgroundColor(hasPhotoBg
                    ? KeyboardTheme.applyOpacity(activeTheme.suggestionBgColor, Math.max(25, keyOpacityPercent / 2))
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

        if (emojiPanelView != null) {
            emojiPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, keyOpacityPercent, hasPhotoBg);
        }
        if (clipboardPanelView != null) {
            clipboardPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, keyOpacityPercent, hasPhotoBg);
        }
        if (numpadPanelView != null) {
            numpadPanelView.applyThemeStyle(activeTheme, cornerRadiusDp, borderEnabled, keyOpacityPercent, hasPhotoBg);
        }
        if (voiceOverlayView != null) {
            voiceOverlayView.applyThemeStyle(activeTheme, cornerRadiusDp, keyOpacityPercent, hasPhotoBg);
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

        rootFrame = new KeyboardBackgroundContainer(this);
        rootFrame.setBackgroundColor(activeTheme.bgColor);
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
        buildTopToolbar();
        buildSuggestionBar();

        keysContainer = new LinearLayout(this);
        keysContainer.setOrientation(LinearLayout.VERTICAL);
        keysContainer.setPadding(dp(4), dp(4), dp(4), dp(4));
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

        numpadPanelView = new NumpadPanelView(this, new NumpadPanelView.Listener() {
            @Override
            public void onDigitPressed(String digit) {
                commitDigitText(digit);
            }

            @Override
            public void onSymbolPressed(String symbol) {
                onPunctuationPressed(symbol);
            }

            @Override
            public void onSpacePressed() {
                MyKeyboardService.this.onSpacePressed();
            }

            @Override
            public void onEnterPressed() {
                MyKeyboardService.this.onEnterPressed();
            }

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

            @Override
            public void onAttachBackspace(TextView backspaceBtn) {
                attachBackspaceTouchListener(backspaceBtn);
            }

            @Override
            public void onShowPopup(View anchor, String label) {
                showKeyPopup(anchor, label);
            }

            @Override
            public void onDismissPopup() {
                dismissKeyPopup();
            }

            @Override
            public void onHapticFeedback(View view) {
                performTapHaptic(view);
            }
        });
        numpadPanelView.setVisibility(View.GONE);
        rootContainer.addView(numpadPanelView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));

        voiceOverlayView = new VoiceOverlayView(this, new VoiceOverlayView.Listener() {
            @Override
            public void onCancelRequested() {
                closeVoicePanel();
            }

            @Override
            public void onRetryRequested() {
                startVoiceRecognition();
            }

            @Override
            public void onToggleLanguageRequested() {
                toggleVoiceLanguage();
            }

            @Override
            public void onOpenSettingsRequested() {
                openAppSettingsScreen();
            }
        });
        voiceOverlayView.setVisibility(View.GONE);
        rootContainer.addView(voiceOverlayView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                computePanelHeightPx()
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
            oneHandRow.setPadding(0, 0, 0, Math.max(lastNavBarBottomInsetPx, dp(2)) + customBottomPx);
        } else if (rootContainer != null) {
            int customBottomPx = dp(bottomPaddingDp);
            rootContainer.setPadding(0, 0, 0, Math.max(lastNavBarBottomInsetPx, dp(2)) + customBottomPx);
        }
    }

    private int computePanelHeightPx() {
        return Math.max(dp(200), scaledHeightPx(248));
    }

    private void applyPanelHeights() {
        int panelH = computePanelHeightPx();
        if (emojiPanelView != null) {
            ViewGroup.LayoutParams lp = emojiPanelView.getLayoutParams();
            if (lp != null) {
                lp.height = panelH;
                emojiPanelView.setLayoutParams(lp);
            }
        }
        if (clipboardPanelView != null) {
            ViewGroup.LayoutParams lp = clipboardPanelView.getLayoutParams();
            if (lp != null) {
                lp.height = panelH;
                clipboardPanelView.setLayoutParams(lp);
            }
        }
        if (voiceOverlayView != null) {
            ViewGroup.LayoutParams lp = voiceOverlayView.getLayoutParams();
            if (lp != null) {
                lp.height = panelH;
                voiceOverlayView.setLayoutParams(lp);
            }
        }
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        isPasswordField = KeyboardPrefs.isPasswordEditorInfo(info);
        hapticEnabled = KeyboardPrefs.isHapticEnabled(this);
        loadThemePrefs();
        loadSizePrefs();
        captureCurrentClipboardItem();
        clearAvroBufferWithoutCommit();
        lastSpaceTapTimeMs = 0L;
        if (rootContainer != null) {
            applyOneHandLayout();
            applyRootBottomPadding();
            applyPanelHeights();
            updateAutoCapitalization(false);
            applyThemeToAllViews();
            refreshSuggestions();

            if (KeyboardPrefs.consumePendingVoiceStart(this) && hasRecordAudioPermission()) {
                openAndStartVoiceTyping();
            }
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        repeatHandler.removeCallbacks(commaLongPressRunnable);
        repeatHandler.removeCallbacks(symbolsLongPressRunnable);
        repeatHandler.removeCallbacks(micLongPressRunnable);
        repeatHandler.removeCallbacks(enterLongPressRunnable);
        cancelPendingKeyLongPress();
        closeVoicePanelInternal();
        if (numpadPanelView != null) {
            numpadPanelView.cancelPendingLongPress();
        }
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
        }
        if (rootContainer != null) {
            refreshSuggestions();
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

    /**
     * Top toolbar row: [EN] [বাংলা] [Avro] [📋] [🎤] [?123]
     */
    private void buildTopToolbar() {
        toolbarLayout = new LinearLayout(this);
        toolbarLayout.setOrientation(LinearLayout.HORIZONTAL);
        toolbarLayout.setGravity(Gravity.CENTER_VERTICAL);
        toolbarLayout.setBackgroundColor(activeTheme.stripBgColor);
        toolbarLayout.setPadding(dp(4), dp(5), dp(4), dp(5));

        chipEn = createToolbarChip("EN", 0.92f, () -> switchToMode(Mode.EN));
        chipBangla = createToolbarChip("বাংলা", 1.12f, () -> switchToMode(Mode.BANGLA));
        chipAvro = createToolbarChip("Avro", 1.0f, () -> switchToMode(Mode.AVRO));

        btnClipboardToggle = createToolbarChip("📋", 0.78f, () -> {
            commitPendingAvro();
            closeVoicePanelInternal();
            captureCurrentClipboardItem();
            isEmojiPanel = false;
            isSymbolsPanel = false;
            isNumpadPanel = false;
            isClipboardPanel = !isClipboardPanel;
            updateToolbarState();
            rebuildKeyboardBody();
            refreshSuggestions();
        });
        btnClipboardToggle.setContentDescription(getString(R.string.cd_clipboard));

        btnMicToggle = createToolbarChip("🎤", 0.78f, () -> {});
        btnMicToggle.setTag("toolbar_voice_mic_button");
        btnMicToggle.setContentDescription(getString(R.string.cd_voice_mic));
        btnMicToggle.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    micLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    repeatHandler.removeCallbacks(micLongPressRunnable);
                    repeatHandler.postDelayed(micLongPressRunnable, VOICE_LONG_PRESS_MS);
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

        btnSymbolsToggle = createToolbarChip("?123", 0.95f, () -> {});
        btnSymbolsToggle.setContentDescription(getString(R.string.cd_symbols));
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
                        commitPendingAvro();
                        closeVoicePanelInternal();
                        isEmojiPanel = false;
                        isClipboardPanel = false;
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
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(symbolsLongPressRunnable);
                    animateKeyUp(v);
                    return true;
                default:
                    return false;
            }
        });

        toolbarLayout.addView(chipEn);
        toolbarLayout.addView(chipBangla);
        toolbarLayout.addView(chipAvro);
        toolbarLayout.addView(btnClipboardToggle);
        toolbarLayout.addView(btnMicToggle);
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

    private TextView createToolbarChip(String label, float weight, Runnable onClick) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setGravity(Gravity.CENTER);
        chip.setSingleLine(true);
        chip.setMinHeight(dp(36));
        chip.setPadding(dp(4), dp(5), dp(4), dp(5));
        chip.setContentDescription(getString(R.string.cd_mode_switch) + " " + label);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(36), weight);
        lp.setMargins(dp(3), 0, dp(3), 0);
        chip.setLayoutParams(lp);
        chip.setOnClickListener(v -> {
            performTapHaptic(v);
            onClick.run();
        });
        return chip;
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
            tv.setMinHeight(dp(38));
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

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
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

        rootContainer.addView(suggestionBar, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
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
        if (isPasswordField) {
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
        boolean anyOverlay = isSymbolsPanel || isEmojiPanel || isClipboardPanel || isVoicePanel;
        styleToolbarChip(chipEn, currentMode == Mode.EN && !anyOverlay, true);
        styleToolbarChip(chipBangla, currentMode == Mode.BANGLA && !anyOverlay, true);
        styleToolbarChip(chipAvro, currentMode == Mode.AVRO && !anyOverlay, true);
        styleToolbarChip(btnClipboardToggle, isClipboardPanel, false);
        styleToolbarChip(btnMicToggle, isVoicePanel, false);

        boolean symOrNumpad = isSymbolsPanel || isNumpadPanel;
        if (btnSymbolsToggle != null) {
            btnSymbolsToggle.setText(symOrNumpad ? "ABC" : "?123");
            styleToolbarChip(btnSymbolsToggle, symOrNumpad, false);
        }

        boolean showSuggestions = !isPasswordField && !isEmojiPanel && !isClipboardPanel
                && !isNumpadPanel && !isVoicePanel;
        if (suggestionBar != null) {
            suggestionBar.setVisibility(showSuggestions ? View.VISIBLE : View.GONE);
        }
        if (suggestionDivider != null) {
            suggestionDivider.setVisibility(showSuggestions ? View.VISIBLE : View.GONE);
        }
    }

    private void styleToolbarChip(TextView chip, boolean active, boolean pill) {
        if (chip == null) {
            return;
        }
        int radius = dp(pill ? Math.min(20, Math.max(cornerRadiusDp, 10)) : Math.min(16, cornerRadiusDp));
        if (active) {
            chip.setBackground(createKeyDrawable(activeTheme.accentColor, activeTheme.accentPressedColor, radius));
            chip.setTextColor(activeTheme.accentTextColor);
        } else {
            chip.setBackground(createKeyDrawable(
                    pill ? activeTheme.chipInactiveColor : activeTheme.keySpecialColor,
                    pill ? activeTheme.keyNormalPressedColor : activeTheme.keySpecialPressedColor,
                    radius
            ));
            chip.setTextColor(pill ? activeTheme.keyHintColor : activeTheme.keyTextColor);
        }
    }

    private void openNumpadPanel() {
        commitPendingAvro();
        closeVoicePanelInternal();
        isEmojiPanel = false;
        isClipboardPanel = false;
        isSymbolsPanel = false;
        isSymbolsPage2 = false;
        isNumpadPanel = true;
        updateToolbarState();
        rebuildKeyboardBody();
    }

    private void switchToMode(Mode newMode) {
        commitPendingAvro();
        closeVoicePanelInternal();
        currentMode = newMode;
        isShifted = false;
        isCapsLocked = false;
        isSymbolsPanel = false;
        isSymbolsPage2 = false;
        isEmojiPanel = false;
        isClipboardPanel = false;
        // If numpad is open, stay in numpad and update its digits immediately.
        updateAutoCapitalization(false);
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    // ---- Voice Typing (SpeechRecognizer) ----

    private boolean hasRecordAudioPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void launchVoicePermissionPrompt() {
        try {
            Intent intent = new Intent(this, VoicePermissionActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception ignored) {
            Toast.makeText(this, R.string.voice_permission_message, Toast.LENGTH_LONG).show();
        }
    }

    private void openAppSettingsScreen() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void onMicButtonTapped() {
        if (isVoicePanel) {
            closeVoicePanel();
            return;
        }
        if (!hasRecordAudioPermission()) {
            launchVoicePermissionPrompt();
            return;
        }
        openAndStartVoiceTyping();
    }

    private void openAndStartVoiceTyping() {
        commitPendingAvro();
        triedBnInFallback = false;
        isEmojiPanel = false;
        isClipboardPanel = false;
        isNumpadPanel = false;
        isSymbolsPanel = false;
        isVoicePanel = true;
        updateToolbarState();
        rebuildKeyboardBody();
        startVoiceRecognition(KeyboardPrefs.getVoiceLanguage(this));
    }

    private void toggleVoiceLanguage() {
        String nextLang = KeyboardPrefs.toggleVoiceLanguage(this);
        triedBnInFallback = false;
        boolean isBn = KeyboardPrefs.isBanglaVoiceLanguage(nextLang);
        Toast.makeText(
                this,
                isBn ? R.string.voice_lang_switched_bn : R.string.voice_lang_switched_en,
                Toast.LENGTH_SHORT
        ).show();
        if (voiceOverlayView != null) {
            voiceOverlayView.setLanguageLabel(nextLang);
        }
        if (isVoicePanel) {
            startVoiceRecognition(nextLang);
        }
    }

    private void startVoiceRecognition() {
        triedBnInFallback = false;
        startVoiceRecognition(KeyboardPrefs.getVoiceLanguage(this));
    }

    private void cancelPendingVoiceStart() {
        if (pendingVoiceStartRunnable != null) {
            repeatHandler.removeCallbacks(pendingVoiceStartRunnable);
            pendingVoiceStartRunnable = null;
        }
    }

    private void startVoiceRecognition(String requestedLang) {
        startVoiceRecognition(requestedLang, speechRecognizer != null ? VOICE_RESTART_DELAY_MS : 0L);
    }

    private void startVoiceRecognition(String requestedLang, long delayMs) {
        cancelPendingVoiceStart();
        final int sessionId = ++voiceSessionId;
        lastPartialTranscript = "";

        // Always tear down any previous recognizer before scheduling the next bind
        destroySpeechRecognizer();

        if (!isVoicePanel || voiceOverlayView == null) {
            return;
        }

        final String lang = (requestedLang != null && !requestedLang.isEmpty())
                ? requestedLang
                : KeyboardPrefs.VOICE_LANG_BN;
        activeSpeechLanguage = lang;

        String hint = KeyboardPrefs.VOICE_LANG_BN_IN.equals(lang)
                ? getString(R.string.voice_fallback_bn_in_hint)
                : null;
        voiceOverlayView.showListening(lang, hint);

        pendingVoiceStartRunnable = () -> {
            pendingVoiceStartRunnable = null;
            if (!isVoicePanel || voiceOverlayView == null || sessionId != voiceSessionId) {
                return;
            }
            if (!hasRecordAudioPermission()) {
                voiceOverlayView.showError(
                        getString(R.string.voice_permission_denied_title),
                        "Permission denied (RECORD_AUDIO)",
                        true
                );
                return;
            }
            if (!SpeechRecognizer.isRecognitionAvailable(getApplicationContext())) {
                voiceOverlayView.showError(
                        getString(R.string.voice_unavailable),
                        "Recognizer not available",
                        false
                );
                return;
            }

            try {
                final SpeechRecognizer recognizer = SpeechRecognizer.createSpeechRecognizer(getApplicationContext());
                speechRecognizer = recognizer;
                recognizer.setRecognitionListener(new RecognitionListener() {
                    @Override
                    public void onReadyForSpeech(Bundle params) {
                    }

                    @Override
                    public void onBeginningOfSpeech() {
                    }

                    @Override
                    public void onRmsChanged(float rmsdB) {
                    }

                    @Override
                    public void onBufferReceived(byte[] buffer) {
                    }

                    @Override
                    public void onEndOfSpeech() {
                    }

                    @Override
                    public void onError(int error) {
                        // Ignore stale callbacks from an already-finished or cancelled session
                        if (!isVoicePanel || sessionId != voiceSessionId || recognizer != speechRecognizer) {
                            return;
                        }
                        // End this session and unbind immediately so the service never sends a
                        // trailing ERROR_SERVER_DISCONNECTED (11) after ERROR_NO_MATCH (7).
                        voiceSessionId++;
                        String partialFallback = lastPartialTranscript;
                        lastPartialTranscript = "";
                        destroySpeechRecognizer();

                        if (error == SpeechRecognizer.ERROR_NO_MATCH
                                || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                            Log.w(VOICE_LOG_TAG, "SpeechRecognizer no-match error=" + error + " lang=" + lang);
                        } else {
                            Log.e(VOICE_LOG_TAG, "SpeechRecognizer error=" + error + " lang=" + lang);
                        }

                        // If we already received live partial words before timeout/no-match/disconnect, commit them.
                        if (isRecoverableWithPartial(error) && !partialFallback.isEmpty()) {
                            commitPendingAvro();
                            commitDirectText(partialFallback + " ");
                            closeVoicePanel();
                            return;
                        }

                        // Auto-fallback from bn-BD to bn-IN when unsupported, unavailable, or disconnected.
                        if (shouldFallbackToBnIn(error, lang, triedBnInFallback)) {
                            triedBnInFallback = true;
                            startVoiceRecognition(KeyboardPrefs.VOICE_LANG_BN_IN, VOICE_RESTART_DELAY_MS);
                            return;
                        }

                        if (voiceOverlayView != null) {
                            boolean permDenied = (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS);
                            String title = permDenied
                                    ? getString(R.string.voice_permission_denied_title)
                                    : getString(R.string.voice_error_retry);
                            String detail = formatVoiceErrorReason(error) + " [" + lang + "]";
                            voiceOverlayView.showError(title, detail, permDenied);
                        }
                    }

                    @Override
                    public void onResults(Bundle results) {
                        if (!isVoicePanel || sessionId != voiceSessionId || recognizer != speechRecognizer) {
                            return;
                        }
                        voiceSessionId++;
                        String partialFallback = lastPartialTranscript;
                        lastPartialTranscript = "";
                        destroySpeechRecognizer();

                        ArrayList<String> matches = results != null
                                ? results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                : null;
                        String spoken = (matches != null && !matches.isEmpty() && matches.get(0) != null)
                                ? matches.get(0).trim()
                                : "";
                        if (spoken.isEmpty()) {
                            spoken = partialFallback;
                        }

                        if (!spoken.isEmpty()) {
                            commitPendingAvro();
                            commitDirectText(spoken + " ");
                            closeVoicePanel();
                        } else if (voiceOverlayView != null) {
                            voiceOverlayView.showError(
                                    getString(R.string.voice_error_retry),
                                    formatVoiceErrorReason(SpeechRecognizer.ERROR_NO_MATCH) + " [" + lang + "]",
                                    false
                            );
                        }
                    }

                    @Override
                    public void onPartialResults(Bundle partialResults) {
                        if (!isVoicePanel || sessionId != voiceSessionId
                                || recognizer != speechRecognizer
                                || voiceOverlayView == null || partialResults == null) {
                            return;
                        }
                        ArrayList<String> partials = partialResults
                                .getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                        if (partials != null && !partials.isEmpty() && partials.get(0) != null) {
                            String partialText = partials.get(0).trim();
                            if (!partialText.isEmpty()) {
                                lastPartialTranscript = partialText;
                                voiceOverlayView.updatePartialText(partialText);
                            }
                        }
                    }

                    @Override
                    public void onEvent(int eventType, Bundle params) {
                    }
                });

                Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, lang);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lang);
                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
                intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
                intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, VOICE_SILENCE_MS);
                intent.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, VOICE_SILENCE_MS);
                intent.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
                recognizer.startListening(intent);
            } catch (Exception e) {
                Log.e(VOICE_LOG_TAG, "Failed to start SpeechRecognizer", e);
                voiceSessionId++;
                destroySpeechRecognizer();
                if (voiceOverlayView != null) {
                    String reason = e.getMessage() != null && !e.getMessage().isEmpty()
                            ? e.getMessage()
                            : e.getClass().getSimpleName();
                    voiceOverlayView.showError(getString(R.string.voice_error_retry), reason, false);
                }
            }
        };

        if (delayMs > 0L) {
            repeatHandler.postDelayed(pendingVoiceStartRunnable, delayMs);
        } else {
            repeatHandler.post(pendingVoiceStartRunnable);
        }
    }

    static boolean shouldFallbackToBnIn(int errorCode, String lang, boolean alreadyTriedBnIn) {
        return !alreadyTriedBnIn
                && KeyboardPrefs.VOICE_LANG_BN.equals(lang)
                && (errorCode == 11 || errorCode == 12 || errorCode == 13);
    }

    static boolean isRecoverableWithPartial(int errorCode) {
        return errorCode == SpeechRecognizer.ERROR_NO_MATCH
                || errorCode == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                || errorCode == 11;
    }

    static String formatVoiceErrorReason(int errorCode) {
        switch (errorCode) {
            case SpeechRecognizer.ERROR_NETWORK_TIMEOUT:
                return "Network timeout";
            case SpeechRecognizer.ERROR_NETWORK:
                return "Network error";
            case SpeechRecognizer.ERROR_AUDIO:
                return "Audio recording error";
            case SpeechRecognizer.ERROR_SERVER:
                return "Server error";
            case SpeechRecognizer.ERROR_CLIENT:
                return "Client error (recognizer stopped)";
            case SpeechRecognizer.ERROR_SPEECH_TIMEOUT:
                return "No speech detected";
            case SpeechRecognizer.ERROR_NO_MATCH:
                return "No speech matched";
            case SpeechRecognizer.ERROR_RECOGNIZER_BUSY:
                return "Recognizer busy";
            case SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS:
                return "Permission denied";
            case 10:
                return "Too many requests";
            case 11:
                return "Recognizer service disconnected";
            case 12:
                return "Language not supported";
            case 13:
                return "Language not available";
            case 14:
                return "Cannot check language support";
            case 15:
                return "Cannot use downloaded model";
            default:
                return "Recognizer error (code " + errorCode + ")";
        }
    }

    private void closeVoicePanel() {
        closeVoicePanelInternal();
        updateToolbarState();
        rebuildKeyboardBody();
        refreshSuggestions();
    }

    private void closeVoicePanelInternal() {
        isVoicePanel = false;
        cancelPendingVoiceStart();
        voiceSessionId++;
        lastPartialTranscript = "";
        destroySpeechRecognizer();
        if (voiceOverlayView != null) {
            voiceOverlayView.stopPulseAnimation();
            voiceOverlayView.setVisibility(View.GONE);
        }
    }

    private void destroySpeechRecognizer() {
        SpeechRecognizer toDestroy = speechRecognizer;
        speechRecognizer = null;
        if (toDestroy != null) {
            try {
                toDestroy.cancel();
            } catch (Exception ignored) {
            }
            try {
                toDestroy.destroy();
            } catch (Exception ignored) {
            }
        }
    }

    private void rebuildKeyboardBody() {
        if (keysContainer == null || emojiPanelView == null
                || clipboardPanelView == null || numpadPanelView == null) {
            return;
        }

        cancelPendingKeyLongPress();
        numpadPanelView.cancelPendingLongPress();
        dismissKeyPopup();

        if (isVoicePanel && voiceOverlayView != null) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            voiceOverlayView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            return;
        }

        if (voiceOverlayView != null) {
            voiceOverlayView.stopPulseAnimation();
            voiceOverlayView.setVisibility(View.GONE);
        }

        if (isClipboardPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            clipboardPanelView.refresh();
            return;
        }

        if (isEmojiPanel) {
            keysContainer.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.VISIBLE);
            applyPanelHeights();
            emojiPanelView.openAndRefresh();
            return;
        }

        if (isNumpadPanel) {
            keysContainer.setVisibility(View.GONE);
            emojiPanelView.setVisibility(View.GONE);
            clipboardPanelView.setVisibility(View.GONE);
            numpadPanelView.setVisibility(View.VISIBLE);
            numpadPanelView.updateModeAndScale(currentMode, heightPercent, keySizePercent);
            return;
        }

        emojiPanelView.setVisibility(View.GONE);
        clipboardPanelView.setVisibility(View.GONE);
        numpadPanelView.setVisibility(View.GONE);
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
        if (showNumberRow) {
            keysContainer.addView(createDigitsRowForMode(42, 16, true));
        }
        keysContainer.addView(createHintedLetterRow(
                KeyboardLayouts.EN_ROW_1_LOWER,
                KeyboardLayouts.EN_ROW_1_UPPER,
                KeyboardLayouts.getDigitsRowForMode(currentMode),
                46, 18, isAvro
        ));
        keysContainer.addView(createPaddingCharRow(
                KeyboardLayouts.EN_ROW_2_LOWER, KeyboardLayouts.EN_ROW_2_UPPER, 46, 18, isAvro
        ));
        keysContainer.addView(createShiftRow(
                KeyboardLayouts.EN_ROW_3_LOWER, KeyboardLayouts.EN_ROW_3_UPPER, isAvro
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
            if (showNumberRow) {
                keysContainer.addView(createBanglaDigitsRow(42, 16));
            }
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_1, null, 46, 17, false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.BN_P2_ROW_2, null, 46, 17, false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.BN_P2_ROW_3, null, false));
        }
        keysContainer.addView(createBottomCommonRow());
    }

    private void buildSymbolsLayout() {
        if (!isSymbolsPage2) {
            keysContainer.addView(createDigitsRowForMode(42, 16, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_1, null, 46, 17, false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM_ROW_2, null, 46, 17, false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.SYM_ROW_3, null, false));
        } else {
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_0, null, 42, 16, false, true));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_1, null, 46, 15, false, false));
            keysContainer.addView(createCharRow(KeyboardLayouts.SYM2_ROW_2, null, 46, 16, false, false));
            keysContainer.addView(createShiftRow(KeyboardLayouts.SYM2_ROW_3, null, false));
        }
        keysContainer.addView(createBottomCommonRow());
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
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        int bgColor = compactTone ? activeTheme.keySpecialColor : activeTheme.keyNormalColor;
        int pressedColor = compactTone ? activeTheme.keySpecialPressedColor : activeTheme.keyNormalPressedColor;
        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        float hintSp = Math.max(7.5f, scaledTextSp(8));

        for (int i = 0; i < digits.length; i++) {
            final String primary = digits[i];
            final String alt = hints[i];
            View keyView = createHintedKeyView(
                    primary, alt, hPx, textSp, hintSp, bgColor, pressedColor,
                    () -> commitDigitText(primary),
                    () -> commitDigitText(alt),
                    null, null, false
            );
            row.addView(keyView);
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
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        float hintSp = Math.max(7.5f, scaledTextSp(8));

        for (String key : KeyboardLayouts.BN_DIGITS_ROW) {
            if (KeyboardLayouts.isDigitKey(key)) {
                final String primary = key;
                final String alt = KeyboardLayouts.getOppositeDigit(key);
                row.addView(createHintedKeyView(
                        primary, alt, hPx, textSp, hintSp, activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor,
                        () -> commitDigitText(primary),
                        () -> commitDigitText(alt),
                        null, null, false
                ));
            } else {
                TextView btn = createKeyButtonPx(key, hPx, textSp,
                        activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
                lp.setMargins(dp(2), 0, dp(2), 0);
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
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        float hintSp = Math.max(7.5f, scaledTextSp(8));
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            final String lower = lowerKeys[i];
            final String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            final String display = upper ? upperStr : lower;
            final String digitHint = (digitHints != null && i < digitHints.length) ? digitHints[i] : null;

            View keyView = createHintedKeyView(
                    display, digitHint, hPx, textSp, hintSp, activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor,
                    null,
                    digitHint != null ? () -> commitDigitText(digitHint) : null,
                    lower, upperStr, isAvro
            );
            row.addView(keyView);
        }
        return row;
    }

    private View createHintedKeyView(String primaryLabel, String hintLabel, int hPx,
                                     float textSp, float hintSp, int bgColor, int pressedColor,
                                     Runnable onPrimaryTap, Runnable onLongPressAlt,
                                     String slotLower, String slotUpper, boolean isAvroLetter) {
        FrameLayout container = new FrameLayout(this);
        container.setBackground(createKeyDrawable(bgColor, pressedColor, dp(cornerRadiusDp)));
        container.setClickable(true);
        container.setFocusable(true);
        container.setContentDescription(primaryLabel + (hintLabel != null ? ", " + hintLabel : ""));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        container.setLayoutParams(lp);

        TextView tvPrimary = new TextView(this);
        tvPrimary.setText(primaryLabel);
        tvPrimary.setTextColor(activeTheme.keyTextColor);
        tvPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
        tvPrimary.setTypeface(Typeface.DEFAULT_BOLD);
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
            tvHint.setTextColor(activeTheme.keyHintColor);
            tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, hintSp);
            tvHint.setTypeface(Typeface.DEFAULT_BOLD);
            tvHint.setPadding(0, dp(2), dp(3), 0);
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
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.setMargins(0, dp(2), 0, dp(2));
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

            TextView keyBtn = createKeyButtonPx(display, hPx, textSp, bgColor, pressedColor, activeTheme.keyTextColor);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro);
            row.addView(keyBtn);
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
        rowLp.setMargins(0, dp(2), 0, dp(2));
        row.setLayoutParams(rowLp);

        row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.45f));

        int hPx = scaledHeightPx(baseHeightDp);
        float textSp = scaledTextSp(baseTextSp);
        boolean upper = isShifted || isCapsLocked;

        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            TextView keyBtn = createKeyButtonPx(display, hPx, textSp,
                    activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, activeTheme.keyTextColor);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro);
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

        int hPx = scaledHeightPx(46);
        float shiftSp = scaledTextSp((isSymbolsPanel || currentMode == Mode.BANGLA) ? 13 : 18);
        float sideWeight = (isSymbolsPanel && isSymbolsPage2) ? 1.25f : 1.45f;

        TextView shiftBtn = createKeyButtonPx(
                resolveShiftLabel(), hPx, shiftSp,
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor
        );
        shiftBtn.setContentDescription(isSymbolsPanel
                ? (isSymbolsPage2 ? "?123" : "=\\<")
                : getString(R.string.cd_shift));
        LinearLayout.LayoutParams shiftLp = new LinearLayout.LayoutParams(0, hPx, sideWeight);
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

        float keySp = scaledTextSp((isSymbolsPanel && isSymbolsPage2) ? 15 : 17);
        boolean upper = isShifted || isCapsLocked;
        for (int i = 0; i < lowerKeys.length; i++) {
            String lower = lowerKeys[i];
            String upperStr = (upperKeys != null && i < upperKeys.length) ? upperKeys[i] : lower;
            String display = upper ? upperStr : lower;

            TextView keyBtn = createKeyButtonPx(display, hPx, keySp,
                    activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, activeTheme.keyTextColor);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, 1f);
            lp.setMargins(dp(2), 0, dp(2), 0);
            keyBtn.setLayoutParams(lp);

            if (upperKeys != null) {
                activeLetterSlots.add(new KeySlot(keyBtn, lower, upperStr));
            }
            attachSmoothCharKeyTouch(keyBtn, isAvro);
            row.addView(keyBtn);
        }

        TextView backspaceBtn = createKeyButtonPx("⌫", hPx, scaledTextSp(18),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        backspaceBtn.setContentDescription(getString(R.string.cd_backspace));
        LinearLayout.LayoutParams backLp = new LinearLayout.LayoutParams(0, hPx, sideWeight);
        backLp.setMargins(dp(3), 0, dp(2), 0);
        backspaceBtn.setLayoutParams(backLp);
        attachBackspaceTouchListener(backspaceBtn);
        row.addView(backspaceBtn);

        return row;
    }

    /**
     * Exact bottom row in all modes: [।] [😊] [,] [Space] [.] [?] [!] [Enter]
     */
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

        int hPx = scaledHeightPx(48);

        // 1. Bengali danda "।" button replacing bottom-left mode switch in ALL modes
        TextView dandaBtn = createKeyButtonPx("।", hPx, scaledTextSp(19),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        dandaBtn.setContentDescription(getString(R.string.cd_danda));
        LinearLayout.LayoutParams dandaLp = new LinearLayout.LayoutParams(0, hPx, 1.0f);
        dandaLp.setMargins(dp(2), 0, dp(2), 0);
        dandaBtn.setLayoutParams(dandaLp);
        attachSmoothPunctuationTouch(dandaBtn, "।");
        row.addView(dandaBtn);

        // 2. Emoji panel button
        TextView emojiBtn = createKeyButtonPx("😊", hPx, scaledTextSp(17),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        emojiBtn.setContentDescription(getString(R.string.cd_emoji));
        LinearLayout.LayoutParams emojiLp = new LinearLayout.LayoutParams(0, hPx, 1.0f);
        emojiLp.setMargins(dp(2), 0, dp(2), 0);
        emojiBtn.setLayoutParams(emojiLp);
        attachActionKeyTouch(emojiBtn, () -> {
            commitPendingAvro();
            isSymbolsPanel = false;
            isClipboardPanel = false;
            isEmojiPanel = true;
            updateToolbarState();
            rebuildKeyboardBody();
        });
        row.addView(emojiBtn);

        // 3. Comma key with small gear hint corner; long press 500ms opens Settings
        row.addView(createCommaSettingsKey(hPx, 0.95f));

        // 4. Space bar (double-tap = ". ", swipe left/right = move cursor)
        final String spaceLabel = getSpacebarLabel();
        TextView spaceBtn = createKeyButtonPx(spaceLabel, hPx, scaledTextSp(13),
                activeTheme.keyNormalColor, activeTheme.keyNormalPressedColor, activeTheme.keyHintColor);
        spaceBtn.setContentDescription(getString(R.string.cd_space));
        LinearLayout.LayoutParams spaceLp = new LinearLayout.LayoutParams(0, hPx, 3.35f);
        spaceLp.setMargins(dp(2), 0, dp(2), 0);
        spaceBtn.setLayoutParams(spaceLp);
        attachSpacebarTouchListener(spaceBtn, spaceLabel);
        row.addView(spaceBtn);

        // 5, 6, 7. Period, Question, Exclamation
        row.addView(createPunctuationKey(".", hPx, 0.85f));
        row.addView(createPunctuationKey("?", hPx, 0.85f));
        row.addView(createPunctuationKey("!", hPx, 0.85f));

        // 8. Enter key (long press toggles One-Hand Mode quickly)
        TextView enterBtn = createKeyButtonPx("↵", hPx, scaledTextSp(19),
                activeTheme.accentColor, activeTheme.accentPressedColor, activeTheme.accentTextColor);
        enterBtn.setTag("enter_key_button");
        enterBtn.setContentDescription(getString(R.string.cd_enter));
        LinearLayout.LayoutParams enterLp = new LinearLayout.LayoutParams(0, hPx, 1.45f);
        enterLp.setMargins(dp(2), 0, dp(2), 0);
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

    private View createCommaSettingsKey(int heightPx, float weight) {
        FrameLayout container = new FrameLayout(this);
        container.setBackground(createKeyDrawable(
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, dp(cornerRadiusDp)));
        container.setClickable(true);
        container.setFocusable(true);
        container.setContentDescription(getString(R.string.cd_comma_settings));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, heightPx, weight);
        lp.setMargins(dp(1), 0, dp(1), 0);
        container.setLayoutParams(lp);

        TextView tvComma = new TextView(this);
        tvComma.setText(",");
        tvComma.setTextColor(activeTheme.keyTextColor);
        tvComma.setTextSize(TypedValue.COMPLEX_UNIT_SP, scaledTextSp(17));
        tvComma.setTypeface(Typeface.DEFAULT_BOLD);
        tvComma.setGravity(Gravity.CENTER);
        container.addView(tvComma, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        TextView tvGearHint = new TextView(this);
        tvGearHint.setText("⚙");
        tvGearHint.setTextColor(activeTheme.keyHintColor);
        tvGearHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
        tvGearHint.setPadding(0, dp(2), dp(3), 0);
        FrameLayout.LayoutParams gearLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.END
        );
        container.addView(tvGearHint, gearLp);

        container.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    commaLongPressTriggered = false;
                    animateKeyDown(v);
                    performTapHaptic(v);
                    showKeyPopup(v, ",");
                    repeatHandler.removeCallbacks(commaLongPressRunnable);
                    repeatHandler.postDelayed(commaLongPressRunnable, COMMA_SETTINGS_LONG_PRESS_MS);
                    return true;
                case MotionEvent.ACTION_UP:
                    repeatHandler.removeCallbacks(commaLongPressRunnable);
                    animateKeyUp(v);
                    dismissKeyPopup();
                    if (!commaLongPressTriggered) {
                        onPunctuationPressed(",");
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    repeatHandler.removeCallbacks(commaLongPressRunnable);
                    animateKeyUp(v);
                    dismissKeyPopup();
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

    private String getSpacebarLabel() {
        if (currentMode == Mode.EN) {
            return "English";
        } else if (currentMode == Mode.BANGLA) {
            return "বাংলা";
        } else {
            return "Avro • বাংলা";
        }
    }

    private TextView createPunctuationKey(String symbol, int hPx, float weight) {
        TextView btn = createKeyButtonPx(symbol, hPx, scaledTextSp(16),
                activeTheme.keySpecialColor, activeTheme.keySpecialPressedColor, activeTheme.keyTextColor);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, hPx, weight);
        lp.setMargins(dp(1), 0, dp(1), 0);
        btn.setLayoutParams(lp);
        attachSmoothPunctuationTouch(btn, symbol);
        return btn;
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
        v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(35).start();
    }

    private void animateKeyUp(View v) {
        v.setPressed(false);
        v.animate().cancel();
        v.animate().scaleX(1f).scaleY(1f).setDuration(60).start();
    }

    private void onCharacterKeyPressed(String keyLabel, boolean isAvro) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) {
            return;
        }
        lastSpaceTapTimeMs = 0L;

        if (isAvro && !isSymbolsPanel) {
            avroComposingBuffer.append(keyLabel);
            String bengali = AvroParser.stripTrailingHasant(AvroParser.parse(avroComposingBuffer.toString()));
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

    private String resolveShiftLabel() {
        if (isSymbolsPanel) {
            return isSymbolsPage2 ? "?123" : "=\\<";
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
                shiftActive ? activeTheme.accentColor : activeTheme.keySpecialColor,
                shiftActive ? activeTheme.accentPressedColor : activeTheme.keySpecialPressedColor,
                dp(cornerRadiusDp)
        ));
        activeShiftBtn.setTextColor(shiftActive ? activeTheme.accentTextColor : activeTheme.keyTextColor);
    }

    private void onSpacePressed() {
        InputConnection ic = getCurrentInputConnection();
        long now = System.currentTimeMillis();

        // Double tap space = ". "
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

        // Learn frequently typed words (only outside password fields)
        if (!isPasswordField) {
            if (currentMode == Mode.AVRO && avroComposingBuffer.length() > 0) {
                String romanKey = avroComposingBuffer.toString();
                String bnWord = AvroParser.stripTrailingHasant(AvroParser.parse(romanKey));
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
                String bengali = AvroParser.stripTrailingHasant(AvroParser.parse(avroComposingBuffer.toString()));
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
                // If deleting a character leaves a trailing hasant, delete it together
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
        if (currentMode != Mode.EN || isSymbolsPanel || isNumpadPanel
                || isEmojiPanel || isClipboardPanel || isCapsLocked) {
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
            String bengali = AvroParser.stripTrailingHasant(AvroParser.parse(avroComposingBuffer.toString()));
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
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setSingleLine(true);
        btn.setMinHeight(heightPx);
        btn.setMinimumHeight(heightPx);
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
                keyOpacityPercent
        );
    }

    private Drawable createRoundedDrawable(int fillColor, int strokeColor, int radiusPx) {
        return KeyboardTheme.createRoundedDrawable(fillColor, strokeColor, dp(1), radiusPx);
    }

    private void performTapHaptic(View view) {
        if (hapticEnabled && view != null) {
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
