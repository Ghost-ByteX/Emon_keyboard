package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputContentInfo;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.view.inputmethod.EditorInfoCompat;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLog;
import org.robolectric.shadows.ShadowToast;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class KaomojiStickerTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
        // Robolectric assigns a fresh temp cacheDir per test method while FileProvider caches roots statically.
        try {
            java.lang.reflect.Field cacheField =
                    androidx.core.content.FileProvider.class.getDeclaredField("sCache");
            cacheField.setAccessible(true);
            Object cache = cacheField.get(null);
            if (cache instanceof java.util.Map) {
                ((java.util.Map<?, ?>) cache).clear();
            }
        } catch (Throwable ignored) {
        }
    }

    @Test
    public void kaomojiLibraryHasOver200UniqueCategorizedItems() {
        assertTrue("Expected at least 200 unique kaomoji, got " + EmojiData.KAOMOJI.length,
                EmojiData.KAOMOJI.length >= 200);
        assertTrue("Expected at least 10 categories", EmojiData.KAOMOJI_GROUPS.length >= 10);

        Set<String> seen = new HashSet<>();
        for (String item : EmojiData.KAOMOJI) {
            assertNotNull(item);
            assertFalse(item.isEmpty());
            assertTrue("Duplicate kaomoji found: " + item, seen.add(item));
            assertTrue(EmojiData.isKaomoji(item));
        }

        String[] required = {
                "(◕‿◕)", "(＾▽＾)", "(♡‿♡)", "(╥﹏╥)", "(ಠ_ಠ)",
                "(⊙_⊙)", "(=^･ω･^=)", "ʕ•ᴥ•ʔ", "¯\\_(ツ)_/¯", "(╯°□°)╯︵ ┻━┻"
        };
        for (String face : required) {
            assertTrue("Missing required kaomoji: " + face, seen.contains(face));
        }
    }

    @Test
    public void recentKaomojiDeduplicatesOrdersAndCapsAt24() {
        assertTrue(KeyboardPrefs.getRecentKaomoji(context).isEmpty());

        KeyboardPrefs.recordRecentKaomoji(context, "(◕‿◕)");
        KeyboardPrefs.recordRecentKaomoji(context, "(♡‿♡)");
        KeyboardPrefs.recordRecentKaomoji(context, "(◕‿◕)");
        List<String> list = KeyboardPrefs.getRecentKaomoji(context);
        assertEquals(2, list.size());
        assertEquals("(◕‿◕)", list.get(0));
        assertEquals("(♡‿♡)", list.get(1));

        for (int i = 0; i < 30; i++) {
            KeyboardPrefs.recordRecentKaomoji(context, "(face_" + i + ")");
        }
        List<String> capped = KeyboardPrefs.getRecentKaomoji(context);
        assertEquals(KeyboardPrefs.MAX_RECENT_KAOMOJI, capped.size());
        assertEquals("(face_29)", capped.get(0));
        assertTrue("Recent emojis must remain separate", KeyboardPrefs.getRecentEmojis(context).isEmpty());
    }

    @Test
    public void supportsPngCommitContentDetection() {
        assertFalse(KaomojiStickerHelper.supportsPngCommitContent(null));

        EditorInfo plain = new EditorInfo();
        assertFalse(KaomojiStickerHelper.supportsPngCommitContent(plain));

        EditorInfo textOnly = new EditorInfo();
        EditorInfoCompat.setContentMimeTypes(textOnly, new String[]{"text/plain"});
        assertFalse(KaomojiStickerHelper.supportsPngCommitContent(textOnly));

        EditorInfo pngInfo = new EditorInfo();
        EditorInfoCompat.setContentMimeTypes(pngInfo, new String[]{"image/png"});
        assertTrue(KaomojiStickerHelper.supportsPngCommitContent(pngInfo));

        EditorInfo wildcardInfo = new EditorInfo();
        EditorInfoCompat.setContentMimeTypes(wildcardInfo, new String[]{"image/*"});
        assertTrue(KaomojiStickerHelper.supportsPngCommitContent(wildcardInfo));
    }

    @Test
    public void renderStickerBitmapHasTransparentBackgroundAndPillFill() {
        Bitmap normal = KaomojiStickerHelper.renderStickerBitmap("(◕‿◕)");
        assertEquals(Bitmap.Config.ARGB_8888, normal.getConfig());
        assertTrue(normal.getWidth() >= 400);
        assertTrue(normal.getHeight() >= 200);
        // Outside corners must stay transparent
        assertEquals(0, Color.alpha(normal.getPixel(0, 0)));
        assertEquals(0, Color.alpha(normal.getPixel(normal.getWidth() - 1, 0)));
        // Interior pill area near top edge should be opaque cream/teal pill fill
        int pillSample = normal.getPixel(normal.getWidth() / 2, 24);
        assertTrue("Expected opaque pill fill inside rounded bubble", Color.alpha(pillSample) > 200);
        normal.recycle();

        Bitmap wide = KaomojiStickerHelper.renderStickerBitmap("(╯°□°)╯︵ ┻━┻");
        assertTrue(wide.getWidth() >= 440 && wide.getWidth() <= 680);
        assertEquals(0, Color.alpha(wide.getPixel(0, 0)));
        wide.recycle();
    }

    @Test
    public void renderAndSaveToCacheWritesValidPngAndFileProviderUri() throws Exception {
        File f1 = KaomojiStickerHelper.renderAndSaveToCache(context, "(♡‿♡)");
        assertTrue(f1.exists());
        assertTrue(f1.length() > 100);
        assertTrue(f1.getAbsolutePath().contains(KaomojiStickerHelper.CACHE_SUBDIR));

        // Verify PNG magic header: 89 50 4E 47
        byte[] header = new byte[4];
        try (FileInputStream fis = new FileInputStream(f1)) {
            assertEquals(4, fis.read(header));
        }
        assertEquals((byte) 0x89, header[0]);
        assertEquals((byte) 0x50, header[1]);
        assertEquals((byte) 0x4E, header[2]);
        assertEquals((byte) 0x47, header[3]);

        // Deterministic reuse for same kaomoji
        File f2 = KaomojiStickerHelper.renderAndSaveToCache(context, "(♡‿♡)");
        assertEquals(f1.getAbsolutePath(), f2.getAbsolutePath());

        Uri uri = KaomojiStickerHelper.getContentUri(context, f1);
        assertEquals("content", uri.getScheme());
        assertEquals(context.getPackageName() + ".fileprovider", uri.getAuthority());
    }

    @Test
    public void sendKaomojiStickerCommitsPngWhenSupportedAndFallsBackOtherwise() {
        final List<InputContentInfo> committed = new ArrayList<>();
        final boolean[] acceptCommit = {true};

        BaseInputConnection fakeIc = new BaseInputConnection(new View(context), true) {
            @Override
            public boolean commitContent(InputContentInfo inputContentInfo, int flags, Bundle opts) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && acceptCommit[0]) {
                    committed.add(inputContentInfo);
                    return true;
                }
                return false;
            }
        };

        // 1. Plain text field without image/png -> false (caller falls back to text)
        EditorInfo plainInfo = new EditorInfo();
        plainInfo.packageName = "com.example.notes";
        assertFalse(KaomojiStickerHelper.sendKaomojiSticker(context, fakeIc, plainInfo, "(◕‿◕)"));
        assertTrue(committed.isEmpty());

        // 2. Chat app supporting image/png (e.g. Messenger) -> true with content:// image/png
        ShadowLog.clear();
        EditorInfo chatInfo = new EditorInfo();
        chatInfo.packageName = "com.facebook.orca";
        EditorInfoCompat.setContentMimeTypes(chatInfo, new String[]{"image/png", "image/gif"});
        boolean sent = KaomojiStickerHelper.sendKaomojiSticker(context, fakeIc, chatInfo, "(◕‿◕)");
        assertTrue("sendKaomojiSticker returned false. Logs=" + ShadowLog.getLogs(), sent);
        assertEquals(1, committed.size());
        assertEquals("content", committed.get(0).getContentUri().getScheme());
        assertTrue(committed.get(0).getDescription().hasMimeType("image/png"));

        // 3. App advertises image/png but rejects commitContent -> returns false cleanly (no crash)
        acceptCommit[0] = false;
        assertFalse(KaomojiStickerHelper.sendKaomojiSticker(context, fakeIc, chatInfo, "(＾▽＾)"));
    }

    @Test
    public void emojiPanelKaomojiTabRendersPillCellsRecentRowAndLongPressTextToast() {
        final List<String> stickerSent = new ArrayList<>();
        final List<String> textSent = new ArrayList<>();

        EmojiPanelView panel = new EmojiPanelView(context, new EmojiPanelView.Listener() {
            @Override
            public void onEmojiSelected(String emoji) {
            }

            @Override
            public void onKaomojiStickerSelected(String kaomoji) {
                stickerSent.add(kaomoji);
            }

            @Override
            public void onKaomojiTextSelected(String kaomoji) {
                textSent.add(kaomoji);
            }

            @Override
            public void onCloseRequested() {
            }

            @Override
            public void onAttachBackspace(TextView backspaceBtn) {
            }

            @Override
            public void onHapticFeedback(View view) {
            }
        });

        panel.openAndRefresh();
        panel.selectCategory(EmojiData.Category.KAOMOJI);

        // Recent section hidden initially
        View recentSection = panel.findViewWithTag("kaomoji_recent_section");
        assertNotNull(recentSection);
        assertEquals(View.GONE, recentSection.getVisibility());

        // Category headers exist
        assertNotNull(panel.findViewWithTag("kaomoji_header_happy"));
        assertNotNull(panel.findViewWithTag("kaomoji_header_table_flip"));

        // Collect all 3-column sticker pill cells
        List<TextView> pills = new ArrayList<>();
        collectViewsByTag(panel, "kaomoji_sticker_cell", pills);
        assertTrue("Expected >= 200 pill cells, got " + pills.size(), pills.size() >= 200);

        TextView firstPill = pills.get(0);
        assertEquals(KaomojiStickerHelper.FACE_TEXT_COLOR, firstPill.getCurrentTextColor());
        // Verify cell parent row has 3 columns
        ViewGroup row = (ViewGroup) firstPill.getParent();
        assertTrue(row instanceof LinearLayout);
        assertEquals(3, row.getChildCount());

        // Short tap -> sends sticker + populates recent row
        firstPill.performClick();
        assertEquals(1, stickerSent.size());
        assertEquals(firstPill.getText().toString(), stickerSent.get(0));
        assertEquals(View.VISIBLE, recentSection.getVisibility());
        List<TextView> recentPills = new ArrayList<>();
        collectViewsByTag(panel, "kaomoji_recent_pill", recentPills);
        assertEquals(1, recentPills.size());

        // Long press -> always inserts text + shows Bangla toast
        TextView secondPill = pills.get(1);
        ShadowToast.reset();
        boolean handled = secondPill.performLongClick();
        assertTrue(handled);
        assertEquals(1, textSent.size());
        assertEquals(secondPill.getText().toString(), textSent.get(0));
        assertEquals("টেক্সট হিসেবে বসানো হয়েছে", ShadowToast.getTextOfLatestToast());
        assertEquals(secondPill.getText().toString(), KeyboardPrefs.getRecentKaomoji(context).get(0));
    }

    private static void collectViewsByTag(View root, String tag, List<TextView> out) {
        if (tag.equals(root.getTag()) && root instanceof TextView) {
            out.add((TextView) root);
        }
        if (root instanceof ViewGroup) {
            ViewGroup vg = (ViewGroup) root;
            for (int i = 0; i < vg.getChildCount(); i++) {
                collectViewsByTag(vg.getChildAt(i), tag, out);
            }
        }
    }
}
