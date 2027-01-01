package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class VoiceUpgradeTest {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
    }

    @Test
    public void manifestDeclaresRecordAudioPermission() throws Exception {
        PackageInfo info = context.getPackageManager()
                .getPackageInfo(context.getPackageName(), PackageManager.GET_PERMISSIONS);
        assertNotNull(info.requestedPermissions);
        List<String> perms = Arrays.asList(info.requestedPermissions);
        assertTrue("Expected RECORD_AUDIO permission in manifest",
                perms.contains(Manifest.permission.RECORD_AUDIO));
    }

    @Test
    public void banglaAndEnglishVoiceCommandsMapToActionsWithoutCommandWords() {
        List<VoiceTextProcessor.Action> sentenceWithCmds =
                VoiceTextProcessor.processUtterance("আমি ভালো আছি দাঁড়ি নতুন লাইন", true, false);
        assertEquals(3, sentenceWithCmds.size());
        assertEquals(VoiceTextProcessor.ActionType.COMMIT_TEXT, sentenceWithCmds.get(0).type);
        assertEquals("আমি ভালো আছি", sentenceWithCmds.get(0).text);
        assertEquals(VoiceTextProcessor.ActionType.COMMIT_PUNCTUATION, sentenceWithCmds.get(1).type);
        assertEquals("।", sentenceWithCmds.get(1).text);
        assertEquals(VoiceTextProcessor.ActionType.NEW_LINE, sentenceWithCmds.get(2).type);

        List<VoiceTextProcessor.Action> puncts =
                VoiceTextProcessor.processUtterance("কমা প্রশ্নবোধক আশ্চর্যবোধক স্পেস", true, false);
        assertEquals(4, puncts.size());
        assertEquals(",", puncts.get(0).text);
        assertEquals("?", puncts.get(1).text);
        assertEquals("!", puncts.get(2).text);
        assertEquals(VoiceTextProcessor.ActionType.SPACE, puncts.get(3).type);

        List<VoiceTextProcessor.Action> edits =
                VoiceTextProcessor.processUtterance("মুছে ফেলো সব মুছো", true, false);
        assertEquals(2, edits.size());
        assertEquals(VoiceTextProcessor.ActionType.DELETE_LAST_WORD, edits.get(0).type);
        assertEquals(VoiceTextProcessor.ActionType.CLEAR_ALL, edits.get(1).type);

        List<VoiceTextProcessor.Action> enNewLine =
                VoiceTextProcessor.processUtterance("hello world new line second line", false, true);
        assertEquals(3, enNewLine.size());
        assertEquals("Hello world", enNewLine.get(0).text);
        assertEquals(VoiceTextProcessor.ActionType.NEW_LINE, enNewLine.get(1).type);
        assertEquals("Second line", enNewLine.get(2).text);
    }

    @Test
    public void banglaSpokenNumbersConvertInNumberContextAndStayWordsInProse() {
        List<VoiceTextProcessor.Action> seq =
                VoiceTextProcessor.processUtterance("এক দুই তিন", true, false);
        assertEquals(1, seq.size());
        assertEquals("১ ২ ৩", seq.get(0).text);

        List<VoiceTextProcessor.Action> single =
                VoiceTextProcessor.processUtterance("পাঁচ", true, false);
        assertEquals(1, single.size());
        assertEquals("৫", single.get(0).text);

        List<VoiceTextProcessor.Action> keyword =
                VoiceTextProcessor.processUtterance("কোড চার পাঁচ", true, false);
        assertEquals(1, keyword.size());
        assertEquals("কোড ৪ ৫", keyword.get(0).text);

        // Normal sentence with lone ambiguous number word keeps word
        List<VoiceTextProcessor.Action> prose =
                VoiceTextProcessor.processUtterance("আমি এক দিন যাবো", true, false);
        assertEquals(1, prose.size());
        assertEquals("আমি এক দিন যাবো", prose.get(0).text);
    }

    @Test
    public void smartSpacingAndEnglishAutoCapitalizationWork() {
        assertEquals("", VoiceTextProcessor.computeCommitPrefixSpace(""));
        assertEquals("", VoiceTextProcessor.computeCommitPrefixSpace("hello "));
        assertEquals("", VoiceTextProcessor.computeCommitPrefixSpace("line\n"));
        assertEquals(" ", VoiceTextProcessor.computeCommitPrefixSpace("hello"));

        assertTrue(VoiceTextProcessor.shouldCapitalizeAfter(""));
        assertTrue(VoiceTextProcessor.shouldCapitalizeAfter("Hi. "));
        assertTrue(VoiceTextProcessor.shouldCapitalizeAfter("How? "));
        assertTrue(VoiceTextProcessor.shouldCapitalizeAfter("Line\n"));
        assertFalse(VoiceTextProcessor.shouldCapitalizeAfter("hello "));

        assertEquals("Hello", VoiceTextProcessor.applySmartCapitalization("hello", true));
        assertEquals("hello", VoiceTextProcessor.applySmartCapitalization("hello", false));
    }

    @Test
    public void voicePanelViewShowsRequiredControlsAndStates() {
        VoicePanelView panel = new VoicePanelView(context, new VoicePanelView.Listener() {
            @Override public void onMicCircleTapped() {}
            @Override public void onDoneTapped() {}
            @Override public void onCloseTapped() {}
            @Override public void onDeleteLastWordTapped() {}
            @Override public void onLanguageSelected(String langCode) {}
            @Override public void onRetryTapped() {}
            @Override public void onOpenPermissionSettingsTapped() {}
            @Override public void onHapticFeedback(View view) {}
        });

        String[] requiredTags = {
                "voice_lang_bn_btn", "voice_lang_en_btn", "voice_close_button",
                "voice_backspace_button", "voice_done_button", "voice_mic_circle_button",
                "voice_status_text", "voice_preview_text", "voice_waveform_view"
        };
        for (String tag : requiredTags) {
            assertNotNull("Missing VoicePanelView tag: " + tag, panel.findViewWithTag(tag));
        }

        // Partial preview is gray italic
        panel.setPartialPreview("হ্যালো বন্ধু");
        TextView preview = panel.getPreviewTextView();
        assertEquals("হ্যালো বন্ধু", preview.getText().toString());
        assertEquals(Typeface.ITALIC, preview.getTypeface().getStyle());

        // Final preview is white normal
        panel.setFinalPreview("হ্যালো বন্ধু");
        assertEquals(Color.WHITE, preview.getCurrentTextColor());
        assertEquals(Typeface.NORMAL, preview.getTypeface().getStyle());

        // Listening / stopped / silence slow pulse
        panel.setListeningState(true);
        assertTrue(panel.getWaveformView().isListening());
        assertEquals("শুনছি, বলুন...", panel.getStatusTextView().getText().toString());
        panel.setSlowPulse(true);
        assertTrue(panel.getWaveformView().isSlowPulse());
        panel.updateRms(8.5f);
        assertFalse(panel.getWaveformView().isSlowPulse());

        panel.showStoppedState();
        assertFalse(panel.getWaveformView().isListening());
        assertEquals("থামানো হয়েছে", panel.getStatusTextView().getText().toString());

        // Retry & permission buttons appear cleanly
        panel.showRetryError("বুঝতে পারিনি, আবার বলুন");
        assertEquals(View.VISIBLE, panel.findViewWithTag("voice_retry_button").getVisibility());
        panel.showPermissionDeniedState();
        assertEquals(View.VISIBLE, panel.findViewWithTag("voice_permission_button").getVisibility());
    }

    @Test
    public void micPermissionAskedFlagAndSettingsRowWork() {
        assertFalse(KeyboardPrefs.hasAskedMicPermission(context));
        KeyboardPrefs.setAskedMicPermission(context, true);
        assertTrue(KeyboardPrefs.hasAskedMicPermission(context));

        KeyboardSettingsActivity settingsAct = Robolectric.buildActivity(KeyboardSettingsActivity.class)
                .create().start().resume().get();
        assertNotNull(settingsAct.getWindow().getDecorView().findViewWithTag("settings_mic_permission_row"));
    }
}
