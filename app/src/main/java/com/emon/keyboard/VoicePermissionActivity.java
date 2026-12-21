package com.emon.keyboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;

/**
 * Lightweight translucent Activity launched only when the user taps the microphone key
 * without RECORD_AUDIO permission. Explains in Bengali why microphone access is needed,
 * requests permission, then returns to the keyboard and triggers voice listening automatically.
 * If denied, shows a Bengali message with a direct button to open App Settings.
 */
public class VoicePermissionActivity extends Activity {

    private static final int REQ_RECORD_AUDIO = 5101;
    private boolean dialogShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (hasRecordAudioPermission()) {
            KeyboardPrefs.setPendingVoiceStart(this, true);
            finish();
            return;
        }

        if (!dialogShown) {
            dialogShown = true;
            showRationaleDialog();
        }
    }

    private boolean hasRecordAudioPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true;
        }
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private void showRationaleDialog() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.voice_permission_title)
                .setMessage(R.string.voice_permission_message)
                .setCancelable(true)
                .setPositiveButton(R.string.voice_permission_allow, (dialog, which) -> {
                    dialog.dismiss();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
                    } else {
                        KeyboardPrefs.setPendingVoiceStart(this, true);
                        finish();
                    }
                })
                .setNegativeButton(R.string.voice_permission_cancel, (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    private void showDeniedSettingsDialog() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.voice_permission_denied_title)
                .setMessage(R.string.voice_permission_denied_hint)
                .setCancelable(true)
                .setPositiveButton(R.string.voice_btn_open_app_settings, (dialog, which) -> {
                    dialog.dismiss();
                    openAppSettings();
                    finish();
                })
                .setNegativeButton(R.string.voice_permission_cancel, (dialog, which) -> {
                    dialog.dismiss();
                    finish();
                })
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    private void openAppSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
            intent.setData(Uri.fromParts("package", getPackageName(), null));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                KeyboardPrefs.setPendingVoiceStart(this, true);
                finish();
            } else {
                showDeniedSettingsDialog();
            }
            return;
        }
        finish();
    }
}
