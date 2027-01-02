package com.emon.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Developer Info sub-page with app branding, version, GitHub repository link, and privacy note.
 */
public class DeveloperInfoActivity extends Activity {

    private String renderedThemeMode = "";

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
        SettingsUiHelper.Palette palette = SettingsUiHelper.setupEdgeToEdge(this);

        LinearLayout col = new LinearLayout(this);
        View root = SettingsUiHelper.buildSubPageScaffoldWithNav(
                this, getString(R.string.menu_dev_title), palette, col, SettingsUiHelper.NavTab.PROFILE);

        // Hero identity card
        LinearLayout heroCard = SettingsUiHelper.createCard(this, palette);
        heroCard.setGravity(Gravity.CENTER_HORIZONTAL);
        heroCard.setPadding(dp(20), dp(26), dp(20), dp(26));

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.mipmap.ic_launcher_round);
        icon.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(72), dp(72));
        iconLp.setMargins(0, 0, 0, dp(12));
        heroCard.addView(icon, iconLp);

        TextView appName = new TextView(this);
        appName.setText(R.string.app_name);
        appName.setTextColor(palette.textPrimary);
        appName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        appName.setTypeface(Typeface.DEFAULT_BOLD);
        appName.setLetterSpacing(0.05f);
        heroCard.addView(appName);

        TextView ver = new TextView(this);
        ver.setText(getString(R.string.version_label_format, AppVersionHelper.getVersionName(this)));
        ver.setTextColor(palette.tealBright);
        ver.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        ver.setTypeface(Typeface.DEFAULT_BOLD);
        ver.setPadding(dp(12), dp(4), dp(12), dp(4));
        ver.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.tealBright, 16), Color.TRANSPARENT, dp(12)));
        LinearLayout.LayoutParams vLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        vLp.setMargins(0, dp(8), 0, dp(16));
        heroCard.addView(ver, vLp);

        TextView credit = new TextView(this);
        credit.setText(getString(R.string.dev_role_label) + " " + getString(R.string.developer_credit_name));
        credit.setTextColor(palette.textPrimary);
        credit.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        credit.setTypeface(Typeface.DEFAULT_BOLD);
        heroCard.addView(credit);

        col.addView(heroCard);

        // GitHub link card
        LinearLayout ghCard = SettingsUiHelper.createCard(this, palette);
        ghCard.setTag("dev_github_card");
        ghCard.setClickable(true);
        ghCard.setFocusable(true);
        ghCard.setBackground(SettingsUiHelper.createRipple(palette.card, Color.TRANSPARENT, dp(16), palette));
        String url = getString(R.string.dev_github_url);
        ghCard.setOnClickListener(v -> openUrl(url));

        TextView ghTitle = new TextView(this);
        ghTitle.setText(R.string.dev_github_title);
        ghTitle.setTextColor(palette.textPrimary);
        ghTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        ghTitle.setTypeface(Typeface.DEFAULT_BOLD);
        ghCard.addView(ghTitle);

        TextView ghUrl = new TextView(this);
        ghUrl.setText(url);
        ghUrl.setTextColor(palette.tealBright);
        ghUrl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        ghUrl.setPadding(0, dp(4), 0, 0);
        ghCard.addView(ghUrl);
        col.addView(ghCard);

        // Privacy card
        LinearLayout privacyCard = SettingsUiHelper.createCard(this, palette);
        TextView pTitle = new TextView(this);
        pTitle.setText(R.string.privacy_title);
        pTitle.setTextColor(palette.textPrimary);
        pTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        pTitle.setTypeface(Typeface.DEFAULT_BOLD);
        privacyCard.addView(pTitle);

        TextView pBody = new TextView(this);
        pBody.setText(R.string.privacy_statement);
        pBody.setTextColor(palette.textSecondary);
        pBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        pBody.setLineSpacing(dp(3), 1f);
        pBody.setPadding(0, dp(6), 0, 0);
        privacyCard.addView(pBody);
        col.addView(privacyCard);

        // Thank you note
        LinearLayout thanksCard = SettingsUiHelper.createCard(this, palette);
        TextView tvThanks = new TextView(this);
        tvThanks.setText(R.string.dev_thank_you);
        tvThanks.setTextColor(palette.textSecondary);
        tvThanks.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvThanks.setGravity(Gravity.CENTER);
        tvThanks.setLineSpacing(dp(4), 1f);
        thanksCard.addView(tvThanks);
        col.addView(thanksCard);

        setContentView(root);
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
