package com.emon.keyboard;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * First-time 3-step onboarding setup screen for EMON KEYBOARD.
 * Step 1: Enable EMON KEYBOARD in system input method settings (with "পরে করবো" skip link)
 * Step 2: Select EMON KEYBOARD as default keyboard via InputMethodManager picker
 * Step 3: Test typing box ("এখানে টাইপ করুন...") + "শেষ করুন ✓" button
 */
public class SetupActivity extends Activity {

    public static final int STEP_ENABLE = 1;
    public static final int STEP_SELECT_DEFAULT = 2;
    public static final int STEP_TEST = 3;

    public static final String EXTRA_SKIPPED_SETUP = "extra_skipped_setup";

    private static final long PICKER_SETTLE_DELAY_MS = 180L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable checkStep2Runnable = this::checkAndHandleStep2Return;

    private SettingsUiHelper.Palette palette;
    private int currentStep = STEP_ENABLE;
    private boolean launchedSettingsFromStep1 = false;
    private boolean waitingForPickerSelection = false;
    private boolean showHint = false;

    private View[] progressDots = new View[3];
    private TextView tvStepCounter;
    private LinearLayout stepCard;
    private TextView tvStepIcon;
    private TextView tvStepTitle;
    private TextView tvStepDesc;
    private TextView tvHint;
    private EditText etTestInput;
    private Button btnPrimary;
    private TextView btnSkip;

    public static int computeInitialStep(boolean enabled, boolean selected) {
        if (!enabled) {
            return STEP_ENABLE;
        }
        if (!selected) {
            return STEP_SELECT_DEFAULT;
        }
        return STEP_TEST;
    }

    public static boolean isImeEnabled(Context context) {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) {
            return false;
        }
        String myPkg = context.getPackageName();
        List<InputMethodInfo> list = imm.getEnabledInputMethodList();
        if (list == null) {
            return false;
        }
        for (InputMethodInfo info : list) {
            if (myPkg.equals(info.getPackageName())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isImeSelected(Context context) {
        try {
            String defaultIme = Settings.Secure.getString(
                    context.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            String expected = new ComponentName(context, MyKeyboardService.class).flattenToShortString();
            return expected.equals(defaultIme)
                    || (defaultIme != null && defaultIme.startsWith(context.getPackageName() + "/"));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        palette = SettingsUiHelper.setupEdgeToEdge(this);

        // Determine starting step from current system IME state
        currentStep = computeInitialStep(isImeEnabled(this), isImeSelected(this));
        showHint = false;

        setContentView(buildSetupView());
        renderStep(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean enabled = isImeEnabled(this);
        boolean selected = isImeSelected(this);

        if (currentStep == STEP_ENABLE) {
            if (enabled) {
                launchedSettingsFromStep1 = false;
                showHint = false;
                currentStep = selected ? STEP_TEST : STEP_SELECT_DEFAULT;
                renderStep(true);
            } else if (launchedSettingsFromStep1) {
                launchedSettingsFromStep1 = false;
                showHint = true;
                renderStep(false);
            }
        } else if (currentStep == STEP_SELECT_DEFAULT) {
            if (!enabled) {
                waitingForPickerSelection = false;
                showHint = false;
                currentStep = STEP_ENABLE;
                renderStep(false);
            } else if (selected) {
                waitingForPickerSelection = false;
                showHint = false;
                currentStep = STEP_TEST;
                renderStep(true);
            } else if (waitingForPickerSelection) {
                waitingForPickerSelection = false;
                showHint = true;
                renderStep(false);
            }
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // InputMethodPicker is a system dialog that does not always trigger onPause/onResume.
        if (hasFocus && waitingForPickerSelection && currentStep == STEP_SELECT_DEFAULT) {
            handler.removeCallbacks(checkStep2Runnable);
            handler.postDelayed(checkStep2Runnable, PICKER_SETTLE_DELAY_MS);
        }
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(checkStep2Runnable);
        super.onDestroy();
    }

    private void checkAndHandleStep2Return() {
        if (!waitingForPickerSelection || currentStep != STEP_SELECT_DEFAULT) {
            return;
        }
        waitingForPickerSelection = false;
        if (!isImeEnabled(this)) {
            showHint = false;
            currentStep = STEP_ENABLE;
            renderStep(false);
        } else if (isImeSelected(this)) {
            showHint = false;
            currentStep = STEP_TEST;
            renderStep(true);
        } else {
            showHint = true;
            renderStep(false);
        }
    }

    public int getCurrentStep() {
        return currentStep;
    }

    public void evaluateStepState() {
        boolean enabled = isImeEnabled(this);
        boolean selected = isImeSelected(this);
        int next = computeInitialStep(enabled, selected);
        if (next != currentStep) {
            currentStep = next;
            showHint = false;
            renderStep(false);
        }
    }

    private View buildSetupView() {
        FrameLayout root = new FrameLayout(this);
        root.setTag("setup_root");
        root.setBackgroundColor(palette.bg);

        // Subtle dark teal glow at top matching home page aesthetic
        View topGlow = new View(this);
        topGlow.setBackground(new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                        palette.isLight ? Color.parseColor("#240D9488") : Color.parseColor("#3814B8A6"),
                        palette.isLight ? Color.parseColor("#0A0D9488") : Color.parseColor("#1210141B"),
                        Color.TRANSPARENT
                }));
        root.addView(topGlow, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(300), Gravity.TOP));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        FrameLayout centerWrap = new FrameLayout(this);
        scroll.addView(centerWrap, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int maxW = dp(520);
        int screenW = getResources().getDisplayMetrics().widthPixels;

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(22), dp(36), dp(22), dp(28));

        // Logo ring + app title
        FrameLayout logoFrame = new FrameLayout(this);
        GradientDrawable ring = new GradientDrawable();
        ring.setShape(GradientDrawable.OVAL);
        ring.setColor(KeyboardTheme.applyOpacity(palette.teal, 18));
        ring.setStroke(dp(2), KeyboardTheme.applyOpacity(palette.tealBright, 48));
        logoFrame.setBackground(ring);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher_round);
        logo.setContentDescription(getString(R.string.app_name));
        logoFrame.addView(logo, new FrameLayout.LayoutParams(dp(64), dp(64), Gravity.CENTER));
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(dp(82), dp(82));
        logoLp.setMargins(0, dp(8), 0, dp(14));
        col.addView(logoFrame, logoLp);

        TextView tvBrand = new TextView(this);
        tvBrand.setTag("setup_brand_title");
        tvBrand.setText(R.string.app_name);
        tvBrand.setTextColor(palette.textPrimary);
        tvBrand.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
        tvBrand.setTypeface(Typeface.DEFAULT_BOLD);
        tvBrand.setLetterSpacing(0.05f);
        tvBrand.setGravity(Gravity.CENTER);
        col.addView(tvBrand);

        TextView tvSub = new TextView(this);
        tvSub.setText(R.string.setup_subtitle);
        tvSub.setTextColor(palette.tealBright);
        tvSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvSub.setGravity(Gravity.CENTER);
        tvSub.setPadding(0, dp(4), 0, dp(22));
        col.addView(tvSub);

        // Progress dots (Step 1 / 2 / 3)
        LinearLayout dotsRow = new LinearLayout(this);
        dotsRow.setTag("setup_progress_dots");
        dotsRow.setOrientation(HORIZONTAL_SAFE);
        dotsRow.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            View dot = new View(this);
            dot.setTag("setup_dot_" + (i + 1));
            LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(dp(10), dp(8));
            dLp.setMargins(dp(4), 0, dp(4), 0);
            dotsRow.addView(dot, dLp);
            progressDots[i] = dot;
        }
        col.addView(dotsRow);

        tvStepCounter = new TextView(this);
        tvStepCounter.setTag("setup_step_counter");
        tvStepCounter.setTextColor(palette.textSecondary);
        tvStepCounter.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvStepCounter.setTypeface(Typeface.DEFAULT_BOLD);
        tvStepCounter.setGravity(Gravity.CENTER);
        tvStepCounter.setPadding(0, dp(8), 0, dp(22));
        col.addView(tvStepCounter);

        // Main floating step card
        stepCard = new LinearLayout(this);
        stepCard.setTag("setup_step_card");
        stepCard.setOrientation(LinearLayout.VERTICAL);
        stepCard.setGravity(Gravity.CENTER_HORIZONTAL);
        stepCard.setPadding(dp(22), dp(26), dp(22), dp(24));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setShape(GradientDrawable.RECTANGLE);
        cardBg.setCornerRadius(dp(20));
        cardBg.setColor(palette.card);
        cardBg.setStroke(dp(1), KeyboardTheme.applyOpacity(palette.teal, palette.isLight ? 26 : 36));
        stepCard.setBackground(cardBg);
        stepCard.setElevation(dp(8));

        tvStepIcon = new TextView(this);
        tvStepIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
        tvStepIcon.setGravity(Gravity.CENTER);
        GradientDrawable iconBg = new GradientDrawable();
        iconBg.setShape(GradientDrawable.OVAL);
        iconBg.setColor(KeyboardTheme.applyOpacity(palette.teal, 20));
        tvStepIcon.setBackground(iconBg);
        LinearLayout.LayoutParams iconLp = new LinearLayout.LayoutParams(dp(64), dp(64));
        iconLp.setMargins(0, 0, 0, dp(16));
        stepCard.addView(tvStepIcon, iconLp);

        tvStepTitle = new TextView(this);
        tvStepTitle.setTag("setup_step_title");
        tvStepTitle.setTextColor(palette.textPrimary);
        tvStepTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvStepTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvStepTitle.setGravity(Gravity.CENTER);
        stepCard.addView(tvStepTitle);

        tvStepDesc = new TextView(this);
        tvStepDesc.setTag("setup_step_desc");
        tvStepDesc.setTextColor(palette.textSecondary);
        tvStepDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvStepDesc.setGravity(Gravity.CENTER);
        tvStepDesc.setLineSpacing(dp(3), 1f);
        tvStepDesc.setPadding(dp(4), dp(8), dp(4), dp(14));
        stepCard.addView(tvStepDesc);

        tvHint = new TextView(this);
        tvHint.setTag("setup_hint_text");
        tvHint.setTextColor(palette.orange);
        tvHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvHint.setTypeface(Typeface.DEFAULT_BOLD);
        tvHint.setGravity(Gravity.CENTER);
        tvHint.setPadding(dp(12), dp(8), dp(12), dp(8));
        tvHint.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.orange, 16),
                KeyboardTheme.applyOpacity(palette.orange, 40),
                dp(10)));
        tvHint.setVisibility(View.GONE);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.setMargins(0, 0, 0, dp(14));
        stepCard.addView(tvHint, hintLp);

        // Test typing input (visible only on Step 3)
        etTestInput = new EditText(this);
        etTestInput.setTag("setup_test_input");
        etTestInput.setHint(R.string.setup_test_hint);
        etTestInput.setHintTextColor(palette.textSecondary);
        etTestInput.setTextColor(palette.textPrimary);
        etTestInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        etTestInput.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        etTestInput.setMinLines(2);
        etTestInput.setGravity(Gravity.TOP | Gravity.START);
        etTestInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable etBg = new GradientDrawable();
        etBg.setShape(GradientDrawable.RECTANGLE);
        etBg.setCornerRadius(dp(14));
        etBg.setColor(palette.cardElevated);
        etBg.setStroke(dp(1), KeyboardTheme.applyOpacity(palette.tealBright, 55));
        etTestInput.setBackground(etBg);
        etTestInput.setVisibility(View.GONE);
        etTestInput.setOnClickListener(v -> showSoftKeyboardForTestBox());
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.setMargins(0, dp(2), 0, dp(16));
        stepCard.addView(etTestInput, etLp);

        // Big teal primary action button
        btnPrimary = new Button(this);
        btnPrimary.setTag("setup_primary_button");
        btnPrimary.setAllCaps(false);
        btnPrimary.setTextColor(Color.WHITE);
        btnPrimary.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        btnPrimary.setTypeface(Typeface.DEFAULT_BOLD);
        btnPrimary.setMinimumHeight(dp(54));
        btnPrimary.setPadding(dp(20), dp(12), dp(20), dp(12));
        GradientDrawable btnGrad = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{palette.teal, palette.tealBright});
        btnGrad.setCornerRadius(dp(14));
        btnPrimary.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), btnGrad, btnGrad));
        btnPrimary.setOnClickListener(v -> onPrimaryActionClicked());
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(54));
        btnLp.setMargins(0, dp(4), 0, 0);
        stepCard.addView(btnPrimary, btnLp);

        col.addView(stepCard, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Skip link on Step 1: "পরে করবো" (48dp min touch target)
        btnSkip = new TextView(this);
        btnSkip.setTag("setup_skip_button");
        btnSkip.setText(R.string.setup_skip);
        btnSkip.setTextColor(palette.textSecondary);
        btnSkip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnSkip.setTypeface(Typeface.DEFAULT_BOLD);
        btnSkip.setGravity(Gravity.CENTER);
        btnSkip.setMinHeight(dp(48));
        btnSkip.setMinWidth(dp(120));
        btnSkip.setPadding(dp(18), dp(10), dp(18), dp(10));
        btnSkip.setClickable(true);
        btnSkip.setFocusable(true);
        btnSkip.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(12), palette));
        btnSkip.setOnClickListener(v -> onSkipClicked());
        LinearLayout.LayoutParams skipLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        skipLp.setMargins(0, dp(14), 0, 0);
        col.addView(btnSkip, skipLp);

        centerWrap.addView(col, new FrameLayout.LayoutParams(
                screenW > maxW ? maxW : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL));
        root.addView(scroll, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            col.setPadding(
                    dp(22) + bars.left,
                    dp(28) + bars.top,
                    dp(22) + bars.right,
                    dp(24) + bars.bottom);
            return insets;
        });

        return root;
    }

    private static final int HORIZONTAL_SAFE = LinearLayout.HORIZONTAL;

    private void renderStep(boolean animate) {
        updateProgressDots();
        tvStepCounter.setText(getString(R.string.setup_step_counter_format, currentStep));
        tvStepCounter.setContentDescription(getString(R.string.setup_progress_cd_format, currentStep));

        if (currentStep == STEP_ENABLE) {
            tvStepIcon.setText("⌨️");
            tvStepTitle.setText(R.string.setup_step1_title);
            tvStepDesc.setText(R.string.setup_step1_desc);
            btnPrimary.setText(R.string.setup_step1_btn);
            etTestInput.setVisibility(View.GONE);
            btnSkip.setVisibility(View.VISIBLE);
            if (showHint) {
                tvHint.setText(R.string.setup_hint_not_enabled);
                tvHint.setVisibility(View.VISIBLE);
            } else {
                tvHint.setVisibility(View.GONE);
            }
        } else if (currentStep == STEP_SELECT_DEFAULT) {
            tvStepIcon.setText("🔄");
            tvStepTitle.setText(R.string.setup_step2_title);
            tvStepDesc.setText(R.string.setup_step2_desc);
            btnPrimary.setText(R.string.setup_step2_btn);
            etTestInput.setVisibility(View.GONE);
            btnSkip.setVisibility(View.GONE);
            if (showHint) {
                tvHint.setText(R.string.setup_hint_not_default);
                tvHint.setVisibility(View.VISIBLE);
            } else {
                tvHint.setVisibility(View.GONE);
            }
        } else {
            tvStepIcon.setText("🎉");
            tvStepTitle.setText(R.string.setup_step3_title);
            tvStepDesc.setText(R.string.setup_step3_desc);
            btnPrimary.setText(R.string.setup_step3_btn);
            tvHint.setVisibility(View.GONE);
            etTestInput.setVisibility(View.VISIBLE);
            btnSkip.setVisibility(View.GONE);
        }

        if (animate && stepCard != null) {
            stepCard.animate().cancel();
            stepCard.setAlpha(0.35f);
            stepCard.setTranslationY(dp(14));
            stepCard.animate().alpha(1f).translationY(0f).setDuration(220).start();
        }
    }

    private void updateProgressDots() {
        for (int i = 0; i < 3; i++) {
            int stepNumber = i + 1;
            View dot = progressDots[i];
            if (dot == null) {
                continue;
            }
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dot.getLayoutParams();
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(6));
            if (stepNumber == currentStep) {
                lp.width = dp(30);
                bg.setColor(palette.tealBright);
            } else if (stepNumber < currentStep) {
                lp.width = dp(10);
                bg.setColor(palette.teal);
            } else {
                lp.width = dp(10);
                bg.setColor(palette.isLight ? Color.parseColor("#FFCBD5E1") : Color.parseColor("#FF2E3A4D"));
            }
            dot.setLayoutParams(lp);
            dot.setBackground(bg);
        }
    }

    private void onPrimaryActionClicked() {
        if (currentStep == STEP_ENABLE) {
            launchedSettingsFromStep1 = true;
            openInputMethodSettings();
        } else if (currentStep == STEP_SELECT_DEFAULT) {
            waitingForPickerSelection = true;
            openInputMethodPicker();
        } else {
            // Step 3: Finish setup -> save setup_done = true and open Home Page
            KeyboardPrefs.setSetupDone(this, true);
            openHomePage(false);
        }
    }

    private void onSkipClicked() {
        openHomePage(true);
    }

    private void openInputMethodSettings() {
        try {
            Intent intent = new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            launchedSettingsFromStep1 = false;
            Toast.makeText(this, R.string.error_open_settings, Toast.LENGTH_LONG).show();
        }
    }

    private void openInputMethodPicker() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showInputMethodPicker();
        } else {
            waitingForPickerSelection = false;
        }
    }

    private void showSoftKeyboardForTestBox() {
        if (etTestInput == null) {
            return;
        }
        etTestInput.requestFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showSoftInput(etTestInput, InputMethodManager.SHOW_IMPLICIT);
        }
    }

    private void openHomePage(boolean skipped) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (skipped) {
            intent.putExtra(EXTRA_SKIPPED_SETUP, true);
        }
        startActivity(intent);
        finish();
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
