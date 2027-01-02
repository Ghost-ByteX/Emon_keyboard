package com.emon.keyboard;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Tutorial & exact Avro phonetic key-map chart page matching current Avro rules:
 * - Test typing box on top
 * - Orange / Green case-sensitivity legend
 * - Vowels (strict OI / OU uppercase only)
 * - Consonants (including kkh and gg)
 * - Special rules with examples
 * - Shortcuts section
 * - Fixed Bottom Navigation Bar (টিউটোরিয়াল tab active)
 */
public class KeyMapActivity extends Activity {

    private String renderedThemeMode = "";

    private static final class MapEntry {
        final String key;
        final String value;
        final boolean caseSensitive;

        MapEntry(String key, String value, boolean caseSensitive) {
            this.key = key;
            this.value = value;
            this.caseSensitive = caseSensitive;
        }
    }

    // Orange = case-sensitive (I U OI O OU), Green = case-insensitive (all others)
    private static final MapEntry[] VOWELS = {
            new MapEntry("o", "অ", false),
            new MapEntry("a", "আ / া", false),
            new MapEntry("i", "ই / ি", false),
            new MapEntry("I", "ঈ / ী", true),
            new MapEntry("u", "উ / ু", false),
            new MapEntry("U", "ঊ / ূ", true),
            new MapEntry("rri", "ঋ / ৃ", false),
            new MapEntry("e", "এ / ে", false),
            new MapEntry("OI", "ঐ / ৈ", true),
            new MapEntry("O", "ও / ো", true),
            new MapEntry("OU", "ঔ / ৌ", true)
    };

    // Orange = case-sensitive (Ng NG T Th D Dh N S Sh R Rh TH HH), Green = case-insensitive
    private static final MapEntry[] CONSONANTS = {
            new MapEntry("k", "ক", false),
            new MapEntry("kh", "খ", false),
            new MapEntry("g", "গ", false),
            new MapEntry("gh", "ঘ", false),
            new MapEntry("Ng", "ঙ", true),
            new MapEntry("c", "চ", false),
            new MapEntry("ch", "ছ", false),
            new MapEntry("j", "জ", false),
            new MapEntry("jh", "ঝ", false),
            new MapEntry("NG", "ঞ", true),
            new MapEntry("T", "ট", true),
            new MapEntry("Th", "ঠ", true),
            new MapEntry("D", "ড", true),
            new MapEntry("Dh", "ঢ", true),
            new MapEntry("N", "ণ", true),
            new MapEntry("t", "ত", false),
            new MapEntry("th", "থ", false),
            new MapEntry("d", "দ", false),
            new MapEntry("dh", "ধ", false),
            new MapEntry("n", "ন", false),
            new MapEntry("p", "প", false),
            new MapEntry("f / ph", "ফ", false),
            new MapEntry("b", "ব", false),
            new MapEntry("v / bh", "ভ", false),
            new MapEntry("m", "ম", false),
            new MapEntry("z", "য", false),
            new MapEntry("r", "র", false),
            new MapEntry("l", "ল", false),
            new MapEntry("S", "শ", true),
            new MapEntry("sh", "শ", false),
            new MapEntry("Sh", "ষ", true),
            new MapEntry("s", "স", false),
            new MapEntry("h", "হ", false),
            new MapEntry("R", "ড়", true),
            new MapEntry("Rh", "ঢ়", true),
            new MapEntry("y", "য়", false),
            new MapEntry("TH", "ৎ", true),
            new MapEntry("ng", "ং", false),
            new MapEntry("HH", "ঃ", true),
            new MapEntry("qq / cb", "ঁ", false),
            new MapEntry("hs", "্", false),
            new MapEntry("kkh", "ক্ষ", false),
            new MapEntry("gg", "জ্ঞ", false)
    };

    private static final MapEntry[] SPECIAL_RULES = {
            new MapEntry("w", "w একা = ও, বর্ণের পরে w = ব-ফলা • biSwo=বিশ্ব, swagotom=স্বাগতম", false),
            new MapEntry("o লক", "ko=ক, koi=কই, boi=বই, ka=কা, koa=কআ", false),
            new MapEntry("OI vs oi", "OI বড় হাতের kOI=কৈ • ছোট oi koi=কই, আলাদা", true),
            new MapEntry("OU vs ou", "OU বড় হাতের kOU=কৌ • ছোট ou kou=কউ", true),
            new MapEntry("ফলা ও যুক্তবর্ণ", "য-ফলা byay=ব্যয় • র-ফলা pro=প্র • রেফ kormo=কর্ম • ,, = হসন্ত • double consonant যুক্তবর্ণ kk=ক্ক", false)
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!KeyboardPrefs.getAppThemeMode(this).equals(renderedThemeMode)) {
            buildUi();
        }
    }

    private void buildUi() {
        renderedThemeMode = KeyboardPrefs.getAppThemeMode(this);
        SettingsUiHelper.Palette p = SettingsUiHelper.setupEdgeToEdge(this);
        LinearLayout content = new LinearLayout(this);
        setContentView(SettingsUiHelper.buildSubPageScaffoldWithNav(
                this, getString(R.string.tutorial_screen_title), p, content, SettingsUiHelper.NavTab.TUTORIAL));

        // 1. Test typing box on top
        content.addView(SettingsUiHelper.createTestTypingCard(this, p, null));

        // 2. Color coding legend card
        LinearLayout legendCard = SettingsUiHelper.createCard(this, p);
        TextView sensitive = new TextView(this);
        sensitive.setTag("keymap_legend_orange");
        sensitive.setText("● " + getString(R.string.keymap_legend_sensitive));
        sensitive.setTextColor(p.orange);
        sensitive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sensitive.setTypeface(Typeface.DEFAULT_BOLD);
        legendCard.addView(sensitive);

        TextView sensitiveKeys = new TextView(this);
        sensitiveKeys.setText(R.string.keymap_legend_sensitive_keys);
        sensitiveKeys.setTextColor(p.textSecondary);
        sensitiveKeys.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        sensitiveKeys.setTypeface(Typeface.MONOSPACE, Typeface.NORMAL);
        sensitiveKeys.setPadding(SettingsUiHelper.dp(this, 14), SettingsUiHelper.dp(this, 3), 0, 0);
        legendCard.addView(sensitiveKeys);

        TextView insensitive = new TextView(this);
        insensitive.setTag("keymap_legend_green");
        insensitive.setText("● " + getString(R.string.keymap_legend_insensitive));
        insensitive.setTextColor(p.emerald);
        insensitive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        insensitive.setTypeface(Typeface.DEFAULT_BOLD);
        insensitive.setPadding(0, SettingsUiHelper.dp(this, 8), 0, 0);
        legendCard.addView(insensitive);
        content.addView(legendCard);

        // 3. Vowels (3 columns)
        addSectionCard(content, getString(R.string.keymap_vowels_title), VOWELS, p, 3, "keymap_section_vowels");

        // 4. Consonants (3 columns, includes kkh and gg)
        addSectionCard(content, getString(R.string.keymap_consonants_title), CONSONANTS, p, 3, "keymap_section_consonants");

        // 5. Special rules section with examples
        addSectionCard(content, getString(R.string.keymap_special_title), SPECIAL_RULES, p, 1, "keymap_section_special");

        // 6. Shortcuts section
        LinearLayout shortcutsCard = SettingsUiHelper.createCard(this, p);
        shortcutsCard.setTag("keymap_section_shortcuts");
        TextView tvShortTitle = new TextView(this);
        tvShortTitle.setText(R.string.tutorial_tips_title);
        tvShortTitle.setTextColor(p.tealBright);
        tvShortTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvShortTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvShortTitle.setPadding(0, 0, 0, SettingsUiHelper.dp(this, 8));
        shortcutsCard.addView(tvShortTitle);

        TextView tvShortBody = new TextView(this);
        tvShortBody.setTag("keymap_shortcuts_body");
        tvShortBody.setText(R.string.tutorial_tips_body);
        tvShortBody.setTextColor(p.textPrimary);
        tvShortBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvShortBody.setLineSpacing(SettingsUiHelper.dp(this, 5), 1f);
        shortcutsCard.addView(tvShortBody);
        content.addView(shortcutsCard);
    }

    private void addSectionCard(LinearLayout parent, String title, MapEntry[] entries,
                                SettingsUiHelper.Palette p, int columns, String cardTag) {
        LinearLayout card = SettingsUiHelper.createCard(this, p);
        card.setTag(cardTag);
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(p.textPrimary);
        tvTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tvTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tvTitle.setPadding(0, 0, 0, SettingsUiHelper.dp(this, 10));
        card.addView(tvTitle);

        for (int i = 0; i < entries.length; i += columns) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.setMargins(0, 0, 0, SettingsUiHelper.dp(this, 6));

            for (int c = 0; c < columns; c++) {
                int idx = i + c;
                if (idx < entries.length) {
                    MapEntry e = entries[idx];
                    int accent = e.caseSensitive ? p.orange : p.emerald;

                    LinearLayout chip = new LinearLayout(this);
                    chip.setOrientation(LinearLayout.VERTICAL);
                    chip.setGravity(Gravity.CENTER_VERTICAL);
                    chip.setPadding(SettingsUiHelper.dp(this, 10), SettingsUiHelper.dp(this, 8),
                            SettingsUiHelper.dp(this, 10), SettingsUiHelper.dp(this, 8));
                    chip.setBackground(SettingsUiHelper.createRounded(
                            KeyboardTheme.applyOpacity(accent, 14),
                            KeyboardTheme.applyOpacity(accent, 45),
                            SettingsUiHelper.dp(this, 10)));

                    TextView tvKey = new TextView(this);
                    tvKey.setText(e.key);
                    tvKey.setTextColor(accent);
                    tvKey.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
                    tvKey.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
                    chip.addView(tvKey);

                    TextView tvVal = new TextView(this);
                    tvVal.setText(e.value);
                    tvVal.setTextColor(p.textPrimary);
                    tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                    tvVal.setPadding(0, SettingsUiHelper.dp(this, columns == 1 ? 3 : 1), 0, 0);
                    if (columns == 1) {
                        tvVal.setLineSpacing(SettingsUiHelper.dp(this, 3), 1f);
                    }
                    chip.addView(tvVal);

                    LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    cLp.setMargins(c == 0 ? 0 : SettingsUiHelper.dp(this, 3), 0,
                            c == columns - 1 ? 0 : SettingsUiHelper.dp(this, 3), 0);
                    row.addView(chip, cLp);
                } else {
                    LinearLayout spacer = new LinearLayout(this);
                    row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
                }
            }
            card.addView(row, rLp);
        }
        parent.addView(card);
    }
}
