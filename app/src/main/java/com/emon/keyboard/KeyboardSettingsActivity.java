package com.emon.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Keyboard Settings page:
 * - Height, key gap, font size, key size, bottom padding sliders
 * - Number row toggle, one-hand toggle
 * - Vibration on/off + strength slider, key sound toggle
 * - Suggestions, auto capital, double space period toggles
 * - App theme selector (Dark / Light / Auto)
 * - Backup / Restore JSON via SAF (zero storage permission)
 */
public class KeyboardSettingsActivity extends Activity {

    private static final int REQ_EXPORT_BACKUP = 5201;
    private static final int REQ_IMPORT_BACKUP = 5202;

    private SettingsUiHelper.Palette palette;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private void buildUi() {
        palette = SettingsUiHelper.setupEdgeToEdge(this);
        LinearLayout content = new LinearLayout(this);
        setContentView(SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.menu_settings_title), palette, content));

        // Layout & Size Card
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

        // Typing & Feedback Card
        LinearLayout feelCard = SettingsUiHelper.createCard(this, palette);
        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_number_row_title),
                getString(R.string.setting_number_row_desc),
                KeyboardPrefs.isShowNumberRow(this),
                "toggle_number_row_switch", palette,
                (b, checked) -> KeyboardPrefs.setShowNumberRow(this, checked));
        feelCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, feelCard,
                getString(R.string.setting_one_hand_title),
                getString(R.string.setting_one_hand_desc),
                KeyboardPrefs.isOneHandEnabled(this),
                "toggle_one_hand_switch", palette,
                (b, checked) -> KeyboardPrefs.setOneHandEnabled(this, checked));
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

        content.addView(feelCard);

        // App Theme (Dark / Light / Auto) Card
        LinearLayout themeModeCard = SettingsUiHelper.createCard(this, palette);
        TextView tvThemeTitle = new TextView(this);
        tvThemeTitle.setText(R.string.setting_app_theme_title);
        tvThemeTitle.setTextColor(palette.textPrimary);
        tvThemeTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvThemeTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvThemeTitle.setPadding(0, 0, 0, SettingsUiHelper.dp(this, 10));
        themeModeCard.addView(tvThemeTitle);

        LinearLayout pillsRow = new LinearLayout(this);
        pillsRow.setOrientation(LinearLayout.HORIZONTAL);
        String activeMode = KeyboardPrefs.getAppThemeMode(this);
        addThemeModePill(pillsRow, getString(R.string.app_theme_dark), KeyboardPrefs.APP_THEME_DARK, activeMode);
        addThemeModePill(pillsRow, getString(R.string.app_theme_light), KeyboardPrefs.APP_THEME_LIGHT, activeMode);
        addThemeModePill(pillsRow, getString(R.string.app_theme_auto), KeyboardPrefs.APP_THEME_AUTO, activeMode);
        themeModeCard.addView(pillsRow);
        content.addView(themeModeCard);

        // Backup / Restore Card
        LinearLayout backupCard = SettingsUiHelper.createCard(this, palette);
        TextView tvBackupTitle = new TextView(this);
        tvBackupTitle.setText(R.string.backup_section_title);
        tvBackupTitle.setTextColor(palette.textPrimary);
        tvBackupTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvBackupTitle.setTypeface(Typeface.DEFAULT_BOLD);
        backupCard.addView(tvBackupTitle);

        TextView tvBackupDesc = new TextView(this);
        tvBackupDesc.setText(R.string.backup_section_desc);
        tvBackupDesc.setTextColor(palette.textSecondary);
        tvBackupDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvBackupDesc.setPadding(0, SettingsUiHelper.dp(this, 4), 0, SettingsUiHelper.dp(this, 12));
        backupCard.addView(tvBackupDesc);

        Button btnExport = SettingsUiHelper.createPrimaryButton(
                this, getString(R.string.btn_backup_export), palette);
        btnExport.setTag("backup_export_button");
        btnExport.setOnClickListener(v -> launchExportBackup());
        backupCard.addView(btnExport, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button btnImport = SettingsUiHelper.createSecondaryButton(
                this, getString(R.string.btn_backup_import), palette);
        btnImport.setTag("backup_import_button");
        btnImport.setOnClickListener(v -> launchImportBackup());
        LinearLayout.LayoutParams impLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        impLp.setMargins(0, SettingsUiHelper.dp(this, 8), 0, 0);
        backupCard.addView(btnImport, impLp);

        content.addView(backupCard);
    }

    private void addThemeModePill(LinearLayout row, String label, String mode, String activeMode) {
        boolean active = mode.equals(activeMode);
        TextView pill = new TextView(this);
        pill.setTag("app_theme_pill_" + mode);
        pill.setText(label);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumHeight(SettingsUiHelper.dp(this, 42));
        pill.setTextColor(active ? Color.WHITE : palette.textPrimary);
        pill.setBackground(SettingsUiHelper.createRipple(
                active ? palette.teal : palette.cardElevated, Color.TRANSPARENT,
                SettingsUiHelper.dp(this, 12), palette));
        pill.setOnClickListener(v -> {
            KeyboardPrefs.setAppThemeMode(this, mode);
            buildUi();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SettingsUiHelper.dp(this, 42), 1f);
        lp.setMargins(SettingsUiHelper.dp(this, 3), 0, SettingsUiHelper.dp(this, 3), 0);
        row.addView(pill, lp);
    }

    private void launchExportBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("application/json");
            intent.putExtra(Intent.EXTRA_TITLE, "emon-keyboard-backup.json");
            startActivityForResult(intent, REQ_EXPORT_BACKUP);
        } catch (Exception e) {
            Toast.makeText(this, R.string.backup_export_fail, Toast.LENGTH_SHORT).show();
        }
    }

    private void launchImportBackup() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("*/*");
            intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
            startActivityForResult(intent, REQ_IMPORT_BACKUP);
        } catch (Exception e) {
            Toast.makeText(this, R.string.backup_import_fail, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_BACKUP) {
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os != null) {
                    String json = KeyboardPrefs.exportBackupJson(this);
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                    os.flush();
                    Toast.makeText(this, R.string.backup_export_ok, Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (Exception ignored) {
            }
            Toast.makeText(this, R.string.backup_export_fail, Toast.LENGTH_SHORT).show();
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is != null) {
                    StringBuilder sb = new StringBuilder();
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            sb.append(line).append('\n');
                        }
                    }
                    if (KeyboardPrefs.importBackupJson(this, sb.toString())) {
                        Toast.makeText(this, R.string.backup_import_ok, Toast.LENGTH_SHORT).show();
                        buildUi();
                        return;
                    }
                }
            } catch (Exception ignored) {
            }
            Toast.makeText(this, R.string.backup_import_fail, Toast.LENGTH_SHORT).show();
        }
    }
}
