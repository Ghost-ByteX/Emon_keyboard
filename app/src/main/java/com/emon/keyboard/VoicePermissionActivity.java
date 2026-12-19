package com.emon.keyboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Lightweight translucent Activity launched only when the user taps the microphone key
 * without RECORD_AUDIO permission. Explains in Bengali why microphone access is needed
 * before showing Android's system runtime permission dialog.
 */
public class VoicePermissionActivity extends Activity {

    private static final int REQ_RECORD_AUDIO = 5101;
    private boolean dialogShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (hasRecordAudioPermission()) {
            Toast.makeText(this, R.string.voice_permission_granted_hint, Toast.LENGTH_SHORT).show();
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

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_RECORD_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, R.string.voice_permission_granted_hint, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, R.string.voice_permission_denied_hint, Toast.LENGTH_LONG).show();
            }
        }
        finish();
    }
}
