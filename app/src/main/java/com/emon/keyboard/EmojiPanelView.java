package com.emon.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.emon.keyboard.EmojiData.Category;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Scrollable Emoji panel with 9 category tabs (Recent, Smileys, Hearts, Hands, Animals,
 * Food, Travel, Objects, Symbols), 400+ emojis, recently-used persistence, ABC, and Backspace.
 */
public class EmojiPanelView extends LinearLayout {

    public interface Listener {
        void onEmojiSelected(String emoji);
        void onCloseRequested();
        void onAttachBackspace(TextView backspaceBtn);
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private final Map<Category, TextView> tabViews = new EnumMap<>(Category.class);
    private final LinearLayout gridContainer;
    private final ScrollView gridScroll;
    private final View dividerView;
    private final TextView abcBtn;
    private final TextView backspaceBtn;
    private Category selectedCategory = Category.SMILEYS;

    private KeyboardTheme theme = KeyboardTheme.DARK_TEAL;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private boolean borderEnabled = KeyboardPrefs.DEFAULT_BORDER_ENABLED;
    private int keyOpacityPercent = 100;

    public EmojiPanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(theme.bgColor);
        setPadding(dp(4), dp(4), dp(4), dp(4));

        gridScroll = new ScrollView(context);
        gridScroll.setVerticalScrollBarEnabled(true);

        gridContainer = new LinearLayout(context);
        gridContainer.setOrientation(VERTICAL);
        gridContainer.setPadding(dp(2), dp(4), dp(2), dp(4));
        gridScroll.addView(gridContainer, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Category tabs strip
        HorizontalScrollView tabScroll = new HorizontalScrollView(context);
        tabScroll.setHorizontalScrollBarEnabled(false);

        LinearLayout tabsRow = new LinearLayout(context);
        tabsRow.setOrientation(HORIZONTAL);
        tabsRow.setGravity(Gravity.CENTER_VERTICAL);
        tabsRow.setPadding(dp(2), dp(2), dp(2), dp(4));

        for (Category cat : Category.values()) {
            TextView tab = new TextView(context);
            tab.setText(cat.icon + " " + cat.label);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tab.setTypeface(Typeface.DEFAULT_BOLD);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(dp(10), dp(6), dp(10), dp(6));
            tab.setMinHeight(dp(34));
            LayoutParams tabLp = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(34)
            );
            tabLp.setMargins(dp(2), 0, dp(2), 0);
            tab.setLayoutParams(tabLp);
            tab.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                selectedCategory = cat;
                updateTabStyles();
                renderCategoryGrid();
                gridScroll.scrollTo(0, 0);
            });
            tabsRow.addView(tab);
            tabViews.put(cat, tab);
        }

        tabScroll.addView(tabsRow);
        addView(tabScroll, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        dividerView = new View(context);
        dividerView.setBackgroundColor(theme.dividerColor);
        addView(dividerView, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        // Scrollable emoji grid
        addView(gridScroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Bottom control bar: ABC + Backspace
        LinearLayout bottomRow = new LinearLayout(context);
        bottomRow.setOrientation(HORIZONTAL);
        bottomRow.setGravity(Gravity.CENTER_VERTICAL);
        bottomRow.setPadding(dp(2), dp(4), dp(2), dp(2));

        abcBtn = new TextView(context);
        abcBtn.setText("ABC");
        abcBtn.setTextColor(theme.accentTextColor);
        abcBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        abcBtn.setTypeface(Typeface.DEFAULT_BOLD);
        abcBtn.setGravity(Gravity.CENTER);
        abcBtn.setMinHeight(dp(42));
        abcBtn.setBackground(createThemedRect(theme.accentColor, dp(cornerRadiusDp), false));
        abcBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            listener.onCloseRequested();
        });
        LayoutParams abcLp = new LayoutParams(0, dp(42), 1.5f);
        abcLp.setMargins(dp(2), 0, dp(4), 0);
        bottomRow.addView(abcBtn, abcLp);

        bottomRow.addView(new View(context), new LayoutParams(0, dp(42), 3f));

        backspaceBtn = new TextView(context);
        backspaceBtn.setText("⌫");
        backspaceBtn.setTextColor(theme.keyTextColor);
        backspaceBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        backspaceBtn.setTypeface(Typeface.DEFAULT_BOLD);
        backspaceBtn.setGravity(Gravity.CENTER);
        backspaceBtn.setMinHeight(dp(42));
        backspaceBtn.setContentDescription(context.getString(R.string.cd_backspace));
        backspaceBtn.setBackground(createThemedRect(theme.keySpecialColor, dp(cornerRadiusDp), borderEnabled));
        LayoutParams delLp = new LayoutParams(0, dp(42), 1.5f);
        delLp.setMargins(dp(4), 0, dp(2), 0);
        bottomRow.addView(backspaceBtn, delLp);
        listener.onAttachBackspace(backspaceBtn);

        addView(bottomRow, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    public void applyThemeStyle(KeyboardTheme newTheme, int cornerRadiusDp,
                                boolean borderEnabled, int keyOpacityPercent, boolean hasPhotoBg) {
        this.theme = newTheme != null ? newTheme : KeyboardTheme.DARK_TEAL;
        this.cornerRadiusDp = cornerRadiusDp;
        this.borderEnabled = borderEnabled;
        this.keyOpacityPercent = keyOpacityPercent;
        setBackgroundColor(hasPhotoBg ? Color.TRANSPARENT : this.theme.bgColor);
        dividerView.setBackgroundColor(KeyboardTheme.applyOpacity(this.theme.dividerColor, hasPhotoBg ? 60 : 100));
        abcBtn.setTextColor(this.theme.accentTextColor);
        abcBtn.setBackground(createThemedRect(this.theme.accentColor, dp(cornerRadiusDp), false));
        backspaceBtn.setTextColor(this.theme.keyTextColor);
        backspaceBtn.setBackground(createThemedRect(this.theme.keySpecialColor, dp(cornerRadiusDp), borderEnabled));
        updateTabStyles();
        if (getVisibility() == VISIBLE) {
            renderCategoryGrid();
        }
    }

    public void openAndRefresh() {
        List<String> recent = KeyboardPrefs.getRecentEmojis(getContext());
        if (!recent.isEmpty() && selectedCategory == Category.SMILEYS) {
            selectedCategory = Category.RECENT;
        }
        updateTabStyles();
        renderCategoryGrid();
        gridScroll.scrollTo(0, 0);
    }

    private void updateTabStyles() {
        for (Map.Entry<Category, TextView> entry : tabViews.entrySet()) {
            boolean active = entry.getKey() == selectedCategory;
            TextView tv = entry.getValue();
            if (active) {
                tv.setBackground(createThemedRect(theme.accentColor, dp(14), false));
                tv.setTextColor(theme.accentTextColor);
            } else {
                tv.setBackground(createThemedRect(theme.chipInactiveColor, dp(14), borderEnabled));
                tv.setTextColor(theme.keyHintColor);
            }
        }
    }

    private void renderCategoryGrid() {
        gridContainer.removeAllViews();

        List<String> emojis = new ArrayList<>();
        if (selectedCategory == Category.RECENT) {
            emojis.addAll(KeyboardPrefs.getRecentEmojis(getContext()));
        } else {
            String[] arr = EmojiData.getEmojisForCategory(selectedCategory);
            for (String e : arr) {
                emojis.add(e);
            }
        }

        if (emojis.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText(R.string.emoji_recent_empty);
            empty.setTextColor(theme.keyHintColor);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(16), dp(36), dp(16), dp(36));
            gridContainer.addView(empty);
            return;
        }

        int columns = 8;
        int total = emojis.size();
        int rows = (int) Math.ceil(total / (double) columns);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LayoutParams rowLp = new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            rowLp.setMargins(0, dp(2), 0, dp(2));

            for (int c = 0; c < columns; c++) {
                int idx = r * columns + c;
                if (idx < total) {
                    final String emoji = emojis.get(idx);
                    TextView btn = new TextView(getContext());
                    btn.setText(emoji);
                    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 23);
                    btn.setGravity(Gravity.CENTER);
                    btn.setMinHeight(dp(44));
                    btn.setBackground(createRippleRect(Color.TRANSPARENT, dp(8)));
                    btn.setOnClickListener(v -> {
                        listener.onHapticFeedback(v);
                        KeyboardPrefs.recordRecentEmoji(getContext(), emoji);
                        listener.onEmojiSelected(emoji);
                    });
                    LayoutParams lp = new LayoutParams(0, dp(44), 1f);
                    lp.setMargins(dp(1), 0, dp(1), 0);
                    row.addView(btn, lp);
                } else {
                    row.addView(new View(getContext()), new LayoutParams(0, dp(44), 1f));
                }
            }
            gridContainer.addView(row, rowLp);
        }
    }

    private Drawable createThemedRect(int color, int radiusPx, boolean withBorder) {
        int fill = KeyboardTheme.applyOpacity(color, keyOpacityPercent);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(fill);
        if (withBorder) {
            bg.setStroke(dp(1), theme.keyBorderColor);
        }
        return new RippleDrawable(ColorStateList.valueOf(KeyboardTheme.rippleColor(theme)), bg, bg);
    }

    private Drawable createRippleRect(int color, int radiusPx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(color);
        return new RippleDrawable(ColorStateList.valueOf(KeyboardTheme.rippleColor(theme)), bg, bg);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
