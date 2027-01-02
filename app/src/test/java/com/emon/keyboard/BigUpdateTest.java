package com.emon.keyboard;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.emon.keyboard.KeyboardLayouts.Mode;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class BigUpdateTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
    }

    @Test
    public void versionCodeIncrementedAndNamePreserved() {
        assertEquals(43, BuildConfig.VERSION_CODE);
        assertEquals("4.3", BuildConfig.VERSION_NAME);
        assertEquals(43L, AppVersionHelper.getVersionCode(context));
        assertEquals("4.3", AppVersionHelper.getVersionName(context));
    }

    @Test
    public void ridmikSpacebarLabelsSwipeCycleDoubleSpaceAndPeriodPopupWork() {
        assertEquals("English", MyKeyboardService.getSpacebarLabelForMode(Mode.EN));
        assertEquals("বাংলা", MyKeyboardService.getSpacebarLabelForMode(Mode.BANGLA));
        assertEquals("অভ্র", MyKeyboardService.getSpacebarLabelForMode(Mode.AVRO));

        assertEquals(Mode.BANGLA, MyKeyboardService.nextModeForSwipe(Mode.EN, 1));
        assertEquals(Mode.AVRO, MyKeyboardService.nextModeForSwipe(Mode.BANGLA, 1));
        assertEquals(Mode.EN, MyKeyboardService.nextModeForSwipe(Mode.AVRO, 1));
        assertEquals(Mode.AVRO, MyKeyboardService.nextModeForSwipe(Mode.EN, -1));
        assertEquals(Mode.EN, MyKeyboardService.nextModeForSwipe(Mode.BANGLA, -1));
        assertEquals(Mode.BANGLA, MyKeyboardService.nextModeForSwipe(Mode.AVRO, -1));

        assertEquals(". ", MyKeyboardService.getDoubleSpaceTextForMode(Mode.EN));
        assertEquals("। ", MyKeyboardService.getDoubleSpaceTextForMode(Mode.BANGLA));
        assertEquals("। ", MyKeyboardService.getDoubleSpaceTextForMode(Mode.AVRO));

        assertArrayEquals(new String[]{"/", "।", "?", "!", ":"}, MyKeyboardService.PERIOD_POPUP_OPTIONS);
        assertArrayEquals(new String[]{"'", "।", "⚙"}, MyKeyboardService.COMMA_POPUP_OPTIONS);
    }

    @Test
    public void newPrefsPersistAndClampProperly() {
        assertEquals(4, KeyboardPrefs.getKeyGapDp(context));
        KeyboardPrefs.setKeyGapDp(context, 7);
        assertEquals(7, KeyboardPrefs.getKeyGapDp(context));
        KeyboardPrefs.setKeyGapDp(context, 99);
        assertEquals(KeyboardPrefs.MAX_KEY_GAP_DP, KeyboardPrefs.getKeyGapDp(context));

        assertEquals(20, KeyboardPrefs.getFontSizeSp(context));
        KeyboardPrefs.setFontSizeSp(context, 22);
        assertEquals(22, KeyboardPrefs.getFontSizeSp(context));
        KeyboardPrefs.setFontSizeSp(context, 5);
        assertEquals(KeyboardPrefs.MIN_FONT_SIZE_SP, KeyboardPrefs.getFontSizeSp(context));

        assertEquals(45, KeyboardPrefs.getVibrationStrength(context));
        KeyboardPrefs.setVibrationStrength(context, 80);
        assertEquals(80, KeyboardPrefs.getVibrationStrength(context));
        KeyboardPrefs.setVibrationStrength(context, 200);
        assertEquals(KeyboardPrefs.MAX_VIBRATION_STRENGTH, KeyboardPrefs.getVibrationStrength(context));

        assertFalse(KeyboardPrefs.isSoundEnabled(context));
        KeyboardPrefs.setSoundEnabled(context, true);
        assertTrue(KeyboardPrefs.isSoundEnabled(context));

        assertTrue(KeyboardPrefs.isSuggestionsEnabled(context));
        KeyboardPrefs.setSuggestionsEnabled(context, false);
        assertFalse(KeyboardPrefs.isSuggestionsEnabled(context));

        assertTrue(KeyboardPrefs.isAutoCapitalEnabled(context));
        KeyboardPrefs.setAutoCapitalEnabled(context, false);
        assertFalse(KeyboardPrefs.isAutoCapitalEnabled(context));

        assertTrue(KeyboardPrefs.isDoubleSpacePeriodEnabled(context));
        KeyboardPrefs.setDoubleSpacePeriodEnabled(context, false);
        assertFalse(KeyboardPrefs.isDoubleSpacePeriodEnabled(context));

        assertEquals(KeyboardPrefs.APP_THEME_DARK, KeyboardPrefs.getAppThemeMode(context));
        KeyboardPrefs.setAppThemeMode(context, KeyboardPrefs.APP_THEME_LIGHT);
        assertEquals(KeyboardPrefs.APP_THEME_LIGHT, KeyboardPrefs.getAppThemeMode(context));
        KeyboardPrefs.setAppThemeMode(context, KeyboardPrefs.APP_THEME_AUTO);
        assertEquals(KeyboardPrefs.APP_THEME_AUTO, KeyboardPrefs.getAppThemeMode(context));
        KeyboardPrefs.setAppThemeMode(context, "invalid");
        assertEquals(KeyboardPrefs.APP_THEME_DARK, KeyboardPrefs.getAppThemeMode(context));

        assertFalse(KeyboardPrefs.isIncognitoEnabled(context));
        assertTrue(KeyboardPrefs.toggleIncognito(context));
        assertTrue(KeyboardPrefs.isIncognitoEnabled(context));
        assertFalse(KeyboardPrefs.toggleIncognito(context));
    }

    @Test
    public void manualWordAddAndJsonBackupRestoreRoundTrip() {
        assertFalse(KeyboardPrefs.addManualWord(context, "a", null));
        assertTrue(KeyboardPrefs.addManualWord(context, "রাহিম", "rahim"));
        List<KeyboardPrefs.LearnedWord> learned = KeyboardPrefs.getLearnedWords(context);
        assertEquals(1, learned.size());
        assertEquals("রাহিম", learned.get(0).word);
        assertEquals("rahim", learned.get(0).romanKey);
        assertTrue(learned.get(0).count >= KeyboardPrefs.LEARN_WORD_THRESHOLD);

        // Configure several settings + pinned clipboard
        KeyboardPrefs.setThemeId(context, KeyboardTheme.ID_GREEN_FOREST);
        KeyboardPrefs.setKeyGapDp(context, 6);
        KeyboardPrefs.setFontSizeSp(context, 23);
        KeyboardPrefs.setVibrationStrength(context, 75);
        KeyboardPrefs.setSoundEnabled(context, true);
        KeyboardPrefs.setShowNumberRow(context, false);
        KeyboardPrefs.setVolumeCursorEnabled(context, false);
        KeyboardPrefs.setCvxLongPressEnabled(context, false);
        KeyboardPrefs.setLetterSymbolLongPressEnabled(context, false);
        KeyboardPrefs.setAppThemeMode(context, KeyboardPrefs.APP_THEME_LIGHT);
        KeyboardPrefs.addClipboardText(context, "important pinned note");
        KeyboardPrefs.togglePinClipboardItem(context, "important pinned note");

        String json = KeyboardPrefs.exportBackupJson(context);
        assertNotNull(json);
        assertTrue(json.contains(KeyboardTheme.ID_GREEN_FOREST));
        assertTrue(json.contains("রাহিম"));
        assertTrue(json.contains("important pinned note"));

        // Wipe prefs and restore
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
        assertEquals(KeyboardTheme.ID_DARK_TEAL, KeyboardPrefs.getThemeId(context));
        assertTrue(KeyboardPrefs.getLearnedWords(context).isEmpty());
        assertTrue(KeyboardPrefs.getPinnedClipboardItems(context).isEmpty());

        assertTrue(KeyboardPrefs.importBackupJson(context, json));
        assertEquals(KeyboardTheme.ID_GREEN_FOREST, KeyboardPrefs.getThemeId(context));
        assertEquals(6, KeyboardPrefs.getKeyGapDp(context));
        assertEquals(23, KeyboardPrefs.getFontSizeSp(context));
        assertEquals(75, KeyboardPrefs.getVibrationStrength(context));
        assertTrue(KeyboardPrefs.isSoundEnabled(context));
        assertFalse(KeyboardPrefs.isShowNumberRow(context));
        assertFalse(KeyboardPrefs.isVolumeCursorEnabled(context));
        assertFalse(KeyboardPrefs.isCvxLongPressEnabled(context));
        assertFalse(KeyboardPrefs.isLetterSymbolLongPressEnabled(context));
        assertEquals(KeyboardPrefs.APP_THEME_LIGHT, KeyboardPrefs.getAppThemeMode(context));
        assertEquals(1, KeyboardPrefs.getLearnedWords(context).size());
        assertEquals("রাহিম", KeyboardPrefs.getLearnedWords(context).get(0).word);
        assertEquals(1, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals("important pinned note", KeyboardPrefs.getPinnedClipboardItems(context).get(0).text);

        // Invalid JSON fails safely
        assertFalse(KeyboardPrefs.importBackupJson(context, "{not-valid-json"));
        assertFalse(KeyboardPrefs.importBackupJson(context, ""));
    }

    @Test
    public void mainActivityHomeHasBannerFloatingCardGridBigCardsAndBottomNav() {
        KeyboardPrefs.setSetupDone(context, true);
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        View decor = activity.getWindow().getDecorView();

        assertNotNull(decor.findViewWithTag("home_hero_banner"));
        android.widget.ImageView bannerImg = decor.findViewWithTag("home_banner_image");
        assertNotNull(bannerImg);
        assertEquals(android.widget.ImageView.ScaleType.FIT_CENTER, bannerImg.getScaleType());
        TextView versionBadge = decor.findViewWithTag("hero_version_badge");
        assertNotNull(versionBadge);
        assertTrue(versionBadge.getText().toString().contains("4.3"));

        // Floating card
        assertNotNull(decor.findViewWithTag("status_card"));
        assertNotNull(decor.findViewWithTag("floating_theme_half"));
        assertNotNull(decor.findViewWithTag("floating_layout_half"));

        // 3x2 icon grid
        String[] gridTags = {
                "grid_theme", "grid_customize", "grid_keymap",
                "grid_settings", "grid_clipboard", "grid_dict"
        };
        for (String tag : gridTags) {
            assertNotNull("Missing grid item tag: " + tag, decor.findViewWithTag(tag));
        }

        // Big cards list
        String[] cardTags = {
                "home_card_learn", "home_card_create_theme",
                "home_card_update", "home_card_whats_new", "home_card_dev"
        };
        for (String tag : cardTags) {
            assertNotNull("Missing big card tag: " + tag, decor.findViewWithTag(tag));
        }

        // Fixed bottom nav bar
        assertNotNull(decor.findViewWithTag("bottom_nav_bar"));
        assertNotNull(decor.findViewWithTag("nav_tab_home"));
        assertNotNull(decor.findViewWithTag("nav_tab_tutorial"));
        assertNotNull(decor.findViewWithTag("nav_tab_profile"));
    }

    @Test
    public void allSubPagesLaunchSuccessfullyWithoutCrash() {
        Class<?>[] activities = {
                ThemeSettingsActivity.class,
                CustomizeActivity.class,
                KeyMapActivity.class,
                KeyboardSettingsActivity.class,
                ClipboardActivity.class,
                PersonalDictionaryActivity.class,
                UpdateActivity.class,
                WhatsNewActivity.class,
                DeveloperInfoActivity.class
        };
        for (Class<?> cls : activities) {
            @SuppressWarnings("unchecked")
            Class<? extends Activity> actCls = (Class<? extends Activity>) cls;
            Activity act = Robolectric.buildActivity(actCls).create().start().resume().get();
            assertNotNull("Failed to launch " + cls.getSimpleName(), act);
            assertNotNull(act.getWindow().getDecorView());
        }

        // Tutorial page (KeyMapActivity) must contain the test typing box + bottom nav
        KeyMapActivity tutorial = Robolectric.buildActivity(KeyMapActivity.class).create().start().resume().get();
        assertNotNull(tutorial.getWindow().getDecorView().findViewWithTag("test_typing_input"));
        assertNotNull(tutorial.getWindow().getDecorView().findViewWithTag("bottom_nav_bar"));

        // What's New page reflects installed 4.3 dynamically on top + version history list
        WhatsNewActivity whatsNew = Robolectric.buildActivity(WhatsNewActivity.class).create().start().resume().get();
        TextView wnBadge = whatsNew.getWindow().getDecorView().findViewWithTag("whats_new_version_badge");
        TextView wnTitle = whatsNew.getWindow().getDecorView().findViewWithTag("whats_new_title_text");
        TextView wnHighlights = whatsNew.getWindow().getDecorView().findViewWithTag("whats_new_highlights_text");
        TextView wnHistory = whatsNew.getWindow().getDecorView().findViewWithTag("whats_new_history_text");
        assertNotNull(wnBadge);
        assertNotNull(wnTitle);
        assertNotNull(wnHighlights);
        assertNotNull(wnHistory);
        assertEquals("Version 4.3", wnBadge.getText().toString());
        assertTrue(wnTitle.getText().toString().contains("4.3"));
        String highlights = wnHighlights.getText().toString();
        assertTrue(highlights.contains("ভার্সন ও আপডেট বাগ fix"));
        assertTrue(highlights.contains("versionCode"));
        String history = wnHistory.getText().toString();
        assertTrue(history.contains("4.2"));
        assertTrue(history.contains("4.1"));
        assertTrue(history.contains("4.0"));

        // Update page reflects current version 4.3 and shows no popup when remote is equal
        UpdateActivity updateAct = Robolectric.buildActivity(UpdateActivity.class).create().start().resume().get();
        TextView updBadge = updateAct.getWindow().getDecorView().findViewWithTag("update_version_badge");
        TextView updComp = updateAct.getWindow().getDecorView().findViewWithTag("update_comparison_text");
        TextView updStatus = updateAct.getWindow().getDecorView().findViewWithTag("update_status_text");
        assertEquals("Version 4.3", updBadge.getText().toString());
        assertTrue(updComp.getText().toString().contains("4.3"));

        updateAct.applyReleaseResult(new UpdateChecker.ReleaseInfo(
                "4.3", 43L, UpdateChecker.DIRECT_APK_DOWNLOAD_URL, false));
        assertEquals("তোমার ভার্সন: 4.3 | সর্বশেষ: 4.3", updComp.getText().toString());
        assertEquals("তুমি সর্বশেষ ভার্সনেই আছো ✓", updStatus.getText().toString());
        org.junit.Assert.assertNull(
                "No update dialog should appear when versionCode is equal",
                org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog());
    }

    @Test
    public void allUiScreensReadDynamicPackageInfoVersion() throws Exception {
        KeyboardPrefs.setSetupDone(context, true);
        android.content.pm.PackageManager pm = context.getPackageManager();
        android.content.pm.PackageInfo info = pm.getPackageInfo(context.getPackageName(), 0);
        info.versionName = "4.9";
        info.setLongVersionCode(49L);
        org.robolectric.Shadows.shadowOf(pm).installPackage(info);

        assertEquals("4.9", AppVersionHelper.getVersionName(context));
        assertEquals(49L, AppVersionHelper.getVersionCode(context));

        MainActivity home = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        TextView heroBadge = home.getWindow().getDecorView().findViewWithTag("hero_version_badge");
        assertEquals("Version 4.9", heroBadge.getText().toString());

        DeveloperInfoActivity dev = Robolectric.buildActivity(DeveloperInfoActivity.class).create().start().resume().get();
        assertTrue(collectAllText(dev.getWindow().getDecorView()).contains("Version 4.9"));

        WhatsNewActivity wn = Robolectric.buildActivity(WhatsNewActivity.class).create().start().resume().get();
        TextView wnBadge = wn.getWindow().getDecorView().findViewWithTag("whats_new_version_badge");
        TextView wnTitle = wn.getWindow().getDecorView().findViewWithTag("whats_new_title_text");
        assertEquals("Version 4.9", wnBadge.getText().toString());
        assertTrue(wnTitle.getText().toString().contains("4.9"));

        org.robolectric.shadows.ShadowAlertDialog.reset();
        UpdateActivity upd = Robolectric.buildActivity(UpdateActivity.class).create().start().resume().get();
        TextView updBadge = upd.getWindow().getDecorView().findViewWithTag("update_version_badge");
        TextView updComp = upd.getWindow().getDecorView().findViewWithTag("update_comparison_text");
        assertEquals("Version 4.9", updBadge.getText().toString());
        assertEquals("তোমার ভার্সন: 4.9", updComp.getText().toString());

        // Remote release with lower versionCode (43 < 49) -> no popup
        upd.applyReleaseResult(new UpdateChecker.ReleaseInfo(
                "4.3", 43L, UpdateChecker.DIRECT_APK_DOWNLOAD_URL, false));
        assertEquals("তোমার ভার্সন: 4.9 | সর্বশেষ: 4.3", updComp.getText().toString());
        assertEquals("তুমি সর্বশেষ ভার্সনেই আছো ✓",
                ((TextView) upd.getWindow().getDecorView().findViewWithTag("update_status_text")).getText().toString());
        org.junit.Assert.assertNull(org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog());
    }

    @Test
    public void keyMapPageMatchesExactAvroRulesAndShortcuts() {
        KeyMapActivity activity = Robolectric.buildActivity(KeyMapActivity.class).create().start().resume().get();
        View decor = activity.getWindow().getDecorView();

        assertNotNull(decor.findViewWithTag("test_typing_input"));
        assertNotNull(decor.findViewWithTag("bottom_nav_bar"));
        assertNotNull(decor.findViewWithTag("keymap_legend_orange"));
        assertNotNull(decor.findViewWithTag("keymap_legend_green"));

        View vowelsSection = decor.findViewWithTag("keymap_section_vowels");
        View consonantsSection = decor.findViewWithTag("keymap_section_consonants");
        View specialSection = decor.findViewWithTag("keymap_section_special");
        View shortcutsSection = decor.findViewWithTag("keymap_section_shortcuts");
        assertNotNull(vowelsSection);
        assertNotNull(consonantsSection);
        assertNotNull(specialSection);
        assertNotNull(shortcutsSection);

        String allText = collectAllText(decor);
        assertTrue(allText.contains("OI"));
        assertTrue(allText.contains("ঐ / ৈ"));
        assertFalse("Old OI / Oi entry must be removed", allText.contains("OI / Oi"));
        assertFalse("Old oi=ঐ entry must be removed", allText.contains("oi=ঐ"));
        assertTrue(allText.replaceAll("\\s+", " ")
                .contains("I U OI O OU Ng NG T Th D Dh N S Sh R Rh TH HH"));

        String consText = collectAllText(consonantsSection);
        assertTrue(consText.contains("kkh"));
        assertTrue(consText.contains("ক্ষ"));
        assertTrue(consText.contains("gg"));
        assertTrue(consText.contains("জ্ঞ"));

        String specialText = collectAllText(specialSection);
        assertTrue(specialText.contains("biSwo=বিশ্ব"));
        assertTrue(specialText.contains("swagotom=স্বাগতম"));
        assertTrue(specialText.contains("koi=কই"));
        assertTrue(specialText.contains("kOI=কৈ"));
        assertTrue(specialText.contains("kOU=কৌ"));
        assertTrue(specialText.contains("kou=কউ"));
        assertTrue(specialText.contains("byay=ব্যয়"));
        assertTrue(specialText.contains("pro=প্র"));
        assertTrue(specialText.contains("kormo=কর্ম"));
        assertTrue(specialText.contains("kk=ক্ক"));

        TextView shortcutsBody = decor.findViewWithTag("keymap_shortcuts_body");
        assertNotNull(shortcutsBody);
        String sc = shortcutsBody.getText().toString();
        assertTrue(sc.contains("Space টানলে ভাষা বদল"));
        assertTrue(sc.contains("Volume button cursor"));
        assertTrue(sc.contains("C/V/X long press copy/paste/cut"));
        assertTrue(sc.contains("a=@"));
        assertTrue(sc.contains("d=৳"));
        assertTrue(sc.contains("দাঁড়ি, কমা, প্রশ্নবোধক, নতুন লাইন, মুছে ফেলো"));
    }

    private static String collectAllText(View view) {
        StringBuilder sb = new StringBuilder();
        collectAllTextInto(view, sb);
        return sb.toString();
    }

    private static void collectAllTextInto(View view, StringBuilder sb) {
        if (view instanceof TextView) {
            sb.append(((TextView) view).getText()).append('\n');
        } else if (view instanceof android.view.ViewGroup) {
            android.view.ViewGroup vg = (android.view.ViewGroup) view;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectAllTextInto(vg.getChildAt(i), sb);
            }
        }
    }

    @Test
    public void emojiSearchMiniKeyboardFiltersLiveInEnglishAndBangla() {
        EmojiPanelView panel = new EmojiPanelView(context, new EmojiPanelView.Listener() {
            @Override public void onEmojiSelected(String emoji) {}
            @Override public void onCloseRequested() {}
            @Override public void onAttachBackspace(TextView backspaceBtn) {}
            @Override public void onHapticFeedback(View view) {}
        });

        assertFalse(panel.isInSearchMode());
        // Tapping search bar activates search mode with mini English QWERTY keys
        panel.findViewWithTag("emoji_search_bar").performClick();
        assertTrue(panel.isInSearchMode());
        assertEquals(View.VISIBLE, panel.findViewWithTag("emoji_search_mode_container").getVisibility());
        assertEquals(View.VISIBLE, panel.findViewWithTag("emoji_mini_keyboard").getVisibility());

        // Type "love" via mini keyboard buttons
        panel.findViewWithTag("emoji_search_key_l").performClick();
        panel.findViewWithTag("emoji_search_key_o").performClick();
        panel.findViewWithTag("emoji_search_key_v").performClick();
        panel.findViewWithTag("emoji_search_key_e").performClick();
        assertEquals("love", panel.getSearchQuery());

        android.widget.LinearLayout resultsRow = panel.findViewWithTag("emoji_search_results_row");
        assertTrue("Expected filtered love emoji results", resultsRow.getChildCount() > 0);
        boolean foundHeart = false;
        for (int i = 0; i < resultsRow.getChildCount(); i++) {
            String txt = ((TextView) resultsRow.getChildAt(i)).getText().toString();
            if ("❤️".equals(txt)) {
                foundHeart = true;
                break;
            }
        }
        assertTrue("Expected ❤️ in love search results", foundHeart);

        // Backspace removes one character
        panel.findViewWithTag("emoji_search_backspace").performClick();
        assertEquals("lov", panel.getSearchQuery());

        // Bangla keyword search works
        assertTrue(EmojiData.search("হাসি").contains("😊"));
        assertTrue(EmojiData.search("ভালোবাসা").contains("❤️"));

        // Close button returns to emoji browse grid
        panel.findViewWithTag("emoji_search_close").performClick();
        assertFalse(panel.isInSearchMode());
        assertEquals(View.GONE, panel.findViewWithTag("emoji_search_mode_container").getVisibility());
    }

    @Test
    public void coreAvroAndEnglishSuggestionsRemainIntact() {
        assertEquals("আমি", AvroParser.parse("ami"));
        assertEquals("তুমি", AvroParser.parse("tumi"));
        assertEquals("বিশ্ব", AvroParser.parse("biSwo"));

        EnglishDictionary.init(context);
        String[] suggestions = SuggestionEngine.getSuggestions(Mode.EN, "hel", "", null);
        boolean foundHello = false;
        for (String s : suggestions) {
            if ("hello".equalsIgnoreCase(s)) {
                foundHello = true;
                break;
            }
        }
        assertTrue("Expected 'hello' suggestion for 'hel'", foundHello);
    }

    @Test
    public void textEditPanelRendersAllActions() {
        final String[] lastAction = {""};
        TextEditPanelView panel = new TextEditPanelView(context, new TextEditPanelView.Listener() {
            @Override public void onAction(TextEditPanelView.Action action) { lastAction[0] = action.name(); }
            @Override public void onCloseRequested() { lastAction[0] = "CLOSE"; }
            @Override public void onHapticFeedback(View view) {}
        });
        assertNotNull(panel);
        assertTrue(panel.getChildCount() >= 2);
        String[] tags = {
                "text_edit_select_all",
                "text_edit_copy",
                "text_edit_cut",
                "text_edit_paste",
                "text_edit_undo",
                "text_edit_close"
        };
        for (String tag : tags) {
            assertNotNull("Missing action tag: " + tag, panel.findViewWithTag(tag));
        }
    }

    @Test
    public void ridmikEmojiPanelDefaultTabSwipeAndBottomBarWork() {
        EmojiPanelView panel = new EmojiPanelView(context, new EmojiPanelView.Listener() {
            @Override public void onEmojiSelected(String emoji) {}
            @Override public void onCloseRequested() {}
            @Override public void onAttachBackspace(TextView backspaceBtn) {}
            @Override public void onHapticFeedback(View view) {}
        });

        // No recents -> defaults to SMILEYS
        panel.openAndRefresh();
        assertEquals(EmojiData.Category.SMILEYS, panel.getSelectedCategory());

        // Grid has 9 columns
        android.widget.LinearLayout grid = panel.findViewWithTag("emoji_grid_container");
        assertTrue(grid.getChildCount() > 0);
        android.widget.LinearLayout firstRow = (android.widget.LinearLayout) grid.getChildAt(0);
        assertEquals(EmojiPanelView.GRID_COLUMNS, firstRow.getChildCount());
        assertEquals(EmojiPanelView.EMOJI_TEXT_SIZE_SP, 30);

        // Swipe / delta changes category
        panel.switchCategoryByDelta(1);
        assertEquals(EmojiData.Category.NATURE, panel.getSelectedCategory());
        panel.switchCategoryByDelta(-1);
        assertEquals(EmojiData.Category.SMILEYS, panel.getSelectedCategory());

        // Bottom bar controls exist & kaomoji button opens KAOMOJI category
        assertNotNull(panel.findViewWithTag("emoji_abc_button"));
        assertNotNull(panel.findViewWithTag("emoji_mode_smileys_button"));
        assertNotNull(panel.findViewWithTag("emoji_kaomoji_button"));
        assertNotNull(panel.findViewWithTag("emoji_gif_button"));
        assertNotNull(panel.findViewWithTag("emoji_backspace_button"));

        panel.findViewWithTag("emoji_kaomoji_button").performClick();
        assertEquals(EmojiData.Category.KAOMOJI, panel.getSelectedCategory());
        panel.findViewWithTag("emoji_mode_smileys_button").performClick();
        assertEquals(EmojiData.Category.SMILEYS, panel.getSelectedCategory());

        // Recording a recent emoji makes RECENT the default tab on reopen
        KeyboardPrefs.recordRecentEmoji(context, "🔥");
        panel.openAndRefresh();
        assertEquals(EmojiData.Category.RECENT, panel.getSelectedCategory());
    }

    @Test
    public void volumeCursorAndCvxShortcutsHelpersAndCustomizeTogglesWork() {
        assertTrue(KeyboardPrefs.isVolumeCursorEnabled(context));
        assertTrue(KeyboardPrefs.isCvxLongPressEnabled(context));

        assertEquals(1, MyKeyboardService.cursorDirectionForVolumeKey(android.view.KeyEvent.KEYCODE_VOLUME_UP));
        assertEquals(-1, MyKeyboardService.cursorDirectionForVolumeKey(android.view.KeyEvent.KEYCODE_VOLUME_DOWN));
        assertEquals(0, MyKeyboardService.cursorDirectionForVolumeKey(android.view.KeyEvent.KEYCODE_SPACE));
        assertTrue(MyKeyboardService.volumeRepeatIntervalMs(1200L) < MyKeyboardService.volumeRepeatIntervalMs(300L));

        assertEquals("C", MyKeyboardService.getCvxHintLabel("c"));
        assertEquals("C", MyKeyboardService.getCvxHintLabel("C"));
        assertEquals("V", MyKeyboardService.getCvxHintLabel("v"));
        assertEquals("X", MyKeyboardService.getCvxHintLabel("x"));
        org.junit.Assert.assertNull(MyKeyboardService.getCvxHintLabel("a"));

        CustomizeActivity activity = Robolectric.buildActivity(CustomizeActivity.class)
                .create().start().resume().get();
        View decor = activity.getWindow().getDecorView();

        android.widget.Switch volSwitch = decor.findViewWithTag("toggle_volume_cursor_switch");
        android.widget.Switch cvxSwitch = decor.findViewWithTag("toggle_cvx_long_press_switch");
        assertNotNull(volSwitch);
        assertNotNull(cvxSwitch);
        assertTrue(volSwitch.isChecked());
        assertTrue(cvxSwitch.isChecked());

        volSwitch.performClick();
        cvxSwitch.performClick();
        assertFalse(KeyboardPrefs.isVolumeCursorEnabled(context));
        assertFalse(KeyboardPrefs.isCvxLongPressEnabled(context));
    }

    @Test
    public void bottomNavBarLayoutAndSelectionStateAreConsistentAcrossTabs() {
        KeyboardPrefs.setSetupDone(context, true);
        float density = context.getResources().getDisplayMetrics().density;
        float scaledDensity = context.getResources().getDisplayMetrics().scaledDensity;

        // Home tab selected on MainActivity
        MainActivity home = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        View homeDecor = home.getWindow().getDecorView();
        View navRow = homeDecor.findViewWithTag("bottom_nav_row");
        assertNotNull(navRow);
        assertEquals(Math.round(72 * density), navRow.getLayoutParams().height);
        assertEquals(Math.round(16 * density), navRow.getPaddingLeft());
        assertEquals(Math.round(16 * density), navRow.getPaddingRight());

        TextView lblHome = homeDecor.findViewWithTag("nav_label_home");
        TextView lblTutorial = homeDecor.findViewWithTag("nav_label_tutorial");
        TextView lblProfile = homeDecor.findViewWithTag("nav_label_profile");
        assertNotNull(lblHome);
        assertNotNull(lblTutorial);
        assertNotNull(lblProfile);
        assertEquals(12f, lblHome.getTextSize() / scaledDensity, 0.5f);
        assertEquals(12f, lblTutorial.getTextSize() / scaledDensity, 0.5f);
        assertEquals(12f, lblProfile.getTextSize() / scaledDensity, 0.5f);
        assertNotNull(homeDecor.findViewWithTag("nav_pill_home").getBackground());
        org.junit.Assert.assertNull(homeDecor.findViewWithTag("nav_pill_tutorial").getBackground());
        org.junit.Assert.assertNull(homeDecor.findViewWithTag("nav_pill_profile").getBackground());

        // Tutorial tab selected on KeyMapActivity
        KeyMapActivity tutorial = Robolectric.buildActivity(KeyMapActivity.class).create().start().resume().get();
        View tutDecor = tutorial.getWindow().getDecorView();
        org.junit.Assert.assertNull(tutDecor.findViewWithTag("nav_pill_home").getBackground());
        assertNotNull(tutDecor.findViewWithTag("nav_pill_tutorial").getBackground());
        org.junit.Assert.assertNull(tutDecor.findViewWithTag("nav_pill_profile").getBackground());

        // Profile tab selected on DeveloperInfoActivity
        DeveloperInfoActivity profile = Robolectric.buildActivity(DeveloperInfoActivity.class).create().start().resume().get();
        View profDecor = profile.getWindow().getDecorView();
        org.junit.Assert.assertNull(profDecor.findViewWithTag("nav_pill_home").getBackground());
        org.junit.Assert.assertNull(profDecor.findViewWithTag("nav_pill_tutorial").getBackground());
        assertNotNull(profDecor.findViewWithTag("nav_pill_profile").getBackground());
    }

    @Test
    public void letterSymbolLongPressMappingsPrefsAndCustomizeToggleWork() {
        assertTrue(KeyboardPrefs.isLetterSymbolLongPressEnabled(context));

        // Row 2 EN/Avro
        assertEquals("@", MyKeyboardService.getLetterSymbol("a"));
        assertEquals("#", MyKeyboardService.getLetterSymbol("s"));
        assertEquals("৳", MyKeyboardService.getLetterSymbol("d"));
        assertEquals("%", MyKeyboardService.getLetterSymbol("f"));
        assertEquals("&", MyKeyboardService.getLetterSymbol("g"));
        assertEquals("-", MyKeyboardService.getLetterSymbol("h"));
        assertEquals("+", MyKeyboardService.getLetterSymbol("j"));
        assertEquals("(", MyKeyboardService.getLetterSymbol("k"));
        assertEquals(")", MyKeyboardService.getLetterSymbol("l"));

        // Row 3 EN/Avro (no symbol on x, c, v)
        assertEquals("*", MyKeyboardService.getLetterSymbol("z"));
        org.junit.Assert.assertNull(MyKeyboardService.getLetterSymbol("x"));
        org.junit.Assert.assertNull(MyKeyboardService.getLetterSymbol("c"));
        org.junit.Assert.assertNull(MyKeyboardService.getLetterSymbol("v"));
        assertEquals(";", MyKeyboardService.getLetterSymbol("b"));
        assertEquals("!", MyKeyboardService.getLetterSymbol("n"));
        assertEquals("?", MyKeyboardService.getLetterSymbol("m"));

        // Bangla row positions match Row 2 (0..8) and Row 3 (0, 4..6; skip 1..3)
        assertEquals("@", MyKeyboardService.getBanglaRowSymbol(2, 0));
        assertEquals("৳", MyKeyboardService.getBanglaRowSymbol(2, 2));
        assertEquals(")", MyKeyboardService.getBanglaRowSymbol(2, 8));
        org.junit.Assert.assertNull(MyKeyboardService.getBanglaRowSymbol(2, 9));
        assertEquals("*", MyKeyboardService.getBanglaRowSymbol(3, 0));
        org.junit.Assert.assertNull(MyKeyboardService.getBanglaRowSymbol(3, 1));
        org.junit.Assert.assertNull(MyKeyboardService.getBanglaRowSymbol(3, 2));
        org.junit.Assert.assertNull(MyKeyboardService.getBanglaRowSymbol(3, 3));
        assertEquals(";", MyKeyboardService.getBanglaRowSymbol(3, 4));
        assertEquals("!", MyKeyboardService.getBanglaRowSymbol(3, 5));
        assertEquals("?", MyKeyboardService.getBanglaRowSymbol(3, 6));
        org.junit.Assert.assertNull(MyKeyboardService.getBanglaRowSymbol(3, 7));

        CustomizeActivity activity = Robolectric.buildActivity(CustomizeActivity.class)
                .create().start().resume().get();
        android.widget.Switch symSwitch = activity.getWindow().getDecorView()
                .findViewWithTag("toggle_letter_symbol_switch");
        assertNotNull(symSwitch);
        assertTrue(symSwitch.isChecked());
        symSwitch.performClick();
        assertFalse(KeyboardPrefs.isLetterSymbolLongPressEnabled(context));
    }
}
