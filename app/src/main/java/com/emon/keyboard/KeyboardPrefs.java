package com.emon.keyboard;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Stores user preferences for EMON KEYBOARD.
 */
public final class KeyboardPrefs {

    public static final String PREFS_NAME = "emon_keyboard_prefs";
    public static final String KEY_HAPTIC_ENABLED = "haptic_enabled";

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
}
