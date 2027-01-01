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
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * In-keyboard Text Edit Panel opened by long-pressing the Clipboard toolbar icon.
 * Provides: Select All, Copy, Cut, Paste, Undo, and Back to keyboard.
 */
public class TextEditPanelView extends LinearLayout {

    public enum Action {
        SELECT_ALL,
        COPY,
        CUT,
        PASTE,
        UNDO
    }

    public interface Listener {
        void onAction(Action action);
        void onCloseRequested();
        void onHapticFeedback(View view);
    }

    private final Listener listener;
    private final TextView titleView;
    private final TextView btnSelectAll;
    private final TextView btnCopy;
    private final TextView btnCut;
    private final TextView btnPaste;
    private final TextView btnUndo;
    private final TextView btnClose;

    private KeyboardTheme theme = KeyboardTheme.DARK_TEAL;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private boolean borderEnabled = KeyboardPrefs.DEFAULT_BORDER_ENABLED;
    private int keyOpacityPercent = 100;

    public TextEditPanelView(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(8), dp(8), dp(8), dp(8));

        titleView = new TextView(context);
        titleView.setText(R.string.text_edit_title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setPadding(dp(4), dp(2), dp(4), dp(10));
        addView(titleView);

        LinearLayout row1 = new LinearLayout(context);
        row1.setOrientation(HORIZONTAL);
        LayoutParams rowLp1 = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp1.setMargins(0, 0, 0, dp(8));

        btnSelectAll = createActionTile(context.getString(R.string.text_edit_select_all), "text_edit_select_all", Action.SELECT_ALL);
        btnCopy = createActionTile(context.getString(R.string.text_edit_copy), "text_edit_copy", Action.COPY);
        btnCut = createActionTile(context.getString(R.string.text_edit_cut), "text_edit_cut", Action.CUT);
        row1.addView(btnSelectAll, tileLp());
        row1.addView(btnCopy, tileLp());
        row1.addView(btnCut, tileLp());
        addView(row1, rowLp1);

        LinearLayout row2 = new LinearLayout(context);
        row2.setOrientation(HORIZONTAL);
        LayoutParams rowLp2 = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowLp2.setMargins(0, 0, 0, dp(12));

        btnPaste = createActionTile(context.getString(R.string.text_edit_paste), "text_edit_paste", Action.PASTE);
        btnUndo = createActionTile(context.getString(R.string.text_edit_undo), "text_edit_undo", Action.UNDO);
        row2.addView(btnPaste, tileLp());
        row2.addView(btnUndo, tileLp());
        addView(row2, rowLp2);

        btnClose = new TextView(context);
        btnClose.setText("ABC");
        btnClose.setTag("text_edit_close");
        btnClose.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btnClose.setTypeface(Typeface.DEFAULT_BOLD);
        btnClose.setGravity(Gravity.CENTER);
        btnClose.setMinHeight(dp(44));
        btnClose.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            listener.onCloseRequested();
        });
        LayoutParams closeLp = new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44));
        closeLp.setMargins(dp(4), 0, dp(4), 0);
        addView(btnClose, closeLp);

        applyThemeStyle(theme, cornerRadiusDp, borderEnabled, keyOpacityPercent, false);
    }

    private LayoutParams tileLp() {
        LayoutParams lp = new LayoutParams(0, dp(56), 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        return lp;
    }

    private TextView createActionTile(String label, String tag, Action action) {
        TextView btn = new TextView(getContext());
        btn.setText(label);
        btn.setTag(tag);
        btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setMinHeight(dp(56));
        btn.setOnClickListener(v -> {
            listener.onHapticFeedback(v);
            listener.onAction(action);
        });
        return btn;
    }

    public void applyThemeStyle(KeyboardTheme newTheme, int cornerRadiusDp,
                                boolean borderEnabled, int keyOpacityPercent, boolean hasPhotoBg) {
        this.theme = newTheme != null ? newTheme : KeyboardTheme.DARK_TEAL;
        this.cornerRadiusDp = cornerRadiusDp;
        this.borderEnabled = borderEnabled;
        this.keyOpacityPercent = keyOpacityPercent;
        setBackgroundColor(hasPhotoBg ? Color.TRANSPARENT : this.theme.bgColor);
        titleView.setTextColor(this.theme.accentColor);
        TextView[] tiles = {btnSelectAll, btnCopy, btnCut, btnPaste, btnUndo};
        for (TextView tile : tiles) {
            tile.setTextColor(this.theme.keyTextColor);
            tile.setBackground(createTileBg(this.theme.keyNormalColor));
        }
        btnClose.setTextColor(this.theme.accentTextColor);
        btnClose.setBackground(createTileBg(this.theme.accentColor));
    }

    private Drawable createTileBg(int color) {
        int fill = KeyboardTheme.applyOpacity(color, keyOpacityPercent);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setCornerRadius(dp(Math.max(8, cornerRadiusDp)));
        bg.setColor(fill);
        if (borderEnabled) {
            bg.setStroke(dp(1), theme.keyBorderColor);
        }
        return new RippleDrawable(ColorStateList.valueOf(KeyboardTheme.rippleColor(theme)), bg, bg);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
