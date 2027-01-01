package com.emon.keyboard;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Dedicated Customize page (কাস্টমাইজ):
 * - Height, key gap, font size, key size, bottom padding sliders + Reset button
 * - Number row toggle
 * - Vibration toggle + strength slider, key sound toggle
 * - Suggestions, auto capital, double space period toggles
 */
public class CustomizeActivity extends Activity {

    private String renderedThemeMode = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!KeyboardPrefs.getAppThemeMode(this).equals(renderedThemeMode)) {
            buildUi();
        }
    }

    private void buildUi() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        SettingsUiHelper.Palette palette = SettingsUiHelper.setupEdgeToEdge(this);
        LinearLayout content = new LinearLayout(this);
        setContentView(SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.customize_screen_title), palette, content));

        // Layout & Size sliders
        LinearLayout sizeCard = SettingsUiHelper.createCard(this, palette);
        final TextView tvHeightVal = new TextView(this);
        final SeekBar sbHeight = SettingsUiHelper.createSliderRow(
                this, sizeCard, getString(R.string.setting_height_title), tvHeightVal,
                KeyboardPrefs.MIN_HEIGHT_PERCENT, KeyboardPrefs.MAX_HEIGHT_PERCENT,
                KeyboardPrefs.getHeightPercent(this), "%", palette,
                val -> KeyboardPrefs.setHeightPercent(this, val));

        final TextView tvGapVal = new TextView(this);
        final SeekBar sbGap = SettingsUiHelper.createSliderRow(
                this, sizeCard, getString(R.string.setting_key_gap_title), tvGapVal,
                KeyboardPrefs.MIN_KEY_GAP_DP, KeyboardPrefs.MAX_KEY_GAP_DP,
                KeyboardPrefs.getKeyGapDp(this), "dp", palette,
                val -> KeyboardPrefs.setKeyGapDp(this, val));

        final TextView tvFontVal = new TextView(this);
        final SeekBar sbFont = SettingsUiHelper.createSliderRow(
                this, sizeCard, getString(R.string.setting_font_size_title), tvFontVal,
                KeyboardPrefs.MIN_FONT_SIZE_SP, KeyboardPrefs.MAX_FONT_SIZE_SP,
                KeyboardPrefs.getFontSizeSp(this), "sp", palette,
                val -> KeyboardPrefs.setFontSizeSp(this, val));

        final TextView tvKeySizeVal = new TextView(this);
        final SeekBar sbKeySize = SettingsUiHelper.createSliderRow(
                this, sizeCard, getString(R.string.setting_key_size_title), tvKeySizeVal,
                KeyboardPrefs.MIN_KEY_SIZE_PERCENT, KeyboardPrefs.MAX_KEY_SIZE_PERCENT,
                KeyboardPrefs.getKeySizePercent(this), "%", palette,
                val -> KeyboardPrefs.setKeySizePercent(this, val));

        final TextView tvPadVal = new TextView(this);
        final SeekBar sbPad = SettingsUiHelper.createSliderRow(
                this, sizeCard, getString(R.string.setting_bottom_padding_title), tvPadVal,
                KeyboardPrefs.MIN_BOTTOM_PADDING_DP, KeyboardPrefs.MAX_BOTTOM_PADDING_DP,
                KeyboardPrefs.getBottomPaddingDp(this), "dp", palette,
                val -> KeyboardPrefs.setBottomPaddingDp(this, val));

        Button btnReset = SettingsUiHelper.createSecondaryButton(
                this, getString(R.string.btn_reset_size), palette);
        btnReset.setTag("customize_reset_button");
        LinearLayout.LayoutParams rstLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rstLp.gravity = Gravity.END;
        rstLp.setMargins(0, SettingsUiHelper.dp(this, 8), 0, 0);
        btnReset.setOnClickListener(v -> {
            KeyboardPrefs.resetSizeDefaults(this);
            sbHeight.setProgress(KeyboardPrefs.DEFAULT_HEIGHT_PERCENT - KeyboardPrefs.MIN_HEIGHT_PERCENT);
            sbGap.setProgress(KeyboardPrefs.DEFAULT_KEY_GAP_DP - KeyboardPrefs.MIN_KEY_GAP_DP);
            sbFont.setProgress(KeyboardPrefs.DEFAULT_FONT_SIZE_SP - KeyboardPrefs.MIN_FONT_SIZE_SP);
            sbKeySize.setProgress(KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT - KeyboardPrefs.MIN_KEY_SIZE_PERCENT);
            sbPad.setProgress(KeyboardPrefs.DEFAULT_BOTTOM_PADDING_DP - KeyboardPrefs.MIN_BOTTOM_PADDING_DP);
        });
        sizeCard.addView(btnReset, rstLp);
        content.addView(sizeCard);

        // Typing & feedback toggles
        LinearLayout feelCard = SettingsUiHelper.createCard(this, palette);
        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_number_row_title),
                getString(R.string.setting_number_row_desc),
                KeyboardPrefs.isShowNumberRow(this),
                "toggle_number_row_switch", palette,
                (b, checked) -> KeyboardPrefs.setShowNumberRow(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_haptic_title),
                getString(R.string.setting_haptic_desc),
                KeyboardPrefs.isHapticEnabled(this),
                "toggle_haptic_switch", palette,
                (b, checked) -> KeyboardPrefs.setHapticEnabled(this, checked));

        TextView tvVibStrength = new TextView(this);
        SettingsUiHelper.createSliderRow(this, feelCard,
                getString(R.string.setting_vibration_strength_title), tvVibStrength,
                KeyboardPrefs.MIN_VIBRATION_STRENGTH, KeyboardPrefs.MAX_VIBRATION_STRENGTH,
                KeyboardPrefs.getVibrationStrength(this), "%", palette,
                val -> KeyboardPrefs.setVibrationStrength(this, val));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_sound_title),
                getString(R.string.setting_sound_desc),
                KeyboardPrefs.isSoundEnabled(this),
                "toggle_sound_switch", palette,
                (b, checked) -> KeyboardPrefs.setSoundEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_suggestions_title),
                getString(R.string.setting_suggestions_desc),
                KeyboardPrefs.isSuggestionsEnabled(this),
                "toggle_suggestions_switch", palette,
                (b, checked) -> KeyboardPrefs.setSuggestionsEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_auto_cap_title),
                getString(R.string.setting_auto_cap_desc),
                KeyboardPrefs.isAutoCapitalEnabled(this),
                "toggle_auto_cap_switch", palette,
                (b, checked) -> KeyboardPrefs.setAutoCapitalEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_double_space_title),
                getString(R.string.setting_double_space_desc),
                KeyboardPrefs.isDoubleSpacePeriodEnabled(this),
                "toggle_double_space_switch", palette,
                (b, checked) -> KeyboardPrefs.setDoubleSpacePeriodEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_volume_cursor_title),
                getString(R.string.setting_volume_cursor_desc),
                KeyboardPrefs.isVolumeCursorEnabled(this),
                "toggle_volume_cursor_switch", palette,
                (b, checked) -> KeyboardPrefs.setVolumeCursorEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_cvx_title),
                getString(R.string.setting_cvx_desc),
                KeyboardPrefs.isCvxLongPressEnabled(this),
                "toggle_cvx_long_press_switch", palette,
                (b, checked) -> KeyboardPrefs.setCvxLongPressEnabled(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_letter_symbol_title),
                getString(R.string.setting_letter_symbol_desc),
                KeyboardPrefs.isLetterSymbolLongPressEnabled(this),
                "toggle_letter_symbol_switch", palette,
                (b, checked) -> KeyboardPrefs.setLetterSymbolLongPressEnabled(this, checked));

        content.addView(feelCard);
    }
}
