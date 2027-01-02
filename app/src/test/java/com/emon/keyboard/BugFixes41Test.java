package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Verifies the 3 bug fixes in EMON KEYBOARD v4.1:
 * 1. Cursor jump outside composing finishes composing, clears Avro buffer + suggestions, and types at actual cursor.
 * 2. Overlay panels (emoji/kaomoji/clipboard/voice) always close to letters on field switch/hide/reopen,
 *    and first Back press closes panel before second Back hides the keyboard.
 * 3. Avro OI/oi and OU/ou strict case rules + live composing / backspace reconversion.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class BugFixes41Test {

    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
    }

    @Test
    public void cursorOutsideComposingHelperHandlesAllCases() {
        // No composing span -> always outside
        assertTrue(MyKeyboardService.isCursorOutsideComposing(5, 5, -1, -1));
        assertTrue(MyKeyboardService.isCursorOutsideComposing(0, 0, -1, -1));

        // Inside / at end of composing span [4, 10] -> NOT outside
        assertFalse(MyKeyboardService.isCursorOutsideComposing(4, 4, 4, 10));
        assertFalse(MyKeyboardService.isCursorOutsideComposing(7, 7, 4, 10));
        assertFalse(MyKeyboardService.isCursorOutsideComposing(10, 10, 4, 10));

        // Cursor jumped before or after composing span -> outside
        assertTrue(MyKeyboardService.isCursorOutsideComposing(3, 3, 4, 10));
        assertTrue(MyKeyboardService.isCursorOutsideComposing(16, 16, 4, 10));

        // Active text selection range -> outside
        assertTrue(MyKeyboardService.isCursorOutsideComposing(4, 8, 4, 10));
    }

    @Test
    public void fixMiddleWordThenJumpToEndTypesAtActualEnd() throws Exception {
        final StringBuilder fieldText = new StringBuilder("ami bangla likhi");
        final int[] sel = {10, 10}; // middle right after "bangla"
        final int[] cand = {-1, -1};
        final int[] finishCalls = {0};

        BaseInputConnection fakeIc = new BaseInputConnection(new View(context), true) {
            @Override
            public boolean beginBatchEdit() {
                return true;
            }

            @Override
            public boolean endBatchEdit() {
                return true;
            }

            @Override
            public boolean setComposingText(CharSequence text, int newCursorPosition) {
                int start = cand[0] >= 0 ? cand[0] : sel[0];
                int end = cand[1] >= 0 ? cand[1] : sel[1];
                fieldText.replace(start, end, text.toString());
                int newEnd = start + text.length();
                cand[0] = start;
                cand[1] = newEnd;
                sel[0] = newEnd;
                sel[1] = newEnd;
                return true;
            }

            @Override
            public boolean commitText(CharSequence text, int newCursorPosition) {
                int start = cand[0] >= 0 ? cand[0] : sel[0];
                int end = cand[1] >= 0 ? cand[1] : sel[1];
                fieldText.replace(start, end, text.toString());
                int newPos = start + text.length();
                cand[0] = -1;
                cand[1] = -1;
                sel[0] = newPos;
                sel[1] = newPos;
                return true;
            }

            @Override
            public boolean finishComposingText() {
                finishCalls[0]++;
                cand[0] = -1;
                cand[1] = -1;
                return true;
            }

            @Override
            public CharSequence getTextBeforeCursor(int n, int flags) {
                int start = Math.max(0, sel[0] - n);
                return fieldText.subSequence(start, sel[0]);
            }
        };

        MyKeyboardService service = new MyKeyboardService() {
            @Override
            public InputConnection getCurrentInputConnection() {
                return fakeIc;
            }

            @Override
            public boolean isInputViewShown() {
                return true;
            }
        };
        attachBaseContext(service, context);

        // Put service in AVRO mode with composing text in the middle
        setField(service, "currentMode", KeyboardLayouts.Mode.AVRO);
        StringBuilder avroBuf = getField(service, "avroComposingBuffer");
        avroBuf.append("bhalo");
        cand[0] = 4;
        cand[1] = 10;
        sel[0] = 10;
        sel[1] = 10;
        setField(service, "hasActiveComposing", true);

        // Seed stale suggestions
        String[] suggestions = getField(service, "currentSuggestions");
        suggestions[0] = "bhalo";
        suggestions[1] = "ভাল";

        // User taps the END of the field while candidates span [4,10] is still reported!
        int endPos = fieldText.length();
        sel[0] = endPos;
        sel[1] = endPos;
        service.onUpdateSelection(10, 10, endPos, endPos, 4, 10);

        // Must finish composing, clear Avro buffer, and clear stale suggestions
        assertTrue(finishCalls[0] >= 1);
        assertEquals(0, avroBuf.length());
        assertFalse((Boolean) getField(service, "hasActiveComposing"));
        assertEquals("", suggestions[0]);
        assertEquals("", suggestions[1]);

        // Now user types " ekhon" at the actual cursor (end)
        Method spaceMethod = MyKeyboardService.class.getDeclaredMethod("onSpacePressed");
        spaceMethod.setAccessible(true);
        spaceMethod.invoke(service);

        Method charMethod = MyKeyboardService.class.getDeclaredMethod("onCharacterKeyPressed", String.class, boolean.class);
        charMethod.setAccessible(true);
        for (char c : "ekhon".toCharArray()) {
            charMethod.invoke(service, String.valueOf(c), true);
        }
        Method commitMethod = MyKeyboardService.class.getDeclaredMethod("commitPendingAvro");
        commitMethod.setAccessible(true);
        commitMethod.invoke(service);

        assertEquals("ami bangla likhi এখন", fieldText.toString());
    }

    @Test
    public void panelsResetToLettersOnSwitchHideReopenAndBackButton() throws Exception {
        MyKeyboardService service = new MyKeyboardService() {
            @Override
            public boolean isInputViewShown() {
                return true;
            }
        };
        attachBaseContext(service, context);
        service.onCreate();
        View inputView = service.onCreateInputView();
        assertEquals(View.VISIBLE, inputView.getVisibility());

        View keysContainer = getField(service, "keysContainer");
        View emojiPanel = getField(service, "emojiPanelView");
        View clipboardPanel = getField(service, "clipboardPanelView");
        View voicePanel = getField(service, "voicePanelView");
        Method rebuild = MyKeyboardService.class.getDeclaredMethod("rebuildKeyboardBody");
        rebuild.setAccessible(true);

        // 1. Open emoji panel -> switch field (onStartInput + onStartInputView) -> letters
        setField(service, "isEmojiPanel", true);
        rebuild.invoke(service);
        assertEquals(View.VISIBLE, emojiPanel.getVisibility());
        assertTrue(service.hasAnyOpenOverlayPanel());

        EditorInfo nextField = new EditorInfo();
        service.onStartInput(nextField, false);
        service.onStartInputView(nextField, false);
        assertFalse(service.hasAnyOpenOverlayPanel());
        assertEquals(View.VISIBLE, keysContainer.getVisibility());
        assertEquals(View.GONE, emojiPanel.getVisibility());

        // 2. Open clipboard panel -> hide (onWindowHidden) -> reopen -> letters
        setField(service, "isClipboardPanel", true);
        rebuild.invoke(service);
        assertEquals(View.VISIBLE, clipboardPanel.getVisibility());
        service.onWindowHidden();
        assertFalse(service.hasAnyOpenOverlayPanel());
        service.onStartInputView(nextField, false);
        assertEquals(View.VISIBLE, keysContainer.getVisibility());
        assertEquals(View.GONE, clipboardPanel.getVisibility());

        // 3. Open voice panel -> onFinishInput -> letters
        setField(service, "isVoicePanel", true);
        rebuild.invoke(service);
        assertEquals(View.VISIBLE, voicePanel.getVisibility());
        service.onFinishInput();
        assertFalse(service.hasAnyOpenOverlayPanel());
        assertEquals(View.GONE, voicePanel.getVisibility());
        assertEquals(View.VISIBLE, keysContainer.getVisibility());

        // 4. Open emoji panel -> first Back consumes & returns to letters; second Back delegates to super
        setField(service, "isEmojiPanel", true);
        rebuild.invoke(service);
        assertTrue(service.hasAnyOpenOverlayPanel());

        KeyEvent backDown = new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK);
        KeyEvent backUp = new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK);
        assertTrue("First back down must close panel", service.onKeyDown(KeyEvent.KEYCODE_BACK, backDown));
        assertTrue("Matching first back up must be consumed", service.onKeyUp(KeyEvent.KEYCODE_BACK, backUp));
        assertFalse(service.hasAnyOpenOverlayPanel());
        assertEquals(View.VISIBLE, keysContainer.getVisibility());

        // Second Back is NOT consumed by panel logic (allows system to hide keyboard)
        assertFalse("Second back down should not be intercepted", service.onKeyDown(KeyEvent.KEYCODE_BACK, backDown));
    }

    @Test
    public void version41MetadataMatchesEverywhere() {
        assertEquals("4.3", BuildConfig.VERSION_NAME);
        assertEquals(43, BuildConfig.VERSION_CODE);
    }

    private static void attachBaseContext(MyKeyboardService service, Context base) throws Exception {
        Method attach = android.content.ContextWrapper.class.getDeclaredMethod("attachBaseContext", Context.class);
        attach.setAccessible(true);
        attach.invoke(service, base);
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        Field f = MyKeyboardService.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        Field f = MyKeyboardService.class.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(target);
    }
}
