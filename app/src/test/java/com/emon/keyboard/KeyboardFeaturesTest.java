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
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BG_PHOTO_ENABLED));
        assertTrue(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_BG_PHOTO_VERSION));
        assertFalse(KeyboardPrefs.isThemePrefKey(KeyboardPrefs.KEY_HAPTIC_ENABLED));
    }

    @Test
    public void keyboardBackgroundContainerNeverExpandsHeightForTallPhoto() {
        KeyboardBackgroundContainer container = new KeyboardBackgroundContainer(context);
        android.view.View fakeKeyboardBody = new android.view.View(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                setMeasuredDimension(
                        android.view.View.MeasureSpec.getSize(widthMeasureSpec),
                        300
                );
            }
        };
        container.setContentView(fakeKeyboardBody);

        // Tall 1080x2200 portrait photo must NOT stretch keyboard height beyond 300px
        android.graphics.Bitmap tallPhoto = android.graphics.Bitmap.createBitmap(
                1080, 2200, android.graphics.Bitmap.Config.ARGB_8888
        );
        container.applyBackgroundPhoto(tallPhoto, 45);

        int wSpec = android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY);
        int hSpec = android.view.View.MeasureSpec.makeMeasureSpec(2400, android.view.View.MeasureSpec.AT_MOST);
        container.measure(wSpec, hSpec);
        container.layout(0, 0, 1080, container.getMeasuredHeight());

        assertEquals(1080, container.getMeasuredWidth());
        assertEquals(300, container.getMeasuredHeight());
        assertEquals(1080, container.getBgImageView().getMeasuredWidth());
        assertEquals(300, container.getBgImageView().getMeasuredHeight());
        assertEquals(android.widget.ImageView.ScaleType.CENTER_CROP,
                container.getBgImageView().getScaleType());
        tallPhoto.recycle();
    }

    @Test
    public void readyThemeDeactivatesPhotoAndCanSwitchBackAndForthUnlimitedTimes() {
        KeyboardPrefs.setBgPhotoUri(context, "/data/user/0/com.emon.keyboard/files/keyboard_bg.jpg");
        assertTrue(KeyboardPrefs.isBgPhotoEnabled(context));
        long v1 = KeyboardPrefs.getBgPhotoVersion(context);

        KeyboardPrefs.applyThemeAndClearPhoto(context, KeyboardTheme.ID_BLUE_OCEAN);
        assertEquals(KeyboardTheme.ID_BLUE_OCEAN, KeyboardPrefs.getThemeId(context));
        assertFalse(KeyboardPrefs.isBgPhotoEnabled(context));
        long v2 = KeyboardPrefs.getBgPhotoVersion(context);
        assertTrue(v2 > v1);

        // Re-apply photo again
        KeyboardPrefs.setBgPhotoEnabled(context, true);
        assertTrue(KeyboardPrefs.isBgPhotoEnabled(context));
        long v3 = KeyboardPrefs.getBgPhotoVersion(context);
        assertTrue(v3 > v2);

        // Switch to another theme and back again
        KeyboardPrefs.applyThemeAndClearPhoto(context, KeyboardTheme.ID_ORANGE_SUNSET);
        assertEquals(KeyboardTheme.ID_ORANGE_SUNSET, KeyboardPrefs.getThemeId(context));
        assertFalse(KeyboardPrefs.isBgPhotoEnabled(context));

        KeyboardPrefs.setBgPhotoEnabled(context, true);
        assertTrue(KeyboardPrefs.isBgPhotoEnabled(context));
        assertTrue(KeyboardPrefs.getBgPhotoVersion(context) > v3);
    }

    @Test
    public void photoCropMathClampsInsideBitmapBoundsAndMatchesKeyboardAspect() {
        float ratio = PhotoCropView.computeKeyboardAspectRatio(1080, 2.75f, 100, 6);
        assertTrue("Expected wide keyboard ratio > 1.0, got " + ratio, ratio > 1.0f && ratio < 2.2f);

        android.graphics.RectF frame = new android.graphics.RectF(50f, 100f, 450f, 400f);
        // Scale 0.5x, positioned at (0, 0) -> source rect is (100, 200, 900, 800)
        android.graphics.Rect rect = PhotoCropView.computeSourceCropRect(1200, 1000, frame, 0.5f, 0f, 0f);
        assertEquals(100, rect.left);
        assertEquals(200, rect.top);
        assertEquals(900, rect.right);
        assertEquals(800, rect.bottom);

        // Out-of-bounds translation must clamp strictly inside source bitmap bounds
        android.graphics.Rect clamped = PhotoCropView.computeSourceCropRect(1000, 800, frame, 0.5f, 500f, 500f);
        assertEquals(0, clamped.left);
        assertEquals(0, clamped.top);
        assertTrue(clamped.right <= 1000 && clamped.bottom <= 800);
        assertTrue(clamped.width() > 0 && clamped.height() > 0);
    }

    @Test
    public void savingCroppedBitmapPromotesPendingToOriginalForRecropAndRemoveCleansAll() throws Exception {
        java.io.File pending = KeyboardBackgroundHelper.getPendingPhotoFile(context);
        try (java.io.FileOutputStream fos = new java.io.FileOutputStream(pending)) {
            fos.write(new byte[]{1, 2, 3, 4});
        }
        assertTrue(pending.exists());

        android.graphics.Bitmap cropped = android.graphics.Bitmap.createBitmap(
                400, 280, android.graphics.Bitmap.Config.ARGB_8888
        );
        boolean ok = KeyboardBackgroundHelper.saveCroppedBitmap(context, cropped, true);
        cropped.recycle();

        assertTrue(ok);
        assertTrue(KeyboardBackgroundHelper.hasStoredPhotoFile(context));
        assertTrue(KeyboardBackgroundHelper.hasOriginalPhotoFile(context));
        assertFalse(pending.exists());
        assertTrue(KeyboardBackgroundHelper.hasSavedPhoto(context));
        assertEquals(KeyboardBackgroundHelper.getOriginalPhotoFile(context).getAbsolutePath(),
                KeyboardBackgroundHelper.getRecropSourceFile(context).getAbsolutePath());

        KeyboardBackgroundHelper.removeSavedPhoto(context);
        assertFalse(KeyboardBackgroundHelper.hasStoredPhotoFile(context));
        assertFalse(KeyboardBackgroundHelper.hasOriginalPhotoFile(context));
        assertFalse(KeyboardBackgroundHelper.hasSavedPhoto(context));
    }

    @Test
    public void showNumberRowPrefDefaultsOnAndToggleUpdatesPrefs() {
        KeyboardPrefs.getPrefs(context).edit().remove(KeyboardPrefs.KEY_SHOW_NUMBER_ROW).commit();
        assertTrue(KeyboardPrefs.isShowNumberRow(context));

        MainActivity activity = org.robolectric.Robolectric.buildActivity(MainActivity.class)
                .create().start().resume().get();
        android.view.View decor = activity.getWindow().getDecorView();
        android.widget.Switch toggle = decor.findViewWithTag("toggle_number_row_switch");
        org.junit.Assert.assertNotNull(toggle);
        assertTrue(toggle.isChecked());

        toggle.performClick();
        assertFalse(toggle.isChecked());
        assertFalse(KeyboardPrefs.isShowNumberRow(context));

        toggle.performClick();
        assertTrue(toggle.isChecked());
        assertTrue(KeyboardPrefs.isShowNumberRow(context));
    }

    @Test
    public void voiceLanguageDefaultsToBanglaAndTogglesAndOverlayRenders() {
        KeyboardPrefs.getPrefs(context).edit().remove(KeyboardPrefs.KEY_VOICE_LANG).commit();
        assertEquals(KeyboardPrefs.VOICE_LANG_BN, KeyboardPrefs.getVoiceLanguage(context));
        assertTrue(KeyboardPrefs.isBanglaVoiceLanguage(KeyboardPrefs.VOICE_LANG_BN));
        assertTrue(KeyboardPrefs.isBanglaVoiceLanguage(KeyboardPrefs.VOICE_LANG_BN_IN));
        assertFalse(KeyboardPrefs.isBanglaVoiceLanguage(KeyboardPrefs.VOICE_LANG_EN));

        assertEquals(KeyboardPrefs.VOICE_LANG_EN, KeyboardPrefs.toggleVoiceLanguage(context));
        assertEquals(KeyboardPrefs.VOICE_LANG_EN, KeyboardPrefs.getVoiceLanguage(context));
        assertEquals(KeyboardPrefs.VOICE_LANG_BN, KeyboardPrefs.toggleVoiceLanguage(context));

        KeyboardPrefs.setPendingVoiceStart(context, true);
        assertTrue(KeyboardPrefs.consumePendingVoiceStart(context));
        assertFalse(KeyboardPrefs.consumePendingVoiceStart(context));

        VoiceOverlayView overlay = new VoiceOverlayView(context, new VoiceOverlayView.Listener() {
            @Override public void onCancelRequested() {}
            @Override public void onRetryRequested() {}
            @Override public void onToggleLanguageRequested() {}
            @Override public void onOpenSettingsRequested() {}
        });
        overlay.showListening(KeyboardPrefs.VOICE_LANG_BN);
        android.widget.TextView status = overlay.findViewWithTag("voice_status_text");
        assertEquals(context.getString(R.string.voice_listening), status.getText().toString());
        android.widget.TextView langBadge = overlay.findViewWithTag("voice_lang_badge");
        assertEquals(context.getString(R.string.voice_lang_badge_bn), langBadge.getText().toString());

        // Fallback bn-IN must still display বাংলা badge
        overlay.showListening(KeyboardPrefs.VOICE_LANG_BN_IN, "bn-IN");
        assertEquals(context.getString(R.string.voice_lang_badge_bn), langBadge.getText().toString());

        // Live partial text update
        overlay.updatePartialText("আমি বাংলা");
        android.widget.TextView partial = overlay.findViewWithTag("voice_partial_text");
        assertEquals("আমি বাংলা", partial.getText().toString());

        // Error with real reason + App Settings button on permission denied
        overlay.showError(
                context.getString(R.string.voice_permission_denied_title),
                "Permission denied [bn-BD]",
                true
        );
        assertEquals(context.getString(R.string.voice_permission_denied_title), status.getText().toString());
        android.widget.TextView errDetail = overlay.findViewWithTag("voice_error_detail_text");
        assertEquals(android.view.View.VISIBLE, errDetail.getVisibility());
        assertEquals("Permission denied [bn-BD]", errDetail.getText().toString());
        assertEquals(android.view.View.VISIBLE, overlay.findViewWithTag("voice_retry_button").getVisibility());
        assertEquals(android.view.View.VISIBLE, overlay.findViewWithTag("voice_open_settings_button").getVisibility());

        // Verify error reason mapping
        assertEquals("Permission denied",
                MyKeyboardService.formatVoiceErrorReason(android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS));
        assertEquals("No speech detected",
                MyKeyboardService.formatVoiceErrorReason(android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT));
        assertEquals("Network error",
                MyKeyboardService.formatVoiceErrorReason(android.speech.SpeechRecognizer.ERROR_NETWORK));
        assertEquals("Too many requests",
                MyKeyboardService.formatVoiceErrorReason(10));
        assertEquals("Recognizer service disconnected",
                MyKeyboardService.formatVoiceErrorReason(11));
        assertEquals("Language not supported",
                MyKeyboardService.formatVoiceErrorReason(12));
        assertEquals("Language not available",
                MyKeyboardService.formatVoiceErrorReason(13));
        assertEquals("Cannot use downloaded model",
                MyKeyboardService.formatVoiceErrorReason(15));

        // Verify bn-BD -> bn-IN fallback policy & partial transcript recovery
        assertTrue(MyKeyboardService.shouldFallbackToBnIn(11, KeyboardPrefs.VOICE_LANG_BN, false));
        assertTrue(MyKeyboardService.shouldFallbackToBnIn(12, KeyboardPrefs.VOICE_LANG_BN, false));
        assertTrue(MyKeyboardService.shouldFallbackToBnIn(13, KeyboardPrefs.VOICE_LANG_BN, false));
        assertFalse(MyKeyboardService.shouldFallbackToBnIn(11, KeyboardPrefs.VOICE_LANG_BN, true));
        assertFalse(MyKeyboardService.shouldFallbackToBnIn(11, KeyboardPrefs.VOICE_LANG_BN_IN, false));
        assertFalse(MyKeyboardService.shouldFallbackToBnIn(
                android.speech.SpeechRecognizer.ERROR_NO_MATCH, KeyboardPrefs.VOICE_LANG_BN, false));

        assertTrue(MyKeyboardService.isRecoverableWithPartial(android.speech.SpeechRecognizer.ERROR_NO_MATCH));
        assertTrue(MyKeyboardService.isRecoverableWithPartial(android.speech.SpeechRecognizer.ERROR_SPEECH_TIMEOUT));
        assertTrue(MyKeyboardService.isRecoverableWithPartial(11));
        assertFalse(MyKeyboardService.isRecoverableWithPartial(
                android.speech.SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS));
    }

    @Test
    public void personalDictionaryLearnsAfterThreeSpacesPrioritizesSuggestionsAndBlocksPasswords() {
        KeyboardPrefs.clearPersonalDictionary(context);

        // Under threshold (2 times) -> not learned yet
        KeyboardPrefs.recordTypedWord(context, "Rafiqul", null);
        KeyboardPrefs.recordTypedWord(context, "Rafiqul", null);
        assertEquals(0, KeyboardPrefs.getLearnedWords(context).size());

        // 3rd time -> learned!
        KeyboardPrefs.recordTypedWord(context, "rafiqul", null);
        List<KeyboardPrefs.LearnedWord> learned = KeyboardPrefs.getLearnedWords(context);
        assertEquals(1, learned.size());
        assertEquals(3, learned.get(0).count);

        // Learned English word appears in center (best/default slot 1) after typing 2 letters
        String[] enSugg = SuggestionEngine.getSuggestions(KeyboardLayouts.Mode.EN, "ra", "", learned);
        assertTrue("Expected learned word Rafiqul in center slot, got " + enSugg[1],
                "Rafiqul".equalsIgnoreCase(enSugg[1]));

        // Learned Bengali/Avro word matches by roman prefix AND Bengali prefix
        KeyboardPrefs.recordTypedWord(context, "রাহিম", "rahim");
        KeyboardPrefs.recordTypedWord(context, "রাহিম", "rahim");
        KeyboardPrefs.recordTypedWord(context, "রাহিম", "rahim");
        List<KeyboardPrefs.LearnedWord> withBn = KeyboardPrefs.getLearnedWords(context);
        String[] avroSugg = SuggestionEngine.getSuggestions(KeyboardLayouts.Mode.AVRO, "ra", "", withBn);
        assertEquals("ra", avroSugg[0]); // exact raw English stays first
        assertEquals("রাহিম", avroSugg[1]); // learned Bengali word is bold default middle

        String[] bnSugg = SuggestionEngine.getSuggestions(KeyboardLayouts.Mode.BANGLA, "রা", "", withBn);
        assertEquals("রাহিম", bnSugg[1]);

        // Password detection blocks text passwords, visible passwords, web passwords, and PIN passwords
        android.view.inputmethod.EditorInfo pw = new android.view.inputmethod.EditorInfo();
        pw.inputType = android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD;
        assertTrue(KeyboardPrefs.isPasswordEditorInfo(pw));

        pw.inputType = android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
        assertTrue(KeyboardPrefs.isPasswordEditorInfo(pw));

        pw.inputType = android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD;
        assertTrue(KeyboardPrefs.isPasswordEditorInfo(pw));

        pw.inputType = android.text.InputType.TYPE_CLASS_TEXT;
        assertFalse(KeyboardPrefs.isPasswordEditorInfo(pw));

        // Delete single word & clear all
        KeyboardPrefs.deleteLearnedWord(context, "Rafiqul");
        assertEquals(1, KeyboardPrefs.getLearnedWords(context).size());
        KeyboardPrefs.clearPersonalDictionary(context);
        assertEquals(0, KeyboardPrefs.getLearnedWords(context).size());
    }

    @Test
    public void oneHandModePrefsToggleSideAndMainActivitySwitchWork() {
        KeyboardPrefs.getPrefs(context).edit()
                .remove(KeyboardPrefs.KEY_ONE_HAND_ENABLED)
                .remove(KeyboardPrefs.KEY_ONE_HAND_SIDE)
                .commit();
        assertFalse(KeyboardPrefs.isOneHandEnabled(context));
        assertEquals(KeyboardPrefs.ONE_HAND_SIDE_RIGHT, KeyboardPrefs.getOneHandSide(context));

        assertEquals(KeyboardPrefs.ONE_HAND_SIDE_LEFT, KeyboardPrefs.toggleOneHandSide(context));
        assertEquals(KeyboardPrefs.ONE_HAND_SIDE_LEFT, KeyboardPrefs.getOneHandSide(context));
        assertEquals(KeyboardPrefs.ONE_HAND_SIDE_RIGHT, KeyboardPrefs.toggleOneHandSide(context));

        MainActivity activity = org.robolectric.Robolectric.buildActivity(MainActivity.class)
                .create().start().resume().get();
        android.widget.Switch oneHandSwitch = activity.getWindow().getDecorView()
                .findViewWithTag("toggle_one_hand_switch");
        org.junit.Assert.assertNotNull(oneHandSwitch);
        assertFalse(oneHandSwitch.isChecked());

        oneHandSwitch.performClick();
        assertTrue(oneHandSwitch.isChecked());
        assertTrue(KeyboardPrefs.isOneHandEnabled(context));

        oneHandSwitch.performClick();
        assertFalse(oneHandSwitch.isChecked());
        assertFalse(KeyboardPrefs.isOneHandEnabled(context));
    }
}
