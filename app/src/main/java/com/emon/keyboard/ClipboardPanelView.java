package com.emon.keyboard;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.emon.keyboard.KeyboardPrefs.ClipboardItem;

import java.util.List;

/**
 * Scrollable Clipboard History panel embedded inside MyKeyboardService.
 * Supports:
 * - Last 20 copied items with pinned items pinned on top
 * - Tap item to paste
 * - Long press item to reveal inline Pin/Unpin, Delete, and Cancel actions
 * - Clear All button
 * - ABC button to return to keyboard
 */
public class ClipboardPanelView extends LinearLayout {

    public interface Listener {
        void onPasteText(String text);
        void onCloseRequested();
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private final LinearLayout itemsContainer;
    private final TextView emptyView;
    private final LinearLayout actionBar;
    private final TextView actionItemPreview;
    private final TextView btnActionPin;
    private final TextView btnActionDelete;
    private String selectedTextForAction = null;
    private boolean selectedIsPinned = false;

    public ClipboardPanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setBackgroundColor(Color.parseColor("#FF13161C"));
        setPadding(dp(6), dp(4), dp(6), dp(4));

        // Header bar: title + hint + Clear All
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(6), dp(4), dp(6), dp(4));

        LinearLayout titleCol = new LinearLayout(context);
        titleCol.setOrientation(VERTICAL);

        TextView title = new TextView(context);
        title.setText(R.string.clipboard_title);
        title.setTextColor(Color.parseColor("#FFF8FAFC"));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleCol.addView(title);

        TextView hint = new TextView(context);
        hint.setText(R.string.clipboard_hint);
        hint.setTextColor(Color.parseColor("#FF94A3B8"));
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10);
        titleCol.addView(hint);

        header.addView(titleCol, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView clearAllBtn = createChipButton(
                context.getString(R.string.clipboard_clear_all),
                Color.parseColor("#FF2A303C"),
                Color.parseColor("#FFF87171"),
                dp(8)
        );
        clearAllBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            selectedTextForAction = null;
            KeyboardPrefs.clearRecentClipboardHistory(context);
            refresh();
        });
        header.addView(clearAllBtn);

        addView(header, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Inline action bar for long-pressed item (IME-safe without AlertDialog window token issues)
        actionBar = new LinearLayout(context);
        actionBar.setOrientation(HORIZONTAL);
        actionBar.setGravity(Gravity.CENTER_VERTICAL);
        actionBar.setPadding(dp(8), dp(6), dp(8), dp(6));
        actionBar.setBackground(createRoundedRect(
                Color.parseColor("#FF1F2937"),
                Color.parseColor("#FF2DD4BF"),
                dp(10)
        ));
        LayoutParams actionLp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        actionLp.setMargins(dp(4), dp(2), dp(4), dp(6));
        actionBar.setVisibility(GONE);

        actionItemPreview = new TextView(context);
        actionItemPreview.setTextColor(Color.parseColor("#FFE2E8F0"));
        actionItemPreview.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        actionItemPreview.setSingleLine(true);
        actionItemPreview.setEllipsize(TextUtils.TruncateAt.END);
        actionBar.addView(actionItemPreview, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        btnActionPin = createChipButton(
                context.getString(R.string.clipboard_pin),
                Color.parseColor("#FF0F766E"),
                Color.parseColor("#FFF8FAFC"),
                dp(8)
        );
        btnActionPin.setOnClickListener(v -> {
            if (selectedTextForAction != null) {
                listener.onHapticFeedback(v);
                KeyboardPrefs.togglePinClipboardItem(context, selectedTextForAction);
                selectedTextForAction = null;
                refresh();
            }
        });
        LayoutParams pinLp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        pinLp.setMargins(dp(6), 0, dp(4), 0);
        actionBar.addView(btnActionPin, pinLp);

        btnActionDelete = createChipButton(
                context.getString(R.string.clipboard_delete),
                Color.parseColor("#FF7F1D1D"),
                Color.parseColor("#FFFEE2E2"),
                dp(8)
        );
        btnActionDelete.setOnClickListener(v -> {
            if (selectedTextForAction != null) {
                listener.onHapticFeedback(v);
                KeyboardPrefs.deleteClipboardItem(context, selectedTextForAction);
                selectedTextForAction = null;
                refresh();
            }
        });
        LayoutParams delLp = new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        delLp.setMargins(0, 0, dp(4), 0);
        actionBar.addView(btnActionDelete, delLp);

        TextView btnCancel = createChipButton(
                "✕",
                Color.parseColor("#FF334155"),
                Color.parseColor("#FFF8FAFC"),
                dp(8)
        );
        btnCancel.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            selectedTextForAction = null;
            actionBar.setVisibility(GONE);
        });
        actionBar.addView(btnCancel);

        addView(actionBar, actionLp);

        // Scrollable clipboard items list
        ScrollView scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(true);
        LayoutParams scrollLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        addView(scrollView, scrollLp);

        itemsContainer = new LinearLayout(context);
        itemsContainer.setOrientation(VERTICAL);
        itemsContainer.setPadding(dp(2), dp(2), dp(2), dp(4));
        scrollView.addView(itemsContainer, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        emptyView = new TextView(context);
        emptyView.setText(R.string.clipboard_empty);
        emptyView.setTextColor(Color.parseColor("#FF64748B"));
        emptyView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        emptyView.setGravity(Gravity.CENTER);
        emptyView.setPadding(dp(16), dp(28), dp(16), dp(28));

        // Bottom bar with ABC button
        LinearLayout bottomBar = new LinearLayout(context);
        bottomBar.setOrientation(HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setPadding(dp(2), dp(4), dp(2), dp(2));

        TextView abcBtn = new TextView(context);
        abcBtn.setText("ABC");
        abcBtn.setTextColor(Color.parseColor("#FF0B111A"));
        abcBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        abcBtn.setTypeface(Typeface.DEFAULT_BOLD);
        abcBtn.setGravity(Gravity.CENTER);
        abcBtn.setMinHeight(dp(42));
        abcBtn.setMinimumHeight(dp(42));
        abcBtn.setPadding(dp(22), dp(6), dp(22), dp(6));
        abcBtn.setBackground(createRippleRect(Color.parseColor("#FF14B8A6"), dp(10)));
        abcBtn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            selectedTextForAction = null;
            listener.onCloseRequested();
        });
        bottomBar.addView(abcBtn, new LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));

        addView(bottomBar, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    public void refresh() {
        itemsContainer.removeAllViews();
        if (selectedTextForAction == null) {
            actionBar.setVisibility(GONE);
        }

        List<ClipboardItem> pinnedItems = KeyboardPrefs.getPinnedClipboardItems(getContext());
        List<ClipboardItem> recentItems = KeyboardPrefs.getRecentClipboardItems(getContext());

        if (pinnedItems.isEmpty() && recentItems.isEmpty()) {
            itemsContainer.addView(emptyView);
            return;
        }

        if (!pinnedItems.isEmpty()) {
            itemsContainer.addView(createSectionHeader(
                    getContext().getString(R.string.clipboard_section_pinned),
                    Color.parseColor("#FF2DD4BF")
            ));
            for (ClipboardItem item : pinnedItems) {
                itemsContainer.addView(createClipboardItemCard(item));
            }
        }

        if (!recentItems.isEmpty()) {
            itemsContainer.addView(createSectionHeader(
                    getContext().getString(R.string.clipboard_section_recent),
                    Color.parseColor("#FF94A3B8")
            ));
            for (ClipboardItem item : recentItems) {
                itemsContainer.addView(createClipboardItemCard(item));
            }
        } else if (!pinnedItems.isEmpty()) {
            TextView noRecent = new TextView(getContext());
            noRecent.setText(R.string.clipboard_recent_empty);
            noRecent.setTextColor(Color.parseColor("#FF64748B"));
            noRecent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            noRecent.setPadding(dp(8), dp(8), dp(8), dp(8));
            itemsContainer.addView(noRecent);
        }
    }

    private TextView createSectionHeader(String title, int color) {
        TextView header = new TextView(getContext());
        header.setText(title);
        header.setTextColor(color);
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        header.setPadding(dp(6), dp(8), dp(6), dp(3));
        return header;
    }

    private View createClipboardItemCard(ClipboardItem item) {
        LinearLayout card = new LinearLayout(getContext());
        card.setOrientation(HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(12), dp(10), dp(12), dp(10));
        card.setMinimumHeight(dp(44));
        card.setBackground(createItemBackground(item.pinned));

        if (item.pinned) {
            TextView pinIcon = new TextView(getContext());
            pinIcon.setText("📌 ");
            pinIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            card.addView(pinIcon);
        }

        TextView tv = new TextView(getContext());
        tv.setText(item.text);
        tv.setTextColor(Color.parseColor("#FFF1F5F9"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tv.setMaxLines(2);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        card.addView(tv, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        card.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            selectedTextForAction = null;
            actionBar.setVisibility(GONE);
            listener.onPasteText(item.text);
        });

        card.setOnLongClickListener(v -> {
            listener.onHapticFeedback(v);
            selectedTextForAction = item.text;
            selectedIsPinned = item.pinned;
            actionItemPreview.setText(item.text);
            btnActionPin.setText(item.pinned
                    ? getContext().getString(R.string.clipboard_unpin)
                    : getContext().getString(R.string.clipboard_pin));
            actionBar.setVisibility(VISIBLE);
            return true;
        });

        LayoutParams lp = new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        lp.setMargins(dp(2), dp(3), dp(2), dp(3));
        card.setLayoutParams(lp);
        return card;
    }

    private TextView createChipButton(String label, int bgColor, int textColor, int radiusPx) {
        TextView btn = new TextView(getContext());
        btn.setText(label);
        btn.setTextColor(textColor);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(10), dp(6), dp(10), dp(6));
        btn.setMinHeight(dp(32));
        btn.setBackground(createRippleRect(bgColor, radiusPx));
        return btn;
    }

    private Drawable createItemBackground(boolean pinned) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(10));
        bg.setColor(Color.parseColor(pinned ? "#FF1E2D36" : "#FF242A35"));
        bg.setStroke(dp(1), Color.parseColor(pinned ? "#FF2DD4BF" : "#22FFFFFF"));
        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#332DD4BF")), bg, bg);
    }

    private Drawable createRippleRect(int color, int radiusPx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(color);
        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), bg, bg);
    }

    private Drawable createRoundedRect(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(radiusPx);
        bg.setColor(fillColor);
        bg.setStroke(dp(1), strokeColor);
        return bg;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
