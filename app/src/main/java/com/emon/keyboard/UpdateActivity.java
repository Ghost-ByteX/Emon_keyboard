package com.emon.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Update Check sub-page showing current version, live GitHub release check,
 * and an always-visible direct APK download link.
 */
public class UpdateActivity extends Activity {

    private SettingsUiHelper.Palette palette;
    private String renderedThemeMode = "";
    private TextView tvComparison;
    private TextView tvStatusMessage;
    private Button btnCheckUpdate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        rebuildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!KeyboardPrefs.getAppThemeMode(this).equals(renderedThemeMode)) {
            rebuildScreen();
        }
    }

    private void rebuildScreen() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        palette = SettingsUiHelper.setupEdgeToEdge(this);

        LinearLayout col = new LinearLayout(this);
        View root = SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.update_section_title), palette, col);

        LinearLayout card = SettingsUiHelper.createCard(this, palette);

        TextView versionBadge = new TextView(this);
        versionBadge.setTag("update_version_badge");
        versionBadge.setText(getString(R.string.version_label_format, BuildConfig.VERSION_NAME));
        versionBadge.setTextColor(palette.tealBright);
        versionBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        versionBadge.setTypeface(Typeface.DEFAULT_BOLD);
        versionBadge.setGravity(Gravity.CENTER);
        versionBadge.setPadding(dp(14), dp(6), dp(14), dp(6));
        versionBadge.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.tealBright, 16), Color.TRANSPARENT, dp(14)));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        badgeLp.gravity = Gravity.CENTER_HORIZONTAL;
        badgeLp.setMargins(0, dp(4), 0, dp(14));
        card.addView(versionBadge, badgeLp);

        tvComparison = new TextView(this);
        tvComparison.setTag("update_comparison_text");
        tvComparison.setText(getString(R.string.version_current_only_format, BuildConfig.VERSION_NAME));
        tvComparison.setTextColor(palette.textPrimary);
        tvComparison.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvComparison.setTypeface(Typeface.DEFAULT_BOLD);
        tvComparison.setGravity(Gravity.CENTER);
        card.addView(tvComparison);

        tvStatusMessage = new TextView(this);
        tvStatusMessage.setTag("update_status_text");
        tvStatusMessage.setTextColor(palette.textSecondary);
        tvStatusMessage.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvStatusMessage.setGravity(Gravity.CENTER);
        tvStatusMessage.setPadding(dp(4), dp(8), dp(4), dp(16));
        tvStatusMessage.setVisibility(View.GONE);
        card.addView(tvStatusMessage);

        btnCheckUpdate = SettingsUiHelper.createPrimaryButton(
                this, getString(R.string.btn_check_update), palette);
        btnCheckUpdate.setTag("check_update_button");
        btnCheckUpdate.setOnClickListener(v -> runUpdateCheck());
        LinearLayout.LayoutParams chkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chkLp.setMargins(0, dp(14), 0, dp(10));
        card.addView(btnCheckUpdate, chkLp);

        Button btnDirectApk = SettingsUiHelper.createSecondaryButton(
                this, getString(R.string.btn_download_latest_apk), palette);
        btnDirectApk.setTag("direct_apk_download_button");
        btnDirectApk.setOnClickListener(v -> openUrl(UpdateChecker.DIRECT_APK_DOWNLOAD_URL));
        card.addView(btnDirectApk, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        col.addView(card);
        setContentView(root);
    }

    private void runUpdateCheck() {
        if (btnCheckUpdate != null) {
            btnCheckUpdate.setEnabled(false);
            btnCheckUpdate.setAlpha(0.6f);
        }
        tvStatusMessage.setVisibility(View.VISIBLE);
        tvStatusMessage.setTextColor(palette.textSecondary);
        tvStatusMessage.setText(R.string.update_checking);

        UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME, new UpdateChecker.Callback() {
            @Override
            public void onResult(UpdateChecker.ReleaseInfo info) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (btnCheckUpdate != null) {
                    btnCheckUpdate.setEnabled(true);
                    btnCheckUpdate.setAlpha(1f);
                }
                tvComparison.setText(getString(
                        R.string.version_comparison_format,
                        BuildConfig.VERSION_NAME,
                        info.versionName
                ));
                if (info.isNewer) {
                    tvStatusMessage.setTextColor(palette.emerald);
                    tvStatusMessage.setText(R.string.update_banner_available);
                    showUpdateDialog(info);
                } else {
                    tvStatusMessage.setTextColor(palette.tealBright);
                    tvStatusMessage.setText(R.string.update_up_to_date);
                }
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (btnCheckUpdate != null) {
                    btnCheckUpdate.setEnabled(true);
                    btnCheckUpdate.setAlpha(1f);
                }
                tvStatusMessage.setTextColor(palette.orange);
                tvStatusMessage.setText(getString(R.string.update_check_failed) + "\n" + message);
            }
        });
    }

    private void showUpdateDialog(UpdateChecker.ReleaseInfo info) {
        String downloadUrl = UpdateChecker.isSafeHttpsUrl(info.downloadUrl)
                ? info.downloadUrl
                : UpdateChecker.DIRECT_APK_DOWNLOAD_URL;
        new AlertDialog.Builder(this)
                .setTitle(R.string.update_dialog_title)
                .setMessage(getString(
                        R.string.update_dialog_message_format,
                        info.versionName,
                        BuildConfig.VERSION_NAME
                ))
                .setPositiveButton(R.string.update_btn_download, (d, w) -> openUrl(downloadUrl))
                .setNegativeButton(R.string.update_btn_later, null)
                .show();
    }

    private void openUrl(String url) {
        if (!UpdateChecker.isSafeHttpsUrl(url)) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, url, Toast.LENGTH_SHORT).show();
        }
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
