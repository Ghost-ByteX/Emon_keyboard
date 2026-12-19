package com.emon.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.List;

/**
 * Main setup and testing screen for EMON KEYBOARD.
 * All UI copy is in Bengali as requested, with a direct button to open Android keyboard settings
 * and developer credit "EMON".
 */
public class MainActivity extends Activity {

    private TextView tvEnableStatus;
    private TextView tvActiveStatus;
    private View dotEnableStatus;
    private View dotActiveStatus;
    private EditText etTestInput;
    private LinearLayout updateBannerView;
    private TextView tvUpdateBannerText;
    private Button btnCheckUpdate;
    private Button btnDownloadApk;
    private TextView tvVersionComparison;
    private TextView tvUpdateStatus;
    private TextView tvUpdateErrorDetail;
    private UpdateChecker.ReleaseInfo latestAvailableUpdate;
    private TextView tvActiveThemeName;
    private View viewActiveThemeSwatch;
    private Switch oneHandSwitch;
    private TextView tvMyWordsCountBadge;
    private LinearLayout myWordsListContainer;
    private Button btnClearMyWords;

    private int colorBg;
    private int colorCard;
    private int colorCardBorder;
    private int colorTeal;
    private int colorEmerald;
    private int colorAmber;
    private int colorTextPrimary;
    private int colorTextSecondary;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        insetsController.setAppearanceLightNavigationBars(false);

        initColors();
        setContentView(buildContentView());
        refreshKeyboardStatus();
        maybeShowWhatsNewOnFirstOpen();
        performUpdateCheck(true);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshKeyboardStatus();
        refreshActiveThemeSummary();
        if (oneHandSwitch != null) {
            boolean enabled = KeyboardPrefs.isOneHandEnabled(this);
            if (oneHandSwitch.isChecked() != enabled) {
                oneHandSwitch.setChecked(enabled);
            }
        }
        refreshPersonalDictionaryList();
    }

    private void initColors() {
        colorBg = ContextCompat.getColor(this, R.color.bg_midnight);
        colorCard = ContextCompat.getColor(this, R.color.surface_card);
        colorCardBorder = ContextCompat.getColor(this, R.color.surface_card_border);
        colorTeal = ContextCompat.getColor(this, R.color.accent_teal);
        colorEmerald = ContextCompat.getColor(this, R.color.accent_emerald);
        colorAmber = ContextCompat.getColor(this, R.color.accent_amber);
        colorTextPrimary = ContextCompat.getColor(this, R.color.text_primary);
        colorTextSecondary = ContextCompat.getColor(this, R.color.text_secondary);
    }

    private View buildContentView() {
        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(colorBg);
        scrollView.setFillViewport(true);

        FrameLayout outerCenterContainer = new FrameLayout(this);
        scrollView.addView(outerCenterContainer, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        contentColumn.setPadding(dp(20), dp(20), dp(20), dp(28));

        int maxWidthPx = dp(600);
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        int columnWidth = Math.min(screenWidthPx, maxWidthPx);
        FrameLayout.LayoutParams colParams = new FrameLayout.LayoutParams(
                columnWidth == screenWidthPx ? ViewGroup.LayoutParams.MATCH_PARENT : columnWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
        );
        outerCenterContainer.addView(contentColumn, colParams);

        // Apply safe-area insets for status bar and navigation bar
        ViewCompat.setOnApplyWindowInsetsListener(scrollView, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            contentColumn.setPadding(
                    dp(20) + bars.left,
                    dp(24) + bars.top,
                    dp(20) + bars.right,
                    dp(28) + bars.bottom
            );
            return windowInsets;
        });

        contentColumn.addView(buildHeroHeader());
        contentColumn.addView(buildUpdateBanner());
        contentColumn.addView(buildStatusCard());
        contentColumn.addView(buildStep1Card());
        contentColumn.addView(buildStep2Card());
        contentColumn.addView(buildTestTypingCard());
        contentColumn.addView(buildSettingsCard());
        contentColumn.addView(buildPersonalDictionaryCard());
        contentColumn.addView(buildUpdateCard());
        contentColumn.addView(buildPrivacyCard());
        contentColumn.addView(buildInstallHelpCard());
        contentColumn.addView(buildFeaturesCard());
        contentColumn.addView(buildDeveloperFooter());

        return scrollView;
    }

    private View buildHeroHeader() {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(4), dp(4), dp(4), dp(20));

        ImageView iconView = new ImageView(this);
        iconView.setImageResource(R.mipmap.ic_launcher_round);
        iconView.setContentDescription(getString(R.string.app_name));
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(60), dp(60));
        iconLp.setMargins(0, 0, dp(16), 0);
        header.addView(iconView, iconLp);

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(R.string.main_title);
        tvTitle.setTextColor(colorTextPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        textCol.addView(tvTitle);

        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setOrientation(LinearLayout.HORIZONTAL);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        brandRow.setPadding(0, dp(2), 0, 0);

        TextView tvBrand = new TextView(this);
        tvBrand.setText(R.string.main_brand_en);
        tvBrand.setTextColor(colorTeal);
        tvBrand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvBrand.setTypeface(Typeface.DEFAULT_BOLD);
        tvBrand.setLetterSpacing(0.12f);
        brandRow.addView(tvBrand);

        TextView tvHeroVersion = new TextView(this);
        tvHeroVersion.setTag("hero_version_badge");
        tvHeroVersion.setText(getString(R.string.version_label_format, BuildConfig.VERSION_NAME));
        tvHeroVersion.setTextColor(colorTeal);
        tvHeroVersion.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvHeroVersion.setTypeface(Typeface.DEFAULT_BOLD);
        tvHeroVersion.setPadding(dp(8), dp(2), dp(8), dp(2));
        tvHeroVersion.setBackground(createRoundedBackground(
                Color.parseColor("#1A2DD4BF"), colorTeal, dp(10)
        ));
        LinearLayout.LayoutParams heroVerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        heroVerLp.setMargins(dp(8), 0, 0, 0);
        brandRow.addView(tvHeroVersion, heroVerLp);

        textCol.addView(brandRow);

        TextView tvSubtitle = new TextView(this);
        tvSubtitle.setText(R.string.main_subtitle);
        tvSubtitle.setTextColor(colorTextSecondary);
        tvSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvSubtitle.setPadding(0, dp(4), 0, 0);
        textCol.addView(tvSubtitle);

        header.addView(textCol, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        return header;
    }

    private View buildStatusCard() {
        LinearLayout card = createCard();

        TextView title = new TextView(this);
        title.setText(R.string.status_card_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        row1.setPadding(0, dp(12), 0, dp(6));

        dotEnableStatus = createStatusDot();
        row1.addView(dotEnableStatus);

        tvEnableStatus = new TextView(this);
        tvEnableStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvEnableStatus.setTextColor(colorTextSecondary);
        row1.addView(tvEnableStatus);
        card.addView(row1);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        row2.setGravity(Gravity.CENTER_VERTICAL);
        row2.setPadding(0, dp(4), 0, 0);

        dotActiveStatus = createStatusDot();
        row2.addView(dotActiveStatus);

        tvActiveStatus = new TextView(this);
        tvActiveStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvActiveStatus.setTextColor(colorTextSecondary);
        row2.addView(tvActiveStatus);
        card.addView(row2);

        return card;
    }

    private View buildStep1Card() {
        LinearLayout card = createCard();

        card.addView(createBadge(getString(R.string.step_1_badge)));

        TextView title = new TextView(this);
        title.setText(R.string.step_1_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(8), 0, dp(4));
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText(R.string.step_1_desc);
        desc.setTextColor(colorTextSecondary);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        desc.setPadding(0, 0, 0, dp(14));
        card.addView(desc);

        Button btnOpenSettings = createPrimaryButton(getString(R.string.btn_open_settings));
        btnOpenSettings.setTag("open_keyboard_settings_button");
        btnOpenSettings.setOnClickListener(v -> openKeyboardSettings());
        card.addView(btnOpenSettings);

        return card;
    }

    private View buildStep2Card() {
        LinearLayout card = createCard();

        card.addView(createBadge(getString(R.string.step_2_badge)));

        TextView title = new TextView(this);
        title.setText(R.string.step_2_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(8), 0, dp(4));
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText(R.string.step_2_desc);
        desc.setTextColor(colorTextSecondary);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        desc.setPadding(0, 0, 0, dp(14));
        card.addView(desc);

        Button btnSelectKeyboard = createSecondaryButton(getString(R.string.btn_select_keyboard));
        btnSelectKeyboard.setTag("select_keyboard_button");
        btnSelectKeyboard.setOnClickListener(v -> showKeyboardPicker());
        card.addView(btnSelectKeyboard);

        return card;
    }

    private View buildTestTypingCard() {
        LinearLayout card = createCard();

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.test_typing_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnClear = new TextView(this);
        btnClear.setText(R.string.btn_clear_text);
        btnClear.setTextColor(colorTeal);
        btnClear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnClear.setTypeface(Typeface.DEFAULT_BOLD);
        btnClear.setMinHeight(dp(48));
        btnClear.setMinWidth(dp(48));
        btnClear.setGravity(Gravity.CENTER);
        btnClear.setPadding(dp(12), dp(8), dp(12), dp(8));
        btnClear.setOnClickListener(v -> {
            if (etTestInput != null && etTestInput.getText() != null) {
                etTestInput.getText().clear();
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.restartInput(etTestInput);
                }
            }
        });
        titleRow.addView(btnClear);
        card.addView(titleRow);

        etTestInput = new EditText(this);
        etTestInput.setHint(R.string.test_typing_hint);
        etTestInput.setHintTextColor(colorTextSecondary);
        etTestInput.setTextColor(colorTextPrimary);
        etTestInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        etTestInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etTestInput.setMinLines(3);
        etTestInput.setGravity(Gravity.TOP | Gravity.START);
        etTestInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        etTestInput.setBackground(createRoundedBackground(
                Color.parseColor("#FF0D1420"),
                colorCardBorder,
                dp(12)
        ));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        etLp.setMargins(0, dp(8), 0, 0);
        card.addView(etTestInput, etLp);

        return card;
    }

    private View buildSettingsCard() {
        LinearLayout card = createCard();

        TextView title = new TextView(this);
        title.setText(R.string.settings_card_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(10));
        card.addView(title);

        // Theme section entry
        LinearLayout themeBox = new LinearLayout(this);
        themeBox.setOrientation(LinearLayout.VERTICAL);
        themeBox.setPadding(dp(12), dp(12), dp(12), dp(12));
        themeBox.setBackground(createRoundedBackground(
                Color.parseColor("#FF0E1624"),
                colorCardBorder,
                dp(12)
        ));

        LinearLayout themeHeaderRow = new LinearLayout(this);
        themeHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        themeHeaderRow.setGravity(Gravity.CENTER_VERTICAL);

        viewActiveThemeSwatch = new View(this);
        LinearLayout.LayoutParams swatchLp = new LinearLayout.LayoutParams(dp(18), dp(18));
        swatchLp.setMargins(0, 0, dp(10), 0);
        themeHeaderRow.addView(viewActiveThemeSwatch, swatchLp);

        LinearLayout themeLabels = new LinearLayout(this);
        themeLabels.setOrientation(LinearLayout.VERTICAL);

        TextView tvThemeLabel = new TextView(this);
        tvThemeLabel.setText(R.string.theme_section_title);
        tvThemeLabel.setTextColor(colorTextPrimary);
        tvThemeLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvThemeLabel.setTypeface(Typeface.DEFAULT_BOLD);
        themeLabels.addView(tvThemeLabel);

        tvActiveThemeName = new TextView(this);
        tvActiveThemeName.setTextColor(colorTextSecondary);
        tvActiveThemeName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        themeLabels.addView(tvActiveThemeName);

        themeHeaderRow.addView(themeLabels, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));
        themeBox.addView(themeHeaderRow);

        Button btnOpenThemes = createPrimaryButton(getString(R.string.btn_edit_theme));
        btnOpenThemes.setTag("open_themes_button");
        btnOpenThemes.setOnClickListener(v -> startActivity(new Intent(this, ThemeSettingsActivity.class)));
        LinearLayout.LayoutParams themeBtnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        themeBtnLp.setMargins(0, dp(10), 0, 0);
        themeBox.addView(btnOpenThemes, themeBtnLp);

        LinearLayout.LayoutParams themeBoxLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        themeBoxLp.setMargins(0, 0, 0, dp(14));
        card.addView(themeBox, themeBoxLp);

        refreshActiveThemeSummary();

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(48));

        LinearLayout labelsCol = new LinearLayout(this);
        labelsCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvSettingTitle = new TextView(this);
        tvSettingTitle.setText(R.string.setting_haptic_title);
        tvSettingTitle.setTextColor(colorTextPrimary);
        tvSettingTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvSettingTitle.setTypeface(Typeface.DEFAULT_BOLD);
        labelsCol.addView(tvSettingTitle);

        TextView tvSettingDesc = new TextView(this);
        tvSettingDesc.setText(R.string.setting_haptic_desc);
        tvSettingDesc.setTextColor(colorTextSecondary);
        tvSettingDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSettingDesc.setPadding(0, dp(2), 0, 0);
        labelsCol.addView(tvSettingDesc);

        LinearLayout.LayoutParams labelsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        labelsLp.setMargins(0, 0, dp(12), 0);
        row.addView(labelsCol, labelsLp);

        Switch hapticSwitch = new Switch(this);
        hapticSwitch.setChecked(KeyboardPrefs.isHapticEnabled(this));
        hapticSwitch.setMinWidth(dp(48));
        hapticSwitch.setMinHeight(dp(48));
        hapticSwitch.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{colorTeal, Color.parseColor("#FF94A3B8")}
        ));
        hapticSwitch.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.parseColor("#552DD4BF"), Color.parseColor("#FF334155")}
        ));
        hapticSwitch.setContentDescription(getString(R.string.setting_haptic_title));
        hapticSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                KeyboardPrefs.setHapticEnabled(this, isChecked)
        );
        row.addView(hapticSwitch);

        row.setOnClickListener(v -> hapticSwitch.toggle());
        card.addView(row);

        // Divider before Show number row toggle
        View numberRowDivider = new View(this);
        numberRowDivider.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams numDivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        );
        numDivLp.setMargins(0, dp(12), 0, dp(12));
        card.addView(numberRowDivider, numDivLp);

        // Show number row toggle (default ON)
        LinearLayout numRowToggle = new LinearLayout(this);
        numRowToggle.setOrientation(LinearLayout.HORIZONTAL);
        numRowToggle.setGravity(Gravity.CENTER_VERTICAL);
        numRowToggle.setMinimumHeight(dp(48));

        LinearLayout numLabelsCol = new LinearLayout(this);
        numLabelsCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvNumTitle = new TextView(this);
        tvNumTitle.setText(R.string.setting_number_row_title);
        tvNumTitle.setTextColor(colorTextPrimary);
        tvNumTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvNumTitle.setTypeface(Typeface.DEFAULT_BOLD);
        numLabelsCol.addView(tvNumTitle);

        TextView tvNumDesc = new TextView(this);
        tvNumDesc.setText(R.string.setting_number_row_desc);
        tvNumDesc.setTextColor(colorTextSecondary);
        tvNumDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvNumDesc.setPadding(0, dp(2), 0, 0);
        numLabelsCol.addView(tvNumDesc);

        LinearLayout.LayoutParams numLabelsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        numLabelsLp.setMargins(0, 0, dp(12), 0);
        numRowToggle.addView(numLabelsCol, numLabelsLp);

        Switch numberRowSwitch = new Switch(this);
        numberRowSwitch.setTag("toggle_number_row_switch");
        numberRowSwitch.setChecked(KeyboardPrefs.isShowNumberRow(this));
        numberRowSwitch.setMinWidth(dp(48));
        numberRowSwitch.setMinHeight(dp(48));
        numberRowSwitch.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{colorTeal, Color.parseColor("#FF94A3B8")}
        ));
        numberRowSwitch.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.parseColor("#552DD4BF"), Color.parseColor("#FF334155")}
        ));
        numberRowSwitch.setContentDescription(getString(R.string.setting_number_row_title));
        numberRowSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                KeyboardPrefs.setShowNumberRow(this, isChecked)
        );
        numRowToggle.addView(numberRowSwitch);

        numRowToggle.setOnClickListener(v -> numberRowSwitch.toggle());
        card.addView(numRowToggle);

        // Divider before One-Hand Mode toggle
        View oneHandDivider = new View(this);
        oneHandDivider.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams ohDivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        );
        ohDivLp.setMargins(0, dp(12), 0, dp(12));
        card.addView(oneHandDivider, ohDivLp);

        // One-Hand Mode toggle ("এক হাতে টাইপ")
        LinearLayout oneHandToggleRow = new LinearLayout(this);
        oneHandToggleRow.setOrientation(LinearLayout.HORIZONTAL);
        oneHandToggleRow.setGravity(Gravity.CENTER_VERTICAL);
        oneHandToggleRow.setMinimumHeight(dp(48));

        LinearLayout ohLabelsCol = new LinearLayout(this);
        ohLabelsCol.setOrientation(LinearLayout.VERTICAL);

        TextView tvOhTitle = new TextView(this);
        tvOhTitle.setText(R.string.setting_one_hand_title);
        tvOhTitle.setTextColor(colorTextPrimary);
        tvOhTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvOhTitle.setTypeface(Typeface.DEFAULT_BOLD);
        ohLabelsCol.addView(tvOhTitle);

        TextView tvOhDesc = new TextView(this);
        tvOhDesc.setText(R.string.setting_one_hand_desc);
        tvOhDesc.setTextColor(colorTextSecondary);
        tvOhDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvOhDesc.setPadding(0, dp(2), 0, 0);
        ohLabelsCol.addView(tvOhDesc);

        LinearLayout.LayoutParams ohLabelsLp = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        );
        ohLabelsLp.setMargins(0, 0, dp(12), 0);
        oneHandToggleRow.addView(ohLabelsCol, ohLabelsLp);

        oneHandSwitch = new Switch(this);
        oneHandSwitch.setTag("toggle_one_hand_switch");
        oneHandSwitch.setChecked(KeyboardPrefs.isOneHandEnabled(this));
        oneHandSwitch.setMinWidth(dp(48));
        oneHandSwitch.setMinHeight(dp(48));
        oneHandSwitch.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{colorTeal, Color.parseColor("#FF94A3B8")}
        ));
        oneHandSwitch.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.parseColor("#552DD4BF"), Color.parseColor("#FF334155")}
        ));
        oneHandSwitch.setContentDescription(getString(R.string.setting_one_hand_title));
        oneHandSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                KeyboardPrefs.setOneHandEnabled(this, isChecked)
        );
        oneHandToggleRow.addView(oneHandSwitch);

        oneHandToggleRow.setOnClickListener(v -> oneHandSwitch.toggle());
        card.addView(oneHandToggleRow);

        // Divider before size customization sliders
        View divider = new View(this);
        divider.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        );
        divLp.setMargins(0, dp(14), 0, dp(12));
        card.addView(divider, divLp);

        // 1. Keyboard Height slider
        final TextView tvHeightVal = new TextView(this);
        final SeekBar sbHeight = createSizeSlider(
                card,
                getString(R.string.setting_height_title),
                tvHeightVal,
                KeyboardPrefs.MIN_HEIGHT_PERCENT,
                KeyboardPrefs.MAX_HEIGHT_PERCENT,
                KeyboardPrefs.getHeightPercent(this),
                "%",
                value -> KeyboardPrefs.setHeightPercent(this, value)
        );

        // 2. Key Size slider
        final TextView tvKeySizeVal = new TextView(this);
        final SeekBar sbKeySize = createSizeSlider(
                card,
                getString(R.string.setting_key_size_title),
                tvKeySizeVal,
                KeyboardPrefs.MIN_KEY_SIZE_PERCENT,
                KeyboardPrefs.MAX_KEY_SIZE_PERCENT,
                KeyboardPrefs.getKeySizePercent(this),
                "%",
                value -> KeyboardPrefs.setKeySizePercent(this, value)
        );

        // 3. Bottom Padding slider
        final TextView tvPaddingVal = new TextView(this);
        final SeekBar sbPadding = createSizeSlider(
                card,
                getString(R.string.setting_bottom_padding_title),
                tvPaddingVal,
                KeyboardPrefs.MIN_BOTTOM_PADDING_DP,
                KeyboardPrefs.MAX_BOTTOM_PADDING_DP,
                KeyboardPrefs.getBottomPaddingDp(this),
                "dp",
                value -> KeyboardPrefs.setBottomPaddingDp(this, value)
        );

        // Reset button to restore default size settings
        TextView btnReset = new TextView(this);
        btnReset.setText(R.string.btn_reset_size);
        btnReset.setTextColor(colorTeal);
        btnReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnReset.setTypeface(Typeface.DEFAULT_BOLD);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setMinHeight(dp(40));
        btnReset.setPadding(dp(14), dp(8), dp(14), dp(8));
        btnReset.setBackground(createButtonRippleDrawable(
                Color.parseColor("#1A2DD4BF"), colorTeal, dp(10)
        ));
        LinearLayout.LayoutParams resetLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        resetLp.gravity = Gravity.END;
        resetLp.setMargins(0, dp(6), 0, 0);
        btnReset.setOnClickListener(v -> {
            KeyboardPrefs.resetSizeDefaults(this);
            sbHeight.setProgress(KeyboardPrefs.DEFAULT_HEIGHT_PERCENT - KeyboardPrefs.MIN_HEIGHT_PERCENT);
            sbKeySize.setProgress(KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT - KeyboardPrefs.MIN_KEY_SIZE_PERCENT);
            sbPadding.setProgress(KeyboardPrefs.DEFAULT_BOTTOM_PADDING_DP - KeyboardPrefs.MIN_BOTTOM_PADDING_DP);
            tvHeightVal.setText(KeyboardPrefs.DEFAULT_HEIGHT_PERCENT + "%");
            tvKeySizeVal.setText(KeyboardPrefs.DEFAULT_KEY_SIZE_PERCENT + "%");
            tvPaddingVal.setText(KeyboardPrefs.DEFAULT_BOTTOM_PADDING_DP + "dp");
        });
        card.addView(btnReset, resetLp);

        // Divider before What's New button
        View whatsNewDivider = new View(this);
        whatsNewDivider.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams wnDivLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        );
        wnDivLp.setMargins(0, dp(14), 0, dp(12));
        card.addView(whatsNewDivider, wnDivLp);

        Button btnWhatsNew = createSecondaryButton(getString(R.string.btn_whats_new));
        btnWhatsNew.setOnClickListener(v -> showWhatsNewDialog(false));
        card.addView(btnWhatsNew);

        return card;
    }

    private void refreshActiveThemeSummary() {
        KeyboardTheme active = KeyboardPrefs.getActiveTheme(this);
        boolean hasPhoto = KeyboardBackgroundHelper.hasSavedPhoto(this);
        String summaryText = hasPhoto
                ? getString(R.string.theme_custom_photo_label)
                : active.displayName;
        if (tvActiveThemeName != null) {
            tvActiveThemeName.setText(summaryText);
        }
        if (viewActiveThemeSwatch != null) {
            GradientDrawable swatch = new GradientDrawable();
            swatch.setShape(GradientDrawable.OVAL);
            swatch.setColor(hasPhoto ? colorTeal : active.accentColor);
            swatch.setStroke(dp(2), hasPhoto ? colorCardBorder : active.bgColor);
            viewActiveThemeSwatch.setBackground(swatch);
        }
    }

    private View buildPersonalDictionaryCard() {
        LinearLayout card = createCard();

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.my_words_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        headerRow.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        tvMyWordsCountBadge = new TextView(this);
        tvMyWordsCountBadge.setTextColor(colorTeal);
        tvMyWordsCountBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvMyWordsCountBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvMyWordsCountBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvMyWordsCountBadge.setBackground(createRoundedBackground(
                Color.parseColor("#1A2DD4BF"), colorTeal, dp(12)
        ));
        headerRow.addView(tvMyWordsCountBadge);
        card.addView(headerRow);

        TextView desc = new TextView(this);
        desc.setText(R.string.my_words_desc);
        desc.setTextColor(colorTextSecondary);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        desc.setPadding(0, dp(6), 0, dp(10));
        card.addView(desc);

        myWordsListContainer = new LinearLayout(this);
        myWordsListContainer.setOrientation(LinearLayout.VERTICAL);
        card.addView(myWordsListContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        btnClearMyWords = createSecondaryButton(getString(R.string.my_words_clear_all));
        btnClearMyWords.setTag("my_words_clear_all_button");
        btnClearMyWords.setOnClickListener(v -> confirmClearAllLearnedWords());
        LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        clearLp.setMargins(0, dp(12), 0, 0);
        card.addView(btnClearMyWords, clearLp);

        refreshPersonalDictionaryList();
        return card;
    }

    private void refreshPersonalDictionaryList() {
        if (myWordsListContainer == null) {
            return;
        }
        myWordsListContainer.removeAllViews();
        List<KeyboardPrefs.LearnedWord> learned = KeyboardPrefs.getLearnedWords(this);

        if (tvMyWordsCountBadge != null) {
            tvMyWordsCountBadge.setText(String.valueOf(learned.size()));
        }
        if (btnClearMyWords != null) {
            btnClearMyWords.setVisibility(learned.isEmpty() ? View.GONE : View.VISIBLE);
        }

        if (learned.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(R.string.my_words_empty);
            tvEmpty.setTextColor(colorTextSecondary);
            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvEmpty.setPadding(dp(12), dp(12), dp(12), dp(12));
            tvEmpty.setBackground(createRoundedBackground(
                    Color.parseColor("#FF0E1624"), colorCardBorder, dp(10)
            ));
            myWordsListContainer.addView(tvEmpty);
            return;
        }

        for (int i = 0; i < learned.size(); i++) {
            final KeyboardPrefs.LearnedWord item = learned.get(i);
            LinearLayout wordRow = new LinearLayout(this);
            wordRow.setOrientation(LinearLayout.HORIZONTAL);
            wordRow.setGravity(Gravity.CENTER_VERTICAL);
            wordRow.setMinimumHeight(dp(48));
            wordRow.setPadding(dp(12), dp(8), dp(12), dp(8));
            wordRow.setBackground(createButtonRippleDrawable(
                    Color.parseColor("#FF0E1624"), colorCardBorder, dp(10)
            ));
            wordRow.setOnClickListener(v -> confirmDeleteLearnedWord(item.word));

            TextView tvWord = new TextView(this);
            tvWord.setText(item.word);
            tvWord.setTextColor(colorTextPrimary);
            tvWord.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            tvWord.setTypeface(Typeface.DEFAULT_BOLD);
            wordRow.addView(tvWord, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
            ));

            TextView tvCount = new TextView(this);
            tvCount.setText(getString(R.string.my_words_count_format, item.count));
            tvCount.setTextColor(colorTeal);
            tvCount.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvCount.setTypeface(Typeface.DEFAULT_BOLD);
            tvCount.setPadding(dp(8), dp(2), dp(10), dp(2));
            wordRow.addView(tvCount);

            TextView tvDel = new TextView(this);
            tvDel.setText("✕");
            tvDel.setTextColor(colorAmber);
            tvDel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            tvDel.setTypeface(Typeface.DEFAULT_BOLD);
            tvDel.setContentDescription(getString(R.string.clipboard_delete));
            wordRow.addView(tvDel);

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, 0, 0, i < learned.size() - 1 ? dp(6) : 0);
            myWordsListContainer.addView(wordRow, rowLp);
        }
    }

    private void confirmDeleteLearnedWord(String word) {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.my_words_delete_title)
                .setMessage(getString(R.string.my_words_delete_msg, word))
                .setPositiveButton(R.string.clipboard_delete, (dialog, which) -> {
                    KeyboardPrefs.deleteLearnedWord(this, word);
                    refreshPersonalDictionaryList();
                    Toast.makeText(this, R.string.my_words_deleted_toast, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.clipboard_cancel, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private void confirmClearAllLearnedWords() {
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.my_words_clear_confirm_title)
                .setMessage(R.string.my_words_clear_confirm_msg)
                .setPositiveButton(R.string.my_words_clear_all, (dialog, which) -> {
                    KeyboardPrefs.clearPersonalDictionary(this);
                    refreshPersonalDictionaryList();
                    Toast.makeText(this, R.string.my_words_cleared_toast, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.clipboard_cancel, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private View buildUpdateBanner() {
        updateBannerView = new LinearLayout(this);
        updateBannerView.setOrientation(LinearLayout.HORIZONTAL);
        updateBannerView.setGravity(Gravity.CENTER_VERTICAL);
        updateBannerView.setPadding(dp(14), dp(10), dp(14), dp(10));
        updateBannerView.setBackground(createButtonRippleDrawable(
                Color.parseColor("#242DD4BF"), colorTeal, dp(12)
        ));
        updateBannerView.setVisibility(View.GONE);
        LinearLayout.LayoutParams bannerLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bannerLp.setMargins(0, 0, 0, dp(12));
        updateBannerView.setLayoutParams(bannerLp);

        tvUpdateBannerText = new TextView(this);
        tvUpdateBannerText.setText(R.string.update_banner_available);
        tvUpdateBannerText.setTextColor(colorTeal);
        tvUpdateBannerText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvUpdateBannerText.setTypeface(Typeface.DEFAULT_BOLD);
        updateBannerView.addView(tvUpdateBannerText, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView tvTapDownload = new TextView(this);
        tvTapDownload.setText(R.string.update_btn_download);
        tvTapDownload.setTextColor(colorTextPrimary);
        tvTapDownload.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvTapDownload.setTypeface(Typeface.DEFAULT_BOLD);
        tvTapDownload.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvTapDownload.setBackground(createRoundedBackground(
                Color.parseColor("#FF0F766E"), colorTeal, dp(8)
        ));
        updateBannerView.addView(tvTapDownload);

        updateBannerView.setOnClickListener(v -> {
            if (latestAvailableUpdate != null && latestAvailableUpdate.isNewer) {
                showUpdateAvailableDialog(latestAvailableUpdate);
            }
        });

        return updateBannerView;
    }

    private View buildUpdateCard() {
        LinearLayout card = createCard();

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.update_section_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        headerRow.addView(title, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        TextView tvVersionBadge = new TextView(this);
        tvVersionBadge.setText(getString(R.string.version_label_format, BuildConfig.VERSION_NAME));
        tvVersionBadge.setTextColor(colorTeal);
        tvVersionBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvVersionBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvVersionBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvVersionBadge.setBackground(createRoundedBackground(
                Color.parseColor("#1A2DD4BF"), colorTeal, dp(12)
        ));
        headerRow.addView(tvVersionBadge);
        card.addView(headerRow);

        tvVersionComparison = new TextView(this);
        tvVersionComparison.setText(getString(R.string.version_current_only_format, BuildConfig.VERSION_NAME));
        tvVersionComparison.setTextColor(colorTextSecondary);
        tvVersionComparison.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvVersionComparison.setPadding(0, dp(8), 0, dp(2));
        card.addView(tvVersionComparison);

        tvUpdateStatus = new TextView(this);
        tvUpdateStatus.setTextColor(colorTextSecondary);
        tvUpdateStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvUpdateStatus.setPadding(0, dp(6), 0, dp(4));
        tvUpdateStatus.setVisibility(View.GONE);
        card.addView(tvUpdateStatus);

        tvUpdateErrorDetail = new TextView(this);
        tvUpdateErrorDetail.setTextColor(Color.parseColor("#FF94A3B8"));
        tvUpdateErrorDetail.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvUpdateErrorDetail.setTypeface(Typeface.MONOSPACE);
        tvUpdateErrorDetail.setTextIsSelectable(true);
        tvUpdateErrorDetail.setPadding(0, dp(2), 0, dp(6));
        tvUpdateErrorDetail.setVisibility(View.GONE);
        card.addView(tvUpdateErrorDetail);

        btnCheckUpdate = createPrimaryButton(getString(R.string.btn_check_update));
        btnCheckUpdate.setOnClickListener(v -> performUpdateCheck(false));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btnLp.setMargins(0, dp(12), 0, 0);
        card.addView(btnCheckUpdate, btnLp);

        // Always visible direct APK download button (works even offline/on API error)
        btnDownloadApk = createSecondaryButton(getString(R.string.btn_download_latest_apk));
        btnDownloadApk.setOnClickListener(v -> openDirectApkDownload());
        LinearLayout.LayoutParams dlBtnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        dlBtnLp.setMargins(0, dp(10), 0, 0);
        card.addView(btnDownloadApk, dlBtnLp);

        return card;
    }

    private void openDirectApkDownload() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(UpdateChecker.DIRECT_APK_DOWNLOAD_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception ignored) {
        }
    }

    private void maybeShowWhatsNewOnFirstOpen() {
        int lastSeen = KeyboardPrefs.getLastSeenVersionCode(this);
        if (lastSeen < BuildConfig.VERSION_CODE) {
            showWhatsNewDialog(true);
        }
    }

    private void showWhatsNewDialog(boolean markSeen) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.whats_new_title)
                .setMessage(getString(R.string.whats_new_features))
                .setCancelable(true)
                .setPositiveButton(R.string.whats_new_ok, (dialog, which) -> {
                    if (markSeen) {
                        KeyboardPrefs.setLastSeenVersionCode(this, BuildConfig.VERSION_CODE);
                    }
                    dialog.dismiss();
                })
                .setOnCancelListener(dialog -> {
                    if (markSeen) {
                        KeyboardPrefs.setLastSeenVersionCode(this, BuildConfig.VERSION_CODE);
                    }
                })
                .show();
    }

    private void performUpdateCheck(boolean silent) {
        if (!silent) {
            if (btnCheckUpdate != null) {
                btnCheckUpdate.setEnabled(false);
                btnCheckUpdate.setText(R.string.update_checking);
            }
            if (tvUpdateStatus != null) {
                tvUpdateStatus.setText(R.string.update_checking);
                tvUpdateStatus.setTextColor(colorTextSecondary);
                tvUpdateStatus.setVisibility(View.VISIBLE);
            }
            if (tvUpdateErrorDetail != null) {
                tvUpdateErrorDetail.setText("");
                tvUpdateErrorDetail.setVisibility(View.GONE);
            }
        }

        UpdateChecker.checkLatestRelease(BuildConfig.VERSION_NAME, new UpdateChecker.Callback() {
            @Override
            public void onResult(UpdateChecker.ReleaseInfo info) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (!silent && btnCheckUpdate != null) {
                    btnCheckUpdate.setEnabled(true);
                    btnCheckUpdate.setText(R.string.btn_check_update);
                }
                if (tvUpdateErrorDetail != null && !silent) {
                    tvUpdateErrorDetail.setText("");
                    tvUpdateErrorDetail.setVisibility(View.GONE);
                }

                if (tvVersionComparison != null && info.versionName != null && !info.versionName.trim().isEmpty()) {
                    tvVersionComparison.setText(getString(
                            R.string.version_comparison_format,
                            BuildConfig.VERSION_NAME,
                            info.versionName.trim()
                    ));
                }

                if (info.isNewer) {
                    latestAvailableUpdate = info;
                    if (updateBannerView != null) {
                        tvUpdateBannerText.setText(getString(R.string.update_banner_available)
                                + " (v" + info.versionName + ")");
                        updateBannerView.setVisibility(View.VISIBLE);
                    }
                    if (tvUpdateStatus != null) {
                        tvUpdateStatus.setText(R.string.update_dialog_title);
                        tvUpdateStatus.setTextColor(colorTeal);
                        tvUpdateStatus.setVisibility(View.VISIBLE);
                    }
                    if (btnDownloadApk != null) {
                        btnDownloadApk.setText(R.string.btn_download_new_version);
                        btnDownloadApk.setVisibility(View.VISIBLE);
                    }
                    if (!silent) {
                        showUpdateAvailableDialog(info);
                    }
                } else {
                    if (updateBannerView != null) {
                        updateBannerView.setVisibility(View.GONE);
                    }
                    if (btnDownloadApk != null) {
                        btnDownloadApk.setText(R.string.btn_download_latest_apk);
                        btnDownloadApk.setVisibility(View.VISIBLE);
                    }
                    if (!silent) {
                        if (tvUpdateStatus != null) {
                            tvUpdateStatus.setText(R.string.update_up_to_date);
                            tvUpdateStatus.setTextColor(colorEmerald);
                            tvUpdateStatus.setVisibility(View.VISIBLE);
                        }
                        Toast.makeText(MainActivity.this, R.string.update_up_to_date, Toast.LENGTH_LONG).show();
                    }
                }
            }

            @Override
            public void onError(String message) {
                android.util.Log.e("EMON_UPDATE", "Update check failed (silent=" + silent + "): " + message);
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                // Always keep the direct download button visible and functional even on error.
                if (btnDownloadApk != null) {
                    btnDownloadApk.setVisibility(View.VISIBLE);
                }
                if (!silent) {
                    if (btnCheckUpdate != null) {
                        btnCheckUpdate.setEnabled(true);
                        btnCheckUpdate.setText(R.string.btn_check_update);
                    }
                    if (tvUpdateStatus != null) {
                        tvUpdateStatus.setText(R.string.update_check_failed);
                        tvUpdateStatus.setTextColor(colorAmber);
                        tvUpdateStatus.setVisibility(View.VISIBLE);
                    }
                    if (tvUpdateErrorDetail != null) {
                        String reason = (message != null && !message.trim().isEmpty()) ? message.trim() : "Unknown error";
                        tvUpdateErrorDetail.setText("Error: " + reason);
                        tvUpdateErrorDetail.setVisibility(View.VISIBLE);
                    }
                    String toastMsg = getString(R.string.update_check_failed)
                            + (message != null && !message.trim().isEmpty() ? "\n" + message.trim() : "");
                    Toast.makeText(MainActivity.this, toastMsg, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showUpdateAvailableDialog(UpdateChecker.ReleaseInfo info) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        String msg = getString(R.string.update_dialog_message_format, info.versionName, BuildConfig.VERSION_NAME);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.update_dialog_title)
                .setMessage(msg)
                .setPositiveButton(R.string.update_btn_download, (dialog, which) -> {
                    if (UpdateChecker.isSafeHttpsUrl(info.downloadUrl)) {
                        try {
                            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl));
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(intent);
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton(R.string.update_btn_later, (dialog, which) -> dialog.dismiss())
                .show();
    }

    private interface IntConsumer {
        void accept(int value);
    }

    private SeekBar createSizeSlider(LinearLayout parent, String label, TextView valueView,
                                     int min, int max, int current, String unit,
                                     IntConsumer onChanged) {
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams labelRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        labelRowLp.setMargins(0, dp(6), 0, dp(2));

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextColor(colorTextPrimary);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvLabel.setTypeface(Typeface.DEFAULT_BOLD);
        labelRow.addView(tvLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        valueView.setText(current + unit);
        valueView.setTextColor(colorTeal);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        valueView.setTypeface(Typeface.DEFAULT_BOLD);
        labelRow.addView(valueView);

        parent.addView(labelRow, labelRowLp);

        SeekBar seekBar = new SeekBar(this);
        seekBar.setMax(max - min);
        seekBar.setProgress(Math.max(0, Math.min(max - min, current - min)));
        seekBar.setThumbTintList(ColorStateList.valueOf(colorTeal));
        seekBar.setProgressTintList(ColorStateList.valueOf(colorTeal));
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF334155")));
        seekBar.setMinHeight(dp(40));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int val = min + progress;
                valueView.setText(val + unit);
                if (fromUser) {
                    onChanged.accept(val);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        LinearLayout.LayoutParams sbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        sbLp.setMargins(0, 0, 0, dp(4));
        parent.addView(seekBar, sbLp);
        return seekBar;
    }

    private View buildPrivacyCard() {
        LinearLayout card = createCard();

        card.addView(createBadge(getString(R.string.privacy_badge)));

        TextView title = new TextView(this);
        title.setText(R.string.privacy_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(8), 0, dp(6));
        card.addView(title);

        TextView statement = new TextView(this);
        statement.setText(R.string.privacy_statement);
        statement.setTextColor(colorEmerald);
        statement.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        statement.setTypeface(Typeface.DEFAULT_BOLD);
        statement.setPadding(dp(12), dp(10), dp(12), dp(10));
        statement.setBackground(createRoundedBackground(
                Color.parseColor("#1410B981"),
                Color.parseColor("#5510B981"),
                dp(12)
        ));
        LinearLayout.LayoutParams stmtLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        stmtLp.setMargins(0, dp(2), 0, dp(10));
        card.addView(statement, stmtLp);

        TextView offlineNote = new TextView(this);
        offlineNote.setText(R.string.privacy_offline_note);
        offlineNote.setTextColor(colorTextSecondary);
        offlineNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        card.addView(offlineNote);

        return card;
    }

    private View buildInstallHelpCard() {
        LinearLayout card = createCard();

        card.addView(createBadge(getString(R.string.install_help_badge)));

        TextView title = new TextView(this);
        title.setText(R.string.install_help_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, dp(8), 0, dp(8));
        card.addView(title);

        card.addView(createHelpStepText(getString(R.string.install_help_step_1)));
        card.addView(createHelpStepText(getString(R.string.install_help_step_2)));
        card.addView(createHelpStepText(getString(R.string.install_help_step_3)));

        LinearLayout warningBox = new LinearLayout(this);
        warningBox.setOrientation(LinearLayout.VERTICAL);
        warningBox.setPadding(dp(12), dp(10), dp(12), dp(10));
        warningBox.setBackground(createRoundedBackground(
                Color.parseColor("#1AF59E0B"),
                Color.parseColor("#66F59E0B"),
                dp(12)
        ));
        LinearLayout.LayoutParams warnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        warnLp.setMargins(0, dp(10), 0, 0);

        TextView warnTitle = new TextView(this);
        warnTitle.setText(R.string.install_help_warning_title);
        warnTitle.setTextColor(colorAmber);
        warnTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        warnTitle.setTypeface(Typeface.DEFAULT_BOLD);
        warnTitle.setPadding(0, 0, 0, dp(4));
        warningBox.addView(warnTitle);

        TextView warnBody = new TextView(this);
        warnBody.setText(R.string.install_help_warning_body);
        warnBody.setTextColor(colorTextSecondary);
        warnBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        warningBox.addView(warnBody);

        card.addView(warningBox, warnLp);
        return card;
    }

    private TextView createHelpStepText(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(colorTextSecondary);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setPadding(0, dp(3), 0, dp(3));
        return tv;
    }

    private View buildFeaturesCard() {
        LinearLayout card = createCard();

        TextView title = new TextView(this);
        title.setText(R.string.features_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(10));
        card.addView(title);

        card.addView(createFeatureItem(getString(R.string.feature_1)));
        card.addView(createFeatureItem(getString(R.string.feature_2)));
        card.addView(createFeatureItem(getString(R.string.feature_3)));

        return card;
    }

    private View createFeatureItem(String text) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(0, dp(4), 0, dp(4));

        TextView bullet = new TextView(this);
        bullet.setText("• ");
        bullet.setTextColor(colorTeal);
        bullet.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        bullet.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(bullet);

        TextView body = new TextView(this);
        body.setText(text);
        body.setTextColor(colorTextSecondary);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        row.addView(body);
        return row;
    }

    private View buildDeveloperFooter() {
        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(dp(8), dp(16), dp(8), dp(12));

        View leftLine = new View(this);
        leftLine.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams leftLineLp = new LinearLayout.LayoutParams(dp(36), dp(1));
        leftLineLp.setMargins(0, 0, dp(12), 0);
        footer.addView(leftLine, leftLineLp);

        TextView tvPrefix = new TextView(this);
        tvPrefix.setText(R.string.developer_credit_prefix);
        tvPrefix.setAllCaps(true);
        tvPrefix.setTextColor(colorTextSecondary);
        tvPrefix.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvPrefix.setLetterSpacing(0.06f);
        LinearLayout.LayoutParams prefixLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        prefixLp.setMargins(0, 0, dp(6), 0);
        footer.addView(tvPrefix, prefixLp);

        TextView tvName = new TextView(this);
        tvName.setText(R.string.developer_credit_name);
        tvName.setTextColor(colorTeal);
        tvName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvName.setTypeface(Typeface.DEFAULT_BOLD);
        tvName.setLetterSpacing(0.22f);
        footer.addView(tvName);

        View rightLine = new View(this);
        rightLine.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams rightLineLp = new LinearLayout.LayoutParams(dp(36), dp(1));
        rightLineLp.setMargins(dp(12), 0, 0, 0);
        footer.addView(rightLine, rightLineLp);

        return footer;
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(18), dp(18), dp(18));
        card.setBackground(createRoundedBackground(colorCard, colorCardBorder, dp(16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(lp);
        return card;
    }

    private TextView createBadge(String text) {
        TextView badge = new TextView(this);
        badge.setText(text);
        badge.setTextColor(colorTeal);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setPadding(dp(10), dp(4), dp(10), dp(4));
        badge.setBackground(createRoundedBackground(Color.parseColor("#1A2DD4BF"), colorTeal, dp(12)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        badge.setLayoutParams(lp);
        return badge;
    }

    private View createStatusDot() {
        View dot = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(10), dp(10));
        lp.setMargins(0, 0, dp(10), 0);
        dot.setLayoutParams(lp);
        return dot;
    }

    private Button createPrimaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.parseColor("#FF0B111A"));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(50));
        button.setMinimumHeight(dp(50));
        button.setBackground(createButtonRippleDrawable(colorTeal, Color.TRANSPARENT, dp(12)));
        button.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return button;
    }

    private Button createSecondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(colorTextPrimary);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(50));
        button.setMinimumHeight(dp(50));
        button.setBackground(createButtonRippleDrawable(Color.parseColor("#FF1F2937"), colorTeal, dp(12)));
        button.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return button;
    }

    private Drawable createRoundedBackground(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radiusPx);
        drawable.setColor(fillColor);
        drawable.setStroke(dp(1), strokeColor);
        return drawable;
    }

    private Drawable createButtonRippleDrawable(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT) {
            bg.setStroke(dp(1), strokeColor);
        }
        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), bg, bg);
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

    private void refreshKeyboardStatus() {
        boolean enabled = isKeyboardEnabled();
        boolean selected = isKeyboardSelected();

        if (tvEnableStatus != null && dotEnableStatus != null) {
            tvEnableStatus.setText(enabled ? R.string.status_enabled : R.string.status_not_enabled);
            tvEnableStatus.setTextColor(enabled ? colorEmerald : colorAmber);
            dotEnableStatus.setBackground(createCircleDrawable(enabled ? colorEmerald : colorAmber));
        }

        if (tvActiveStatus != null && dotActiveStatus != null) {
            tvActiveStatus.setText(selected ? R.string.status_selected : R.string.status_not_selected);
            tvActiveStatus.setTextColor(selected ? colorEmerald : colorTextSecondary);
            dotActiveStatus.setBackground(createCircleDrawable(selected ? colorEmerald : colorTextSecondary));
        }
    }

    private Drawable createCircleDrawable(int color) {
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(color);
        return circle;
    }

    private boolean isKeyboardEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) {
            return false;
        }
        List<InputMethodInfo> enabledList = imm.getEnabledInputMethodList();
        String ourPackage = getPackageName();
        for (InputMethodInfo info : enabledList) {
            if (ourPackage.equals(info.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    private boolean isKeyboardSelected() {
        String defaultIme = Settings.Secure.getString(
                getContentResolver(),
                Settings.Secure.DEFAULT_INPUT_METHOD
        );
        if (defaultIme == null) {
            return false;
        }
        String ourId = new ComponentName(this, MyKeyboardService.class).flattenToShortString();
        String ourFullId = new ComponentName(this, MyKeyboardService.class).flattenToString();
        return defaultIme.equals(ourId) || defaultIme.equals(ourFullId)
                || defaultIme.startsWith(getPackageName() + "/");
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
