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
 * Tutorial & full exact Avro phonetic key-map chart page:
 * - Test typing box on top
 * - Quick typing tips card
 * - Important o & w rules card
 * - Case-SENSITIVE keys highlighted in ORANGE
 * - Case-INSENSITIVE keys highlighted in GREEN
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

    private static final MapEntry[] VOWELS = {
            new MapEntry("o", "অ (লক)", false),
            new MapEntry("a", "আ / া", false),
            new MapEntry("i", "ই / ি", false),
            new MapEntry("I", "ঈ / ী", true),
            new MapEntry("u", "উ / ু", false),
            new MapEntry("U", "ঊ / ূ", true),
            new MapEntry("rri", "ঋ / ৃ", false),
            new MapEntry("e", "এ / ে", false),
            new MapEntry("OI / Oi", "ঐ / ৈ", true),
            new MapEntry("O", "ও / ো", true),
            new MapEntry("OU", "ঔ / ৌ", true)
    };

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
            new MapEntry("hs / ,,", "্", false)
    };

    private static final MapEntry[] SPECIALS = {
            new MapEntry("w", "আলাদা = ও; ব্যঞ্জনের পর = ব-ফলা (biSwo = বিশ্ব)", false),
            new MapEntry("y / Z", "য-ফলা (byay = ব্যয়)", false),
            new MapEntry("r", "র-ফলা (pro = প্র)", false),
            new MapEntry("rr", "রেফ (kormo = কর্ম)", false)
    };

    private static final MapEntry[] CONJUNCTS = {
            new MapEntry("kkh / kSh", "ক্ষ", false),
            new MapEntry("gg / jNG", "জ্ঞ", false),
            new MapEntry("hm", "হ্ম", false),
            new MapEntry("NGj / nj", "ঞ্জ", false),
            new MapEntry("NGch / nch", "ঞ্ছ", false),
            new MapEntry("NGjh / njh", "ঞ্ঝ", false),
            new MapEntry("nk", "ঙ্ক", false),
            new MapEntry("ND", "ণ্ড", true),
            new MapEntry("ShN", "ষ্ণ", true),
            new MapEntry("NGc / nc", "ঞ্চ", false)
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

        // 2. Quick typing tips card
        LinearLayout tipsCard = SettingsUiHelper.createCard(this, p);
        TextView tvTipsTitle = new TextView(this);
        tvTipsTitle.setText(R.string.tutorial_tips_title);
        tvTipsTitle.setTextColor(p.tealBright);
        tvTipsTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvTipsTitle.setTypeface(Typeface.DEFAULT_BOLD);
        tipsCard.addView(tvTipsTitle);

        TextView tvTipsBody = new TextView(this);
        tvTipsBody.setText(R.string.tutorial_tips_body);
        tvTipsBody.setTextColor(p.textPrimary);
        tvTipsBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvTipsBody.setLineSpacing(SettingsUiHelper.dp(this, 4), 1f);
        tvTipsBody.setPadding(0, SettingsUiHelper.dp(this, 6), 0, 0);
        tipsCard.addView(tvTipsBody);
        content.addView(tipsCard);

        // 3. Legend card
        LinearLayout legendCard = SettingsUiHelper.createCard(this, p);
        TextView sensitive = new TextView(this);
        sensitive.setText("● " + getString(R.string.keymap_legend_sensitive));
        sensitive.setTextColor(p.orange);
        sensitive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sensitive.setTypeface(Typeface.DEFAULT_BOLD);
        legendCard.addView(sensitive);

        TextView insensitive = new TextView(this);
        insensitive.setText("● " + getString(R.string.keymap_legend_insensitive));
        insensitive.setTextColor(p.emerald);
        insensitive.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        insensitive.setTypeface(Typeface.DEFAULT_BOLD);
        insensitive.setPadding(0, SettingsUiHelper.dp(this, 6), 0, 0);
        legendCard.addView(insensitive);
        content.addView(legendCard);

        addSectionCard(content, getString(R.string.keymap_vowels_title), VOWELS, p, 3);
        addSectionCard(content, getString(R.string.keymap_consonants_title), CONSONANTS, p, 3);
        addSectionCard(content, getString(R.string.keymap_special_title), SPECIALS, p, 1);

        // 4. Dedicated o & w rules card below
        LinearLayout owCard = SettingsUiHelper.createCard(this, p);
        TextView tvOwTitle = new TextView(this);
        tvOwTitle.setText(R.string.keymap_ow_rules_title);
        tvOwTitle.setTextColor(p.orange);
        tvOwTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvOwTitle.setTypeface(Typeface.DEFAULT_BOLD);
        owCard.addView(tvOwTitle);

        TextView tvOwBody = new TextView(this);
        tvOwBody.setText(R.string.keymap_ow_rules_body);
        tvOwBody.setTextColor(p.textPrimary);
        tvOwBody.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tvOwBody.setLineSpacing(SettingsUiHelper.dp(this, 5), 1f);
        tvOwBody.setPadding(0, SettingsUiHelper.dp(this, 6), 0, 0);
        owCard.addView(tvOwBody);
        content.addView(owCard);

        addSectionCard(content, getString(R.string.keymap_conjuncts_title), CONJUNCTS, p, 2);
    }

    private void addSectionCard(LinearLayout parent, String title, MapEntry[] entries,
                                SettingsUiHelper.Palette p, int columns) {
        LinearLayout card = SettingsUiHelper.createCard(this, p);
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
                    chip.setOrientation(columns == 1 ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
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
                    tvVal.setText(columns == 1 ? "  =  " + e.value : e.value);
                    tvVal.setTextColor(p.textPrimary);
                    tvVal.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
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
