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
}
