package com.emon.keyboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * General Keyboard Settings page (সেটিংস):
 * - Shortcut card to Customize (sliders & typing toggles)
 * - One-hand mode toggle, incognito mode toggle, voice language selector
 * - App theme selector (Dark / Light / Auto)
 * - Backup / Restore JSON via SAF (zero storage permission)
 */
public class KeyboardSettingsActivity extends Activity {

    private static final int REQ_EXPORT_BACKUP = 5201;
    private static final int REQ_IMPORT_BACKUP = 5202;
    private static final int REQ_RECORD_AUDIO = 5203;

    private SettingsUiHelper.Palette palette;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildUi();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            buildUi();
        }
    }

    private void buildUi() {
        palette = SettingsUiHelper.setupEdgeToEdge(this);
        LinearLayout content = new LinearLayout(this);
        setContentView(SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.home_grid_settings), palette, content));

        // Shortcut card to Customize page
        LinearLayout customRow = SettingsUiHelper.createCard(this, palette);
        customRow.setOrientation(LinearLayout.HORIZONTAL);
        customRow.setGravity(Gravity.CENTER_VERTICAL);
        customRow.setClickable(true);
        customRow.setFocusable(true);
        customRow.setBackground(SettingsUiHelper.createRipple(
                palette.card, Color.TRANSPARENT, SettingsUiHelper.dp(this, 16), palette));
        customRow.setOnClickListener(v -> startActivity(new Intent(this, CustomizeActivity.class)));

        TextView cIcon = new TextView(this);
        cIcon.setText("🎛️");
        cIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        cIcon.setGravity(Gravity.CENTER);
        cIcon.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.teal, 16), Color.TRANSPARENT, SettingsUiHelper.dp(this, 12)));
        LinearLayout.LayoutParams cIconLp = new LinearLayout.LayoutParams(
                SettingsUiHelper.dp(this, 42), SettingsUiHelper.dp(this, 42));
        cIconLp.setMargins(0, 0, SettingsUiHelper.dp(this, 12), 0);
        customRow.addView(cIcon, cIconLp);

        LinearLayout cText = new LinearLayout(this);
        cText.setOrientation(LinearLayout.VERTICAL);
        TextView cTitle = new TextView(this);
        cTitle.setText(R.string.customize_screen_title);
        cTitle.setTextColor(palette.textPrimary);
        cTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        cTitle.setTypeface(Typeface.DEFAULT_BOLD);
        cText.addView(cTitle);
        TextView cSub = new TextView(this);
        cSub.setText(R.string.customize_shortcut_sub);
        cSub.setTextColor(palette.textSecondary);
        cSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        cText.addView(cSub);
        customRow.addView(cText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(palette.textSecondary);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        customRow.addView(arrow);
        content.addView(customRow);

        // Modes & Privacy card
        LinearLayout modesCard = SettingsUiHelper.createCard(this, palette);
        SettingsUiHelper.createSwitchRow(this, modesCard,
                getString(R.string.setting_one_hand_title),
                getString(R.string.setting_one_hand_desc),
                KeyboardPrefs.isOneHandEnabled(this),
                "toggle_one_hand_switch", palette,
                (b, checked) -> KeyboardPrefs.setOneHandEnabled(this, checked));
        modesCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        SettingsUiHelper.createSwitchRow(this, modesCard,
                getString(R.string.setting_incognito_title),
                getString(R.string.setting_incognito_desc),
                KeyboardPrefs.isIncognitoEnabled(this),
                "toggle_incognito_switch", palette,
                (b, checked) -> KeyboardPrefs.setIncognitoEnabled(this, checked));
        modesCard.addView(SettingsUiHelper.createDivider(this, palette, 8, 8));

        TextView tvVoiceTitle = new TextView(this);
        tvVoiceTitle.setText(R.string.setting_voice_lang_title);
        tvVoiceTitle.setTextColor(palette.textPrimary);
        tvVoiceTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvVoiceTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvVoiceTitle.setPadding(0, SettingsUiHelper.dp(this, 4), 0, SettingsUiHelper.dp(this, 10));
        modesCard.addView(tvVoiceTitle);

        LinearLayout voiceRow = new LinearLayout(this);
        voiceRow.setOrientation(LinearLayout.HORIZONTAL);
        String activeVoice = KeyboardPrefs.getVoiceLanguage(this);
        addVoicePill(voiceRow, "বাংলা", KeyboardPrefs.VOICE_LANG_BN, activeVoice);
        addVoicePill(voiceRow, "English", KeyboardPrefs.VOICE_LANG_EN, activeVoice);
        modesCard.addView(voiceRow);
        modesCard.addView(SettingsUiHelper.createDivider(this, palette, 10, 8));

        boolean hasMicPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
        LinearLayout permRow = new LinearLayout(this);
        permRow.setTag("settings_mic_permission_row");
        permRow.setOrientation(LinearLayout.HORIZONTAL);
        permRow.setGravity(Gravity.CENTER_VERTICAL);
        permRow.setMinimumHeight(SettingsUiHelper.dp(this, 48));

        LinearLayout permTextCol = new LinearLayout(this);
        permTextCol.setOrientation(LinearLayout.VERTICAL);
        TextView tvPermTitle = new TextView(this);
        tvPermTitle.setText(R.string.voice_perm_status_title);
        tvPermTitle.setTextColor(palette.textPrimary);
        tvPermTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvPermTitle.setTypeface(Typeface.DEFAULT_BOLD);
        permTextCol.addView(tvPermTitle);
        TextView tvPermSub = new TextView(this);
        tvPermSub.setText(hasMicPerm ? R.string.voice_perm_status_granted : R.string.voice_perm_status_denied);
        tvPermSub.setTextColor(hasMicPerm ? palette.emerald : palette.orange);
        tvPermSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        permTextCol.addView(tvPermSub);
        permRow.addView(permTextCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (!hasMicPerm) {
            Button btnGrantMic = SettingsUiHelper.createPrimaryButton(
                    this, getString(R.string.voice_btn_open_permission), palette);
            btnGrantMic.setTag("settings_mic_permission_button");
            btnGrantMic.setOnClickListener(v -> promptMicPermission());
            permRow.addView(btnGrantMic, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        modesCard.addView(permRow);
        content.addView(modesCard);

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

    private void addVoicePill(LinearLayout row, String label, String lang, String activeLang) {
        boolean active = lang.equals(activeLang);
        TextView pill = new TextView(this);
        pill.setText(label);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumHeight(SettingsUiHelper.dp(this, 44));
        pill.setTextColor(active ? Color.WHITE : palette.textPrimary);
        pill.setBackground(SettingsUiHelper.createRipple(
                active ? palette.teal : palette.cardElevated, Color.TRANSPARENT,
                SettingsUiHelper.dp(this, 12), palette));
        pill.setOnClickListener(v -> {
            KeyboardPrefs.setVoiceLanguage(this, lang);
            buildUi();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SettingsUiHelper.dp(this, 44), 1f);
        lp.setMargins(SettingsUiHelper.dp(this, 3), 0, SettingsUiHelper.dp(this, 3), 0);
        row.addView(pill, lp);
    }

    private void promptMicPermission() {
        KeyboardPrefs.setAskedMicPermission(this, true);
        new AlertDialog.Builder(this)
                .setTitle(R.string.voice_perm_dialog_title)
                .setMessage(R.string.voice_perm_dialog_body)
                .setPositiveButton(R.string.voice_perm_dialog_allow, (d, w) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
                    }
                })
                .setNeutralButton(R.string.home_grid_settings, (d, w) -> {
                    try {
                        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(Uri.fromParts("package", getPackageName(), null));
                        startActivity(intent);
                    } catch (Exception ignored) {
                    }
                })
                .setNegativeButton(R.string.voice_perm_dialog_later, null)
                .show();
    }

    private void addThemeModePill(LinearLayout row, String label, String mode, String activeMode) {
        boolean active = mode.equals(activeMode);
        TextView pill = new TextView(this);
        pill.setTag("app_theme_pill_" + mode);
        pill.setText(label);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pill.setTypeface(Typeface.DEFAULT_BOLD);
        pill.setGravity(Gravity.CENTER);
        pill.setMinimumHeight(SettingsUiHelper.dp(this, 44));
        pill.setTextColor(active ? Color.WHITE : palette.textPrimary);
        pill.setBackground(SettingsUiHelper.createRipple(
                active ? palette.teal : palette.cardElevated, Color.TRANSPARENT,
                SettingsUiHelper.dp(this, 12), palette));
        pill.setOnClickListener(v -> {
            KeyboardPrefs.setAppThemeMode(this, mode);
            buildUi();
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, SettingsUiHelper.dp(this, 44), 1f);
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
