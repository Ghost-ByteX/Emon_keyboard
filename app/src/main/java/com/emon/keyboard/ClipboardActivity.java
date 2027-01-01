package com.emon.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Dedicated Clipboard manager page showing Pinned and Recent items.
 * Tap copies to system clipboard, long-press opens Pin/Unpin & Delete dialog,
 * Clear All removes only unpinned recent items.
 */
public class ClipboardActivity extends Activity {

    private SettingsUiHelper.Palette palette;
    private String renderedThemeMode = "";
    private LinearLayout listContainer;
    private Button btnClearRecent;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        rebuildScreen();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!KeyboardPrefs.getAppThemeMode(this).equals(renderedThemeMode)) {
            rebuildScreen();
            return;
        }
        refreshList();
    }

    private void rebuildScreen() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        palette = SettingsUiHelper.setupEdgeToEdge(this);

        LinearLayout col = new LinearLayout(this);
        View root = SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.clipboard_title), palette, col);

        // Top info & Clear All card
        LinearLayout topCard = SettingsUiHelper.createCard(this, palette);
        TextView hint = new TextView(this);
        hint.setText(R.string.clipboard_tap_copy_hint);
        hint.setTextColor(palette.textSecondary);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        topCard.addView(hint);

        btnClearRecent = SettingsUiHelper.createSecondaryButton(
                this, getString(R.string.clipboard_clear_all), palette);
        btnClearRecent.setTag("clipboard_page_clear_all");
        btnClearRecent.setOnClickListener(v -> {
            KeyboardPrefs.clearRecentClipboardHistory(this);
            refreshList();
        });
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clrLp.setMargins(0, dp(12), 0, 0);
        topCard.addView(btnClearRecent, clrLp);
        col.addView(topCard);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        col.addView(listContainer, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);
        refreshList();
    }

    private void refreshList() {
        if (listContainer == null) {
            return;
        }
        listContainer.removeAllViews();

        List<KeyboardPrefs.ClipboardItem> pinned = KeyboardPrefs.getPinnedClipboardItems(this);
        List<KeyboardPrefs.ClipboardItem> recent = KeyboardPrefs.getRecentClipboardItems(this);

        if (btnClearRecent != null) {
            btnClearRecent.setEnabled(!recent.isEmpty());
            btnClearRecent.setAlpha(recent.isEmpty() ? 0.5f : 1f);
        }

        if (pinned.isEmpty() && recent.isEmpty()) {
            LinearLayout emptyCard = SettingsUiHelper.createCard(this, palette);
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(R.string.clipboard_empty);
            tvEmpty.setTextColor(palette.textSecondary);
            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(dp(8), dp(24), dp(8), dp(24));
            emptyCard.addView(tvEmpty);
            listContainer.addView(emptyCard);
            return;
        }

        if (!pinned.isEmpty()) {
            LinearLayout pinnedCard = SettingsUiHelper.createCard(this, palette);
            addSectionHeader(pinnedCard, getString(R.string.clipboard_section_pinned), palette.tealBright);
            for (int i = 0; i < pinned.size(); i++) {
                if (i > 0) {
                    pinnedCard.addView(SettingsUiHelper.createDivider(this, palette, 4, 4));
                }
                pinnedCard.addView(buildItemRow(pinned.get(i)));
            }
            listContainer.addView(pinnedCard);
        }

        LinearLayout recentCard = SettingsUiHelper.createCard(this, palette);
        addSectionHeader(recentCard, getString(R.string.clipboard_section_recent), palette.textSecondary);
        if (recent.isEmpty()) {
            TextView tvEmptyRecent = new TextView(this);
            tvEmptyRecent.setText(R.string.clipboard_recent_empty);
            tvEmptyRecent.setTextColor(palette.textSecondary);
            tvEmptyRecent.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvEmptyRecent.setPadding(0, dp(8), 0, dp(4));
            recentCard.addView(tvEmptyRecent);
        } else {
            for (int i = 0; i < recent.size(); i++) {
                if (i > 0) {
                    recentCard.addView(SettingsUiHelper.createDivider(this, palette, 4, 4));
                }
                recentCard.addView(buildItemRow(recent.get(i)));
            }
        }
        listContainer.addView(recentCard);
    }

    private void addSectionHeader(LinearLayout card, String label, int color) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, 0, 0, dp(8));
        card.addView(tv);
    }

    private View buildItemRow(KeyboardPrefs.ClipboardItem item) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(50));
        row.setPadding(dp(8), dp(10), dp(8), dp(10));
        row.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(10), palette));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(v -> copyToSystemClipboard(item.text));
        row.setOnLongClickListener(v -> {
            showItemActionsDialog(item);
            return true;
        });

        if (item.pinned) {
            TextView pinBadge = new TextView(this);
            pinBadge.setText("📌");
            pinBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
            pinBadge.setPadding(0, 0, dp(8), 0);
            row.addView(pinBadge);
        }

        TextView tvText = new TextView(this);
        tvText.setText(item.text);
        tvText.setTextColor(palette.textPrimary);
        tvText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvText.setMaxLines(4);
        row.addView(tvText, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        return row;
    }

    private void copyToSystemClipboard(String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("EMON KEYBOARD", text));
            Toast.makeText(this, R.string.clipboard_copied_toast, Toast.LENGTH_SHORT).show();
        }
    }

    private void showItemActionsDialog(KeyboardPrefs.ClipboardItem item) {
        String pinOption = getString(item.pinned ? R.string.clipboard_unpin : R.string.clipboard_pin);
        String deleteOption = getString(R.string.clipboard_delete);
        String cancelOption = getString(R.string.clipboard_cancel);

        String preview = item.text.length() > 60 ? item.text.substring(0, 60) + "..." : item.text;
        new AlertDialog.Builder(this)
                .setTitle(preview)
                .setItems(new String[]{pinOption, deleteOption, cancelOption}, (dialog, which) -> {
                    if (which == 0) {
                        KeyboardPrefs.togglePinClipboardItem(this, item.text);
                        refreshList();
                    } else if (which == 1) {
                        KeyboardPrefs.deleteClipboardItem(this, item.text);
                        refreshList();
                    }
                })
                .show();
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
