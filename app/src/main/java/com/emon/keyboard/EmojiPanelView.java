package com.emon.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
 * Scrollable Emoji & Kaomoji panel with:
 * - Search box on top (filters 380+ emojis and 40+ kaomojis by keyword)
 * - Recent emojis shown as first row
 * - Category tabs below
 * - ABC & Backspace controls
 */
public class EmojiPanelView extends LinearLayout {

    public interface Listener {
        void onEmojiSelected(String emoji);
        void onCloseRequested();
        void onAttachBackspace(TextView backspaceBtn);
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private final EditText searchInput;
    private final TextView clearSearchBtn;
    private final Map<Category, TextView> tabViews = new EnumMap<>(Category.class);
    private final LinearLayout gridContainer;
    private final ScrollView gridScroll;
    private final View dividerView;
    private final TextView abcBtn;
    private final TextView backspaceBtn;
    private final LinearLayout searchBoxRow;
    private Category selectedCategory = Category.SMILEYS;
    private String currentQuery = "";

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

        // 1. Search box on top
        searchBoxRow = new LinearLayout(context);
        searchBoxRow.setOrientation(HORIZONTAL);
        searchBoxRow.setGravity(Gravity.CENTER_VERTICAL);
        searchBoxRow.setPadding(dp(10), dp(2), dp(6), dp(2));
        searchBoxRow.setBackground(createSearchBoxBg());

        TextView searchIcon = new TextView(context);
        searchIcon.setText("⌕");
        searchIcon.setTextColor(theme.keyHintColor);
        searchIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        searchIcon.setPadding(0, 0, dp(6), 0);
        searchBoxRow.addView(searchIcon);

        searchInput = new EditText(context);
        searchInput.setTag("emoji_search_input");
        searchInput.setHint(R.string.emoji_search_hint);
        searchInput.setHintTextColor(theme.keyHintColor);
        searchInput.setTextColor(theme.keyTextColor);
        searchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchInput.setSingleLine(true);
        searchInput.setBackground(null);
        searchInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        searchInput.setPadding(dp(2), dp(6), dp(2), dp(6));
        searchInput.setMinHeight(dp(34));
        searchBoxRow.addView(searchInput, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        clearSearchBtn = new TextView(context);
        clearSearchBtn.setText("✕");
        clearSearchBtn.setTextColor(theme.keyHintColor);
        clearSearchBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        clearSearchBtn.setGravity(Gravity.CENTER);
        clearSearchBtn.setMinWidth(dp(32));
        clearSearchBtn.setMinHeight(dp(32));
        clearSearchBtn.setVisibility(GONE);
        clearSearchBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            searchInput.setText("");
        });
        searchBoxRow.addView(clearSearchBtn);

        LayoutParams searchLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        searchLp.setMargins(dp(2), dp(2), dp(2), dp(4));
        addView(searchBoxRow, searchLp);

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s != null ? s.toString().trim() : "";
                clearSearchBtn.setVisibility(currentQuery.isEmpty() ? GONE : VISIBLE);
                renderCategoryGrid();
                gridScroll.scrollTo(0, 0);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // 2. Scrollable emoji grid (recent row shown on top when browsing)
        gridScroll = new ScrollView(context);
        gridScroll.setVerticalScrollBarEnabled(true);

        gridContainer = new LinearLayout(context);
        gridContainer.setOrientation(VERTICAL);
        gridContainer.setPadding(dp(2), dp(2), dp(2), dp(4));
        gridScroll.addView(gridContainer, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        dividerView = new View(context);
        dividerView.setBackgroundColor(theme.dividerColor);
        addView(dividerView, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        addView(gridScroll, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // 3. Category tabs strip below grid
        HorizontalScrollView tabScroll = new HorizontalScrollView(context);
        tabScroll.setHorizontalScrollBarEnabled(false);

        LinearLayout tabsRow = new LinearLayout(context);
        tabsRow.setOrientation(HORIZONTAL);
        tabsRow.setGravity(Gravity.CENTER_VERTICAL);
        tabsRow.setPadding(dp(2), dp(4), dp(2), dp(2));

        for (Category cat : Category.values()) {
            TextView tab = new TextView(context);
            tab.setText(cat == Category.KAOMOJI ? cat.label : cat.icon + " " + cat.label);
            tab.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            tab.setTypeface(Typeface.DEFAULT_BOLD);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setPadding(dp(10), dp(5), dp(10), dp(5));
            tab.setMinHeight(dp(32));
            LayoutParams tabLp = new LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    dp(32)
            );
            tabLp.setMargins(dp(2), 0, dp(2), 0);
            tab.setLayoutParams(tabLp);
            tab.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                if (!currentQuery.isEmpty()) {
                    searchInput.setText("");
                }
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

        // 4. Bottom control bar: ABC + Backspace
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
        abcBtn.setMinHeight(dp(40));
        abcBtn.setBackground(createThemedRect(theme.accentColor, dp(cornerRadiusDp), false));
        abcBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            listener.onCloseRequested();
        });
        LayoutParams abcLp = new LayoutParams(0, dp(40), 1.5f);
        abcLp.setMargins(dp(2), 0, dp(4), 0);
        bottomRow.addView(abcBtn, abcLp);

        bottomRow.addView(new View(context), new LayoutParams(0, dp(40), 3f));

        backspaceBtn = new TextView(context);
        backspaceBtn.setText("⌫");
        backspaceBtn.setTextColor(theme.keyTextColor);
        backspaceBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        backspaceBtn.setTypeface(Typeface.DEFAULT_BOLD);
        backspaceBtn.setGravity(Gravity.CENTER);
        backspaceBtn.setMinHeight(dp(40));
        backspaceBtn.setContentDescription(context.getString(R.string.cd_backspace));
        backspaceBtn.setBackground(createThemedRect(theme.keySpecialColor, dp(cornerRadiusDp), borderEnabled));
        LayoutParams delLp = new LayoutParams(0, dp(40), 1.5f);
        delLp.setMargins(dp(4), 0, dp(2), 0);
        bottomRow.addView(backspaceBtn, delLp);
        listener.onAttachBackspace(backspaceBtn);

        addView(bottomRow, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));
    }

    public EditText getSearchInput() {
        return searchInput;
    }

    public void setSearchQuery(String query) {
        searchInput.setText(query != null ? query : "");
    }

    public void applyThemeStyle(KeyboardTheme newTheme, int cornerRadiusDp,
                                boolean borderEnabled, int keyOpacityPercent, boolean hasPhotoBg) {
        this.theme = newTheme != null ? newTheme : KeyboardTheme.DARK_TEAL;
        this.cornerRadiusDp = cornerRadiusDp;
        this.borderEnabled = borderEnabled;
        this.keyOpacityPercent = keyOpacityPercent;
        setBackgroundColor(hasPhotoBg ? Color.TRANSPARENT : this.theme.bgColor);
        searchBoxRow.setBackground(createSearchBoxBg());
        searchInput.setTextColor(this.theme.keyTextColor);
        searchInput.setHintTextColor(this.theme.keyHintColor);
        clearSearchBtn.setTextColor(this.theme.keyHintColor);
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
        updateTabStyles();
        renderCategoryGrid();
        gridScroll.scrollTo(0, 0);
    }

    private void updateTabStyles() {
        for (Map.Entry<Category, TextView> entry : tabViews.entrySet()) {
            boolean active = currentQuery.isEmpty() && entry.getKey() == selectedCategory;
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

        List<String> recent = KeyboardPrefs.getRecentEmojis(getContext());

        if (!currentQuery.isEmpty()) {
            List<String> matches = EmojiData.search(currentQuery);
            if (matches.isEmpty()) {
                addEmptyMessage(getContext().getString(R.string.emoji_search_empty));
                return;
            }
            addItemsGrid(matches, isMostlyKaomoji(matches) ? 3 : 8, isMostlyKaomoji(matches));
            return;
        }

        // Always show recent emojis as the first row when available (except in Kaomoji-only tab)
        if (!recent.isEmpty() && selectedCategory != Category.RECENT && selectedCategory != Category.KAOMOJI) {
            TextView recentLabel = new TextView(getContext());
            recentLabel.setText(R.string.emoji_recent_row_label);
            recentLabel.setTextColor(theme.keyHintColor);
            recentLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
            recentLabel.setTypeface(Typeface.DEFAULT_BOLD);
            recentLabel.setPadding(dp(6), dp(2), dp(6), dp(2));
            gridContainer.addView(recentLabel);

            int maxFirstRow = Math.min(8, recent.size());
            List<String> firstRow = new ArrayList<>(recent.subList(0, maxFirstRow));
            addItemsGrid(firstRow, 8, false);
        }

        List<String> emojis = new ArrayList<>();
        if (selectedCategory == Category.RECENT) {
            emojis.addAll(recent);
        } else {
            for (String e : EmojiData.getEmojisForCategory(selectedCategory)) {
                emojis.add(e);
            }
        }

        if (emojis.isEmpty()) {
            addEmptyMessage(getContext().getString(R.string.emoji_recent_empty));
            return;
        }

        boolean isKaomoji = (selectedCategory == Category.KAOMOJI);
        addItemsGrid(emojis, isKaomoji ? 3 : 8, isKaomoji);
    }

    private boolean isMostlyKaomoji(List<String> items) {
        int count = 0;
        for (String item : items) {
            if (item.length() > 4) {
                count++;
            }
        }
        return count > items.size() / 2;
    }

    private void addEmptyMessage(String text) {
        TextView empty = new TextView(getContext());
        empty.setText(text);
        empty.setTextColor(theme.keyHintColor);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(16), dp(32), dp(16), dp(32));
        gridContainer.addView(empty);
    }

    private void addItemsGrid(List<String> items, int columns, boolean wideText) {
        int total = items.size();
        int rows = (int) Math.ceil(total / (double) columns);
        int cellHeight = dp(wideText ? 40 : 42);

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
                    final String emoji = items.get(idx);
                    TextView btn = new TextView(getContext());
                    btn.setText(emoji);
                    btn.setTextColor(theme.keyTextColor);
                    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, (wideText || emoji.length() > 4) ? 12 : 22);
                    btn.setSingleLine(true);
                    btn.setGravity(Gravity.CENTER);
                    btn.setMinHeight(cellHeight);
                    btn.setBackground(wideText
                            ? createThemedRect(theme.keySpecialColor, dp(8), false)
                            : createRippleRect(Color.TRANSPARENT, dp(8)));
                    btn.setOnClickListener(v -> {
                        listener.onHapticFeedback(v);
                        KeyboardPrefs.recordRecentEmoji(getContext(), emoji);
                        listener.onEmojiSelected(emoji);
                    });
                    LayoutParams lp = new LayoutParams(0, cellHeight, 1f);
                    lp.setMargins(dp(wideText ? 2 : 1), 0, dp(wideText ? 2 : 1), 0);
                    row.addView(btn, lp);
                } else {
                    row.addView(new View(getContext()), new LayoutParams(0, cellHeight, 1f));
                }
            }
            gridContainer.addView(row, rowLp);
        }
    }

    private Drawable createSearchBoxBg() {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(12));
        bg.setColor(KeyboardTheme.applyOpacity(theme.keySpecialColor, Math.max(75, keyOpacityPercent)));
        bg.setStroke(dp(1), theme.dividerColor);
        return bg;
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
