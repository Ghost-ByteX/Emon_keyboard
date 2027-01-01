package com.emon.keyboard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * EMON KEYBOARD Home Page.
 * Clean dashboard with:
 * - Big logo/title + Version below
 * - Live status card (green dot চালু / red dot বন্ধ), tap opens system keyboard settings
 * - Test typing box ("এখানে টাইপ করে পরীক্ষা করুন")
 * - 8 menu cards opening separate pages (Theme, Key-map, Settings, Clipboard, Dictionary, Update, What's New, Developer Info)
 */
public class MainActivity extends Activity {

    private SettingsUiHelper.Palette palette;
    private String renderedThemeMode = "";
    private View statusDot;
    private TextView tvStatusBadge;
    private TextView tvStatusSubtitle;
    private TextView tvSelectShortcut;
    private TextView tvThemeSub;
    private EditText etTestInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        rebuildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String currentThemeMode = KeyboardPrefs.getAppThemeMode(this);
        if (!currentThemeMode.equals(renderedThemeMode)) {
            rebuildScreen();
            return;
        }
        refreshKeyboardStatus();
        refreshThemeSubtitle();
    }

    private void rebuildScreen() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        palette = SettingsUiHelper.setupEdgeToEdge(this);
        setContentView(buildHomeView());
        refreshKeyboardStatus();
        refreshThemeSubtitle();
    }

    private View buildHomeView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(palette.bg);
        scroll.setFillViewport(true);

        FrameLayout center = new FrameLayout(this);
        scroll.addView(center, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(18), dp(22), dp(18), dp(28));

        int maxW = dp(600);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        center.addView(col, new FrameLayout.LayoutParams(
                screenW > maxW ? maxW : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
        ));

        ViewCompat.setOnApplyWindowInsetsListener(scroll, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            col.setPadding(
                    dp(18) + bars.left,
                    dp(22) + bars.top,
                    dp(18) + bars.right,
                    dp(28) + bars.bottom
            );
            return insets;
        });

        col.addView(buildHeroSection());
        col.addView(buildStatusCard());

        EditText[] ref = new EditText[1];
        col.addView(SettingsUiHelper.createTestTypingCard(this, palette, ref));
        etTestInput = ref[0];

        // Menu cards (each opens a separate page with back arrow + title)
        LinearLayout themeCard = addMenuCard(col, "menu_theme_card", "🎨",
                getString(R.string.menu_theme_title),
                getString(R.string.menu_theme_sub),
                ThemeSettingsActivity.class);
        tvThemeSub = themeCard.findViewWithTag("menu_subtitle");

        addMenuCard(col, "menu_keymap_card", "⌨️",
                getString(R.string.menu_keymap_title),
                getString(R.string.menu_keymap_sub),
                KeyMapActivity.class);

        addMenuCard(col, "menu_settings_card", "⚙️",
                getString(R.string.menu_settings_title),
                getString(R.string.menu_settings_sub),
                KeyboardSettingsActivity.class);

        addMenuCard(col, "menu_clipboard_card", "📋",
                getString(R.string.menu_clipboard_title),
                getString(R.string.menu_clipboard_sub),
                ClipboardActivity.class);

        addMenuCard(col, "menu_dict_card", "📖",
                getString(R.string.menu_dict_title),
                getString(R.string.menu_dict_sub),
                PersonalDictionaryActivity.class);

        addMenuCard(col, "menu_update_card", "🔄",
                getString(R.string.menu_update_title),
                getString(R.string.menu_update_sub),
                UpdateActivity.class);

        addMenuCard(col, "menu_whats_new_card", "🆕",
                getString(R.string.menu_whats_new_title),
                getString(R.string.menu_whats_new_sub),
                WhatsNewActivity.class);

        addMenuCard(col, "menu_dev_card", "👨‍💻",
                getString(R.string.menu_dev_title),
                getString(R.string.menu_dev_sub),
                DeveloperInfoActivity.class);

        return scroll;
    }

    private View buildHeroSection() {
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(dp(4), dp(8), dp(4), dp(22));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher_round);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(72), dp(72));
        logoLp.setMargins(0, 0, 0, dp(12));
        hero.addView(logo, logoLp);

        TextView brand = new TextView(this);
        brand.setText(R.string.app_name);
        brand.setTextColor(palette.textPrimary);
        brand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        brand.setTypeface(Typeface.DEFAULT_BOLD);
        brand.setLetterSpacing(0.06f);
        hero.addView(brand);

        TextView version = new TextView(this);
        version.setTag("hero_version_badge");
        version.setText(getString(R.string.version_label_format, BuildConfig.VERSION_NAME));
        version.setTextColor(palette.tealBright);
        version.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        version.setTypeface(Typeface.DEFAULT_BOLD);
        version.setPadding(dp(12), dp(4), dp(12), dp(4));
        version.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.tealBright, 16), Color.TRANSPARENT, dp(14)));
        LinearLayout.LayoutParams verLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        verLp.setMargins(0, dp(6), 0, 0);
        hero.addView(version, verLp);

        return hero;
    }

    private View buildStatusCard() {
        LinearLayout card = SettingsUiHelper.createCard(this, palette);
        card.setTag("status_card");
        card.setClickable(true);
        card.setFocusable(true);
        card.setBackground(SettingsUiHelper.createRipple(palette.card, Color.TRANSPARENT, dp(16), palette));
        card.setOnClickListener(v -> openKeyboardSettings());

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(12), dp(12));
        dotLp.setMargins(0, 0, dp(10), 0);
        topRow.addView(statusDot, dotLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.status_card_title);
        tvTitle.setTextColor(palette.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        tvStatusSubtitle = new TextView(this);
        tvStatusSubtitle.setTextColor(palette.textSecondary);
        tvStatusSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatusSubtitle.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvStatusSubtitle);

        topRow.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tvStatusBadge = new TextView(this);
        tvStatusBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatusBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatusBadge.setPadding(dp(12), dp(5), dp(12), dp(5));
        topRow.addView(tvStatusBadge);

        card.addView(topRow);

        tvSelectShortcut = new TextView(this);
        tvSelectShortcut.setTag("select_keyboard_shortcut");
        tvSelectShortcut.setText(R.string.btn_select_keyboard);
        tvSelectShortcut.setTextColor(palette.tealBright);
        tvSelectShortcut.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSelectShortcut.setTypeface(Typeface.DEFAULT_BOLD);
        tvSelectShortcut.setGravity(Gravity.CENTER);
        tvSelectShortcut.setMinimumHeight(dp(44));
        tvSelectShortcut.setPadding(dp(12), dp(8), dp(12), dp(8));
        tvSelectShortcut.setBackground(SettingsUiHelper.createRipple(
                KeyboardTheme.applyOpacity(palette.tealBright, 14), Color.TRANSPARENT, dp(10), palette));
        LinearLayout.LayoutParams selLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        selLp.setMargins(0, dp(12), 0, 0);
        tvSelectShortcut.setOnClickListener(v -> showKeyboardPicker());
        card.addView(tvSelectShortcut, selLp);

        return card;
    }

    private LinearLayout addMenuCard(LinearLayout parent, String tag, String icon,
                                     String title, String subtitle, Class<? extends Activity> target) {
        LinearLayout row = new LinearLayout(this);
        row.setTag(tag);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(64));
        row.setPadding(dp(14), dp(12), dp(14), dp(12));
        row.setBackground(SettingsUiHelper.createRipple(palette.card, Color.TRANSPARENT, dp(16), palette));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> startActivity(new Intent(this, target)));

        TextView tvIcon = new TextView(this);
        tvIcon.setText(icon);
        tvIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvIcon.setGravity(Gravity.CENTER);
        tvIcon.setBackground(SettingsUiHelper.createRounded(
                palette.cardElevated, Color.TRANSPARENT, dp(12)));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        iconLp.setMargins(0, 0, dp(14), 0);
        row.addView(tvIcon, iconLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(palette.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setTag("menu_subtitle");
        tvSub.setText(subtitle);
        tvSub.setTextColor(palette.textSecondary);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSub.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvSub);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chevron = new TextView(this);
        chevron.setText("›");
        chevron.setTextColor(palette.textSecondary);
        chevron.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        chevron.setPadding(dp(8), 0, dp(2), 0);
        row.addView(chevron);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(10));
        parent.addView(row, lp);
        return row;
    }

    private void refreshThemeSubtitle() {
        if (tvThemeSub == null) {
            return;
        }
        boolean hasPhoto = KeyboardBackgroundHelper.hasSavedPhoto(this);
        String label = hasPhoto
                ? getString(R.string.theme_custom_photo_label)
                : KeyboardPrefs.getActiveTheme(this).displayName;
        tvThemeSub.setText(label);
    }

    private void refreshKeyboardStatus() {
        boolean enabled = isImeEnabled();
        boolean selected = isImeSelected();

        if (statusDot != null) {
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(enabled ? palette.emerald : palette.red);
            statusDot.setBackground(dot);
        }
        if (tvStatusBadge != null) {
            tvStatusBadge.setText(enabled ? R.string.status_on_badge : R.string.status_off_badge);
            int badgeColor = enabled ? palette.emerald : palette.red;
            tvStatusBadge.setTextColor(badgeColor);
            tvStatusBadge.setBackground(SettingsUiHelper.createRounded(
                    KeyboardTheme.applyOpacity(badgeColor, 18), Color.TRANSPARENT, dp(12)));
        }
        if (tvStatusSubtitle != null) {
            if (!enabled) {
                tvStatusSubtitle.setText(R.string.status_tap_to_enable);
            } else if (!selected) {
                tvStatusSubtitle.setText(R.string.status_tap_to_select);
            } else {
                tvStatusSubtitle.setText(R.string.status_selected);
            }
        }
        if (tvSelectShortcut != null) {
            tvSelectShortcut.setVisibility((enabled && !selected) ? View.VISIBLE : View.GONE);
        }
    }

    private boolean isImeEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) {
            return false;
        }
        String myPkg = getPackageName();
        List<InputMethodInfo> list = imm.getEnabledInputMethodList();
        for (InputMethodInfo info : list) {
            if (myPkg.equals(info.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    private boolean isImeSelected() {
        try {
            String defaultIme = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            String expected = new ComponentName(this, MyKeyboardService.class).flattenToShortString();
            return expected.equals(defaultIme)
                    || (defaultIme != null && defaultIme.startsWith(getPackageName() + "/"));
        } catch (Exception e) {
            return false;
        }
    }

    private void openKeyboardSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, R.string.error_open_settings, Toast.LENGTH_LONG).show();
        }
    }

    private void showKeyboardPicker() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showInputMethodPicker();
        }
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
