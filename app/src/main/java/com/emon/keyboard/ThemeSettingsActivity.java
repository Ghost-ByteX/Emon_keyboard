package com.emon.keyboard;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Theme gallery, custom Photo Picker background, and key style editor for EMON KEYBOARD.
 * Uses a sticky live preview keyboard at the top so every change is visible immediately.
 * Zero storage permissions are requested — photos are picked exclusively via Android Photo Picker.
 */
public class ThemeSettingsActivity extends Activity {

    private static final int REQ_PICK_PHOTO = 4101;
    private static final int REQ_CROP_PHOTO = 4102;

    private int colorBg;
    private int colorCard;
    private int colorCardBorder;
    private int colorTeal;
    private int colorTextPrimary;
    private int colorTextSecondary;

    private final ExecutorService photoExecutor = Executors.newSingleThreadExecutor();

    // Live preview views
    private KeyboardBackgroundContainer previewRootFrame;
    private LinearLayout previewToolbar;
    private View previewToolbarDivider;
    private LinearLayout previewSuggestionBar;
    private View previewSuggestionDivider;
    private LinearLayout previewKeysArea;

    // Theme gallery cards
    private final List<ThemeCardHolder> themeCardHolders = new ArrayList<>();

    // Photo & style controls
    private TextView tvPhotoStatus;
    private TextView tvPhotoActiveBadge;
    private Button btnPickPhoto;
    private Button btnReapplyPhoto;
    private Button btnRecropPhoto;
    private Button btnRemovePhoto;
    private SeekBar sbBlur;
    private TextView tvBlurValue;
    private SeekBar sbDarkness;
    private TextView tvDarknessValue;
    private SeekBar sbTransparency;
    private TextView tvTransparencyValue;
    private SeekBar sbCornerRadius;
    private TextView tvCornerRadiusValue;
    private Switch swKeyBorder;

    private static final class ThemeCardHolder {
        final KeyboardTheme theme;
        final LinearLayout cardView;
        final TextView badgeView;

        ThemeCardHolder(KeyboardTheme theme, LinearLayout cardView, TextView badgeView) {
            this.theme = theme;
            this.cardView = cardView;
            this.badgeView = badgeView;
        }
    }

    private interface IntConsumer {
        void accept(int value);
    }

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
        syncControlsFromPrefs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncControlsFromPrefs();
    }

    private void syncControlsFromPrefs() {
        if (sbBlur != null) {
            int blur = KeyboardPrefs.getBgBlur(this);
            sbBlur.setProgress(blur - KeyboardPrefs.MIN_BG_BLUR);
            tvBlurValue.setText(String.valueOf(blur));
        }
        if (sbDarkness != null) {
            int darkness = KeyboardPrefs.getBgDarkness(this);
            sbDarkness.setProgress(darkness - KeyboardPrefs.MIN_BG_DARKNESS);
            tvDarknessValue.setText(darkness + "%");
        }
        if (sbTransparency != null) {
            int transparency = KeyboardPrefs.getKeyTransparencyPercent(this);
            sbTransparency.setProgress(transparency - KeyboardPrefs.MIN_TRANSPARENCY_PERCENT);
            tvTransparencyValue.setText(transparency + "%");
        }
        if (sbCornerRadius != null) {
            int radius = KeyboardPrefs.getKeyCornerRadiusDp(this);
            sbCornerRadius.setProgress(radius - KeyboardPrefs.MIN_CORNER_RADIUS_DP);
            tvCornerRadiusValue.setText(radius + "dp");
        }
        if (swKeyBorder != null) {
            swKeyBorder.setChecked(KeyboardPrefs.isKeyBorderEnabled(this));
        }
        refreshThemeCardsSelection();
        refreshPhotoControls();
        refreshLivePreview();
    }

    @Override
    protected void onDestroy() {
        photoExecutor.shutdownNow();
        super.onDestroy();
    }

    private void initColors() {
        colorBg = ContextCompat.getColor(this, R.color.bg_midnight);
        colorCard = ContextCompat.getColor(this, R.color.surface_card);
        colorCardBorder = ContextCompat.getColor(this, R.color.surface_card_border);
        colorTeal = ContextCompat.getColor(this, R.color.accent_teal);
        colorTextPrimary = ContextCompat.getColor(this, R.color.text_primary);
        colorTextSecondary = ContextCompat.getColor(this, R.color.text_secondary);
    }

    private View buildContentView() {
        LinearLayout outerRoot = new LinearLayout(this);
        outerRoot.setOrientation(LinearLayout.VERTICAL);
        outerRoot.setBackgroundColor(colorBg);

        LinearLayout topHeader = buildHeaderBar();
        outerRoot.addView(topHeader, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Sticky live preview keyboard frame at the top
        LinearLayout previewSection = new LinearLayout(this);
        previewSection.setOrientation(LinearLayout.VERTICAL);
        previewSection.setPadding(dp(12), dp(8), dp(12), dp(12));
        previewSection.setBackgroundColor(colorBg);

        TextView previewLabel = new TextView(this);
        previewLabel.setText(R.string.theme_preview_label);
        previewLabel.setTextColor(colorTextSecondary);
        previewLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        previewLabel.setTypeface(Typeface.DEFAULT_BOLD);
        previewLabel.setPadding(dp(4), 0, dp(4), dp(6));
        previewSection.addView(previewLabel);

        previewSection.addView(buildLivePreviewKeyboard());
        outerRoot.addView(previewSection, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        View topDivider = new View(this);
        topDivider.setBackgroundColor(colorCardBorder);
        outerRoot.addView(topDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        ));

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        FrameLayout scrollCenter = new FrameLayout(this);
        scrollView.addView(scrollCenter, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        LinearLayout contentColumn = new LinearLayout(this);
        contentColumn.setOrientation(LinearLayout.VERTICAL);
        contentColumn.setPadding(dp(16), dp(14), dp(16), dp(28));

        int maxWidthPx = dp(600);
        int screenWidthPx = getResources().getDisplayMetrics().widthPixels;
        int columnWidth = Math.min(screenWidthPx, maxWidthPx);
        scrollCenter.addView(contentColumn, new FrameLayout.LayoutParams(
                columnWidth == screenWidthPx ? ViewGroup.LayoutParams.MATCH_PARENT : columnWidth,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
        ));

        contentColumn.addView(buildThemeGalleryCard());
        contentColumn.addView(buildCustomPhotoCard());
        contentColumn.addView(buildKeyStyleCard());

        TextView footerHint = new TextView(this);
        footerHint.setText(R.string.theme_auto_save_hint);
        footerHint.setTextColor(colorTextSecondary);
        footerHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        footerHint.setGravity(Gravity.CENTER);
        footerHint.setPadding(dp(8), dp(4), dp(8), dp(16));
        contentColumn.addView(footerHint);

        outerRoot.addView(scrollView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
        ));

        ViewCompat.setOnApplyWindowInsetsListener(outerRoot, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            topHeader.setPadding(
                    dp(8) + bars.left,
                    dp(8) + bars.top,
                    dp(16) + bars.right,
                    dp(8)
            );
            contentColumn.setPadding(
                    dp(16) + bars.left,
                    dp(14),
                    dp(16) + bars.right,
                    dp(28) + bars.bottom
            );
            return windowInsets;
        });

        return outerRoot;
    }

    private LinearLayout buildHeaderBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#FF0B111A"));
        bar.setPadding(dp(8), dp(8), dp(16), dp(8));

        TextView btnBack = new TextView(this);
        btnBack.setText("←");
        btnBack.setTextColor(colorTextPrimary);
        btnBack.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        btnBack.setTypeface(Typeface.DEFAULT_BOLD);
        btnBack.setGravity(Gravity.CENTER);
        btnBack.setMinimumWidth(dp(48));
        btnBack.setMinimumHeight(dp(48));
        btnBack.setTag("theme_back_button");
        btnBack.setContentDescription(getString(R.string.cd_theme_back));
        btnBack.setBackground(createButtonRippleDrawable(Color.TRANSPARENT, Color.TRANSPARENT, dp(24)));
        btnBack.setOnClickListener(v -> finish());
        bar.addView(btnBack, new LinearLayout.LayoutParams(dp(48), dp(48)));

        TextView title = new TextView(this);
        title.setText(R.string.theme_screen_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(dp(6), 0, 0, 0);
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        return bar;
    }

    private View buildLivePreviewKeyboard() {
        previewRootFrame = new KeyboardBackgroundContainer(this);
        previewRootFrame.setClipToOutline(true);
        GradientDrawable frameOutline = new GradientDrawable();
        frameOutline.setShape(GradientDrawable.RECTANGLE);
        frameOutline.setCornerRadius(dp(14));
        frameOutline.setColor(KeyboardTheme.DARK_TEAL.bgColor);
        previewRootFrame.setBackground(frameOutline);

        LinearLayout inner = new LinearLayout(this);
        inner.setOrientation(LinearLayout.VERTICAL);

        previewToolbar = new LinearLayout(this);
        previewToolbar.setOrientation(LinearLayout.HORIZONTAL);
        previewToolbar.setGravity(Gravity.CENTER_VERTICAL);
        previewToolbar.setPadding(dp(5), dp(5), dp(5), dp(5));
        inner.addView(previewToolbar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        previewToolbarDivider = new View(this);
        inner.addView(previewToolbarDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        ));

        previewSuggestionBar = new LinearLayout(this);
        previewSuggestionBar.setOrientation(LinearLayout.HORIZONTAL);
        previewSuggestionBar.setGravity(Gravity.CENTER_VERTICAL);
        previewSuggestionBar.setPadding(dp(4), dp(2), dp(4), dp(2));
        inner.addView(previewSuggestionBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(30)
        ));

        previewSuggestionDivider = new View(this);
        inner.addView(previewSuggestionDivider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(1)
        ));

        previewKeysArea = new LinearLayout(this);
        previewKeysArea.setOrientation(LinearLayout.VERTICAL);
        previewKeysArea.setPadding(dp(4), dp(5), dp(4), dp(6));
        inner.addView(previewKeysArea, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        previewRootFrame.setContentView(inner);
        return previewRootFrame;
    }

    private void refreshLivePreview() {
        KeyboardTheme theme = KeyboardPrefs.getActiveTheme(this);
        int cornerRadiusDp = KeyboardPrefs.getKeyCornerRadiusDp(this);
        boolean borderEnabled = KeyboardPrefs.isKeyBorderEnabled(this);
        int opacityPercent = KeyboardPrefs.getKeyOpacityPercent(this);
        int blurRadius = KeyboardPrefs.getBgBlur(this);
        int darknessPercent = KeyboardPrefs.getBgDarkness(this);
        boolean hasPhoto = KeyboardBackgroundHelper.hasSavedPhoto(this);

        GradientDrawable frameBg = new GradientDrawable();
        frameBg.setShape(GradientDrawable.RECTANGLE);
        frameBg.setCornerRadius(dp(14));
        frameBg.setColor(theme.bgColor);
        frameBg.setStroke(dp(1), colorCardBorder);
        previewRootFrame.setBackground(frameBg);

        if (hasPhoto) {
            Bitmap bmp = KeyboardBackgroundHelper.loadBackgroundBitmap(this, blurRadius);
            if (bmp != null) {
                previewRootFrame.applyBackgroundPhoto(bmp, darknessPercent);
            } else {
                hasPhoto = false;
                previewRootFrame.clearBackgroundPhoto();
            }
        } else {
            previewRootFrame.clearBackgroundPhoto();
        }

        // Toolbar preview: [EN] [বাংলা] [Avro] [📋] [?123]
        previewToolbar.removeAllViews();
        previewToolbar.setBackgroundColor(hasPhoto
                ? KeyboardTheme.applyOpacity(theme.stripBgColor, Math.max(25, opacityPercent / 2))
                : theme.stripBgColor);
        previewToolbarDivider.setBackgroundColor(
                KeyboardTheme.applyOpacity(theme.dividerColor, hasPhoto ? 50 : 100)
        );

        String[] chips = {"EN", "বাংলা", "Avro", "📋", "?123"};
        float[] weights = {1f, 1.15f, 1.05f, 0.85f, 1f};
        int chipRadius = dp(Math.min(18, Math.max(cornerRadiusDp, 8)));
        for (int i = 0; i < chips.length; i++) {
            boolean active = (i == 2); // highlight Avro
            boolean pill = (i < 3);
            TextView tv = new TextView(this);
            tv.setText(chips[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tv.setTypeface(Typeface.DEFAULT_BOLD);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setTextColor(active ? theme.accentTextColor : (pill ? theme.keyHintColor : theme.keyTextColor));
            int bg = active ? theme.accentColor : (pill ? theme.chipInactiveColor : theme.keySpecialColor);
            int pressed = active ? theme.accentPressedColor : theme.keySpecialPressedColor;
            tv.setBackground(KeyboardTheme.createKeyDrawable(
                    theme, bg, pressed, chipRadius, borderEnabled, dp(1), opacityPercent
            ));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(26), weights[i]);
            lp.setMargins(dp(2), 0, dp(2), 0);
            previewToolbar.addView(tv, lp);
        }

        // Suggestion bar preview
        previewSuggestionBar.removeAllViews();
        previewSuggestionBar.setBackgroundColor(hasPhoto
                ? KeyboardTheme.applyOpacity(theme.suggestionBgColor, Math.max(25, opacityPercent / 2))
                : theme.suggestionBgColor);
        previewSuggestionDivider.setBackgroundColor(
                KeyboardTheme.applyOpacity(theme.dividerColor, hasPhoto ? 50 : 100)
        );

        String[] words = {"আমি", "বাংলা", "ভালোবাসি"};
        for (int i = 0; i < words.length; i++) {
            TextView tv = new TextView(this);
            tv.setText(words[i]);
            tv.setGravity(Gravity.CENTER);
            tv.setSingleLine(true);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, i == 1 ? 12 : 11);
            tv.setTypeface(i == 1 ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tv.setTextColor(i == 1 ? theme.accentColor : theme.keyTextColor);
            previewSuggestionBar.addView(tv, new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f
            ));
            if (i < words.length - 1) {
                View sep = new View(this);
                sep.setBackgroundColor(KeyboardTheme.applyOpacity(theme.dividerColor, hasPhoto ? 55 : 100));
                previewSuggestionBar.addView(sep, new LinearLayout.LayoutParams(dp(1), dp(14)));
            }
        }

        // Sample key rows
        previewKeysArea.removeAllViews();
        int keyRadius = dp(cornerRadiusDp);
        addPreviewKeyRow(theme, new String[]{"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"},
                keyRadius, borderEnabled, opacityPercent, false);
        addPreviewKeyRow(theme, new String[]{"ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ"},
                keyRadius, borderEnabled, opacityPercent, true);

        // Bottom sample row
        LinearLayout bottomRow = new LinearLayout(this);
        bottomRow.setOrientation(LinearLayout.HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams bRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        bRowLp.setMargins(0, dp(3), 0, 0);

        String[] bottomLabels = {"।", "😊", ",", "Avro • বাংলা", ".", "↵"};
        float[] bottomWeights = {1f, 1f, 0.9f, 3.6f, 0.9f, 1.4f};
        for (int i = 0; i < bottomLabels.length; i++) {
            boolean isEnter = (i == bottomLabels.length - 1);
            boolean isSpace = (i == 3);
            int bg = isEnter ? theme.accentColor : (isSpace ? theme.keyNormalColor : theme.keySpecialColor);
            int pressed = isEnter ? theme.accentPressedColor : theme.keySpecialPressedColor;
            int textColor = isEnter ? theme.accentTextColor : (isSpace ? theme.keyHintColor : theme.keyTextColor);

            TextView key = new TextView(this);
            key.setText(bottomLabels[i]);
            key.setGravity(Gravity.CENTER);
            key.setSingleLine(true);
            key.setTextColor(textColor);
            key.setTextSize(TypedValue.COMPLEX_UNIT_SP, isSpace ? 11 : 13);
            key.setTypeface(Typeface.DEFAULT_BOLD);
            key.setBackground(KeyboardTheme.createKeyDrawable(
                    theme, bg, pressed, keyRadius, borderEnabled, dp(1), opacityPercent
            ));
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, dp(34), bottomWeights[i]);
            klp.setMargins(dp(2), 0, dp(2), 0);
            bottomRow.addView(key, klp);
        }
        previewKeysArea.addView(bottomRow, bRowLp);
    }

    private void addPreviewKeyRow(KeyboardTheme theme, String[] labels, int radiusPx,
                                  boolean borderEnabled, int opacityPercent, boolean slightInset) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        rlp.setMargins(0, dp(3), 0, 0);

        if (slightInset) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.35f));
        }
        for (String label : labels) {
            TextView key = new TextView(this);
            key.setText(label);
            key.setGravity(Gravity.CENTER);
            key.setSingleLine(true);
            key.setTextColor(theme.keyTextColor);
            key.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            key.setTypeface(Typeface.DEFAULT_BOLD);
            key.setBackground(KeyboardTheme.createKeyDrawable(
                    theme,
                    theme.keyNormalColor,
                    theme.keyNormalPressedColor,
                    radiusPx,
                    borderEnabled,
                    dp(1),
                    opacityPercent
            ));
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, dp(32), 1f);
            klp.setMargins(dp(2), 0, dp(2), 0);
            row.addView(key, klp);
        }
        if (slightInset) {
            row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 0.35f));
        }
        previewKeysArea.addView(row, rlp);
    }

    private View buildThemeGalleryCard() {
        LinearLayout card = createCard();

        TextView title = new TextView(this);
        title.setText(R.string.theme_gallery_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        card.addView(title);

        TextView desc = new TextView(this);
        desc.setText(R.string.theme_gallery_desc);
        desc.setTextColor(colorTextSecondary);
        desc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        desc.setPadding(0, dp(2), 0, dp(12));
        card.addView(desc);

        themeCardHolders.clear();
        List<KeyboardTheme> themes = KeyboardTheme.allThemes();
        for (int i = 0; i < themes.size(); i += 2) {
            LinearLayout gridRow = new LinearLayout(this);
            gridRow.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, 0, 0, dp(10));

            gridRow.addView(createThemePreviewCard(themes.get(i), true));
            if (i + 1 < themes.size()) {
                gridRow.addView(createThemePreviewCard(themes.get(i + 1), false));
            } else {
                gridRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
            }
            card.addView(gridRow, rowLp);
        }

        return card;
    }

    private View createThemePreviewCard(KeyboardTheme theme, boolean isLeft) {
        LinearLayout tile = new LinearLayout(this);
        tile.setOrientation(LinearLayout.VERTICAL);
        tile.setPadding(dp(10), dp(10), dp(10), dp(10));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setTag("theme_card_" + theme.id);
        tile.setContentDescription(theme.displayName);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(isLeft ? 0 : dp(5), 0, isLeft ? dp(5) : 0, 0);
        tile.setLayoutParams(lp);

        // Mini keyboard color swatch
        LinearLayout swatch = new LinearLayout(this);
        swatch.setOrientation(LinearLayout.VERTICAL);
        swatch.setPadding(dp(6), dp(6), dp(6), dp(6));
        GradientDrawable swatchBg = new GradientDrawable();
        swatchBg.setShape(GradientDrawable.RECTANGLE);
        swatchBg.setCornerRadius(dp(8));
        swatchBg.setColor(theme.bgColor);
        swatchBg.setStroke(dp(1), theme.dividerColor);
        swatch.setBackground(swatchBg);

        // Mini toolbar strip
        LinearLayout miniStrip = new LinearLayout(this);
        miniStrip.setOrientation(LinearLayout.HORIZONTAL);
        for (int s = 0; s < 3; s++) {
            View pill = new View(this);
            GradientDrawable pg = new GradientDrawable();
            pg.setCornerRadius(dp(4));
            pg.setColor(s == 1 ? theme.accentColor : theme.chipInactiveColor);
            pill.setBackground(pg);
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(0, dp(7), 1f);
            plp.setMargins(dp(1), 0, dp(1), 0);
            miniStrip.addView(pill, plp);
        }
        swatch.addView(miniStrip);

        // Mini key row
        LinearLayout miniKeys = new LinearLayout(this);
        miniKeys.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mkLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mkLp.setMargins(0, dp(5), 0, 0);
        for (int k = 0; k < 4; k++) {
            View kv = new View(this);
            GradientDrawable kg = new GradientDrawable();
            kg.setCornerRadius(dp(4));
            kg.setColor(k == 3 ? theme.accentColor : theme.keyNormalColor);
            kv.setBackground(kg);
            LinearLayout.LayoutParams klp = new LinearLayout.LayoutParams(0, dp(14), k == 3 ? 1.2f : 1f);
            klp.setMargins(dp(1), 0, dp(1), 0);
            miniKeys.addView(kv, klp);
        }
        swatch.addView(miniKeys, mkLp);

        // Mini space row
        LinearLayout miniBottom = new LinearLayout(this);
        miniBottom.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams mbLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        mbLp.setMargins(0, dp(4), 0, 0);
        View sp = new View(this);
        GradientDrawable spg = new GradientDrawable();
        spg.setCornerRadius(dp(4));
        spg.setColor(theme.keySpecialColor);
        sp.setBackground(spg);
        LinearLayout.LayoutParams splp = new LinearLayout.LayoutParams(0, dp(9), 1f);
        splp.setMargins(dp(1), 0, dp(2), 0);
        miniBottom.addView(sp, splp);

        View sp2 = new View(this);
        GradientDrawable sp2g = new GradientDrawable();
        sp2g.setCornerRadius(dp(4));
        sp2g.setColor(theme.keyNormalColor);
        sp2.setBackground(sp2g);
        LinearLayout.LayoutParams sp2lp = new LinearLayout.LayoutParams(0, dp(9), 2.5f);
        sp2lp.setMargins(dp(1), 0, dp(1), 0);
        miniBottom.addView(sp2, sp2lp);
        swatch.addView(miniBottom, mbLp);

        tile.addView(swatch, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Label row + active badge
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        labelRow.setPadding(dp(2), dp(8), dp(2), 0);

        TextView name = new TextView(this);
        name.setText(theme.displayName);
        name.setTextColor(colorTextPrimary);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setSingleLine(true);
        labelRow.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView badge = new TextView(this);
        badge.setText("✓");
        badge.setTextColor(theme.accentTextColor);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        badge.setGravity(Gravity.CENTER);
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setShape(GradientDrawable.OVAL);
        badgeBg.setColor(theme.accentColor);
        badge.setBackground(badgeBg);
        badge.setVisibility(View.GONE);
        labelRow.addView(badge, new LinearLayout.LayoutParams(dp(18), dp(18)));

        tile.addView(labelRow);

        tile.setOnClickListener(v -> {
            // Tapping any ready theme removes active photo and applies the theme immediately
            KeyboardPrefs.applyThemeAndClearPhoto(this, theme.id);
            refreshThemeCardsSelection();
            refreshPhotoControls();
            refreshLivePreview();
        });

        themeCardHolders.add(new ThemeCardHolder(theme, tile, badge));
        return tile;
    }

    private void refreshThemeCardsSelection() {
        String activeId = KeyboardPrefs.getThemeId(this);
        boolean photoActive = KeyboardBackgroundHelper.hasSavedPhoto(this);
        for (ThemeCardHolder holder : themeCardHolders) {
            boolean isSelected = !photoActive && holder.theme.id.equals(activeId);
            boolean isBaseThemeUnderPhoto = photoActive && holder.theme.id.equals(activeId);
            GradientDrawable bg = new GradientDrawable();
            bg.setShape(GradientDrawable.RECTANGLE);
            bg.setCornerRadius(dp(12));
            bg.setColor(isSelected ? Color.parseColor("#FF182438") : Color.parseColor("#FF0E1624"));
            bg.setStroke(
                    dp(isSelected ? 2 : 1),
                    isSelected ? holder.theme.accentColor
                            : (isBaseThemeUnderPhoto ? KeyboardTheme.applyOpacity(holder.theme.accentColor, 45) : colorCardBorder)
            );
            holder.cardView.setBackground(new RippleDrawable(
                    ColorStateList.valueOf(KeyboardTheme.applyOpacity(holder.theme.accentColor, 28)),
                    bg,
                    null
            ));
            holder.badgeView.setVisibility(isSelected ? View.VISIBLE : View.GONE);
        }
    }

    private View buildCustomPhotoCard() {
        LinearLayout card = createCard();

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.theme_photo_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        headerRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tvPhotoActiveBadge = new TextView(this);
        tvPhotoActiveBadge.setText("✓ " + getString(R.string.theme_photo_badge_active));
        tvPhotoActiveBadge.setTextColor(Color.parseColor("#FF0B111A"));
        tvPhotoActiveBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        tvPhotoActiveBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvPhotoActiveBadge.setPadding(dp(8), dp(3), dp(8), dp(3));
        tvPhotoActiveBadge.setBackground(KeyboardTheme.createRoundedDrawable(colorTeal, Color.TRANSPARENT, 0, dp(10)));
        tvPhotoActiveBadge.setVisibility(View.GONE);
        headerRow.addView(tvPhotoActiveBadge);
        card.addView(headerRow);

        tvPhotoStatus = new TextView(this);
        tvPhotoStatus.setTextColor(colorTextSecondary);
        tvPhotoStatus.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvPhotoStatus.setPadding(0, dp(4), 0, dp(12));
        card.addView(tvPhotoStatus);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams btnRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        btnRowLp.setMargins(0, 0, 0, dp(10));

        btnPickPhoto = createPrimaryButton(getString(R.string.btn_pick_custom_photo));
        btnPickPhoto.setTag("pick_photo_button");
        btnPickPhoto.setOnClickListener(v -> launchPhotoPicker());
        LinearLayout.LayoutParams pickLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.15f);
        pickLp.setMargins(0, 0, dp(5), 0);
        btnRow.addView(btnPickPhoto, pickLp);

        btnRemovePhoto = createSecondaryButton(getString(R.string.btn_remove_custom_photo));
        btnRemovePhoto.setTag("remove_photo_button");
        btnRemovePhoto.setOnClickListener(v -> {
            KeyboardBackgroundHelper.removeSavedPhoto(this);
            refreshThemeCardsSelection();
            refreshPhotoControls();
            refreshLivePreview();
            Toast.makeText(this, R.string.theme_photo_removed, Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams rmLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        rmLp.setMargins(dp(5), 0, 0, 0);
        btnRow.addView(btnRemovePhoto, rmLp);
        card.addView(btnRow, btnRowLp);

        btnReapplyPhoto = createSecondaryButton(getString(R.string.btn_reapply_custom_photo));
        btnReapplyPhoto.setTag("reapply_photo_button");
        btnReapplyPhoto.setOnClickListener(v -> {
            KeyboardPrefs.setBgPhotoEnabled(this, true);
            if (KeyboardPrefs.getKeyTransparencyPercent(this) == 0) {
                KeyboardPrefs.setKeyTransparencyPercent(this, 28);
                if (sbTransparency != null) {
                    sbTransparency.setProgress(28 - KeyboardPrefs.MIN_TRANSPARENCY_PERCENT);
                }
                if (tvTransparencyValue != null) {
                    tvTransparencyValue.setText("28%");
                }
            }
            refreshThemeCardsSelection();
            refreshPhotoControls();
            refreshLivePreview();
            Toast.makeText(this, R.string.theme_photo_saved, Toast.LENGTH_SHORT).show();
        });
        LinearLayout.LayoutParams reapplyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        reapplyLp.setMargins(0, 0, 0, dp(10));
        btnReapplyPhoto.setVisibility(View.GONE);
        card.addView(btnReapplyPhoto, reapplyLp);

        btnRecropPhoto = createSecondaryButton(getString(R.string.btn_recrop_photo));
        btnRecropPhoto.setTag("recrop_photo_button");
        btnRecropPhoto.setOnClickListener(v -> openCropScreen(PhotoCropActivity.MODE_ORIGINAL));
        LinearLayout.LayoutParams recropLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        recropLp.setMargins(0, 0, 0, dp(10));
        btnRecropPhoto.setVisibility(View.GONE);
        card.addView(btnRecropPhoto, recropLp);

        tvBlurValue = new TextView(this);
        sbBlur = createSlider(
                card,
                getString(R.string.theme_slider_blur),
                tvBlurValue,
                KeyboardPrefs.MIN_BG_BLUR,
                KeyboardPrefs.MAX_BG_BLUR,
                KeyboardPrefs.getBgBlur(this),
                "",
                val -> {
                    KeyboardPrefs.setBgBlur(this, val);
                    refreshLivePreview();
                }
        );

        tvDarknessValue = new TextView(this);
        sbDarkness = createSlider(
                card,
                getString(R.string.theme_slider_darkness),
                tvDarknessValue,
                KeyboardPrefs.MIN_BG_DARKNESS,
                KeyboardPrefs.MAX_BG_DARKNESS,
                KeyboardPrefs.getBgDarkness(this),
                "%",
                val -> {
                    KeyboardPrefs.setBgDarkness(this, val);
                    refreshLivePreview();
                }
        );

        tvTransparencyValue = new TextView(this);
        sbTransparency = createSlider(
                card,
                getString(R.string.theme_slider_transparency),
                tvTransparencyValue,
                KeyboardPrefs.MIN_TRANSPARENCY_PERCENT,
                KeyboardPrefs.MAX_TRANSPARENCY_PERCENT,
                KeyboardPrefs.getKeyTransparencyPercent(this),
                "%",
                val -> {
                    KeyboardPrefs.setKeyTransparencyPercent(this, val);
                    refreshLivePreview();
                }
        );

        return card;
    }

    private void refreshPhotoControls() {
        boolean photoActive = KeyboardBackgroundHelper.hasSavedPhoto(this);
        boolean hasStoredFile = KeyboardBackgroundHelper.hasStoredPhotoFile(this);

        if (tvPhotoActiveBadge != null) {
            tvPhotoActiveBadge.setVisibility(photoActive ? View.VISIBLE : View.GONE);
        }
        if (tvPhotoStatus != null) {
            tvPhotoStatus.setText(photoActive
                    ? R.string.theme_photo_active
                    : R.string.theme_photo_none);
            tvPhotoStatus.setTextColor(photoActive ? colorTeal : colorTextSecondary);
        }
        if (btnPickPhoto != null) {
            btnPickPhoto.setText(photoActive
                    ? R.string.btn_change_custom_photo
                    : R.string.btn_pick_custom_photo);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) btnPickPhoto.getLayoutParams();
            if (lp != null) {
                lp.setMargins(0, 0, photoActive ? dp(5) : 0, 0);
                btnPickPhoto.setLayoutParams(lp);
            }
        }
        if (btnRemovePhoto != null) {
            btnRemovePhoto.setVisibility(photoActive ? View.VISIBLE : View.GONE);
            btnRemovePhoto.setEnabled(photoActive);
            btnRemovePhoto.setAlpha(1f);
        }
        if (btnReapplyPhoto != null) {
            btnReapplyPhoto.setVisibility((!photoActive && hasStoredFile) ? View.VISIBLE : View.GONE);
        }
        if (btnRecropPhoto != null) {
            boolean canRecrop = photoActive && (KeyboardBackgroundHelper.getRecropSourceFile(this) != null);
            btnRecropPhoto.setVisibility(canRecrop ? View.VISIBLE : View.GONE);
        }
    }

    private void openCropScreen(String mode) {
        Intent cropIntent = new Intent(this, PhotoCropActivity.class);
        cropIntent.putExtra(PhotoCropActivity.EXTRA_SOURCE_MODE, mode);
        startActivityForResult(cropIntent, REQ_CROP_PHOTO);
    }

    private void launchPhotoPicker() {
        try {
            Intent intent;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
                intent.setType("image/*");
                if (intent.resolveActivity(getPackageManager()) == null) {
                    intent = createOpenDocumentImageIntent();
                }
            } else {
                intent = createOpenDocumentImageIntent();
            }
            startActivityForResult(intent, REQ_PICK_PHOTO);
        } catch (Exception e) {
            try {
                startActivityForResult(createOpenDocumentImageIntent(), REQ_PICK_PHOTO);
            } catch (Exception ex) {
                Toast.makeText(this, R.string.theme_photo_pick_error, Toast.LENGTH_LONG).show();
            }
        }
    }

    private Intent createOpenDocumentImageIntent() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        return intent;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_CROP_PHOTO) {
            syncControlsFromPrefs();
            if (resultCode == RESULT_OK) {
                Toast.makeText(this, R.string.theme_photo_saved, Toast.LENGTH_SHORT).show();
            }
            return;
        }
        if (requestCode != REQ_PICK_PHOTO || resultCode != RESULT_OK || data == null) {
            return;
        }
        Uri pickedUri = data.getData();
        if (pickedUri == null) {
            Toast.makeText(this, R.string.theme_photo_pick_error, Toast.LENGTH_SHORT).show();
            return;
        }

        if (tvPhotoStatus != null) {
            tvPhotoStatus.setText(R.string.theme_photo_loading);
        }

        photoExecutor.execute(() -> {
            boolean staged = KeyboardBackgroundHelper.savePendingPhotoFromUri(getApplicationContext(), pickedUri);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (staged) {
                    refreshPhotoControls();
                    openCropScreen(PhotoCropActivity.MODE_PENDING);
                } else {
                    refreshThemeCardsSelection();
                    refreshPhotoControls();
                    Toast.makeText(this, R.string.theme_photo_pick_error, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private View buildKeyStyleCard() {
        LinearLayout card = createCard();

        TextView title = new TextView(this);
        title.setText(R.string.theme_key_style_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setPadding(0, 0, 0, dp(6));
        card.addView(title);

        tvCornerRadiusValue = new TextView(this);
        sbCornerRadius = createSlider(
                card,
                getString(R.string.theme_slider_corner_radius),
                tvCornerRadiusValue,
                KeyboardPrefs.MIN_CORNER_RADIUS_DP,
                KeyboardPrefs.MAX_CORNER_RADIUS_DP,
                KeyboardPrefs.getKeyCornerRadiusDp(this),
                "dp",
                val -> {
                    KeyboardPrefs.setKeyCornerRadiusDp(this, val);
                    refreshLivePreview();
                }
        );

        View divider = new View(this);
        divider.setBackgroundColor(colorCardBorder);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        );
        divLp.setMargins(0, dp(10), 0, dp(10));
        card.addView(divider, divLp);

        LinearLayout borderRow = new LinearLayout(this);
        borderRow.setOrientation(LinearLayout.HORIZONTAL);
        borderRow.setGravity(Gravity.CENTER_VERTICAL);
        borderRow.setMinimumHeight(dp(48));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);

        TextView borderTitle = new TextView(this);
        borderTitle.setText(R.string.theme_toggle_key_border);
        borderTitle.setTextColor(colorTextPrimary);
        borderTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        borderTitle.setTypeface(Typeface.DEFAULT_BOLD);
        labels.addView(borderTitle);

        TextView borderDesc = new TextView(this);
        borderDesc.setText(R.string.theme_toggle_key_border_desc);
        borderDesc.setTextColor(colorTextSecondary);
        borderDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        borderDesc.setPadding(0, dp(2), 0, 0);
        labels.addView(borderDesc);

        borderRow.addView(labels, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f
        ));

        swKeyBorder = new Switch(this);
        swKeyBorder.setChecked(KeyboardPrefs.isKeyBorderEnabled(this));
        swKeyBorder.setMinWidth(dp(48));
        swKeyBorder.setMinHeight(dp(48));
        swKeyBorder.setTag("key_border_switch");
        swKeyBorder.setThumbTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{colorTeal, Color.parseColor("#FF94A3B8")}
        ));
        swKeyBorder.setTrackTintList(new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                new int[]{Color.parseColor("#552DD4BF"), Color.parseColor("#FF334155")}
        ));
        swKeyBorder.setContentDescription(getString(R.string.theme_toggle_key_border));
        swKeyBorder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            KeyboardPrefs.setKeyBorderEnabled(this, isChecked);
            refreshLivePreview();
        });
        borderRow.addView(swKeyBorder);
        borderRow.setOnClickListener(v -> swKeyBorder.toggle());
        card.addView(borderRow);

        return card;
    }

    private SeekBar createSlider(LinearLayout parent, String label, TextView valueView,
                                 int min, int max, int current, String unit,
                                 IntConsumer onChanged) {
        LinearLayout labelRow = new LinearLayout(this);
        labelRow.setOrientation(LinearLayout.HORIZONTAL);
        labelRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lrp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lrp.setMargins(0, dp(6), 0, dp(2));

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
        parent.addView(labelRow, lrp);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, current - min)));
        sb.setThumbTintList(ColorStateList.valueOf(colorTeal));
        sb.setProgressTintList(ColorStateList.valueOf(colorTeal));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FF334155")));
        sb.setMinimumHeight(dp(44));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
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
        parent.addView(sb, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));
        return sb;
    }

    private LinearLayout createCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(KeyboardTheme.createRoundedDrawable(colorCard, colorCardBorder, dp(1), dp(16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(0, 0, 0, dp(14));
        card.setLayoutParams(lp);
        return card;
    }

    private Button createPrimaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.parseColor("#FF0B111A"));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setBackground(createButtonRippleDrawable(colorTeal, Color.TRANSPARENT, dp(12)));
        return button;
    }

    private Button createSecondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(colorTeal);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setBackground(createButtonRippleDrawable(Color.parseColor("#1A2DD4BF"), colorTeal, dp(12)));
        return button;
    }

    private Drawable createButtonRippleDrawable(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable content = new GradientDrawable();
        content.setShape(GradientDrawable.RECTANGLE);
        content.setCornerRadius(radiusPx);
        content.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT) {
            content.setStroke(dp(1), strokeColor);
        }
        return new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
                content,
                null
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
