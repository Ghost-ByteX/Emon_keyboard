package com.emon.keyboard;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * EMON KEYBOARD Home Page (Ridmik-style structure, EMON dark teal premium branding).
 * - Top artwork banner (~28% screen height) with gradient fade
 * - Floating card overlapping banner bottom (rounded 20dp):
 *     Row 1: "EMON KEYBOARD" bold left | green dot "সক্রিয়" (red dot "বন্ধ") right
 *     Row 2: 🎨 থিম / active theme name | ⌨️ লেআউট / "অভ্র, বাংলা, EN"
 * - 3-column circular icon grid:
 *     থিম | কাস্টমাইজ | কি-ম্যাপ
 *     সেটিংস | ক্লিপবোর্ড | ডিকশনারি
 * - Big cards list (rounded 16dp, icon left, bold title, subtitle, arrow right):
 *     লিখতে শিখুন, থিম তৈরি করুন, আপডেট চেক, What's New, ডেভেলপার ইনফো
 * - Fixed Bottom Navigation Bar: শুরু | টিউটোরিয়াল | প্রোফাইল
 */
public class MainActivity extends Activity {

    private SettingsUiHelper.Palette palette;
    private String renderedThemeMode = "";
    private View statusDot;
    private TextView tvStatusText;
    private TextView tvStatusSubHint;
    private TextView tvActiveThemeValue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        boolean ready = SetupActivity.isImeEnabled(this) && SetupActivity.isImeSelected(this);
        boolean skipped = getIntent() != null && getIntent().getBooleanExtra(SetupActivity.EXTRA_SKIPPED_SETUP, false);
        boolean setupDone = KeyboardPrefs.isSetupDone(this);

        if (ready && !setupDone) {
            // Already enabled & selected as default -> skip setup permanently and open home directly
            KeyboardPrefs.setSetupDone(this, true);
        } else if (!setupDone && !skipped) {
            Intent setupIntent = new Intent(this, SetupActivity.class);
            startActivity(setupIntent);
            finish();
            return;
        }
        rebuildScreen();
        maybeAskMicPermissionFirstTime();
    }

    private static final int REQ_RECORD_AUDIO = 4101;

    private void maybeAskMicPermissionFirstTime() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        if (KeyboardPrefs.hasAskedMicPermission(this)) {
            return;
        }
        KeyboardPrefs.setAskedMicPermission(this, true);
        new AlertDialog.Builder(this)
                .setTitle(R.string.voice_perm_dialog_title)
                .setMessage(R.string.voice_perm_dialog_body)
                .setPositiveButton(R.string.voice_perm_dialog_allow, (d, w) -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
                    }
                })
                .setNegativeButton(R.string.voice_perm_dialog_later, null)
                .show();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (tvStatusText == null) {
            return;
        }
        if (!KeyboardPrefs.getAppThemeMode(this).equals(renderedThemeMode)) {
            rebuildScreen();
            return;
        }
        refreshStatus();
        refreshThemeValue();
    }

    private void rebuildScreen() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        palette = SettingsUiHelper.setupEdgeToEdge(this);
        setContentView(buildHomeView());
        refreshStatus();
        refreshThemeValue();
    }

    private View buildHomeView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(palette.bg);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        LinearLayout scrollBody = new LinearLayout(this);
        scrollBody.setOrientation(LinearLayout.VERTICAL);

        // 1. Top Banner (~32% screen height, full E logo & keyboard visible above floating card)
        int screenH = getResources().getDisplayMetrics().heightPixels;
        int bannerHeight = Math.max(dp(220), Math.min(dp(340), Math.round(screenH * 0.32f)));
        int overlapPx = dp(20);
        int visibleArtworkHeight = Math.max(dp(180), bannerHeight - overlapPx);

        FrameLayout heroFrame = new FrameLayout(this);
        heroFrame.setTag("home_hero_banner");
        heroFrame.setBackgroundColor(Color.parseColor("#FF010113"));

        ImageView bannerArt = new ImageView(this);
        bannerArt.setTag("home_banner_image");
        bannerArt.setImageResource(R.drawable.home_banner);
        bannerArt.setScaleType(ImageView.ScaleType.FIT_CENTER);
        bannerArt.setContentDescription(getString(R.string.cd_home_banner));
        FrameLayout.LayoutParams artLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                visibleArtworkHeight,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        artLp.setMargins(0, 0, 0, overlapPx);
        heroFrame.addView(bannerArt, artLp);

        // Subtle bottom blend strictly inside the overlap strip so the E logo stays vivid
        View fadeOverlay = new View(this);
        fadeOverlay.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        Color.TRANSPARENT,
                        KeyboardTheme.applyOpacity(palette.bg, 72),
                        palette.bg
                }));
        heroFrame.addView(fadeOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(36),
                Gravity.BOTTOM));

        // Compact brand logo + version badge tucked cleanly in dark upper-left sky
        LinearLayout brandOverlay = new LinearLayout(this);
        brandOverlay.setOrientation(LinearLayout.HORIZONTAL);
        brandOverlay.setGravity(Gravity.CENTER_VERTICAL);
        brandOverlay.setPadding(dp(18), dp(14), dp(18), dp(6));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher_round);
        logo.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(34), dp(34));
        logoLp.setMargins(0, 0, dp(10), 0);
        brandOverlay.addView(logo, logoLp);

        LinearLayout brandTextCol = new LinearLayout(this);
        brandTextCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvBrandSmall = new TextView(this);
        tvBrandSmall.setText(R.string.main_title);
        tvBrandSmall.setTextColor(Color.WHITE);
        tvBrandSmall.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvBrandSmall.setTypeface(Typeface.DEFAULT_BOLD);
        tvBrandSmall.setShadowLayer(6f, 0f, 1f, Color.parseColor("#CC000000"));
        brandTextCol.addView(tvBrandSmall);

        TextView tvVersionBadge = new TextView(this);
        tvVersionBadge.setTag("hero_version_badge");
        tvVersionBadge.setText(getString(R.string.version_label_format, AppVersionHelper.getVersionName(this)));
        tvVersionBadge.setTextColor(palette.tealBright);
        tvVersionBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        tvVersionBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvVersionBadge.setShadowLayer(4f, 0f, 1f, Color.parseColor("#CC000000"));
        brandTextCol.addView(tvVersionBadge);

        brandOverlay.addView(brandTextCol);
        heroFrame.addView(brandOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.TOP | Gravity.START));

        // Add banner + overlapping content container
        FrameLayout contentWrapper = new FrameLayout(this);
        int maxW = dp(600);
        int screenW = getResources().getDisplayMetrics().widthPixels;
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(16), bannerHeight - overlapPx, dp(16), dp(90));

        col.addView(buildFloatingStatusCard());
        col.addView(buildQuickIconGrid());
        col.addView(buildBigCardsList());

        contentWrapper.addView(col, new FrameLayout.LayoutParams(
                screenW > maxW ? maxW : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL));

        FrameLayout stack = new FrameLayout(this);
        FrameLayout.LayoutParams heroLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, bannerHeight);
        stack.addView(heroFrame, heroLp);
        stack.addView(contentWrapper, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        scrollBody.addView(stack, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        scroll.addView(scrollBody, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 4. Fixed Bottom Navigation Bar
        LinearLayout bottomNav = SettingsUiHelper.buildBottomNavBar(
                this, SettingsUiHelper.NavTab.HOME, palette);
        root.addView(bottomNav, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            int adjustedBannerH = bannerHeight + bars.top / 2;
            heroLp.height = adjustedBannerH;
            heroFrame.setLayoutParams(heroLp);
            artLp.height = Math.max(dp(180), adjustedBannerH - overlapPx);
            bannerArt.setLayoutParams(artLp);

            brandOverlay.setPadding(
                    dp(18) + bars.left,
                    dp(8) + bars.top,
                    dp(18) + bars.right,
                    dp(4));
            col.setPadding(
                    dp(16) + bars.left,
                    adjustedBannerH - overlapPx,
                    dp(16) + bars.right,
                    dp(90));
            bottomNav.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        return root;
    }

    private View buildFloatingStatusCard() {
        LinearLayout card = new LinearLayout(this);
        card.setTag("status_card");
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(20));
        bg.setColor(palette.card);
        bg.setStroke(dp(1), KeyboardTheme.applyOpacity(palette.teal, palette.isLight ? 25 : 32));
        card.setBackground(bg);
        card.setElevation(dp(8));

        // Row 1: EMON KEYBOARD bold left | green dot + সক্রিয় (or red dot + বন্ধ) right
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.setMinimumHeight(dp(44));
        row1.setClickable(true);
        row1.setFocusable(true);
        row1.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(12), palette));
        row1.setOnClickListener(v -> onStatusRowTapped());

        TextView tvApp = new TextView(this);
        tvApp.setText(R.string.app_name);
        tvApp.setTextColor(palette.textPrimary);
        tvApp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        tvApp.setTypeface(Typeface.DEFAULT_BOLD);
        tvApp.setLetterSpacing(0.03f);
        row1.addView(tvApp, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout badgeRow = new LinearLayout(this);
        badgeRow.setOrientation(LinearLayout.HORIZONTAL);
        badgeRow.setGravity(Gravity.CENTER_VERTICAL);
        badgeRow.setPadding(dp(10), dp(5), dp(12), dp(5));

        statusDot = new View(this);
        LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dp(9), dp(9));
        dotLp.setMargins(0, 0, dp(6), 0);
        badgeRow.addView(statusDot, dotLp);

        tvStatusText = new TextView(this);
        tvStatusText.setTag("status_badge_text");
        tvStatusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatusText.setTypeface(Typeface.DEFAULT_BOLD);
        badgeRow.addView(tvStatusText);

        row1.addView(badgeRow);
        card.addView(row1);

        tvStatusSubHint = new TextView(this);
        tvStatusSubHint.setTag("status_incomplete_hint");
        tvStatusSubHint.setText(R.string.setup_incomplete_hint);
        tvStatusSubHint.setTextColor(palette.orange);
        tvStatusSubHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStatusSubHint.setTypeface(Typeface.DEFAULT_BOLD);
        tvStatusSubHint.setPadding(dp(2), dp(2), dp(2), dp(4));
        tvStatusSubHint.setClickable(true);
        tvStatusSubHint.setOnClickListener(v -> onStatusRowTapped());
        tvStatusSubHint.setVisibility(View.GONE);
        card.addView(tvStatusSubHint);

        card.addView(SettingsUiHelper.createDivider(this, palette, 8, 10));

        // Row 2: Two halves — 🎨 থিম / active name | ⌨️ লেআউট / অভ্র, বাংলা, EN
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout leftHalf = new LinearLayout(this);
        leftHalf.setTag("floating_theme_half");
        leftHalf.setOrientation(LinearLayout.VERTICAL);
        leftHalf.setPadding(dp(4), dp(4), dp(8), dp(4));
        leftHalf.setClickable(true);
        leftHalf.setFocusable(true);
        leftHalf.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(10), palette));
        leftHalf.setOnClickListener(v -> startActivity(new Intent(this, ThemeSettingsActivity.class)));

        TextView leftLabel = new TextView(this);
        leftLabel.setText("🎨 " + getString(R.string.home_grid_theme));
        leftLabel.setTextColor(palette.textSecondary);
        leftLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        leftHalf.addView(leftLabel);

        tvActiveThemeValue = new TextView(this);
        tvActiveThemeValue.setTag("floating_active_theme_value");
        tvActiveThemeValue.setTextColor(palette.textPrimary);
        tvActiveThemeValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvActiveThemeValue.setTypeface(Typeface.DEFAULT_BOLD);
        tvActiveThemeValue.setSingleLine(true);
        tvActiveThemeValue.setPadding(0, dp(2), 0, 0);
        leftHalf.addView(tvActiveThemeValue);

        row2.addView(leftHalf, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        View vDiv = new View(this);
        vDiv.setBackgroundColor(palette.divider);
        LinearLayout.LayoutParams vDivLp = new LinearLayout.LayoutParams(dp(1), dp(34));
        vDivLp.setMargins(dp(4), 0, dp(10), 0);
        row2.addView(vDiv, vDivLp);

        LinearLayout rightHalf = new LinearLayout(this);
        rightHalf.setTag("floating_layout_half");
        rightHalf.setOrientation(LinearLayout.VERTICAL);
        rightHalf.setPadding(dp(4), dp(4), dp(4), dp(4));
        rightHalf.setClickable(true);
        rightHalf.setFocusable(true);
        rightHalf.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(10), palette));
        rightHalf.setOnClickListener(v -> startActivity(new Intent(this, KeyMapActivity.class)));

        TextView rightLabel = new TextView(this);
        rightLabel.setText("⌨️ " + getString(R.string.home_layout_label));
        rightLabel.setTextColor(palette.textSecondary);
        rightLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        rightHalf.addView(rightLabel);

        TextView rightValue = new TextView(this);
        rightValue.setText(R.string.home_layout_value);
        rightValue.setTextColor(palette.textPrimary);
        rightValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        rightValue.setTypeface(Typeface.DEFAULT_BOLD);
        rightValue.setSingleLine(true);
        rightValue.setPadding(0, dp(2), 0, 0);
        rightHalf.addView(rightValue);

        row2.addView(rightHalf, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(row2);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(16));
        card.setLayoutParams(lp);
        return card;
    }

    private View buildQuickIconGrid() {
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(dp(4), dp(4), dp(4), dp(8));

        LinearLayout r1 = new LinearLayout(this);
        r1.setOrientation(LinearLayout.HORIZONTAL);
        r1.addView(createGridItem("grid_theme", "🎨", getString(R.string.home_grid_theme),
                ThemeSettingsActivity.class), gridLp());
        r1.addView(createGridItem("grid_customize", "🎛️", getString(R.string.home_grid_customize),
                CustomizeActivity.class), gridLp());
        r1.addView(createGridItem("grid_keymap", "⌨️", getString(R.string.home_grid_keymap),
                KeyMapActivity.class), gridLp());
        grid.addView(r1, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout r2 = new LinearLayout(this);
        r2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2Lp.setMargins(0, dp(12), 0, 0);
        r2.addView(createGridItem("grid_settings", "⚙️", getString(R.string.home_grid_settings),
                KeyboardSettingsActivity.class), gridLp());
        r2.addView(createGridItem("grid_clipboard", "📋", getString(R.string.home_grid_clipboard),
                ClipboardActivity.class), gridLp());
        r2.addView(createGridItem("grid_dict", "📖", getString(R.string.home_grid_dict),
                PersonalDictionaryActivity.class), gridLp());
        grid.addView(r2, r2Lp);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(16));
        grid.setLayoutParams(lp);
        return grid;
    }

    private LinearLayout.LayoutParams gridLp() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    }

    private View createGridItem(String tag, String icon, String label, Class<? extends Activity> target) {
        LinearLayout item = new LinearLayout(this);
        item.setTag(tag);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(dp(4), dp(8), dp(4), dp(8));
        item.setClickable(true);
        item.setFocusable(true);
        item.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(16), palette));
        item.setOnClickListener(v -> startActivity(new Intent(this, target)));

        TextView circle = new TextView(this);
        circle.setText(icon);
        circle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        circle.setGravity(Gravity.CENTER);
        GradientDrawable cBg = new GradientDrawable();
        cBg.setShape(GradientDrawable.OVAL);
        cBg.setColor(palette.card);
        cBg.setStroke(dp(1), palette.divider);
        circle.setBackground(cBg);
        item.addView(circle, new LinearLayout.LayoutParams(dp(56), dp(56)));

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(palette.textPrimary);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvLabel.setTypeface(Typeface.DEFAULT_BOLD);
        tvLabel.setGravity(Gravity.CENTER);
        tvLabel.setSingleLine(true);
        tvLabel.setPadding(0, dp(6), 0, 0);
        item.addView(tvLabel);

        return item;
    }

    private View buildBigCardsList() {
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        list.addView(createBigCard("home_card_learn", "💡",
                getString(R.string.home_card_learn_title),
                getString(R.string.home_card_learn_sub),
                KeyMapActivity.class));
        list.addView(createBigCard("home_card_create_theme", "🎨",
                getString(R.string.home_card_create_theme_title),
                getString(R.string.home_card_create_theme_sub),
                ThemeSettingsActivity.class));
        list.addView(createBigCard("home_card_update", "🔄",
                getString(R.string.home_card_update_title),
                getString(R.string.home_card_update_sub),
                UpdateActivity.class));
        list.addView(createBigCard("home_card_whats_new", "🆕",
                getString(R.string.home_card_whats_new_title),
                getString(R.string.home_card_whats_new_sub),
                WhatsNewActivity.class));
        list.addView(createBigCard("home_card_dev", "👨‍💻",
                getString(R.string.home_card_dev_title),
                getString(R.string.home_card_dev_sub),
                DeveloperInfoActivity.class));

        return list;
    }

    private View createBigCard(String tag, String icon, String title, String subtitle,
                               Class<? extends Activity> target) {
        LinearLayout row = new LinearLayout(this);
        row.setTag(tag);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(66));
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
                KeyboardTheme.applyOpacity(palette.teal, 16), Color.TRANSPARENT, dp(12)));
        LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(dp(44), dp(44));
        iLp.setMargins(0, 0, dp(14), 0);
        row.addView(tvIcon, iLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(palette.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        TextView tvSub = new TextView(this);
        tvSub.setText(subtitle);
        tvSub.setTextColor(palette.textSecondary);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvSub.setPadding(0, dp(2), 0, 0);
        textCol.addView(tvSub);

        row.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView arrow = new TextView(this);
        arrow.setText("›");
        arrow.setTextColor(palette.textSecondary);
        arrow.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        arrow.setPadding(dp(8), 0, dp(2), 0);
        row.addView(arrow);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(10));
        row.setLayoutParams(lp);
        return row;
    }

    private void refreshThemeValue() {
        if (tvActiveThemeValue == null) {
            return;
        }
        boolean hasPhoto = KeyboardBackgroundHelper.hasSavedPhoto(this);
        String label = hasPhoto
                ? getString(R.string.theme_custom_photo_label)
                : KeyboardPrefs.getActiveTheme(this).displayName;
        tvActiveThemeValue.setText(label);
    }

    private void refreshStatus() {
        boolean enabled = SetupActivity.isImeEnabled(this);
        boolean selected = SetupActivity.isImeSelected(this);
        boolean active = enabled && selected;
        int dotColor = active ? palette.emerald : palette.red;
        if (statusDot != null) {
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(dotColor);
            statusDot.setBackground(dot);
        }
        if (tvStatusText != null) {
            tvStatusText.setText(active ? R.string.status_active_badge : R.string.status_off_badge);
            tvStatusText.setTextColor(dotColor);
            View parent = (View) tvStatusText.getParent();
            if (parent != null) {
                parent.setBackground(SettingsUiHelper.createRounded(
                        KeyboardTheme.applyOpacity(dotColor, 18), Color.TRANSPARENT, dp(14)));
            }
        }
        if (tvStatusSubHint != null) {
            tvStatusSubHint.setVisibility(active ? View.GONE : View.VISIBLE);
        }
    }

    private void onStatusRowTapped() {
        boolean active = SetupActivity.isImeEnabled(this) && SetupActivity.isImeSelected(this);
        if (!active) {
            Intent intent = new Intent(this, SetupActivity.class);
            startActivity(intent);
        } else {
            openKeyboardSettings();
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

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
