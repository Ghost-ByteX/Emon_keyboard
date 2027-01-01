package com.emon.keyboard;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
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

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Shared dark/light/auto UI design system helper for all EMON KEYBOARD settings pages.
 * Palette: dark bg #10141B, cards #1A212D (radius 16dp, no heavy borders), teal #14B8A6 / #2DD4BF.
 */
public final class SettingsUiHelper {

    public interface IntConsumer {
        void accept(int value);
    }

    public static final class Palette {
        public final boolean isLight;
        public final int bg;
        public final int card;
        public final int cardElevated;
        public final int divider;
        public final int teal;
        public final int tealBright;
        public final int emerald;
        public final int orange;
        public final int red;
        public final int textPrimary;
        public final int textSecondary;

        Palette(boolean isLight) {
            this.isLight = isLight;
            if (isLight) {
                bg = Color.parseColor("#FFF1F5F9");
                card = Color.parseColor("#FFFFFFFF");
                cardElevated = Color.parseColor("#FFE2E8F0");
                divider = Color.parseColor("#FFE2E8F0");
                teal = Color.parseColor("#FF0D9488");
                tealBright = Color.parseColor("#FF14B8A6");
                emerald = Color.parseColor("#FF059669");
                orange = Color.parseColor("#FFEA580C");
                red = Color.parseColor("#FFDC2626");
                textPrimary = Color.parseColor("#FF0F172A");
                textSecondary = Color.parseColor("#FF475569");
            } else {
                bg = Color.parseColor("#FF10141B");
                card = Color.parseColor("#FF1A212D");
                cardElevated = Color.parseColor("#FF222936");
                divider = Color.parseColor("#FF263042");
                teal = Color.parseColor("#FF14B8A6");
                tealBright = Color.parseColor("#FF2DD4BF");
                emerald = Color.parseColor("#FF34D399");
                orange = Color.parseColor("#FFFB923C");
                red = Color.parseColor("#FFEF4444");
                textPrimary = Color.parseColor("#FFFFFFFF");
                textSecondary = Color.parseColor("#FF94A3B8");
            }
        }
    }

    private SettingsUiHelper() {
    }

    public static Palette resolvePalette(Context context) {
        String mode = KeyboardPrefs.getAppThemeMode(context);
        boolean isLight;
        if (KeyboardPrefs.APP_THEME_LIGHT.equals(mode)) {
            isLight = true;
        } else if (KeyboardPrefs.APP_THEME_AUTO.equals(mode)) {
            int uiMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            isLight = (uiMode != Configuration.UI_MODE_NIGHT_YES);
        } else {
            isLight = false;
        }
        return new Palette(isLight);
    }

    public static Palette setupEdgeToEdge(Activity activity) {
        Palette p = resolvePalette(activity);
        WindowCompat.setDecorFitsSystemWindows(activity.getWindow(), false);
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(p.isLight);
        controller.setAppearanceLightNavigationBars(p.isLight);
        return p;
    }

    public static LinearLayout buildSubPageScaffold(Activity activity, String title, Palette p, LinearLayout outContentColumn) {
        LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(p.bg);

        LinearLayout header = new LinearLayout(activity);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackgroundColor(p.bg);
        header.setPadding(dp(activity, 8), dp(activity, 8), dp(activity, 16), dp(activity, 8));

        FrameLayout backBtn = new FrameLayout(activity);
        backBtn.setTag("page_back_button");
        backBtn.setClickable(true);
        backBtn.setFocusable(true);
        backBtn.setContentDescription(activity.getString(R.string.cd_theme_back));
        backBtn.setBackground(createRipple(Color.TRANSPARENT, Color.TRANSPARENT, dp(activity, 24), p));
        ImageView backIcon = new ImageView(activity);
        backIcon.setImageResource(R.drawable.ic_outline_back);
        backIcon.setColorFilter(p.textPrimary, PorterDuff.Mode.SRC_IN);
        backBtn.addView(backIcon, new FrameLayout.LayoutParams(dp(activity, 22), dp(activity, 22), Gravity.CENTER));
        backBtn.setOnClickListener(v -> activity.finish());
        header.addView(backBtn, new LinearLayout.LayoutParams(dp(activity, 48), dp(activity, 48)));

        TextView tvTitle = new TextView(activity);
        tvTitle.setText(title);
        tvTitle.setTextColor(p.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setPadding(dp(activity, 6), 0, 0, 0);
        header.addView(tvTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(activity);
        scroll.setFillViewport(true);
        FrameLayout center = new FrameLayout(activity);
        scroll.addView(center, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        int maxW = dp(activity, 600);
        int screenW = activity.getResources().getDisplayMetrics().widthPixels;
        FrameLayout.LayoutParams colLp = new FrameLayout.LayoutParams(
                screenW > maxW ? maxW : ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
        );
        outContentColumn.setOrientation(LinearLayout.VERTICAL);
        outContentColumn.setPadding(dp(activity, 16), dp(activity, 8), dp(activity, 16), dp(activity, 28));
        center.addView(outContentColumn, colLp);

        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(
                    dp(activity, 8) + bars.left,
                    dp(activity, 8) + bars.top,
                    dp(activity, 16) + bars.right,
                    dp(activity, 8)
            );
            outContentColumn.setPadding(
                    dp(activity, 16) + bars.left,
                    dp(activity, 8),
                    dp(activity, 16) + bars.right,
                    dp(activity, 28) + bars.bottom
            );
            return insets;
        });

        return root;
    }

    public static LinearLayout createCard(Context ctx, Palette p) {
        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(ctx, 16), dp(ctx, 16), dp(ctx, 16), dp(ctx, 16));
        card.setBackground(createRounded(p.card, Color.TRANSPARENT, dp(ctx, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, dp(ctx, 12));
        card.setLayoutParams(lp);
        return card;
    }

    public static View createDivider(Context ctx, Palette p, int marginTopDp, int marginBottomDp) {
        View v = new View(ctx);
        v.setBackgroundColor(p.divider);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(ctx, 1));
        lp.setMargins(0, dp(ctx, marginTopDp), 0, dp(ctx, marginBottomDp));
        v.setLayoutParams(lp);
        return v;
    }

    public static LinearLayout createTestTypingCard(Context ctx, Palette p, EditText[] outRef) {
        LinearLayout card = createCard(ctx, p);

        LinearLayout titleRow = new LinearLayout(ctx);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(ctx);
        title.setText(R.string.test_typing_title);
        title.setTextColor(p.textPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        EditText et = new EditText(ctx);
        et.setTag("test_typing_input");
        et.setHint(R.string.test_typing_hint);
        et.setHintTextColor(p.textSecondary);
        et.setTextColor(p.textPrimary);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        et.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setMinLines(2);
        et.setGravity(Gravity.TOP | Gravity.START);
        et.setPadding(dp(ctx, 14), dp(ctx, 12), dp(ctx, 14), dp(ctx, 12));
        et.setBackground(createRounded(p.cardElevated, Color.TRANSPARENT, dp(ctx, 12)));

        TextView clear = new TextView(ctx);
        clear.setText(R.string.btn_clear_text);
        clear.setTextColor(p.tealBright);
        clear.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        clear.setTypeface(Typeface.DEFAULT_BOLD);
        clear.setGravity(Gravity.CENTER);
        clear.setMinHeight(dp(ctx, 48));
        clear.setMinWidth(dp(ctx, 48));
        clear.setPadding(dp(ctx, 8), 0, dp(ctx, 8), 0);
        clear.setOnClickListener(v -> {
            if (et.getText() != null) {
                et.getText().clear();
                InputMethodManager imm = (InputMethodManager) ctx.getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.restartInput(et);
                }
            }
        });
        titleRow.addView(clear);
        card.addView(titleRow);

        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        etLp.setMargins(0, dp(ctx, 6), 0, 0);
        card.addView(et, etLp);

        if (outRef != null && outRef.length > 0) {
            outRef[0] = et;
        }
        return card;
    }

    public static Button createPrimaryButton(Context ctx, String label, Palette p) {
        Button btn = new Button(ctx);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextColor(Color.WHITE);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setMinimumHeight(dp(ctx, 48));
        btn.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        GradientDrawable grad = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{p.teal, p.tealBright}
        );
        grad.setCornerRadius(dp(ctx, 12));
        btn.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), grad, grad));
        return btn;
    }

    public static Button createSecondaryButton(Context ctx, String label, Palette p) {
        Button btn = new Button(ctx);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setTextColor(p.textPrimary);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setMinimumHeight(dp(ctx, 48));
        btn.setPadding(dp(ctx, 16), dp(ctx, 10), dp(ctx, 16), dp(ctx, 10));
        btn.setBackground(createRipple(p.cardElevated, Color.TRANSPARENT, dp(ctx, 12), p));
        return btn;
    }

    public static Switch createSwitchRow(Context ctx, LinearLayout parent, String title, String desc,
                                         boolean checked, String tag, Palette p,
                                         Switch.OnCheckedChangeListener listener) {
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(ctx, 50));

        LinearLayout labels = new LinearLayout(ctx);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView tvTitle = new TextView(ctx);
        tvTitle.setText(title);
        tvTitle.setTextColor(p.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        labels.addView(tvTitle);

        if (desc != null && !desc.isEmpty()) {
            TextView tvDesc = new TextView(ctx);
            tvDesc.setText(desc);
            tvDesc.setTextColor(p.textSecondary);
            tvDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            tvDesc.setPadding(0, dp(ctx, 2), 0, 0);
            labels.addView(tvDesc);
        }

        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lLp.setMargins(0, 0, dp(ctx, 12), 0);
        row.addView(labels, lLp);

        Switch sw = new Switch(ctx);
        if (tag != null) {
            sw.setTag(tag);
        }
        sw.setChecked(checked);
        sw.setMinWidth(dp(ctx, 48));
        sw.setMinHeight(dp(ctx, 48));
        sw.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{p.tealBright, Color.parseColor("#FF94A3B8")}
        ));
        sw.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{KeyboardTheme.applyOpacity(p.tealBright, 35),
                        p.isLight ? Color.parseColor("#FFCBD5E1") : Color.parseColor("#FF334155")}
        ));
        sw.setContentDescription(title);
        sw.setOnCheckedChangeListener(listener);
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        parent.addView(row);
        return sw;
    }

    public static SeekBar createSliderRow(Context ctx, LinearLayout parent, String label,
                                          TextView valueView, int min, int max, int current,
                                          String unit, Palette p, IntConsumer onChanged) {
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hLp.setMargins(0, dp(ctx, 6), 0, dp(ctx, 2));

        TextView tvLabel = new TextView(ctx);
        tvLabel.setText(label);
        tvLabel.setTextColor(p.textPrimary);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvLabel.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(tvLabel, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        valueView.setText(current + unit);
        valueView.setTextColor(p.tealBright);
        valueView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        valueView.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(valueView);
        parent.addView(header, hLp);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, current - min)));
        sb.setThumbTintList(ColorStateList.valueOf(p.tealBright));
        sb.setProgressTintList(ColorStateList.valueOf(p.teal));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(p.divider));
        sb.setMinHeight(dp(ctx, 40));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = min + progress;
                valueView.setText(val + unit);
                if (fromUser && onChanged != null) {
                    onChanged.accept(val);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        parent.addView(sb);
        return sb;
    }

    public static Drawable createRounded(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(radiusPx);
        d.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT) {
            d.setStroke(1, strokeColor);
        }
        return d;
    }

    public static Drawable createRipple(int fillColor, int strokeColor, int radiusPx, Palette p) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT) {
            bg.setStroke(1, strokeColor);
        }
        int ripple = KeyboardTheme.applyOpacity(p.tealBright, 24);
        GradientDrawable mask = new GradientDrawable();
        mask.setShape(GradientDrawable.RECTANGLE);
        mask.setCornerRadius(radiusPx);
        mask.setColor(Color.WHITE);
        return new RippleDrawable(ColorStateList.valueOf(ripple), bg, mask);
    }

    public enum NavTab {
        HOME,
        TUTORIAL,
        PROFILE
    }

    public static LinearLayout buildBottomNavBar(Activity activity, NavTab activeTab, Palette p) {
        LinearLayout barWrapper = new LinearLayout(activity);
        barWrapper.setOrientation(LinearLayout.VERTICAL);
        barWrapper.setBackgroundColor(p.card);
        barWrapper.setElevation(dp(activity, 8));
        barWrapper.setTag("bottom_nav_bar");

        View topLine = new View(activity);
        topLine.setBackgroundColor(p.divider);
        barWrapper.addView(topLine, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 1)));

        LinearLayout row = new LinearLayout(activity);
        row.setTag("bottom_nav_row");
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(activity, 72));
        row.setPadding(dp(activity, 16), dp(activity, 6), dp(activity, 16), dp(activity, 6));

        row.addView(createNavItem(activity, "home", R.drawable.ic_nav_home,
                activity.getString(R.string.nav_home), activeTab == NavTab.HOME, p, () -> {
                    if (activeTab != NavTab.HOME) {
                        android.content.Intent i = new android.content.Intent(activity, MainActivity.class);
                        i.addFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                                | android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        activity.startActivity(i);
                        activity.finish();
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        row.addView(createNavItem(activity, "tutorial", R.drawable.ic_nav_tutorial,
                activity.getString(R.string.nav_tutorial), activeTab == NavTab.TUTORIAL, p, () -> {
                    if (activeTab != NavTab.TUTORIAL) {
                        android.content.Intent i = new android.content.Intent(activity, KeyMapActivity.class);
                        activity.startActivity(i);
                        if (activeTab != NavTab.HOME) {
                            activity.finish();
                        }
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        row.addView(createNavItem(activity, "profile", R.drawable.ic_nav_profile,
                activity.getString(R.string.nav_profile), activeTab == NavTab.PROFILE, p, () -> {
                    if (activeTab != NavTab.PROFILE) {
                        android.content.Intent i = new android.content.Intent(activity, DeveloperInfoActivity.class);
                        activity.startActivity(i);
                        if (activeTab != NavTab.HOME) {
                            activity.finish();
                        }
                    }
                }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));

        barWrapper.addView(row, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 72)));
        return barWrapper;
    }

    private static View createNavItem(Context ctx, String key, int iconRes, String label,
                                      boolean active, Palette p, Runnable onClick) {
        FrameLayout slot = new FrameLayout(ctx);
        slot.setTag("nav_tab_" + key);
        slot.setClickable(true);
        slot.setFocusable(true);
        slot.setMinimumHeight(dp(ctx, 48));
        slot.setContentDescription(label);
        slot.setPadding(dp(ctx, 4), dp(ctx, 2), dp(ctx, 4), dp(ctx, 2));
        slot.setBackground(createRipple(Color.TRANSPARENT, Color.TRANSPARENT, dp(ctx, 24), p));
        slot.setOnClickListener(v -> onClick.run());

        // Single pill wraps BOTH icon (24dp) + label (12sp) cleanly together when selected
        LinearLayout pill = new LinearLayout(ctx);
        pill.setTag("nav_pill_" + key);
        pill.setOrientation(LinearLayout.VERTICAL);
        pill.setGravity(Gravity.CENTER);
        pill.setPadding(dp(ctx, 12), dp(ctx, 6), dp(ctx, 12), dp(ctx, 6));
        if (active) {
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setShape(GradientDrawable.RECTANGLE);
            pillBg.setCornerRadius(dp(ctx, 24));
            pillBg.setColor(p.teal);
            pill.setBackground(pillBg);
        } else {
            pill.setBackground(null);
        }

        ImageView ivIcon = new ImageView(ctx);
        ivIcon.setTag("nav_icon_" + key);
        ivIcon.setImageResource(iconRes);
        ivIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        ivIcon.setColorFilter(active ? Color.WHITE : p.textSecondary, PorterDuff.Mode.SRC_IN);
        pill.addView(ivIcon, new LinearLayout.LayoutParams(dp(ctx, 24), dp(ctx, 24)));

        TextView tvLabel = new TextView(ctx);
        tvLabel.setTag("nav_label_" + key);
        tvLabel.setText(label);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvLabel.setTypeface(active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        tvLabel.setTextColor(active ? Color.WHITE : p.textSecondary);
        tvLabel.setGravity(Gravity.CENTER);
        tvLabel.setSingleLine(true);
        tvLabel.setIncludeFontPadding(true);
        tvLabel.setPadding(0, dp(ctx, 2), 0, 0);
        pill.addView(tvLabel, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        slot.addView(pill, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));

        return slot;
    }

    public static LinearLayout buildSubPageScaffoldWithNav(Activity activity, String title,
                                                           Palette p, LinearLayout outContentColumn,
                                                           NavTab activeTab) {
        LinearLayout root = buildSubPageScaffold(activity, title, p, outContentColumn);
        LinearLayout navBar = buildBottomNavBar(activity, activeTab, p);
        root.addView(navBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            View header = root.getChildAt(0);
            header.setPadding(
                    dp(activity, 8) + bars.left,
                    dp(activity, 8) + bars.top,
                    dp(activity, 16) + bars.right,
                    dp(activity, 8)
            );
            outContentColumn.setPadding(
                    dp(activity, 16) + bars.left,
                    dp(activity, 8),
                    dp(activity, 16) + bars.right,
                    dp(activity, 90)
            );
            navBar.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });
        return root;
    }

    public static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}
