package com.emon.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Stores user preferences, keyboard size settings, clipboard history, and recent emojis
 * for EMON KEYBOARD.
 */
public final class KeyboardPrefs {

    public static final String PREFS_NAME = "emon_keyboard_prefs";
    public static final String KEY_HAPTIC_ENABLED = "haptic_enabled";
    public static final String KEY_SHOW_NUMBER_ROW = "kb_show_number_row";

    public static final String KEY_HEIGHT_PERCENT = "kb_height_percent";
    public static final String KEY_SIZE_PERCENT = "kb_key_size_percent";
    public static final String KEY_BOTTOM_PADDING_DP = "kb_bottom_padding_dp";

    public static final String KEY_CLIPBOARD_HISTORY = "kb_clipboard_history";
    public static final String KEY_CLIPBOARD_PINNED = "kb_clipboard_pinned";
    public static final String KEY_CLIPBOARD_RECENT = "kb_clipboard_recent";
    public static final String KEY_RECENT_EMOJIS = "kb_recent_emojis";
    public static final String KEY_RECENT_KAOMOJI = "kb_recent_kaomoji";
    public static final String KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code";

    // Theme & Key Style preferences
    public static final String KEY_THEME_ID = "kb_theme_id";
    public static final String KEY_BG_PHOTO_URI = "kb_bg_photo_uri";
    public static final String KEY_BG_PHOTO_ENABLED = "kb_bg_photo_enabled";
    public static final String KEY_BG_PHOTO_VERSION = "kb_bg_photo_version";
    public static final String KEY_BG_BLUR = "kb_bg_blur";
    public static final String KEY_BG_DARKNESS = "kb_bg_darkness";
    public static final String KEY_TRANSPARENCY_PERCENT = "kb_key_transparency_percent";
    public static final String KEY_CORNER_RADIUS_DP = "kb_key_corner_radius_dp";
    public static final String KEY_BORDER_ENABLED = "kb_key_border_enabled";

    // Voice typing, Personal dictionary, One-hand mode preferences
    public static final String KEY_VOICE_LANG = "kb_voice_lang_v2";
    public static final String KEY_PENDING_VOICE_TEXT = "kb_pending_voice_text";
    public static final String KEY_MIC_PERM_ASKED = "kb_mic_perm_asked";
    public static final String VOICE_LANG_BN = "bn-BD";
    public static final String VOICE_LANG_EN = "en-US";

    public static final String KEY_ONE_HAND_ENABLED = "kb_one_hand_enabled";
    public static final String KEY_ONE_HAND_SIDE = "kb_one_hand_side";
    public static final String ONE_HAND_SIDE_RIGHT = "right";
    public static final String ONE_HAND_SIDE_LEFT = "left";

    public static final String KEY_PERSONAL_DICT = "kb_personal_dict";
    public static final int LEARN_WORD_THRESHOLD = 3;
    public static final int MAX_PERSONAL_DICT_ENTRIES = 500;

    // New typing feel & settings preferences
    public static final String KEY_KEY_GAP_DP = "kb_key_gap_dp";
    public static final String KEY_FONT_SIZE_SP = "kb_font_size_sp";
    public static final String KEY_VIBRATION_STRENGTH = "kb_vibration_strength";
    public static final String KEY_SOUND_ENABLED = "kb_sound_enabled";
    public static final String KEY_SUGGESTIONS_ENABLED = "kb_suggestions_enabled";
    public static final String KEY_AUTO_CAPITAL_ENABLED = "kb_auto_capital_enabled";
    public static final String KEY_DOUBLE_SPACE_PERIOD_ENABLED = "kb_double_space_period_enabled";
    public static final String KEY_APP_THEME_MODE = "app_theme_mode";
    public static final String KEY_INCOGNITO_ENABLED = "kb_incognito_enabled";
    public static final String KEY_VOLUME_CURSOR_ENABLED = "kb_volume_cursor_enabled";
    public static final String KEY_CVX_LONG_PRESS_ENABLED = "kb_cvx_long_press_enabled";
    public static final String KEY_LETTER_SYMBOL_LONG_PRESS = "kb_letter_symbol_long_press";
    public static final String KEY_SETUP_DONE = "setup_done";

    public static final String APP_THEME_DARK = "dark";
    public static final String APP_THEME_LIGHT = "light";
    public static final String APP_THEME_AUTO = "auto";

    public static final int DEFAULT_HEIGHT_PERCENT = 100;
    public static final int MIN_HEIGHT_PERCENT = 75;
    public static final int MAX_HEIGHT_PERCENT = 135;

    public static final int DEFAULT_KEY_SIZE_PERCENT = 100;
    public static final int MIN_KEY_SIZE_PERCENT = 80;
    public static final int MAX_KEY_SIZE_PERCENT = 125;

    public static final int DEFAULT_KEY_GAP_DP = 4;
    public static final int MIN_KEY_GAP_DP = 1;
    public static final int MAX_KEY_GAP_DP = 8;

    public static final int DEFAULT_FONT_SIZE_SP = 20;
    public static final int MIN_FONT_SIZE_SP = 15;
    public static final int MAX_FONT_SIZE_SP = 24;

    public static final int DEFAULT_VIBRATION_STRENGTH = 45;
    public static final int MIN_VIBRATION_STRENGTH = 10;
    public static final int MAX_VIBRATION_STRENGTH = 100;

    public static final int DEFAULT_BOTTOM_PADDING_DP = 10;
    public static final int MIN_BOTTOM_PADDING_DP = 0;
    public static final int MAX_BOTTOM_PADDING_DP = 40;

    public static final int DEFAULT_BG_BLUR = 0;
    public static final int MIN_BG_BLUR = 0;
    public static final int MAX_BG_BLUR = 25;

    public static final int DEFAULT_BG_DARKNESS = 50;
    public static final int MIN_BG_DARKNESS = 0;
    public static final int MAX_BG_DARKNESS = 85;

    public static final int DEFAULT_TRANSPARENCY_PERCENT = 0;
    public static final int MIN_TRANSPARENCY_PERCENT = 0;
    public static final int MAX_TRANSPARENCY_PERCENT = 75;

    public static final int DEFAULT_CORNER_RADIUS_DP = 9;
    public static final int MIN_CORNER_RADIUS_DP = 0;
    public static final int MAX_CORNER_RADIUS_DP = 24;

    public static final boolean DEFAULT_BORDER_ENABLED = true;
    public static final boolean DEFAULT_SHOW_NUMBER_ROW = true;
    public static final boolean DEFAULT_SOUND_ENABLED = false;
    public static final boolean DEFAULT_SUGGESTIONS_ENABLED = true;
    public static final boolean DEFAULT_AUTO_CAPITAL_ENABLED = true;
    public static final boolean DEFAULT_DOUBLE_SPACE_PERIOD_ENABLED = true;
    public static final boolean DEFAULT_VOLUME_CURSOR_ENABLED = true;
    public static final boolean DEFAULT_CVX_LONG_PRESS_ENABLED = true;
    public static final boolean DEFAULT_LETTER_SYMBOL_LONG_PRESS = true;

    public static final int MAX_CLIPBOARD_ITEMS = 20;
    public static final int MAX_RECENT_EMOJIS = 36;
    public static final int MAX_RECENT_KAOMOJI = 24;

    public static final class ClipboardItem {
        public final String text;
        public boolean pinned;
        public final long timestamp;

        public ClipboardItem(String text, boolean pinned, long timestamp) {
            this.text = text;
            this.pinned = pinned;
            this.timestamp = timestamp;
        }
    }

    public static final class LearnedWord {
        public final String word;
        public final String romanKey;
        public int count;
        public long timestamp;

        public LearnedWord(String word, String romanKey, int count, long timestamp) {
            this.word = word;
            this.romanKey = romanKey != null ? romanKey : "";
            this.count = count;
            this.timestamp = timestamp;
        }
    }

    private KeyboardPrefs() {
    }

    public static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isHapticEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_HAPTIC_ENABLED, true);
    }

    public static void setHapticEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_HAPTIC_ENABLED, enabled).apply();
    }

    public static boolean isShowNumberRow(Context context) {
        return getPrefs(context).getBoolean(KEY_SHOW_NUMBER_ROW, DEFAULT_SHOW_NUMBER_ROW);
    }

    public static void setShowNumberRow(Context context, boolean show) {
        getPrefs(context).edit().putBoolean(KEY_SHOW_NUMBER_ROW, show).commit();
    }

    public static int getHeightPercent(Context context) {
        return clamp(getPrefs(context).getInt(KEY_HEIGHT_PERCENT, DEFAULT_HEIGHT_PERCENT),
                MIN_HEIGHT_PERCENT, MAX_HEIGHT_PERCENT);
    }

    public static void setHeightPercent(Context context, int percent) {
        getPrefs(context).edit().putInt(KEY_HEIGHT_PERCENT,
                clamp(percent, MIN_HEIGHT_PERCENT, MAX_HEIGHT_PERCENT)).apply();
    }

    public static int getKeySizePercent(Context context) {
        return clamp(getPrefs(context).getInt(KEY_SIZE_PERCENT, DEFAULT_KEY_SIZE_PERCENT),
                MIN_KEY_SIZE_PERCENT, MAX_KEY_SIZE_PERCENT);
    }

    public static void setKeySizePercent(Context context, int percent) {
        getPrefs(context).edit().putInt(KEY_SIZE_PERCENT,
                clamp(percent, MIN_KEY_SIZE_PERCENT, MAX_KEY_SIZE_PERCENT)).apply();
    }

    public static int getBottomPaddingDp(Context context) {
        return clamp(getPrefs(context).getInt(KEY_BOTTOM_PADDING_DP, DEFAULT_BOTTOM_PADDING_DP),
                MIN_BOTTOM_PADDING_DP, MAX_BOTTOM_PADDING_DP);
    }

    public static void setBottomPaddingDp(Context context, int paddingDp) {
        getPrefs(context).edit().putInt(KEY_BOTTOM_PADDING_DP,
                clamp(paddingDp, MIN_BOTTOM_PADDING_DP, MAX_BOTTOM_PADDING_DP)).apply();
    }

    public static int getKeyGapDp(Context context) {
        return clamp(getPrefs(context).getInt(KEY_KEY_GAP_DP, DEFAULT_KEY_GAP_DP),
                MIN_KEY_GAP_DP, MAX_KEY_GAP_DP);
    }

    public static void setKeyGapDp(Context context, int gapDp) {
        getPrefs(context).edit().putInt(KEY_KEY_GAP_DP,
                clamp(gapDp, MIN_KEY_GAP_DP, MAX_KEY_GAP_DP)).apply();
    }

    public static int getFontSizeSp(Context context) {
        return clamp(getPrefs(context).getInt(KEY_FONT_SIZE_SP, DEFAULT_FONT_SIZE_SP),
                MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP);
    }

    public static void setFontSizeSp(Context context, int sp) {
        getPrefs(context).edit().putInt(KEY_FONT_SIZE_SP,
                clamp(sp, MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP)).apply();
    }

    public static int getVibrationStrength(Context context) {
        return clamp(getPrefs(context).getInt(KEY_VIBRATION_STRENGTH, DEFAULT_VIBRATION_STRENGTH),
                MIN_VIBRATION_STRENGTH, MAX_VIBRATION_STRENGTH);
    }

    public static void setVibrationStrength(Context context, int strength) {
        getPrefs(context).edit().putInt(KEY_VIBRATION_STRENGTH,
                clamp(strength, MIN_VIBRATION_STRENGTH, MAX_VIBRATION_STRENGTH)).apply();
    }

    public static boolean isSoundEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED);
    }

    public static void setSoundEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }

    public static boolean isSuggestionsEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_SUGGESTIONS_ENABLED, DEFAULT_SUGGESTIONS_ENABLED);
    }

    public static void setSuggestionsEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_SUGGESTIONS_ENABLED, enabled).apply();
    }

    public static boolean isAutoCapitalEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_AUTO_CAPITAL_ENABLED, DEFAULT_AUTO_CAPITAL_ENABLED);
    }

    public static void setAutoCapitalEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_CAPITAL_ENABLED, enabled).apply();
    }

    public static boolean isDoubleSpacePeriodEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_DOUBLE_SPACE_PERIOD_ENABLED, DEFAULT_DOUBLE_SPACE_PERIOD_ENABLED);
    }

    public static void setDoubleSpacePeriodEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD_ENABLED, enabled).apply();
    }

    public static String getAppThemeMode(Context context) {
        String mode = getPrefs(context).getString(KEY_APP_THEME_MODE, APP_THEME_DARK);
        if (APP_THEME_LIGHT.equals(mode) || APP_THEME_AUTO.equals(mode)) {
            return mode;
        }
        return APP_THEME_DARK;
    }

    public static void setAppThemeMode(Context context, String mode) {
        String safe = APP_THEME_DARK;
        if (APP_THEME_LIGHT.equals(mode) || APP_THEME_AUTO.equals(mode)) {
            safe = mode;
        }
        getPrefs(context).edit().putString(KEY_APP_THEME_MODE, safe).commit();
    }

    public static boolean isIncognitoEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_INCOGNITO_ENABLED, false);
    }

    public static void setIncognitoEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_INCOGNITO_ENABLED, enabled).commit();
    }

    public static boolean toggleIncognito(Context context) {
        boolean next = !isIncognitoEnabled(context);
        setIncognitoEnabled(context, next);
        return next;
    }

    public static boolean isVolumeCursorEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_VOLUME_CURSOR_ENABLED, DEFAULT_VOLUME_CURSOR_ENABLED);
    }

    public static void setVolumeCursorEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_VOLUME_CURSOR_ENABLED, enabled).commit();
    }

    public static boolean isCvxLongPressEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_CVX_LONG_PRESS_ENABLED, DEFAULT_CVX_LONG_PRESS_ENABLED);
    }

    public static void setCvxLongPressEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_CVX_LONG_PRESS_ENABLED, enabled).commit();
    }

    public static void resetSizeDefaults(Context context) {
        getPrefs(context).edit()
                .putInt(KEY_HEIGHT_PERCENT, DEFAULT_HEIGHT_PERCENT)
                .putInt(KEY_SIZE_PERCENT, DEFAULT_KEY_SIZE_PERCENT)
                .putInt(KEY_KEY_GAP_DP, DEFAULT_KEY_GAP_DP)
                .putInt(KEY_FONT_SIZE_SP, DEFAULT_FONT_SIZE_SP)
                .putInt(KEY_BOTTOM_PADDING_DP, DEFAULT_BOTTOM_PADDING_DP)
                .apply();
    }

    public static int getLastSeenVersionCode(Context context) {
        return getPrefs(context).getInt(KEY_LAST_SEEN_VERSION_CODE, -1);
    }

    public static void setLastSeenVersionCode(Context context, int versionCode) {
        getPrefs(context).edit().putInt(KEY_LAST_SEEN_VERSION_CODE, versionCode).commit();
    }

    // ---- Theme & Key Style ----

    public static String getThemeId(Context context) {
        return getPrefs(context).getString(KEY_THEME_ID, KeyboardTheme.ID_DARK_TEAL);
    }

    public static void setThemeId(Context context, String themeId) {
        getPrefs(context).edit()
                .putString(KEY_THEME_ID, KeyboardTheme.getById(themeId).id)
                .commit();
    }

    /**
     * Applies a ready theme immediately and deactivates any active custom photo background
     * (keeping the photo file on disk so the user can re-apply it in one tap if desired).
     */
    public static void applyThemeAndClearPhoto(Context context, String themeId) {
        long nextVersion = getBgPhotoVersion(context) + 1L;
        getPrefs(context).edit()
                .putString(KEY_THEME_ID, KeyboardTheme.getById(themeId).id)
                .putBoolean(KEY_BG_PHOTO_ENABLED, false)
                .putLong(KEY_BG_PHOTO_VERSION, nextVersion)
                .commit();
    }

    public static KeyboardTheme getActiveTheme(Context context) {
        return KeyboardTheme.getById(getThemeId(context));
    }

    public static String getBgPhotoUri(Context context) {
        return getPrefs(context).getString(KEY_BG_PHOTO_URI, "");
    }

    public static void setBgPhotoUri(Context context, String uriOrPath) {
        String safe = uriOrPath != null ? uriOrPath : "";
        long nextVersion = getBgPhotoVersion(context) + 1L;
        getPrefs(context).edit()
                .putString(KEY_BG_PHOTO_URI, safe)
                .putBoolean(KEY_BG_PHOTO_ENABLED, !safe.isEmpty())
                .putLong(KEY_BG_PHOTO_VERSION, nextVersion)
                .commit();
    }

    public static boolean isBgPhotoEnabled(Context context) {
        SharedPreferences prefs = getPrefs(context);
        if (prefs.contains(KEY_BG_PHOTO_ENABLED)) {
            return prefs.getBoolean(KEY_BG_PHOTO_ENABLED, false);
        }
        String legacyUri = prefs.getString(KEY_BG_PHOTO_URI, "");
        return legacyUri != null && !legacyUri.isEmpty();
    }

    public static void setBgPhotoEnabled(Context context, boolean enabled) {
        long nextVersion = getBgPhotoVersion(context) + 1L;
        getPrefs(context).edit()
                .putBoolean(KEY_BG_PHOTO_ENABLED, enabled)
                .putLong(KEY_BG_PHOTO_VERSION, nextVersion)
                .commit();
    }

    public static long getBgPhotoVersion(Context context) {
        return getPrefs(context).getLong(KEY_BG_PHOTO_VERSION, 0L);
    }

    public static int getBgBlur(Context context) {
        return clamp(getPrefs(context).getInt(KEY_BG_BLUR, DEFAULT_BG_BLUR), MIN_BG_BLUR, MAX_BG_BLUR);
    }

    public static void setBgBlur(Context context, int blur) {
        getPrefs(context).edit().putInt(KEY_BG_BLUR, clamp(blur, MIN_BG_BLUR, MAX_BG_BLUR)).commit();
    }

    public static int getBgDarkness(Context context) {
        return clamp(getPrefs(context).getInt(KEY_BG_DARKNESS, DEFAULT_BG_DARKNESS),
                MIN_BG_DARKNESS, MAX_BG_DARKNESS);
    }

    public static void setBgDarkness(Context context, int darkness) {
        getPrefs(context).edit().putInt(KEY_BG_DARKNESS,
                clamp(darkness, MIN_BG_DARKNESS, MAX_BG_DARKNESS)).commit();
    }

    /**
     * Transparency percent (0 = solid keys, 75 = very transparent keys).
     */
    public static int getKeyTransparencyPercent(Context context) {
        return clamp(getPrefs(context).getInt(KEY_TRANSPARENCY_PERCENT, DEFAULT_TRANSPARENCY_PERCENT),
                MIN_TRANSPARENCY_PERCENT, MAX_TRANSPARENCY_PERCENT);
    }

    public static void setKeyTransparencyPercent(Context context, int transparencyPercent) {
        getPrefs(context).edit().putInt(KEY_TRANSPARENCY_PERCENT,
                clamp(transparencyPercent, MIN_TRANSPARENCY_PERCENT, MAX_TRANSPARENCY_PERCENT)).commit();
    }

    public static int getKeyOpacityPercent(Context context) {
        return 100 - getKeyTransparencyPercent(context);
    }

    public static int getKeyCornerRadiusDp(Context context) {
        return clamp(getPrefs(context).getInt(KEY_CORNER_RADIUS_DP, DEFAULT_CORNER_RADIUS_DP),
                MIN_CORNER_RADIUS_DP, MAX_CORNER_RADIUS_DP);
    }

    public static void setKeyCornerRadiusDp(Context context, int radiusDp) {
        getPrefs(context).edit().putInt(KEY_CORNER_RADIUS_DP,
                clamp(radiusDp, MIN_CORNER_RADIUS_DP, MAX_CORNER_RADIUS_DP)).commit();
    }

    public static boolean isKeyBorderEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_BORDER_ENABLED, DEFAULT_BORDER_ENABLED);
    }

    public static void setKeyBorderEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_BORDER_ENABLED, enabled).commit();
    }

    public static boolean isThemePrefKey(String key) {
        return KEY_THEME_ID.equals(key)
                || KEY_BG_PHOTO_URI.equals(key)
                || KEY_BG_PHOTO_ENABLED.equals(key)
                || KEY_BG_PHOTO_VERSION.equals(key)
                || KEY_BG_BLUR.equals(key)
                || KEY_BG_DARKNESS.equals(key)
                || KEY_TRANSPARENCY_PERCENT.equals(key)
                || KEY_CORNER_RADIUS_DP.equals(key)
                || KEY_BORDER_ENABLED.equals(key);
    }

    // ---- Clipboard history: separate Pinned (unlimited, forever) & Recent (max 20) ----

    private static void migrateLegacyClipboardIfNeeded(Context context) {
        SharedPreferences prefs = getPrefs(context);
        if (!prefs.contains(KEY_CLIPBOARD_HISTORY)) {
            return;
        }
        List<ClipboardItem> legacy = parseClipboardArray(prefs.getString(KEY_CLIPBOARD_HISTORY, "[]"), null);
        List<ClipboardItem> pinned = parseClipboardArray(prefs.getString(KEY_CLIPBOARD_PINNED, "[]"), true);
        List<ClipboardItem> recent = parseClipboardArray(prefs.getString(KEY_CLIPBOARD_RECENT, "[]"), false);

        for (ClipboardItem item : legacy) {
            if (item.pinned) {
                if (!containsText(pinned, item.text)) {
                    pinned.add(item);
                }
            } else if (!containsText(pinned, item.text) && !containsText(recent, item.text)) {
                recent.add(item);
            }
        }
        while (recent.size() > MAX_CLIPBOARD_ITEMS) {
            recent.remove(recent.size() - 1);
        }

        prefs.edit()
                .putString(KEY_CLIPBOARD_PINNED, serializeClipboardArray(pinned))
                .putString(KEY_CLIPBOARD_RECENT, serializeClipboardArray(recent))
                .remove(KEY_CLIPBOARD_HISTORY)
                .commit();
    }

    public static List<ClipboardItem> getPinnedClipboardItems(Context context) {
        migrateLegacyClipboardIfNeeded(context);
        return parseClipboardArray(getPrefs(context).getString(KEY_CLIPBOARD_PINNED, "[]"), true);
    }

    public static List<ClipboardItem> getRecentClipboardItems(Context context) {
        migrateLegacyClipboardIfNeeded(context);
        List<ClipboardItem> recent = parseClipboardArray(getPrefs(context).getString(KEY_CLIPBOARD_RECENT, "[]"), false);
        while (recent.size() > MAX_CLIPBOARD_ITEMS) {
            recent.remove(recent.size() - 1);
        }
        return recent;
    }

    public static List<ClipboardItem> getClipboardHistory(Context context) {
        List<ClipboardItem> pinned = getPinnedClipboardItems(context);
        List<ClipboardItem> recent = getRecentClipboardItems(context);
        List<ClipboardItem> combined = new ArrayList<>(pinned.size() + recent.size());
        combined.addAll(pinned);
        combined.addAll(recent);
        return combined;
    }

    public static void addClipboardText(Context context, String rawText) {
        if (rawText == null) {
            return;
        }
        String text = rawText.trim();
        if (text.isEmpty()) {
            return;
        }
        List<ClipboardItem> pinned = getPinnedClipboardItems(context);
        if (containsText(pinned, text)) {
            return;
        }

        List<ClipboardItem> recent = getRecentClipboardItems(context);
        removeByText(recent, text);
        recent.add(0, new ClipboardItem(text, false, System.currentTimeMillis()));
        while (recent.size() > MAX_CLIPBOARD_ITEMS) {
            recent.remove(recent.size() - 1);
        }
        getPrefs(context).edit()
                .putString(KEY_CLIPBOARD_RECENT, serializeClipboardArray(recent))
                .apply();
    }

    public static void togglePinClipboardItem(Context context, String text) {
        if (text == null || text.isEmpty()) {
            return;
        }
        List<ClipboardItem> pinned = getPinnedClipboardItems(context);
        List<ClipboardItem> recent = getRecentClipboardItems(context);

        if (containsText(pinned, text)) {
            removeByText(pinned, text);
            removeByText(recent, text);
            recent.add(0, new ClipboardItem(text, false, System.currentTimeMillis()));
            while (recent.size() > MAX_CLIPBOARD_ITEMS) {
                recent.remove(recent.size() - 1);
            }
        } else {
            removeByText(recent, text);
            pinned.add(0, new ClipboardItem(text, true, System.currentTimeMillis()));
        }

        getPrefs(context).edit()
                .putString(KEY_CLIPBOARD_PINNED, serializeClipboardArray(pinned))
                .putString(KEY_CLIPBOARD_RECENT, serializeClipboardArray(recent))
                .commit();
    }

    public static void deleteClipboardItem(Context context, String text) {
        if (text == null) {
            return;
        }
        List<ClipboardItem> pinned = getPinnedClipboardItems(context);
        List<ClipboardItem> recent = getRecentClipboardItems(context);
        removeByText(pinned, text);
        removeByText(recent, text);

        getPrefs(context).edit()
                .putString(KEY_CLIPBOARD_PINNED, serializeClipboardArray(pinned))
                .putString(KEY_CLIPBOARD_RECENT, serializeClipboardArray(recent))
                .commit();
    }

    /**
     * Clears ONLY unpinned Recent clipboard history. Pinned items are NEVER deleted by Clear All.
     */
    public static void clearRecentClipboardHistory(Context context) {
        migrateLegacyClipboardIfNeeded(context);
        getPrefs(context).edit()
                .putString(KEY_CLIPBOARD_RECENT, "[]")
                .commit();
    }

    public static void clearClipboardHistory(Context context) {
        clearRecentClipboardHistory(context);
    }

    public static void clearAllClipboardIncludingPinnedForTests(Context context) {
        getPrefs(context).edit()
                .putString(KEY_CLIPBOARD_PINNED, "[]")
                .putString(KEY_CLIPBOARD_RECENT, "[]")
                .remove(KEY_CLIPBOARD_HISTORY)
                .commit();
    }

    private static List<ClipboardItem> parseClipboardArray(String json, Boolean forcePinned) {
        List<ClipboardItem> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String text = obj.optString("text", "");
                if (text.isEmpty() || containsText(list, text)) {
                    continue;
                }
                boolean isPinned = forcePinned != null ? forcePinned : obj.optBoolean("pinned", false);
                long ts = obj.optLong("ts", 0L);
                list.add(new ClipboardItem(text, isPinned, ts));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static String serializeClipboardArray(List<ClipboardItem> items) {
        JSONArray array = new JSONArray();
        try {
            for (ClipboardItem item : items) {
                if (item == null || item.text == null || item.text.isEmpty()) {
                    continue;
                }
                JSONObject obj = new JSONObject();
                obj.put("text", item.text);
                obj.put("pinned", item.pinned);
                obj.put("ts", item.timestamp);
                array.put(obj);
            }
        } catch (Exception ignored) {
        }
        return array.toString();
    }

    private static boolean containsText(List<ClipboardItem> list, String text) {
        for (ClipboardItem item : list) {
            if (text.equals(item.text)) {
                return true;
            }
        }
        return false;
    }

    private static void removeByText(List<ClipboardItem> list, String text) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (text.equals(list.get(i).text)) {
                list.remove(i);
            }
        }
    }

    // ---- Recently used emojis ----

    public static List<String> getRecentEmojis(Context context) {
        String json = getPrefs(context).getString(KEY_RECENT_EMOJIS, "[]");
        List<String> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                String e = array.optString(i, "");
                if (!e.isEmpty() && !list.contains(e)) {
                    list.add(e);
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static void recordRecentEmoji(Context context, String emoji) {
        if (emoji == null || emoji.isEmpty()) {
            return;
        }
        List<String> list = getRecentEmojis(context);
        list.remove(emoji);
        list.add(0, emoji);
        while (list.size() > MAX_RECENT_EMOJIS) {
            list.remove(list.size() - 1);
        }
        JSONArray array = new JSONArray();
        for (String e : list) {
            array.put(e);
        }
        getPrefs(context).edit().putString(KEY_RECENT_EMOJIS, array.toString()).apply();
    }

    // ---- Recently used kaomoji ----

    public static List<String> getRecentKaomoji(Context context) {
        String json = getPrefs(context).getString(KEY_RECENT_KAOMOJI, "[]");
        List<String> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                String k = array.optString(i, "");
                if (!k.isEmpty() && !list.contains(k)) {
                    list.add(k);
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    public static void recordRecentKaomoji(Context context, String kaomoji) {
        if (kaomoji == null || kaomoji.isEmpty()) {
            return;
        }
        List<String> list = getRecentKaomoji(context);
        list.remove(kaomoji);
        list.add(0, kaomoji);
        while (list.size() > MAX_RECENT_KAOMOJI) {
            list.remove(list.size() - 1);
        }
        JSONArray array = new JSONArray();
        for (String k : list) {
            array.put(k);
        }
        getPrefs(context).edit().putString(KEY_RECENT_KAOMOJI, array.toString()).apply();
    }

    // ---- Voice Typing language & auto-start handoff ----

    public static String getVoiceLanguage(Context context) {
        String lang = getPrefs(context).getString(KEY_VOICE_LANG, VOICE_LANG_BN);
        return VOICE_LANG_EN.equals(lang) ? VOICE_LANG_EN : VOICE_LANG_BN;
    }

    public static boolean isBanglaVoiceLanguage(String langCode) {
        return langCode == null || langCode.isEmpty() || langCode.startsWith("bn");
    }

    public static void setVoiceLanguage(Context context, String langCode) {
        String safe = VOICE_LANG_EN.equals(langCode) ? VOICE_LANG_EN : VOICE_LANG_BN;
        getPrefs(context).edit().putString(KEY_VOICE_LANG, safe).commit();
    }

    public static String toggleVoiceLanguage(Context context) {
        String next = isBanglaVoiceLanguage(getVoiceLanguage(context)) ? VOICE_LANG_EN : VOICE_LANG_BN;
        setVoiceLanguage(context, next);
        return next;
    }

    public static void setPendingVoiceText(Context context, String text) {
        if (text == null || text.trim().isEmpty()) {
            getPrefs(context).edit().remove(KEY_PENDING_VOICE_TEXT).commit();
        } else {
            getPrefs(context).edit().putString(KEY_PENDING_VOICE_TEXT, text.trim()).commit();
        }
    }

    public static String consumePendingVoiceText(Context context) {
        SharedPreferences prefs = getPrefs(context);
        String text = prefs.getString(KEY_PENDING_VOICE_TEXT, null);
        if (text != null) {
            prefs.edit().remove(KEY_PENDING_VOICE_TEXT).commit();
        }
        return text;
    }

    public static boolean hasAskedMicPermission(Context context) {
        return getPrefs(context).getBoolean(KEY_MIC_PERM_ASKED, false);
    }

    public static void setAskedMicPermission(Context context, boolean asked) {
        getPrefs(context).edit().putBoolean(KEY_MIC_PERM_ASKED, asked).commit();
    }

    // ---- One-Hand Mode ----

    public static boolean isOneHandEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_ONE_HAND_ENABLED, false);
    }

    public static void setOneHandEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_ONE_HAND_ENABLED, enabled).commit();
    }

    public static String getOneHandSide(Context context) {
        String side = getPrefs(context).getString(KEY_ONE_HAND_SIDE, ONE_HAND_SIDE_RIGHT);
        return ONE_HAND_SIDE_LEFT.equals(side) ? ONE_HAND_SIDE_LEFT : ONE_HAND_SIDE_RIGHT;
    }

    public static void setOneHandSide(Context context, String side) {
        String safe = ONE_HAND_SIDE_LEFT.equals(side) ? ONE_HAND_SIDE_LEFT : ONE_HAND_SIDE_RIGHT;
        getPrefs(context).edit().putString(KEY_ONE_HAND_SIDE, safe).commit();
    }

    public static String toggleOneHandSide(Context context) {
        String next = ONE_HAND_RIGHT_OR_LEFT_FLIP(getOneHandSide(context));
        setOneHandSide(context, next);
        return next;
    }

    private static String ONE_HAND_RIGHT_OR_LEFT_FLIP(String current) {
        return ONE_HAND_SIDE_LEFT.equals(current) ? ONE_HAND_SIDE_RIGHT : ONE_HAND_SIDE_LEFT;
    }

    // ---- Password detection ----

    public static boolean isPasswordEditorInfo(EditorInfo info) {
        if (info == null) {
            return false;
        }
        int inputType = info.inputType;
        int inputClass = inputType & InputType.TYPE_MASK_CLASS;
        int variation = inputType & InputType.TYPE_MASK_VARIATION;
        if (inputClass == InputType.TYPE_CLASS_TEXT) {
            return variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                    || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        }
        if (inputClass == InputType.TYPE_CLASS_NUMBER) {
            return variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        }
        return false;
    }

    // ---- Personal Dictionary (Learn Words) ----

    public static boolean isLearnableWord(String raw) {
        if (raw == null) {
            return false;
        }
        String word = raw.trim();
        if (word.length() < 2 || word.length() > 40) {
            return false;
        }
        boolean hasLetter = false;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (Character.isLetter(c) || (c >= '\u0980' && c <= '\u09FF' && !(c >= '\u09E6' && c <= '\u09EF'))) {
                hasLetter = true;
                break;
            }
        }
        return hasLetter;
    }

    public static void recordTypedWord(Context context, String rawWord, String optionalRomanKey) {
        if (!isLearnableWord(rawWord)) {
            return;
        }
        String word = rawWord.trim();
        String roman = optionalRomanKey != null ? optionalRomanKey.trim().toLowerCase(Locale.US) : "";
        String normWord = word.toLowerCase(Locale.US);

        List<LearnedWord> entries = loadAllPersonalDictEntries(context);
        LearnedWord matched = null;
        for (LearnedWord item : entries) {
            if (item.word.toLowerCase(Locale.US).equals(normWord)) {
                matched = item;
                break;
            }
        }

        long now = System.currentTimeMillis();
        if (matched != null) {
            matched.count += 1;
            matched.timestamp = now;
            if (matched.romanKey.isEmpty() && !roman.isEmpty()) {
                entries.remove(matched);
                entries.add(new LearnedWord(matched.word, roman, matched.count, now));
            }
        } else {
            entries.add(new LearnedWord(word, roman, 1, now));
        }

        if (entries.size() > MAX_PERSONAL_DICT_ENTRIES) {
            Collections.sort(entries, (a, b) -> {
                int cmp = Integer.compare(b.count, a.count);
                if (cmp != 0) {
                    return cmp;
                }
                return Long.compare(b.timestamp, a.timestamp);
            });
            while (entries.size() > MAX_PERSONAL_DICT_ENTRIES) {
                entries.remove(entries.size() - 1);
            }
        }

        savePersonalDictEntries(context, entries);
    }

    public static List<LearnedWord> getLearnedWords(Context context) {
        List<LearnedWord> all = loadAllPersonalDictEntries(context);
        List<LearnedWord> learned = new ArrayList<>();
        for (LearnedWord item : all) {
            if (item.count >= LEARN_WORD_THRESHOLD) {
                learned.add(item);
            }
        }
        Collections.sort(learned, (a, b) -> {
            int cmp = Integer.compare(b.count, a.count);
            if (cmp != 0) {
                return cmp;
            }
            return Long.compare(b.timestamp, a.timestamp);
        });
        return learned;
    }

    public static void deleteLearnedWord(Context context, String word) {
        if (word == null || word.isEmpty()) {
            return;
        }
        String norm = word.toLowerCase(Locale.US);
        List<LearnedWord> entries = loadAllPersonalDictEntries(context);
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).word.toLowerCase(Locale.US).equals(norm)) {
                entries.remove(i);
            }
        }
        savePersonalDictEntries(context, entries);
    }

    public static void clearPersonalDictionary(Context context) {
        getPrefs(context).edit().putString(KEY_PERSONAL_DICT, "[]").commit();
    }

    /**
     * Adds a word manually into the personal dictionary so it immediately meets the learned threshold.
     */
    public static boolean addManualWord(Context context, String rawWord, String optionalRomanKey) {
        if (!isLearnableWord(rawWord)) {
            return false;
        }
        String word = rawWord.trim();
        String roman = optionalRomanKey != null ? optionalRomanKey.trim().toLowerCase(Locale.US) : "";
        String normWord = word.toLowerCase(Locale.US);

        List<LearnedWord> entries = loadAllPersonalDictEntries(context);
        LearnedWord matched = null;
        for (LearnedWord item : entries) {
            if (item.word.toLowerCase(Locale.US).equals(normWord)) {
                matched = item;
                break;
            }
        }
        long now = System.currentTimeMillis();
        if (matched != null) {
            matched.count = Math.max(matched.count, LEARN_WORD_THRESHOLD);
            matched.timestamp = now;
            if (!roman.isEmpty()) {
                entries.remove(matched);
                entries.add(new LearnedWord(matched.word, roman, matched.count, now));
            }
        } else {
            entries.add(new LearnedWord(word, roman, LEARN_WORD_THRESHOLD, now));
        }
        savePersonalDictEntries(context, entries);
        return true;
    }

    // ---- Backup & Restore (JSON) ----

    public static String exportBackupJson(Context context) {
        JSONObject root = new JSONObject();
        try {
            root.put("version", 1);
            root.put("themeId", getThemeId(context));
            root.put("bgBlur", getBgBlur(context));
            root.put("bgDarkness", getBgDarkness(context));
            root.put("keyTransparency", getKeyTransparencyPercent(context));
            root.put("keyCornerRadius", getKeyCornerRadiusDp(context));
            root.put("keyBorderEnabled", isKeyBorderEnabled(context));

            root.put("hapticEnabled", isHapticEnabled(context));
            root.put("vibrationStrength", getVibrationStrength(context));
            root.put("soundEnabled", isSoundEnabled(context));
            root.put("showNumberRow", isShowNumberRow(context));
            root.put("oneHandEnabled", isOneHandEnabled(context));
            root.put("oneHandSide", getOneHandSide(context));
            root.put("heightPercent", getHeightPercent(context));
            root.put("keySizePercent", getKeySizePercent(context));
            root.put("keyGapDp", getKeyGapDp(context));
            root.put("fontSizeSp", getFontSizeSp(context));
            root.put("bottomPaddingDp", getBottomPaddingDp(context));
            root.put("suggestionsEnabled", isSuggestionsEnabled(context));
            root.put("autoCapitalEnabled", isAutoCapitalEnabled(context));
            root.put("doubleSpacePeriodEnabled", isDoubleSpacePeriodEnabled(context));
            root.put("volumeCursorEnabled", isVolumeCursorEnabled(context));
            root.put("cvxLongPressEnabled", isCvxLongPressEnabled(context));
            root.put("letterSymbolLongPress", isLetterSymbolLongPressEnabled(context));
            root.put("voiceLang", getVoiceLanguage(context));
            root.put("appThemeMode", getAppThemeMode(context));

            String dictJson = getPrefs(context).getString(KEY_PERSONAL_DICT, "[]");
            root.put("personalDict", new JSONArray(dictJson));
            String pinnedJson = getPrefs(context).getString(KEY_CLIPBOARD_PINNED, "[]");
            root.put("clipboardPinned", new JSONArray(pinnedJson));
        } catch (Exception ignored) {
        }
        return root.toString();
    }

    public static boolean importBackupJson(Context context, String jsonStr) {
        if (jsonStr == null || jsonStr.trim().isEmpty()) {
            return false;
        }
        try {
            JSONObject root = new JSONObject(jsonStr);
            SharedPreferences.Editor editor = getPrefs(context).edit();

            if (root.has("themeId")) {
                editor.putString(KEY_THEME_ID, KeyboardTheme.getById(root.optString("themeId")).id);
            }
            if (root.has("bgBlur")) {
                editor.putInt(KEY_BG_BLUR, clamp(root.optInt("bgBlur", DEFAULT_BG_BLUR), MIN_BG_BLUR, MAX_BG_BLUR));
            }
            if (root.has("bgDarkness")) {
                editor.putInt(KEY_BG_DARKNESS, clamp(root.optInt("bgDarkness", DEFAULT_BG_DARKNESS), MIN_BG_DARKNESS, MAX_BG_DARKNESS));
            }
            if (root.has("keyTransparency")) {
                editor.putInt(KEY_TRANSPARENCY_PERCENT, clamp(root.optInt("keyTransparency", DEFAULT_TRANSPARENCY_PERCENT), MIN_TRANSPARENCY_PERCENT, MAX_TRANSPARENCY_PERCENT));
            }
            if (root.has("keyCornerRadius")) {
                editor.putInt(KEY_CORNER_RADIUS_DP, clamp(root.optInt("keyCornerRadius", DEFAULT_CORNER_RADIUS_DP), MIN_CORNER_RADIUS_DP, MAX_CORNER_RADIUS_DP));
            }
            if (root.has("keyBorderEnabled")) {
                editor.putBoolean(KEY_BORDER_ENABLED, root.optBoolean("keyBorderEnabled", DEFAULT_BORDER_ENABLED));
            }

            if (root.has("hapticEnabled")) {
                editor.putBoolean(KEY_HAPTIC_ENABLED, root.optBoolean("hapticEnabled", true));
            }
            if (root.has("vibrationStrength")) {
                editor.putInt(KEY_VIBRATION_STRENGTH, clamp(root.optInt("vibrationStrength", DEFAULT_VIBRATION_STRENGTH), MIN_VIBRATION_STRENGTH, MAX_VIBRATION_STRENGTH));
            }
            if (root.has("soundEnabled")) {
                editor.putBoolean(KEY_SOUND_ENABLED, root.optBoolean("soundEnabled", DEFAULT_SOUND_ENABLED));
            }
            if (root.has("showNumberRow")) {
                editor.putBoolean(KEY_SHOW_NUMBER_ROW, root.optBoolean("showNumberRow", DEFAULT_SHOW_NUMBER_ROW));
            }
            if (root.has("oneHandEnabled")) {
                editor.putBoolean(KEY_ONE_HAND_ENABLED, root.optBoolean("oneHandEnabled", false));
            }
            if (root.has("oneHandSide")) {
                String side = root.optString("oneHandSide", ONE_HAND_SIDE_RIGHT);
                editor.putString(KEY_ONE_HAND_SIDE, ONE_HAND_SIDE_LEFT.equals(side) ? ONE_HAND_SIDE_LEFT : ONE_HAND_SIDE_RIGHT);
            }
            if (root.has("heightPercent")) {
                editor.putInt(KEY_HEIGHT_PERCENT, clamp(root.optInt("heightPercent", DEFAULT_HEIGHT_PERCENT), MIN_HEIGHT_PERCENT, MAX_HEIGHT_PERCENT));
            }
            if (root.has("keySizePercent")) {
                editor.putInt(KEY_SIZE_PERCENT, clamp(root.optInt("keySizePercent", DEFAULT_KEY_SIZE_PERCENT), MIN_KEY_SIZE_PERCENT, MAX_KEY_SIZE_PERCENT));
            }
            if (root.has("keyGapDp")) {
                editor.putInt(KEY_KEY_GAP_DP, clamp(root.optInt("keyGapDp", DEFAULT_KEY_GAP_DP), MIN_KEY_GAP_DP, MAX_KEY_GAP_DP));
            }
            if (root.has("fontSizeSp")) {
                editor.putInt(KEY_FONT_SIZE_SP, clamp(root.optInt("fontSizeSp", DEFAULT_FONT_SIZE_SP), MIN_FONT_SIZE_SP, MAX_FONT_SIZE_SP));
            }
            if (root.has("bottomPaddingDp")) {
                editor.putInt(KEY_BOTTOM_PADDING_DP, clamp(root.optInt("bottomPaddingDp", DEFAULT_BOTTOM_PADDING_DP), MIN_BOTTOM_PADDING_DP, MAX_BOTTOM_PADDING_DP));
            }
            if (root.has("suggestionsEnabled")) {
                editor.putBoolean(KEY_SUGGESTIONS_ENABLED, root.optBoolean("suggestionsEnabled", DEFAULT_SUGGESTIONS_ENABLED));
            }
            if (root.has("autoCapitalEnabled")) {
                editor.putBoolean(KEY_AUTO_CAPITAL_ENABLED, root.optBoolean("autoCapitalEnabled", DEFAULT_AUTO_CAPITAL_ENABLED));
            }
            if (root.has("doubleSpacePeriodEnabled")) {
                editor.putBoolean(KEY_DOUBLE_SPACE_PERIOD_ENABLED, root.optBoolean("doubleSpacePeriodEnabled", DEFAULT_DOUBLE_SPACE_PERIOD_ENABLED));
            }
            if (root.has("volumeCursorEnabled")) {
                editor.putBoolean(KEY_VOLUME_CURSOR_ENABLED, root.optBoolean("volumeCursorEnabled", DEFAULT_VOLUME_CURSOR_ENABLED));
            }
            if (root.has("cvxLongPressEnabled")) {
                editor.putBoolean(KEY_CVX_LONG_PRESS_ENABLED, root.optBoolean("cvxLongPressEnabled", DEFAULT_CVX_LONG_PRESS_ENABLED));
            }
            if (root.has("letterSymbolLongPress")) {
                editor.putBoolean(KEY_LETTER_SYMBOL_LONG_PRESS, root.optBoolean("letterSymbolLongPress", DEFAULT_LETTER_SYMBOL_LONG_PRESS));
            }
            if (root.has("voiceLang")) {
                String lang = root.optString("voiceLang", VOICE_LANG_BN);
                editor.putString(KEY_VOICE_LANG, VOICE_LANG_EN.equals(lang) ? VOICE_LANG_EN : VOICE_LANG_BN);
            }
            if (root.has("appThemeMode")) {
                String mode = root.optString("appThemeMode", APP_THEME_DARK);
                editor.putString(KEY_APP_THEME_MODE,
                        (APP_THEME_LIGHT.equals(mode) || APP_THEME_AUTO.equals(mode)) ? mode : APP_THEME_DARK);
            }

            if (root.has("personalDict")) {
                JSONArray dict = root.optJSONArray("personalDict");
                if (dict != null) {
                    editor.putString(KEY_PERSONAL_DICT, dict.toString());
                }
            }
            if (root.has("clipboardPinned")) {
                JSONArray pinned = root.optJSONArray("clipboardPinned");
                if (pinned != null) {
                    editor.putString(KEY_CLIPBOARD_PINNED, pinned.toString());
                }
            }
            return editor.commit();
        } catch (Exception e) {
            return false;
        }
    }

    private static List<LearnedWord> loadAllPersonalDictEntries(Context context) {
        String json = getPrefs(context).getString(KEY_PERSONAL_DICT, "[]");
        List<LearnedWord> list = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) {
                    continue;
                }
                String word = obj.optString("w", "");
                int count = obj.optInt("c", 0);
                if (word.isEmpty() || count <= 0) {
                    continue;
                }
                String roman = obj.optString("r", "");
                long ts = obj.optLong("t", 0L);
                list.add(new LearnedWord(word, roman, count, ts));
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static void savePersonalDictEntries(Context context, List<LearnedWord> entries) {
        JSONArray array = new JSONArray();
        try {
            for (LearnedWord item : entries) {
                JSONObject obj = new JSONObject();
                obj.put("w", item.word);
                if (!item.romanKey.isEmpty()) {
                    obj.put("r", item.romanKey);
                }
                obj.put("c", item.count);
                obj.put("t", item.timestamp);
                array.put(obj);
            }
        } catch (Exception ignored) {
        }
        getPrefs(context).edit().putString(KEY_PERSONAL_DICT, array.toString()).commit();
    }

    // ---- First-Time Setup ----

    public static boolean isSetupDone(Context context) {
        return getPrefs(context).getBoolean(KEY_SETUP_DONE, false);
    }

    public static void setSetupDone(Context context, boolean done) {
        getPrefs(context).edit().putBoolean(KEY_SETUP_DONE, done).commit();
    }

    public static boolean isLetterSymbolLongPressEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_LETTER_SYMBOL_LONG_PRESS, DEFAULT_LETTER_SYMBOL_LONG_PRESS);
    }

    public static void setLetterSymbolLongPressEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_LETTER_SYMBOL_LONG_PRESS, enabled).commit();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
