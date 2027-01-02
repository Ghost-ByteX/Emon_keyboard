package com.emon.keyboard;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Dedicated What's New sub-page displaying EMON KEYBOARD 4.2 release highlights.
 */
public class WhatsNewActivity extends Activity {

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
        View root = SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.menu_whats_new_title), palette, col);

        LinearLayout headerCard = SettingsUiHelper.createCard(this, palette);
        TextView badge = new TextView(this);
        badge.setText(getString(R.string.version_label_format, BuildConfig.VERSION_NAME));
        badge.setTextColor(palette.tealBright);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        badge.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.tealBright, 16), Color.TRANSPARENT, dp(12)));
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bLp.setMargins(0, 0, 0, dp(10));
        headerCard.addView(badge, bLp);

        TextView title = new TextView(this);
        title.setTag("whats_new_title_text");
        title.setText(R.string.whats_new_title);
        title.setTextColor(palette.textPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        headerCard.addView(title);
        col.addView(headerCard);

        LinearLayout highlightsCard = SettingsUiHelper.createCard(this, palette);
        TextView highlights = new TextView(this);
        highlights.setText(R.string.whats_new_v2_highlights);
        highlights.setTextColor(palette.textPrimary);
        highlights.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        highlights.setLineSpacing(dp(6), 1f);
        highlightsCard.addView(highlights);
        col.addView(highlightsCard);

        LinearLayout coreCard = SettingsUiHelper.createCard(this, palette);
        TextView coreList = new TextView(this);
        coreList.setText(R.string.whats_new_features);
        coreList.setTextColor(palette.textSecondary);
        coreList.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        coreList.setLineSpacing(dp(6), 1f);
        coreCard.addView(coreList);
        col.addView(coreCard);

        setContentView(root);
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
