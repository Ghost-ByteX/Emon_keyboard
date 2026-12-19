package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;

import com.emon.keyboard.KeyboardPrefs.ClipboardItem;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class KeyboardFeaturesTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.clearAllClipboardIncludingPinnedForTests(context);
        KeyboardPrefs.resetSizeDefaults(context);
    }

    @Test
    public void emojiDataHasAtLeast300Emojis() {
        assertTrue("Expected 300+ emojis, got " + EmojiData.getTotalEmojiCount(),
                EmojiData.getTotalEmojiCount() >= 300);
        assertEquals(9, EmojiData.Category.values().length);
    }

    @Test
    public void clipboardHistoryLimitsTo20AndKeepsPinnedOnTop() {
        for (int i = 1; i <= 25; i++) {
            KeyboardPrefs.addClipboardText(context, "item " + i);
        }
        List<ClipboardItem> recent = KeyboardPrefs.getRecentClipboardItems(context);
        assertEquals(20, recent.size());
        assertEquals("item 25", recent.get(0).text);

        // Pin item 10
        KeyboardPrefs.togglePinClipboardItem(context, "item 10");
        assertEquals(1, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals("item 10", KeyboardPrefs.getPinnedClipboardItems(context).get(0).text);
        assertTrue(KeyboardPrefs.getPinnedClipboardItems(context).get(0).pinned);

        // Adding 30 more recent copies must NEVER remove pinned item and Recent stays capped at 20
        for (int i = 26; i <= 55; i++) {
            KeyboardPrefs.addClipboardText(context, "item " + i);
        }
        assertEquals(20, KeyboardPrefs.getRecentClipboardItems(context).size());
        assertEquals(1, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals("item 10", KeyboardPrefs.getPinnedClipboardItems(context).get(0).text);

        // Clear All must clear ONLY Recent items, keeping Pinned items forever
        KeyboardPrefs.clearRecentClipboardHistory(context);
        assertEquals(0, KeyboardPrefs.getRecentClipboardItems(context).size());
        assertEquals(1, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals("item 10", KeyboardPrefs.getPinnedClipboardItems(context).get(0).text);

        // Unpin moves item back to Recent
        KeyboardPrefs.togglePinClipboardItem(context, "item 10");
        assertEquals(0, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals(1, KeyboardPrefs.getRecentClipboardItems(context).size());
        assertEquals("item 10", KeyboardPrefs.getRecentClipboardItems(context).get(0).text);

        // Re-pin and then explicitly delete
        KeyboardPrefs.togglePinClipboardItem(context, "item 10");
        KeyboardPrefs.deleteClipboardItem(context, "item 10");
        assertEquals(0, KeyboardPrefs.getPinnedClipboardItems(context).size());
        assertEquals(0, KeyboardPrefs.getRecentClipboardItems(context).size());
    }

    @Test
    public void sizeSettingsPersistInPrefs() {
        KeyboardPrefs.setHeightPercent(context, 120);
        KeyboardPrefs.setKeySizePercent(context, 110);
        KeyboardPrefs.setBottomPaddingDp(context, 18);

        assertEquals(120, KeyboardPrefs.getHeightPercent(context));
        assertEquals(110, KeyboardPrefs.getKeySizePercent(context));
        assertEquals(18, KeyboardPrefs.getBottomPaddingDp(context));
    }

    @Test
    public void recentEmojisKeepLatestFirst() {
        KeyboardPrefs.recordRecentEmoji(context, "😀");
        KeyboardPrefs.recordRecentEmoji(context, "❤️");
        KeyboardPrefs.recordRecentEmoji(context, "😀");
        List<String> recent = KeyboardPrefs.getRecentEmojis(context);
        assertEquals("😀", recent.get(0));
        assertEquals("❤️", recent.get(1));
        assertEquals(2, recent.size());
    }

    @Test
    public void modeDigitsAndOppositeConversionWorkCorrectly() {
        assertEquals("1", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.EN)[0]);
        assertEquals("0", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.EN)[9]);
        assertEquals("১", KeyboardLayouts.getOppositeDigitsRowForMode(KeyboardLayouts.Mode.EN)[0]);

        assertEquals("১", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.BANGLA)[0]);
        assertEquals("০", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.BANGLA)[9]);
        assertEquals("1", KeyboardLayouts.getOppositeDigitsRowForMode(KeyboardLayouts.Mode.BANGLA)[0]);

        assertEquals("১", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.AVRO)[0]);
        assertEquals("০", KeyboardLayouts.getDigitsRowForMode(KeyboardLayouts.Mode.AVRO)[9]);
        assertEquals("1", KeyboardLayouts.getOppositeDigitsRowForMode(KeyboardLayouts.Mode.AVRO)[0]);

        assertEquals("১", KeyboardLayouts.getOppositeDigit("1"));
        assertEquals("1", KeyboardLayouts.getOppositeDigit("১"));
        assertEquals("০", KeyboardLayouts.getOppositeDigit("0"));
        assertEquals("0", KeyboardLayouts.getOppositeDigit("০"));
        assertTrue(KeyboardLayouts.isDigitKey("5"));
        assertTrue(KeyboardLayouts.isDigitKey("৫"));
        assertFalse(KeyboardLayouts.isDigitKey("।"));
    }

    @Test
    public void numpadPanelRendersExpectedDigitsPerMode() {
        NumpadPanelView panel = new NumpadPanelView(context, new NumpadPanelView.Listener() {
            @Override public void onDigitPressed(String digit) {}
            @Override public void onSymbolPressed(String symbol) {}
            @Override public void onSpacePressed() {}
            @Override public void onEnterPressed() {}
            @Override public void onCloseRequested() {}
            @Override public void onOpenSymbols() {}
            @Override public void onAttachBackspace(android.widget.TextView backspaceBtn) {}
            @Override public void onShowPopup(android.view.View anchor, String label) {}
            @Override public void onDismissPopup() {}
            @Override public void onHapticFeedback(android.view.View view) {}
        });

        panel.updateModeAndScale(KeyboardLayouts.Mode.BANGLA, 100, 100);
        assertEquals(5, panel.getChildCount());
        android.view.ViewGroup row1Bn = (android.view.ViewGroup) panel.getChildAt(0);
        android.view.ViewGroup firstKeyBn = (android.view.ViewGroup) row1Bn.getChildAt(0);
        assertEquals("১", ((android.widget.TextView) firstKeyBn.getChildAt(0)).getText().toString());
        assertEquals("1", ((android.widget.TextView) firstKeyBn.getChildAt(1)).getText().toString());

        panel.updateModeAndScale(KeyboardLayouts.Mode.EN, 100, 100);
        android.view.ViewGroup row1En = (android.view.ViewGroup) panel.getChildAt(0);
        android.view.ViewGroup firstKeyEn = (android.view.ViewGroup) row1En.getChildAt(0);
        assertEquals("1", ((android.widget.TextView) firstKeyEn.getChildAt(0)).getText().toString());
        assertEquals("১", ((android.widget.TextView) firstKeyEn.getChildAt(1)).getText().toString());

        panel.updateModeAndScale(KeyboardLayouts.Mode.AVRO, 100, 100);
        android.view.ViewGroup row4Avro = (android.view.ViewGroup) panel.getChildAt(3);
        android.view.ViewGroup stopKeyAvro = (android.view.ViewGroup) row4Avro.getChildAt(0);
        assertEquals("।", ((android.widget.TextView) stopKeyAvro.getChildAt(0)).getText().toString());
        assertEquals(".", ((android.widget.TextView) stopKeyAvro.getChildAt(1)).getText().toString());
    }

    @Test
    public void symbolsPagesContainAllRequestedSymbols() {
        java.util.Set<String> page1 = new java.util.HashSet<>();
        java.util.Collections.addAll(page1, KeyboardLayouts.SYM_ROW_0);
        java.util.Collections.addAll(page1, KeyboardLayouts.SYM_ROW_1);
        java.util.Collections.addAll(page1, KeyboardLayouts.SYM_ROW_2);
        java.util.Collections.addAll(page1, KeyboardLayouts.SYM_ROW_3);

        String[] requiredP1 = {
                "1", "2", "3", "4", "5", "6", "7", "8", "9", "0",
                "@", "#", "৳", "%", "&", "-", "+", "(", ")", "/",
                "*", "\"", "'", ":", ";", "!", "?",
                "৷", "ঃ", "ং", "ঁ", "ৎ", "ড়", "ঢ়", "য়"
        };
        for (String sym : requiredP1) {
            assertTrue("Missing Page 1 symbol: " + sym, page1.contains(sym));
        }

        java.util.Set<String> page2 = new java.util.HashSet<>();
        java.util.Collections.addAll(page2, KeyboardLayouts.SYM2_ROW_0);
        java.util.Collections.addAll(page2, KeyboardLayouts.SYM2_ROW_1);
        java.util.Collections.addAll(page2, KeyboardLayouts.SYM2_ROW_2);
        java.util.Collections.addAll(page2, KeyboardLayouts.SYM2_ROW_3);

        String[] requiredP2 = {
                "~", "`", "|", "•", "√", "π", "÷", "×", "¶", "Δ",
                "£", "€", "$", "¢", "^", "°", "=", "{", "}", "[", "]",
                "<", ">", "©", "®", "™", "✓", "✔", "✗", "★", "♥",
                "♠", "♣", "♦", "♪", "♫", "←", "→", "↑", "↓"
        };
        for (String sym : requiredP2) {
            assertTrue("Missing Page 2 symbol: " + sym, page2.contains(sym));
        }
    }

    @Test
    public void themeGalleryContainsAllEightThemesAndLookupFallsBackSafely() {
        List<KeyboardTheme> themes = KeyboardTheme.allThemes();
        assertEquals(8, themes.size());

        String[] expectedIds = {
                KeyboardTheme.ID_DARK_TEAL,
                KeyboardTheme.ID_AMOLED_BLACK,
                KeyboardTheme.ID_LIGHT_WHITE,
                KeyboardTheme.ID_PURPLE_NIGHT,
                KeyboardTheme.ID_BLUE_OCEAN,
                KeyboardTheme.ID_PINK_ROSE,
                KeyboardTheme.ID_GREEN_FOREST,
                KeyboardTheme.ID_ORANGE_SUNSET
        };
        for (String id : expectedIds) {
            KeyboardTheme found = KeyboardTheme.getById(id);
            assertEquals(id, found.id);
        }

        assertEquals(KeyboardTheme.ID_DARK_TEAL, KeyboardTheme.getById("non_existent").id);
        assertEquals(KeyboardTheme.ID_DARK_TEAL, KeyboardTheme.getById(null).id);
        assertTrue(KeyboardTheme.LIGHT_WHITE.isLight);
        assertFalse(KeyboardTheme.AMOLED_BLACK.isLight);
    }

    @Test
    public void themeOpacityAndDarknessOverlayWorkCorrectly() {
        assertEquals(android.graphics.Color.TRANSPARENT,
                KeyboardTheme.applyOpacity(android.graphics.Color.TRANSPARENT, 50));

        int halfAlpha = KeyboardTheme.applyOpacity(0xFFFFFFFF, 50);
        assertTrue("Expected alpha near 128, got " + android.graphics.Color.alpha(halfAlpha),
                Math.abs(android.graphics.Color.alpha(halfAlpha) - 128) <= 1);

        int overlay45 = KeyboardBackgroundHelper.createDarknessOverlayColor(45);
        assertTrue(android.graphics.Color.alpha(overlay45) > 100);
        assertEquals(0, android.graphics.Color.red(overlay45));
    }

    @Test
    public void themeAndKeyStylePrefsPersistAndClampBounds() {
        KeyboardPrefs.setThemeId(context, KeyboardTheme.ID_PURPLE_NIGHT);
        assertEquals(KeyboardTheme.ID_PURPLE_NIGHT, KeyboardPrefs.getThemeId(context));
        assertEquals(KeyboardTheme.ID_PURPLE_NIGHT, KeyboardPrefs.getActiveTheme(context).id);

        KeyboardPrefs.setBgBlur(context, 18);
        assertEquals(18, KeyboardPrefs.getBgBlur(context));
        KeyboardPrefs.setBgBlur(context, 999);
        assertEquals(KeyboardPrefs.MAX_BG_BLUR, KeyboardPrefs.getBgBlur(context));

        KeyboardPrefs.setBgDarkness(context, 60);
        assertEquals(60, KeyboardPrefs.getBgDarkness(context));
        KeyboardPrefs.setBgDarkness(context, 100);
        assertEquals(KeyboardPrefs.MAX_BG_DARKNESS, KeyboardPrefs.getBgDarkness(context));

        KeyboardPrefs.setKeyTransparencyPercent(context, 30);
        assertEquals(30, KeyboardPrefs.getKeyTransparencyPercent(context));
        assertEquals(70, KeyboardPrefs.getKeyOpacityPercent(context));
        KeyboardPrefs.setKeyTransparencyPercent(context, 95);
        assertEquals(KeyboardPrefs.MAX_TRANSPARENCY_PERCENT, KeyboardPrefs.getKeyTransparencyPercent(context));

        KeyboardPrefs.setKeyCornerRadiusDp(context, 20);
        assertEquals(20, KeyboardPrefs.getKeyCornerRadiusDp(context));
        KeyboardPrefs.setKeyCornerRadiusDp(context, -5);
        assertEquals(KeyboardPrefs.MIN_CORNER_RADIUS_DP, KeyboardPrefs.getKeyCornerRadiusDp(context));

        KeyboardPrefs.setKeyBorderEnabled(context, false);
        assertFalse(KeyboardPrefs.isKeyBorderEnabled(context));
        KeyboardPrefs.setKeyBorderEnabled(context, true);
        assertTrue(KeyboardPrefs.isKeyBorderEnabled(context));

        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_THEME_ID));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BG_PHOTO_URI));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BG_BLUR));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BG_DARKNESS));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_TRANSPARENCY_PERCENT));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_CORNER_RADIUS_DP));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BORDER_ENABLED));
        assertFalse(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_HAPTIC_ENABLED));
    }
}
