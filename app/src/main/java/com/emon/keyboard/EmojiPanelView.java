package com.emon.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.widget.TextViewCompat;

import com.emon.keyboard.EmojiData.Category;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Ridmik-style Emoji & Kaomoji panel:
 * - Top monochrome outline icon bar with teal active tint + underline:
 *   [search] [recent] [smileys] [nature] [food] [activity] [travel] [objects] [symbols] [flags]
 * - 9-column borderless grid, 30sp emojis, dark #10141B background, vertical scroll
 * - Horizontal swipe switches category
 * - Default open tab: RECENT if exists, else SMILEYS
 * - Long-press Fitzpatrick skin-tone PopupWindow
 * - Bottom bar: [ABC teal] [emoji teal] [kaomoji] [GIF] [backspace teal]
 * - Manual in-keyboard mini-QWERTY search mode (NO EditText focus)
 */
public class EmojiPanelView extends LinearLayout {

    public interface Listener {
        void onEmojiSelected(String emoji);
        default void onKaomojiStickerSelected(String kaomoji) {
            onEmojiSelected(kaomoji);
        }
        default void onKaomojiTextSelected(String kaomoji) {
            onEmojiSelected(kaomoji);
        }
        void onCloseRequested();
        void onAttachBackspace(TextView backspaceBtn);
        void onHapticFeedback(View view);
    }

    public static final int GRID_COLUMNS = 9;
    public static final int EMOJI_TEXT_SIZE_SP = 30;
    public static final int PANEL_BG_COLOR = Color.parseColor("#10141B");
    public static final int PANEL_TOP_BAR_COLOR = Color.parseColor("#0B0E14");
    public static final int INACTIVE_ICON_COLOR = Color.parseColor("#8A94A6");

    private static final String[] SEARCH_ROW_1 = {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"};
    private static final String[] SEARCH_ROW_2 = {"a", "s", "d", "f", "g", "h", "j", "k", "l"};
    private static final String[] SEARCH_ROW_3 = {"z", "x", "c", "v", "b", "n", "m"};

    private final Listener listener;

    // Browse mode views
    private final LinearLayout browseContainer;
    private final LinearLayout topCategoryBar;
    private final OutlineIconView searchTabIcon;
    private final Map<Category, FrameLayout> tabContainers = new EnumMap<>(Category.class);
    private final Map<Category, OutlineIconView> tabIcons = new EnumMap<>(Category.class);
    private final Map<Category, View> tabUnderlines = new EnumMap<>(Category.class);
    private final View topDivider;
    private final ScrollView gridScroll;
    private final LinearLayout gridContainer;

    // Bottom bar views
    private final LinearLayout bottomBar;
    private final View bottomDivider;
    private final TextView abcBtn;
    private final TextView emojiModeBtn;
    private final TextView kaomojiBtn;
    private final TextView gifBtn;
    private final TextView backspaceBtn;

    // Search mode views (in-keyboard mini QWERTY + live results row)
    private final LinearLayout searchModeContainer;
    private final LinearLayout searchBoxRow;
    private final TextView searchDisplay;
    private final TextView clearSearchBtn;
    private final HorizontalScrollView searchResultsScroll;
    private final LinearLayout searchResultsRow;
    private final TextView searchEmptyHint;
    private final LinearLayout miniKeyboardContainer;

    private Category selectedCategory = Category.SMILEYS;
    private Category lastEmojiCategory = Category.SMILEYS;
    private String currentQuery = "";
    private boolean inSearchMode = false;
    private PopupWindow skinTonePopup;
    private LinearLayout kaomojiRecentSection;
    private LinearLayout kaomojiRecentRow;

    private KeyboardTheme theme = KeyboardTheme.DARK_TEAL;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private boolean borderEnabled = KeyboardPrefs.DEFAULT_BORDER_ENABLED;
    private int keyOpacityPercent = 100;
    private boolean hasPhotoBg = false;

    // Swipe detection state
    private final int touchSlop;
    private final int swipeThresholdPx;
    private float swipeStartX = 0f;
    private float swipeStartY = 0f;
    private boolean trackingSwipe = false;

    public EmojiPanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        this.touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        this.swipeThresholdPx = dp(52);

        setOrientation(VERTICAL);
        setBackgroundColor(PANEL_BG_COLOR);

        // === BROWSE MODE ===
        browseContainer = new LinearLayout(context);
        browseContainer.setOrientation(VERTICAL);

        // 1. Top category icon bar: [search] [recent] [smileys] [nature] [food] [activity] [travel] [objects] [symbols] [flags]
        topCategoryBar = new LinearLayout(context);
        topCategoryBar.setTag("emoji_top_category_bar");
        topCategoryBar.setOrientation(HORIZONTAL);
        topCategoryBar.setGravity(Gravity.CENTER_VERTICAL);
        topCategoryBar.setBackgroundColor(PANEL_TOP_BAR_COLOR);

        FrameLayout searchTab = new FrameLayout(context);
        searchTab.setTag("emoji_search_bar");
        searchTab.setContentDescription(context.getString(R.string.cd_emoji_search));
        searchTab.setClickable(true);
        searchTab.setFocusable(true);
        searchTab.setBackground(createBorderlessRipple());
        searchTabIcon = new OutlineIconView(context, IconKind.SEARCH);
        FrameLayout.LayoutParams sIconLp = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER);
        searchTab.addView(searchTabIcon, sIconLp);
        searchTab.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            enterSearchMode();
        });
        topCategoryBar.addView(searchTab, new LayoutParams(0, dp(42), 1f));

        for (Category cat : EmojiData.TOP_BAR_CATEGORIES) {
            FrameLayout cell = new FrameLayout(context);
            cell.setTag("emoji_tab_" + cat.name().toLowerCase());
            cell.setContentDescription(cat.label);
            cell.setClickable(true);
            cell.setFocusable(true);
            cell.setBackground(createBorderlessRipple());

            OutlineIconView iconView = new OutlineIconView(context, iconKindFor(cat));
            FrameLayout.LayoutParams iLp = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER);
            cell.addView(iconView, iLp);

            View underline = new View(context);
            underline.setBackgroundColor(theme.accentColor);
            underline.setVisibility(INVISIBLE);
            FrameLayout.LayoutParams uLp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(3), Gravity.BOTTOM);
            uLp.setMargins(dp(5), 0, dp(5), 0);
            cell.addView(underline, uLp);

            cell.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                selectCategory(cat);
            });

            topCategoryBar.addView(cell, new LayoutParams(0, dp(42), 1f));
            tabContainers.put(cat, cell);
            tabIcons.put(cat, iconView);
            tabUnderlines.put(cat, underline);
        }

        browseContainer.addView(topCategoryBar, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(42)));

        topDivider = new View(context);
        topDivider.setBackgroundColor(Color.parseColor("#1E2530"));
        browseContainer.addView(topDivider, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        // 2. Vertical scrolling 9-column emoji grid with horizontal swipe-to-change-category
        gridScroll = new ScrollView(context) {
            @Override
            public boolean dispatchTouchEvent(MotionEvent ev) {
                if (handleGridSwipeEvent(ev)) {
                    return true;
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        gridScroll.setTag("emoji_grid_scroll");
        gridScroll.setVerticalScrollBarEnabled(true);
        gridScroll.setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);

        gridContainer = new LinearLayout(context);
        gridContainer.setTag("emoji_grid_container");
        gridContainer.setOrientation(VERTICAL);
        gridContainer.setPadding(dp(2), dp(4), dp(2), dp(6));
        gridScroll.addView(gridContainer, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        browseContainer.addView(gridScroll, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        bottomDivider = new View(context);
        bottomDivider.setBackgroundColor(Color.parseColor("#1E2530"));
        browseContainer.addView(bottomDivider, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        // 3. Bottom bar: [ABC teal] [😊 teal] [kaomoji] [GIF] [⌫ teal]
        bottomBar = new LinearLayout(context);
        bottomBar.setTag("emoji_bottom_bar");
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(PANEL_TOP_BAR_COLOR);
        bottomBar.setPadding(dp(4), 0, dp(4), 0);

        abcBtn = createBottomTextButton("ABC", "emoji_abc_button", 15, true);
        abcBtn.setTextColor(theme.accentColor);
        abcBtn.setOnClickListener(v -> {
            dismissSkinTonePopup();
            listener.onHapticFeedback(v);
            listener.onCloseRequested();
        });
        bottomBar.addView(abcBtn, new LayoutParams(0, dp(46), 1.3f));

        emojiModeBtn = createBottomTextButton("😊", "emoji_mode_smileys_button", 19, false);
        emojiModeBtn.setContentDescription(Category.SMILEYS.label);
        emojiModeBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            if (selectedCategory == Category.KAOMOJI) {
                selectCategory(lastEmojiCategory != Category.KAOMOJI ? lastEmojiCategory : getDefaultCategory());
            } else {
                selectCategory(getDefaultCategory());
            }
        });
        bottomBar.addView(emojiModeBtn, new LayoutParams(0, dp(46), 1f));

        kaomojiBtn = createBottomTextButton("kaomoji", "emoji_kaomoji_button", 12, true);
        kaomojiBtn.setText(R.string.emoji_kaomoji_tab);
        kaomojiBtn.setContentDescription(context.getString(R.string.cd_emoji_kaomoji));
        kaomojiBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            selectCategory(Category.KAOMOJI);
        });
        bottomBar.addView(kaomojiBtn, new LayoutParams(0, dp(46), 1.3f));

        gifBtn = createBottomTextButton("GIF", "emoji_gif_button", 12, true);
        gifBtn.setText(R.string.emoji_gif_tab);
        gifBtn.setContentDescription(context.getString(R.string.cd_emoji_gif));
        gifBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            Toast.makeText(getContext(), R.string.emoji_gif_coming_soon, Toast.LENGTH_SHORT).show();
        });
        bottomBar.addView(gifBtn, new LayoutParams(0, dp(46), 1f));

        backspaceBtn = createBottomTextButton("⌫", "emoji_backspace_button", 20, true);
        backspaceBtn.setTextColor(theme.accentColor);
        backspaceBtn.setContentDescription(context.getString(R.string.cd_backspace));
        bottomBar.addView(backspaceBtn, new LayoutParams(0, dp(46), 1.3f));
        listener.onAttachBackspace(backspaceBtn);

        browseContainer.addView(bottomBar, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
        addView(browseContainer, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // === SEARCH MODE (manual mini-QWERTY inside panel, NO EditText focus) ===
        searchModeContainer = new LinearLayout(context);
        searchModeContainer.setTag("emoji_search_mode_container");
        searchModeContainer.setOrientation(VERTICAL);
        searchModeContainer.setPadding(dp(4), dp(4), dp(4), dp(4));
        searchModeContainer.setVisibility(GONE);

        searchBoxRow = new LinearLayout(context);
        searchBoxRow.setOrientation(HORIZONTAL);
        searchBoxRow.setGravity(Gravity.CENTER_VERTICAL);
        searchBoxRow.setPadding(dp(10), dp(2), dp(6), dp(2));
        searchBoxRow.setMinimumHeight(dp(38));
        searchBoxRow.setBackground(createSearchBoxBg());

        TextView sIcon = new TextView(context);
        sIcon.setText("⌕");
        sIcon.setTextColor(theme.accentColor);
        sIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        sIcon.setPadding(0, 0, dp(6), 0);
        searchBoxRow.addView(sIcon);

        searchDisplay = new TextView(context);
        searchDisplay.setTag("emoji_search_input");
        searchDisplay.setTextColor(theme.keyTextColor);
        searchDisplay.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        searchDisplay.setSingleLine(true);
        searchDisplay.setGravity(Gravity.CENTER_VERTICAL);
        searchDisplay.setPadding(dp(2), dp(6), dp(2), dp(6));
        searchBoxRow.addView(searchDisplay, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        clearSearchBtn = new TextView(context);
        clearSearchBtn.setTag("emoji_search_clear");
        clearSearchBtn.setText("✕");
        clearSearchBtn.setTextColor(INACTIVE_ICON_COLOR);
        clearSearchBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        clearSearchBtn.setGravity(Gravity.CENTER);
        clearSearchBtn.setMinWidth(dp(40));
        clearSearchBtn.setMinHeight(dp(36));
        clearSearchBtn.setBackground(createBorderlessRipple());
        clearSearchBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            if (!currentQuery.isEmpty()) {
                setSearchQuery("");
            } else {
                exitSearchMode();
            }
        });
        searchBoxRow.addView(clearSearchBtn);

        LayoutParams sbLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sbLp.setMargins(dp(2), 0, dp(2), dp(4));
        searchModeContainer.addView(searchBoxRow, sbLp);

        searchResultsScroll = new HorizontalScrollView(context);
        searchResultsScroll.setHorizontalScrollBarEnabled(false);
        searchResultsRow = new LinearLayout(context);
        searchResultsRow.setTag("emoji_search_results_row");
        searchResultsRow.setOrientation(HORIZONTAL);
        searchResultsRow.setGravity(Gravity.CENTER_VERTICAL);
        searchResultsRow.setPadding(dp(2), dp(2), dp(2), dp(2));
        searchResultsScroll.addView(searchResultsRow, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        searchModeContainer.addView(searchResultsScroll, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        searchEmptyHint = new TextView(context);
        searchEmptyHint.setText(R.string.emoji_search_empty);
        searchEmptyHint.setTextColor(INACTIVE_ICON_COLOR);
        searchEmptyHint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        searchEmptyHint.setGravity(Gravity.CENTER);
        searchEmptyHint.setVisibility(GONE);
        searchModeContainer.addView(searchEmptyHint, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50)));

        miniKeyboardContainer = new LinearLayout(context);
        miniKeyboardContainer.setTag("emoji_mini_keyboard");
        miniKeyboardContainer.setOrientation(VERTICAL);
        miniKeyboardContainer.setPadding(dp(1), dp(4), dp(1), dp(2));
        searchModeContainer.addView(miniKeyboardContainer, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        addView(searchModeContainer, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        rebuildMiniKeyboard();
        updateSearchDisplayText();
        updateTabStyles();
    }

    private Category getDefaultCategory() {
        List<String> recent = KeyboardPrefs.getRecentEmojis(getContext());
        return recent.isEmpty() ? Category.SMILEYS : Category.RECENT;
    }

    public Category getSelectedCategory() {
        return selectedCategory;
    }

    public void selectCategory(Category cat) {
        if (cat == null) {
            return;
        }
        dismissSkinTonePopup();
        selectedCategory = cat;
        if (cat != Category.KAOMOJI) {
            lastEmojiCategory = cat;
        }
        currentQuery = "";
        updateTabStyles();
        renderCategoryGrid();
        gridScroll.scrollTo(0, 0);
    }

    public void switchCategoryByDelta(int delta) {
        Category[] order = EmojiData.TOP_BAR_CATEGORIES;
        int curIdx = 1; // default smileys
        for (int i = 0; i < order.length; i++) {
            if (order[i] == selectedCategory) {
                curIdx = i;
                break;
            }
        }
        int nextIdx = curIdx + delta;
        if (nextIdx >= 0 && nextIdx < order.length) {
            selectCategory(order[nextIdx]);
        }
    }

    private boolean handleGridSwipeEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                swipeStartX = ev.getX();
                swipeStartY = ev.getY();
                trackingSwipe = true;
                return false;
            case MotionEvent.ACTION_MOVE:
                if (!trackingSwipe) {
                    return false;
                }
                float dx = ev.getX() - swipeStartX;
                float dy = ev.getY() - swipeStartY;
                if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > touchSlop) {
                    // User is scrolling vertically; don't hijack as swipe
                    trackingSwipe = false;
                }
                return false;
            case MotionEvent.ACTION_UP:
                if (trackingSwipe) {
                    float totalDx = ev.getX() - swipeStartX;
                    float totalDy = ev.getY() - swipeStartY;
                    trackingSwipe = false;
                    if (Math.abs(totalDx) > swipeThresholdPx
                            && Math.abs(totalDx) > Math.abs(totalDy) * 1.4f) {
                        if (selectedCategory != Category.KAOMOJI) {
                            switchCategoryByDelta(totalDx < 0 ? 1 : -1);
                            return true;
                        }
                    }
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                trackingSwipe = false;
                return false;
            default:
                return false;
        }
    }

    public boolean isInSearchMode() {
        return inSearchMode;
    }

    public String getSearchQuery() {
        return currentQuery;
    }

    public void enterSearchMode() {
        dismissSkinTonePopup();
        inSearchMode = true;
        browseContainer.setVisibility(GONE);
        searchModeContainer.setVisibility(VISIBLE);
        searchTabIcon.setIconColor(theme.accentColor);
        searchBoxRow.setBackground(createSearchBoxBg());
        updateSearchDisplayText();
        renderSearchResultsStrip();
    }

    public void exitSearchMode() {
        inSearchMode = false;
        searchModeContainer.setVisibility(GONE);
        browseContainer.setVisibility(VISIBLE);
        searchTabIcon.setIconColor(INACTIVE_ICON_COLOR);
        updateTabStyles();
        renderCategoryGrid();
    }

    public void setSearchQuery(String query) {
        currentQuery = query != null ? query : "";
        updateSearchDisplayText();
        if (inSearchMode) {
            renderSearchResultsStrip();
        } else {
            renderCategoryGrid();
            gridScroll.scrollTo(0, 0);
        }
    }

    public void appendSearchChar(String ch) {
        if (ch == null || ch.isEmpty()) {
            return;
        }
        currentQuery = currentQuery + ch;
        updateSearchDisplayText();
        renderSearchResultsStrip();
    }

    public void deleteSearchChar() {
        if (!currentQuery.isEmpty()) {
            int lastIdx = currentQuery.offsetByCodePoints(currentQuery.length(), -1);
            currentQuery = currentQuery.substring(0, lastIdx);
            updateSearchDisplayText();
            renderSearchResultsStrip();
        }
    }

    private void updateSearchDisplayText() {
        if (currentQuery.isEmpty()) {
            searchDisplay.setText(R.string.emoji_search_hint);
            searchDisplay.setTextColor(INACTIVE_ICON_COLOR);
        } else {
            searchDisplay.setText(currentQuery + "|");
            searchDisplay.setTextColor(Color.WHITE);
        }
    }

    private void rebuildMiniKeyboard() {
        miniKeyboardContainer.removeAllViews();
        int keyRadius = dp(Math.min(8, Math.max(5, cornerRadiusDp)));

        addMiniLetterRow(SEARCH_ROW_1, keyRadius, false, false);
        addMiniLetterRow(SEARCH_ROW_2, keyRadius, true, false);
        addMiniLetterRow(SEARCH_ROW_3, keyRadius, false, true);

        LinearLayout bottom = new LinearLayout(getContext());
        bottom.setOrientation(HORIZONTAL);
        LayoutParams bottomLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        bottomLp.setMargins(0, dp(2), 0, dp(1));

        TextView btnClose = createMiniKey(getContext().getString(R.string.emoji_search_close),
                "emoji_search_close", theme.accentColor, theme.accentTextColor, keyRadius, 12);
        btnClose.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            exitSearchMode();
        });
        LayoutParams closeLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.8f);
        closeLp.setMargins(dp(2), 0, dp(2), 0);
        bottom.addView(btnClose, closeLp);

        TextView btnSpace = createMiniKey(getContext().getString(R.string.emoji_search_space),
                "emoji_search_space", Color.parseColor("#1D2430"), Color.parseColor("#AEB8C8"), keyRadius, 12);
        btnSpace.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            appendSearchChar(" ");
        });
        LayoutParams spaceLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 3.8f);
        spaceLp.setMargins(dp(2), 0, dp(2), 0);
        bottom.addView(btnSpace, spaceLp);

        TextView btnClear = createMiniKey("✕",
                "emoji_search_mini_clear", Color.parseColor("#18202B"), Color.WHITE, keyRadius, 14);
        btnClear.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            setSearchQuery("");
        });
        LayoutParams clearLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.4f);
        clearLp.setMargins(dp(2), 0, dp(2), 0);
        bottom.addView(btnClear, clearLp);

        miniKeyboardContainer.addView(bottom, bottomLp);
    }

    private void addMiniLetterRow(String[] letters, int keyRadius, boolean indent, boolean withBackspace) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(HORIZONTAL);
        LayoutParams rowLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        rowLp.setMargins(0, dp(2), 0, dp(2));

        if (indent) {
            row.addView(new View(getContext()), new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.5f));
        }

        for (String letter : letters) {
            TextView key = createMiniKey(letter, "emoji_search_key_" + letter,
                    Color.parseColor("#1D2430"), Color.WHITE, keyRadius, 16);
            key.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                appendSearchChar(letter);
            });
            LayoutParams kLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            kLp.setMargins(dp(2), 0, dp(2), 0);
            row.addView(key, kLp);
        }

        if (indent) {
            row.addView(new View(getContext()), new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 0.5f));
        }

        if (withBackspace) {
            TextView del = createMiniKey("⌫", "emoji_search_backspace",
                    Color.parseColor("#18202B"), theme.accentColor, keyRadius, 16);
            del.setContentDescription(getContext().getString(R.string.cd_backspace));
            del.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                deleteSearchChar();
            });
            LayoutParams dLp = new LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.6f);
            dLp.setMargins(dp(2), 0, dp(2), 0);
            row.addView(del, dLp);
        }

        miniKeyboardContainer.addView(row, rowLp);
    }

    private TextView createMiniKey(String label, String tag, int bgColor, int textColor,
                                   int radiusPx, int textSizeSp) {
        TextView tv = new TextView(getContext());
        tv.setTag(tag);
        tv.setText(label);
        tv.setTextColor(textColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setBackground(createThemedRect(bgColor, radiusPx, false));
        tv.setClickable(true);
        tv.setFocusable(true);
        return tv;
    }

    private TextView createBottomTextButton(String label, String tag, int textSizeSp, boolean bold) {
        TextView tv = new TextView(getContext());
        tv.setTag(tag);
        tv.setText(label);
        tv.setTextColor(INACTIVE_ICON_COLOR);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSizeSp);
        if (bold) {
            tv.setTypeface(Typeface.DEFAULT_BOLD);
        }
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setMinHeight(dp(46));
        tv.setClickable(true);
        tv.setFocusable(true);
        tv.setBackground(createBorderlessRipple());
        return tv;
    }

    private void renderSearchResultsStrip() {
        searchResultsRow.removeAllViews();
        String trimmed = currentQuery.trim();
        List<String> items;
        if (trimmed.isEmpty()) {
            items = new ArrayList<>(KeyboardPrefs.getRecentEmojis(getContext()));
            for (String e : new String[]{"😀", "😂", "😍", "❤️", "👍", "🔥", "😭", "🥰", "🙏", "🎉"}) {
                if (!items.contains(e)) {
                    items.add(e);
                }
            }
        } else {
            items = EmojiData.search(trimmed);
        }

        if (items.isEmpty()) {
            searchResultsScroll.setVisibility(GONE);
            searchEmptyHint.setVisibility(VISIBLE);
            return;
        }
        searchEmptyHint.setVisibility(GONE);
        searchResultsScroll.setVisibility(VISIBLE);

        for (String item : items) {
            boolean isKaomoji = EmojiData.isKaomoji(item) || (item.length() > 4 && isAsciiLike(item));
            TextView tv = new TextView(getContext());
            tv.setText(item);
            tv.setSingleLine(true);
            tv.setGravity(Gravity.CENTER);
            if (isKaomoji) {
                tv.setTextColor(KaomojiStickerHelper.FACE_TEXT_COLOR);
                tv.setTypeface(Typeface.DEFAULT_BOLD);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, item.length() > 14 ? 11 : 13);
                tv.setPadding(dp(12), dp(2), dp(12), dp(2));
                tv.setMinWidth(dp(72));
                tv.setBackground(createKaomojiPillDrawable());
                tv.setOnClickListener(v -> {
                    listener.onHapticFeedback(v);
                    KeyboardPrefs.recordRecentKaomoji(getContext(), item);
                    listener.onKaomojiStickerSelected(item);
                });
                tv.setOnLongClickListener(v -> {
                    listener.onHapticFeedback(v);
                    KeyboardPrefs.recordRecentKaomoji(getContext(), item);
                    listener.onKaomojiTextSelected(item);
                    Toast.makeText(getContext(), R.string.kaomoji_inserted_as_text, Toast.LENGTH_SHORT).show();
                    return true;
                });
                LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(40));
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                searchResultsRow.addView(tv, lp);
            } else {
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
                tv.setPadding(dp(6), 0, dp(6), 0);
                tv.setMinWidth(dp(44));
                tv.setBackground(createBorderlessRipple());
                tv.setOnClickListener(v -> {
                    listener.onHapticFeedback(v);
                    KeyboardPrefs.recordRecentEmoji(getContext(), item);
                    listener.onEmojiSelected(item);
                });
                LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(46));
                lp.setMargins(dp(1), 0, dp(1), 0);
                searchResultsRow.addView(tv, lp);
            }
        }
        searchResultsScroll.scrollTo(0, 0);
    }

    public void applyThemeStyle(KeyboardTheme newTheme, int cornerRadiusDp,
                                boolean borderEnabled, int keyOpacityPercent, boolean hasPhotoBg) {
        this.theme = newTheme != null ? newTheme : KeyboardTheme.DARK_TEAL;
        this.cornerRadiusDp = cornerRadiusDp;
        this.borderEnabled = borderEnabled;
        this.keyOpacityPercent = keyOpacityPercent;
        this.hasPhotoBg = hasPhotoBg;

        int bg = hasPhotoBg ? KeyboardTheme.applyOpacity(PANEL_BG_COLOR, 82) : PANEL_BG_COLOR;
        int barBg = hasPhotoBg ? KeyboardTheme.applyOpacity(PANEL_TOP_BAR_COLOR, 88) : PANEL_TOP_BAR_COLOR;
        setBackgroundColor(bg);
        topCategoryBar.setBackgroundColor(barBg);
        bottomBar.setBackgroundColor(barBg);

        abcBtn.setTextColor(this.theme.accentColor);
        backspaceBtn.setTextColor(this.theme.accentColor);
        searchBoxRow.setBackground(createSearchBoxBg());
        rebuildMiniKeyboard();
        updateTabStyles();
        if (getVisibility() == VISIBLE) {
            if (inSearchMode) {
                renderSearchResultsStrip();
            } else {
                renderCategoryGrid();
            }
        }
    }

    public void openAndRefresh() {
        dismissSkinTonePopup();
        inSearchMode = false;
        currentQuery = "";
        searchModeContainer.setVisibility(GONE);
        browseContainer.setVisibility(VISIBLE);
        searchTabIcon.setIconColor(INACTIVE_ICON_COLOR);
        // Default open tab: RECENT if exists, else SMILEYS
        selectedCategory = getDefaultCategory();
        if (selectedCategory != Category.KAOMOJI) {
            lastEmojiCategory = selectedCategory;
        }
        updateSearchDisplayText();
        updateTabStyles();
        renderCategoryGrid();
        gridScroll.scrollTo(0, 0);
    }

    public void dismissSkinTonePopup() {
        if (skinTonePopup != null && skinTonePopup.isShowing()) {
            skinTonePopup.dismiss();
        }
        skinTonePopup = null;
    }

    private void updateTabStyles() {
        int accent = theme.accentColor;
        for (Map.Entry<Category, OutlineIconView> entry : tabIcons.entrySet()) {
            Category cat = entry.getKey();
            boolean active = (cat == selectedCategory);
            entry.getValue().setIconColor(active ? accent : INACTIVE_ICON_COLOR);
            View underline = tabUnderlines.get(cat);
            if (underline != null) {
                underline.setBackgroundColor(accent);
                underline.setVisibility(active ? VISIBLE : INVISIBLE);
            }
        }
        // Bottom bar active tint
        if (selectedCategory == Category.KAOMOJI) {
            kaomojiBtn.setTextColor(accent);
            emojiModeBtn.setAlpha(0.55f);
        } else {
            kaomojiBtn.setTextColor(INACTIVE_ICON_COLOR);
            emojiModeBtn.setAlpha(1f);
        }
        gifBtn.setTextColor(INACTIVE_ICON_COLOR);
    }

    private void renderCategoryGrid() {
        gridContainer.removeAllViews();
        kaomojiRecentSection = null;
        kaomojiRecentRow = null;

        if (selectedCategory == Category.KAOMOJI) {
            renderKaomojiStickerPanel();
            return;
        }

        List<String> items = new ArrayList<>();
        if (selectedCategory == Category.RECENT) {
            items.addAll(KeyboardPrefs.getRecentEmojis(getContext()));
        } else {
            for (String e : EmojiData.getEmojisForCategory(selectedCategory)) {
                items.add(e);
            }
        }

        if (items.isEmpty()) {
            addEmptyMessage(getContext().getString(R.string.emoji_recent_empty));
            return;
        }

        addItemsGrid(items, GRID_COLUMNS, false);
    }

    private void renderKaomojiStickerPanel() {
        // Subtle tip line so users know tap sends sticker and long-press inserts text
        TextView hint = new TextView(getContext());
        hint.setTag("kaomoji_sticker_hint");
        hint.setText(R.string.kaomoji_hint_sticker);
        hint.setTextColor(INACTIVE_ICON_COLOR);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(dp(8), dp(2), dp(8), dp(4));
        gridContainer.addView(hint, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Recent kaomoji row on top (shown when history exists, updates live without losing scroll)
        kaomojiRecentSection = new LinearLayout(getContext());
        kaomojiRecentSection.setTag("kaomoji_recent_section");
        kaomojiRecentSection.setOrientation(VERTICAL);

        TextView recentHeader = createKaomojiSectionHeader(
                getContext().getString(R.string.kaomoji_recent_header),
                "kaomoji_header_recent"
        );
        kaomojiRecentSection.addView(recentHeader);

        HorizontalScrollView recentScroll = new HorizontalScrollView(getContext());
        recentScroll.setHorizontalScrollBarEnabled(false);
        kaomojiRecentRow = new LinearLayout(getContext());
        kaomojiRecentRow.setTag("kaomoji_recent_row");
        kaomojiRecentRow.setOrientation(HORIZONTAL);
        kaomojiRecentRow.setGravity(Gravity.CENTER_VERTICAL);
        kaomojiRecentRow.setPadding(dp(4), dp(2), dp(4), dp(6));
        recentScroll.addView(kaomojiRecentRow, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        kaomojiRecentSection.addView(recentScroll, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        gridContainer.addView(kaomojiRecentSection, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        refreshKaomojiRecentRow();

        // Categorized 3-column sticker pill grids
        for (EmojiData.KaomojiGroup group : EmojiData.KAOMOJI_GROUPS) {
            TextView header = createKaomojiSectionHeader(
                    getContext().getString(group.titleResId),
                    "kaomoji_header_" + group.id
            );
            gridContainer.addView(header);
            addKaomojiStickerGrid(group.items);
        }
    }

    private void refreshKaomojiRecentRow() {
        if (kaomojiRecentSection == null || kaomojiRecentRow == null) {
            return;
        }
        List<String> recent = KeyboardPrefs.getRecentKaomoji(getContext());
        if (recent.isEmpty()) {
            kaomojiRecentSection.setVisibility(GONE);
            kaomojiRecentRow.removeAllViews();
            return;
        }
        kaomojiRecentSection.setVisibility(VISIBLE);
        kaomojiRecentRow.removeAllViews();
        for (final String kaomoji : recent) {
            TextView pill = createKaomojiPillCell(kaomoji, "kaomoji_recent_pill", dp(48));
            pill.setMinWidth(dp(92));
            pill.setPadding(dp(14), dp(6), dp(14), dp(6));
            LayoutParams lp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
            lp.setMargins(dp(4), dp(2), dp(4), dp(2));
            kaomojiRecentRow.addView(pill, lp);
        }
    }

    private TextView createKaomojiSectionHeader(String title, String tag) {
        TextView header = new TextView(getContext());
        header.setTag(tag);
        header.setText(title);
        header.setTextColor(Color.parseColor("#80CBC4"));
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setPadding(dp(10), dp(8), dp(10), dp(3));
        return header;
    }

    private void addKaomojiStickerGrid(String[] items) {
        int columns = 3;
        int total = items.length;
        int rows = (int) Math.ceil(total / (double) columns);
        int cellHeight = dp(56);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(4), 0, dp(4), 0);
            LayoutParams rowLp = new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, dp(3), 0, dp(3));

            for (int c = 0; c < columns; c++) {
                int idx = r * columns + c;
                if (idx < total) {
                    TextView pill = createKaomojiPillCell(items[idx], "kaomoji_sticker_cell", cellHeight);
                    LayoutParams lp = new LayoutParams(0, cellHeight, 1f);
                    lp.setMargins(dp(4), 0, dp(4), 0);
                    row.addView(pill, lp);
                } else {
                    LayoutParams lp = new LayoutParams(0, cellHeight, 1f);
                    lp.setMargins(dp(4), 0, dp(4), 0);
                    row.addView(new View(getContext()), lp);
                }
            }
            gridContainer.addView(row, rowLp);
        }
    }

    private TextView createKaomojiPillCell(final String kaomoji, String tag, int heightPx) {
        TextView pill = new TextView(getContext());
        pill.setTag(tag);
        pill.setText(kaomoji);
        pill.setContentDescription(kaomoji);
        pill.setTextColor(KaomojiStickerHelper.FACE_TEXT_COLOR);
        pill.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        pill.setGravity(Gravity.CENTER);
        pill.setMaxLines(1);
        pill.setSingleLine(true);
        pill.setIncludeFontPadding(false);
        pill.setMinHeight(heightPx);
        pill.setPadding(dp(8), dp(6), dp(8), dp(6));
        int baseSp = kaomoji.length() > 14 ? 11 : (kaomoji.length() > 9 ? 13 : 14);
        pill.setTextSize(TypedValue.COMPLEX_UNIT_SP, baseSp);
        try {
            TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
                    pill, 8, baseSp, 1, TypedValue.COMPLEX_UNIT_SP);
        } catch (Throwable ignored) {
        }
        pill.setBackground(createKaomojiPillDrawable());
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setOnClickListener(v -> {
            dismissSkinTonePopup();
            listener.onHapticFeedback(v);
            KeyboardPrefs.recordRecentKaomoji(getContext(), kaomoji);
            refreshKaomojiRecentRow();
            listener.onKaomojiStickerSelected(kaomoji);
        });
        pill.setOnLongClickListener(v -> {
            dismissSkinTonePopup();
            listener.onHapticFeedback(v);
            KeyboardPrefs.recordRecentKaomoji(getContext(), kaomoji);
            refreshKaomojiRecentRow();
            listener.onKaomojiTextSelected(kaomoji);
            Toast.makeText(getContext(), R.string.kaomoji_inserted_as_text, Toast.LENGTH_SHORT).show();
            return true;
        });
        return pill;
    }

    private Drawable createKaomojiPillDrawable() {
        GradientDrawable pillBg = new GradientDrawable();
        pillBg.setShape(GradientDrawable.RECTANGLE);
        pillBg.setCornerRadius(dp(24));
        pillBg.setColor(KaomojiStickerHelper.PILL_FILL_COLOR);
        pillBg.setStroke(dp(1), KaomojiStickerHelper.PILL_BORDER_COLOR);
        return new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#3300897B")),
                pillBg,
                pillBg
        );
    }

    private void addEmptyMessage(String text) {
        TextView empty = new TextView(getContext());
        empty.setText(text);
        empty.setTextColor(INACTIVE_ICON_COLOR);
        empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(dp(16), dp(40), dp(16), dp(40));
        gridContainer.addView(empty);
    }

    private void addItemsGrid(List<String> items, int columns, boolean isKaomoji) {
        int total = items.size();
        int rows = (int) Math.ceil(total / (double) columns);
        int cellHeight = dp(isKaomoji ? 42 : 44);

        for (int r = 0; r < rows; r++) {
            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setGravity(Gravity.CENTER);
            LayoutParams rowLp = new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.setMargins(0, dp(isKaomoji ? 2 : 1), 0, dp(isKaomoji ? 2 : 1));

            for (int c = 0; c < columns; c++) {
                int idx = r * columns + c;
                if (idx < total) {
                    final String emoji = items.get(idx);
                    TextView btn = new TextView(getContext());
                    btn.setText(emoji);
                    btn.setTextColor(Color.WHITE);
                    btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, isKaomoji ? 12 : EMOJI_TEXT_SIZE_SP);
                    btn.setSingleLine(true);
                    btn.setIncludeFontPadding(false);
                    btn.setGravity(Gravity.CENTER);
                    btn.setMinHeight(cellHeight);
                    btn.setBackground(createBorderlessRipple());
                    btn.setOnClickListener(v -> {
                        dismissSkinTonePopup();
                        listener.onHapticFeedback(v);
                        KeyboardPrefs.recordRecentEmoji(getContext(), emoji);
                        listener.onEmojiSelected(emoji);
                    });
                    if (!isKaomoji) {
                        btn.setOnLongClickListener(v -> {
                            String[] variants = EmojiData.getSkinToneVariants(emoji);
                            if (variants.length > 0) {
                                listener.onHapticFeedback(v);
                                showSkinTonePopup(v, variants);
                                return true;
                            }
                            return false;
                        });
                    }
                    LayoutParams lp = new LayoutParams(0, cellHeight, 1f);
                    row.addView(btn, lp);
                } else {
                    row.addView(new View(getContext()), new LayoutParams(0, cellHeight, 1f));
                }
            }
            gridContainer.addView(row, rowLp);
        }
    }

    private void showSkinTonePopup(View anchor, String[] variants) {
        dismissSkinTonePopup();
        LinearLayout strip = new LinearLayout(getContext());
        strip.setOrientation(HORIZONTAL);
        strip.setGravity(Gravity.CENTER_VERTICAL);
        strip.setPadding(dp(6), dp(4), dp(6), dp(4));

        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.parseColor("#1E2633"));
        bg.setStroke(dp(1), theme.accentColor);
        strip.setBackground(bg);

        PopupWindow popup = new PopupWindow(strip,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                false);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setElevation(dp(8));

        for (String variant : variants) {
            TextView tv = new TextView(getContext());
            tv.setText(variant);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 28);
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(4), dp(2), dp(4), dp(2));
            tv.setMinWidth(dp(42));
            tv.setMinHeight(dp(42));
            tv.setBackground(createBorderlessRipple());
            tv.setOnClickListener(v -> {
                listener.onHapticFeedback(v);
                KeyboardPrefs.recordRecentEmoji(getContext(), variant);
                listener.onEmojiSelected(variant);
                dismissSkinTonePopup();
            });
            strip.addView(tv);
        }

        strip.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int popupW = strip.getMeasuredWidth();
        int popupH = strip.getMeasuredHeight();
        int xOff = -(popupW - anchor.getWidth()) / 2;
        int yOff = -anchor.getHeight() - popupH - dp(6);
        try {
            popup.showAsDropDown(anchor, xOff, yOff);
            skinTonePopup = popup;
        } catch (Exception ignored) {
            skinTonePopup = null;
        }
    }

    private boolean isAsciiLike(String s) {
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch < 128) {
                return true;
            }
        }
        return false;
    }

    private Drawable createSearchBoxBg() {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(12));
        bg.setColor(Color.parseColor("#18202B"));
        bg.setStroke(dp(1), theme.accentColor);
        return bg;
    }

    private Drawable createThemedRect(int color, int radiusPx, boolean withBorder) {
        int fill = hasPhotoBg ? KeyboardTheme.applyOpacity(color, Math.max(82, keyOpacityPercent)) : color;
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(fill);
        if (withBorder) {
            bg.setStroke(dp(1), theme.keyBorderColor);
        }
        return new RippleDrawable(ColorStateList.valueOf(KeyboardTheme.rippleColor(theme)), bg, bg);
    }

    private Drawable createBorderlessRipple() {
        return new RippleDrawable(
                ColorStateList.valueOf(KeyboardTheme.applyOpacity(theme.accentColor, 28)),
                null,
                null);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private enum IconKind {
        SEARCH, RECENT, SMILEYS, NATURE, FOOD, ACTIVITY, TRAVEL, OBJECTS, SYMBOLS, FLAGS
    }

    private static IconKind iconKindFor(Category cat) {
        switch (cat) {
            case RECENT:
                return IconKind.RECENT;
            case SMILEYS:
                return IconKind.SMILEYS;
            case NATURE:
                return IconKind.NATURE;
            case FOOD:
                return IconKind.FOOD;
            case ACTIVITY:
                return IconKind.ACTIVITY;
            case TRAVEL:
                return IconKind.TRAVEL;
            case OBJECTS:
                return IconKind.OBJECTS;
            case SYMBOLS:
                return IconKind.SYMBOLS;
            case FLAGS:
                return IconKind.FLAGS;
            default:
                return IconKind.SMILEYS;
        }
    }

    /**
     * Lightweight crisp outline vector icons drawn via Canvas so top category tabs
     * match Ridmik's monochrome gray outline -> teal active style on all Android APIs.
     */
    private static final class OutlineIconView extends View {
        private final IconKind kind;
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF rect = new RectF();

        OutlineIconView(Context context, IconKind kind) {
            super(context);
            this.kind = kind;
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeCap(Paint.Cap.ROUND);
            strokePaint.setStrokeJoin(Paint.Join.ROUND);
            strokePaint.setColor(INACTIVE_ICON_COLOR);
        }

        void setIconColor(int color) {
            strokePaint.setColor(color);
            invalidate();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float s = Math.min(w, h);
            float sw = Math.max(1.8f, s * 0.088f);
            strokePaint.setStrokeWidth(sw);
            float cx = w / 2f;
            float cy = h / 2f;
            float r = s * 0.36f;

            path.reset();
            switch (kind) {
                case SEARCH:
                    canvas.drawCircle(cx - s * 0.05f, cy - s * 0.05f, r * 0.78f, strokePaint);
                    canvas.drawLine(cx + r * 0.42f, cy + r * 0.42f, cx + r * 0.98f, cy + r * 0.98f, strokePaint);
                    break;
                case RECENT:
                    canvas.drawCircle(cx, cy, r, strokePaint);
                    canvas.drawLine(cx, cy - r * 0.5f, cx, cy, strokePaint);
                    canvas.drawLine(cx, cy, cx + r * 0.42f, cy + r * 0.25f, strokePaint);
                    break;
                case SMILEYS:
                    canvas.drawCircle(cx, cy, r, strokePaint);
                    canvas.drawPoint(cx - r * 0.34f, cy - r * 0.18f, strokePaint);
                    canvas.drawPoint(cx + r * 0.34f, cy - r * 0.18f, strokePaint);
                    rect.set(cx - r * 0.48f, cy - r * 0.1f, cx + r * 0.48f, cy + r * 0.52f);
                    canvas.drawArc(rect, 20f, 140f, false, strokePaint);
                    break;
                case NATURE:
                    // Outline flower petals + center
                    for (int i = 0; i < 5; i++) {
                        double ang = Math.toRadians(i * 72 - 90);
                        float px = cx + (float) Math.cos(ang) * r * 0.5f;
                        float py = cy + (float) Math.sin(ang) * r * 0.5f;
                        canvas.drawCircle(px, py, r * 0.32f, strokePaint);
                    }
                    canvas.drawCircle(cx, cy, r * 0.2f, strokePaint);
                    break;
                case FOOD:
                    // Outline birthday cake with candle
                    rect.set(cx - r * 0.85f, cy - r * 0.05f, cx + r * 0.85f, cy + r * 0.8f);
                    canvas.drawRoundRect(rect, r * 0.18f, r * 0.18f, strokePaint);
                    canvas.drawLine(cx, cy - r * 0.05f, cx, cy - r * 0.55f, strokePaint);
                    canvas.drawCircle(cx, cy - r * 0.78f, r * 0.14f, strokePaint);
                    canvas.drawLine(cx - r * 0.82f, cy + r * 0.35f, cx + r * 0.82f, cy + r * 0.35f, strokePaint);
                    break;
                case ACTIVITY:
                    // Basketball outline
                    canvas.drawCircle(cx, cy, r, strokePaint);
                    canvas.drawLine(cx - r, cy, cx + r, cy, strokePaint);
                    canvas.drawLine(cx, cy - r, cx, cy + r, strokePaint);
                    rect.set(cx - r * 0.55f, cy - r * 0.95f, cx + r * 0.55f, cy + r * 0.95f);
                    canvas.drawOval(rect, strokePaint);
                    break;
                case TRAVEL:
                    // Car outline
                    path.moveTo(cx - r * 0.88f, cy + r * 0.15f);
                    path.lineTo(cx - r * 0.6f, cy - r * 0.5f);
                    path.lineTo(cx + r * 0.6f, cy - r * 0.5f);
                    path.lineTo(cx + r * 0.88f, cy + r * 0.15f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    rect.set(cx - r * 0.95f, cy + r * 0.1f, cx + r * 0.95f, cy + r * 0.6f);
                    canvas.drawRoundRect(rect, r * 0.18f, r * 0.18f, strokePaint);
                    canvas.drawCircle(cx - r * 0.52f, cy + r * 0.7f, r * 0.2f, strokePaint);
                    canvas.drawCircle(cx + r * 0.52f, cy + r * 0.7f, r * 0.2f, strokePaint);
                    break;
                case OBJECTS:
                    // Crown outline
                    path.moveTo(cx - r * 0.9f, cy + r * 0.65f);
                    path.lineTo(cx - r * 0.95f, cy - r * 0.35f);
                    path.lineTo(cx - r * 0.35f, cy + r * 0.1f);
                    path.lineTo(cx, cy - r * 0.62f);
                    path.lineTo(cx + r * 0.35f, cy + r * 0.1f);
                    path.lineTo(cx + r * 0.95f, cy - r * 0.35f);
                    path.lineTo(cx + r * 0.9f, cy + r * 0.65f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                case SYMBOLS:
                    // Triangle outline
                    path.moveTo(cx, cy - r * 0.85f);
                    path.lineTo(cx + r * 0.92f, cy + r * 0.72f);
                    path.lineTo(cx - r * 0.92f, cy + r * 0.72f);
                    path.close();
                    canvas.drawPath(path, strokePaint);
                    break;
                case FLAGS:
                    // Flag on pole outline
                    canvas.drawLine(cx - r * 0.55f, cy - r * 0.85f, cx - r * 0.55f, cy + r * 0.9f, strokePaint);
                    path.moveTo(cx - r * 0.55f, cy - r * 0.8f);
                    path.lineTo(cx + r * 0.82f, cy - r * 0.35f);
                    path.lineTo(cx - r * 0.55f, cy + r * 0.15f);
                    canvas.drawPath(path, strokePaint);
                    break;
            }
        }
    }
}
