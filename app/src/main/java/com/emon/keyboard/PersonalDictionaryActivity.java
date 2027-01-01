package com.emon.keyboard;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

/**
 * Personal Dictionary sub-page: manually add words (with optional Avro roman key),
 * view count badges, delete individual words, or clear all learned words.
 */
public class PersonalDictionaryActivity extends Activity {

    private SettingsUiHelper.Palette palette;
    private String renderedThemeMode = "";
    private EditText etWord;
    private EditText etRoman;
    private TextView tvCountBadge;
    private Button btnClearAll;
    private LinearLayout listCard;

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
        refreshWordsList();
    }

    private void rebuildScreen() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        palette = SettingsUiHelper.setupEdgeToEdge(this);

        LinearLayout col = new LinearLayout(this);
        View root = SettingsUiHelper.buildSubPageScaffold(
                this, getString(R.string.menu_dict_title), palette, col);

        // Manual add card
        LinearLayout addCard = SettingsUiHelper.createCard(this, palette);
        TextView addDesc = new TextView(this);
        addDesc.setText(R.string.my_words_desc);
        addDesc.setTextColor(palette.textSecondary);
        addDesc.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        addDesc.setPadding(0, 0, 0, dp(10));
        addCard.addView(addDesc);

        etWord = createInputField(getString(R.string.dict_add_word_hint), "dict_add_word_input");
        LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wLp.setMargins(0, 0, 0, dp(8));
        addCard.addView(etWord, wLp);

        etRoman = createInputField(getString(R.string.dict_add_roman_hint), "dict_add_roman_input");
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(0, 0, 0, dp(10));
        addCard.addView(etRoman, rLp);

        Button btnAdd = SettingsUiHelper.createPrimaryButton(
                this, getString(R.string.dict_add_button), palette);
        btnAdd.setTag("dict_add_button");
        btnAdd.setOnClickListener(v -> handleAddWord());
        addCard.addView(btnAdd, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        col.addView(addCard);

        // Header + Clear All bar inside a card
        LinearLayout summaryCard = SettingsUiHelper.createCard(this, palette);
        LinearLayout summaryRow = new LinearLayout(this);
        summaryRow.setOrientation(LinearLayout.HORIZONTAL);
        summaryRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView listTitle = new TextView(this);
        listTitle.setText(R.string.my_words_title);
        listTitle.setTextColor(palette.textPrimary);
        listTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        listTitle.setTypeface(Typeface.DEFAULT_BOLD);
        summaryRow.addView(listTitle, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        tvCountBadge = new TextView(this);
        tvCountBadge.setTag("dict_count_badge");
        tvCountBadge.setTextColor(palette.tealBright);
        tvCountBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvCountBadge.setTypeface(Typeface.DEFAULT_BOLD);
        tvCountBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        tvCountBadge.setBackground(SettingsUiHelper.createRounded(
                KeyboardTheme.applyOpacity(palette.tealBright, 16), Color.TRANSPARENT, dp(12)));
        summaryRow.addView(tvCountBadge);
        summaryCard.addView(summaryRow);

        btnClearAll = SettingsUiHelper.createSecondaryButton(
                this, getString(R.string.my_words_clear_all), palette);
        btnClearAll.setTag("dict_clear_all_button");
        btnClearAll.setOnClickListener(v -> confirmClearAll());
        LinearLayout.LayoutParams clrLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clrLp.setMargins(0, dp(10), 0, 0);
        summaryCard.addView(btnClearAll, clrLp);
        col.addView(summaryCard);

        listCard = SettingsUiHelper.createCard(this, palette);
        col.addView(listCard);

        setContentView(root);
        refreshWordsList();
    }

    private EditText createInputField(String hint, String tag) {
        EditText et = new EditText(this);
        et.setTag(tag);
        et.setHint(hint);
        et.setHintTextColor(palette.textSecondary);
        et.setTextColor(palette.textPrimary);
        et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        et.setMinimumHeight(dp(48));
        et.setPadding(dp(14), dp(10), dp(14), dp(10));
        et.setBackground(SettingsUiHelper.createRounded(palette.cardElevated, Color.TRANSPARENT, dp(12)));
        return et;
    }

    private void handleAddWord() {
        String word = etWord != null && etWord.getText() != null ? etWord.getText().toString().trim() : "";
        String roman = etRoman != null && etRoman.getText() != null ? etRoman.getText().toString().trim() : "";
        if (!KeyboardPrefs.addManualWord(this, word, roman)) {
            Toast.makeText(this, R.string.dict_add_invalid, Toast.LENGTH_SHORT).show();
            return;
        }
        etWord.getText().clear();
        if (etRoman.getText() != null) {
            etRoman.getText().clear();
        }
        Toast.makeText(this, R.string.dict_add_ok, Toast.LENGTH_SHORT).show();
        refreshWordsList();
    }

    private void refreshWordsList() {
        if (listCard == null) {
            return;
        }
        listCard.removeAllViews();
        List<KeyboardPrefs.LearnedWord> words = KeyboardPrefs.getLearnedWords(this);

        if (tvCountBadge != null) {
            tvCountBadge.setText(String.valueOf(words.size()));
        }
        if (btnClearAll != null) {
            btnClearAll.setEnabled(!words.isEmpty());
            btnClearAll.setAlpha(words.isEmpty() ? 0.5f : 1f);
        }

        if (words.isEmpty()) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText(R.string.my_words_empty);
            tvEmpty.setTextColor(palette.textSecondary);
            tvEmpty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            tvEmpty.setGravity(Gravity.CENTER);
            tvEmpty.setPadding(dp(8), dp(18), dp(8), dp(18));
            listCard.addView(tvEmpty);
            return;
        }

        for (int i = 0; i < words.size(); i++) {
            if (i > 0) {
                listCard.addView(SettingsUiHelper.createDivider(this, palette, 4, 4));
            }
            listCard.addView(buildWordRow(words.get(i)));
        }
    }

    private View buildWordRow(KeyboardPrefs.LearnedWord item) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(50));
        row.setPadding(dp(4), dp(6), dp(2), dp(6));
        row.setClickable(true);
        row.setFocusable(true);
        row.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(10), palette));
        row.setOnClickListener(v -> confirmDeleteWord(item));

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);

        TextView tvWord = new TextView(this);
        tvWord.setText(item.word);
        tvWord.setTextColor(palette.textPrimary);
        tvWord.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvWord.setTypeface(Typeface.DEFAULT_BOLD);
        info.addView(tvWord);

        String sub = item.romanKey.isEmpty()
                ? getString(R.string.my_words_count_format, item.count)
                : item.romanKey + " • " + getString(R.string.my_words_count_format, item.count);
        TextView tvMeta = new TextView(this);
        tvMeta.setText(sub);
        tvMeta.setTextColor(palette.textSecondary);
        tvMeta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tvMeta.setPadding(0, dp(2), 0, 0);
        info.addView(tvMeta);

        row.addView(info, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnDelete = new TextView(this);
        btnDelete.setText("✕");
        btnDelete.setTextColor(palette.red);
        btnDelete.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        btnDelete.setTypeface(Typeface.DEFAULT_BOLD);
        btnDelete.setGravity(Gravity.CENTER);
        btnDelete.setMinimumWidth(dp(48));
        btnDelete.setMinimumHeight(dp(48));
        btnDelete.setContentDescription(getString(R.string.clipboard_delete));
        btnDelete.setBackground(SettingsUiHelper.createRipple(
                Color.TRANSPARENT, Color.TRANSPARENT, dp(24), palette));
        btnDelete.setOnClickListener(v -> confirmDeleteWord(item));
        row.addView(btnDelete, new LinearLayout.LayoutParams(dp(48), dp(48)));

        return row;
    }

    private void confirmDeleteWord(KeyboardPrefs.LearnedWord item) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.my_words_delete_title)
                .setMessage(getString(R.string.my_words_delete_msg, item.word))
                .setPositiveButton(R.string.clipboard_delete, (d, w) -> {
                    KeyboardPrefs.deleteLearnedWord(this, item.word);
                    Toast.makeText(this, R.string.my_words_deleted_toast, Toast.LENGTH_SHORT).show();
                    refreshWordsList();
                })
                .setNegativeButton(R.string.clipboard_cancel, null)
                .show();
    }

    private void confirmClearAll() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.my_words_clear_confirm_title)
                .setMessage(R.string.my_words_clear_confirm_msg)
                .setPositiveButton(R.string.my_words_clear_all, (d, w) -> {
                    KeyboardPrefs.clearPersonalDictionary(this);
                    Toast.makeText(this, R.string.my_words_cleared_toast, Toast.LENGTH_SHORT).show();
                    refreshWordsList();
                })
                .setNegativeButton(R.string.clipboard_cancel, null)
                .show();
    }

    private int dp(int value) {
        return SettingsUiHelper.dp(this, value);
    }
}
