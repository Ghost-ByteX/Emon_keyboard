package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.provider.Settings;
import android.view.View;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowInputMethodManager;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class SetupFlowTest {

    private Context context;
    private ShadowInputMethodManager shadowImm;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        KeyboardPrefs.getPrefs(context).edit().clear().commit();
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        shadowImm = Shadows.shadowOf(imm);
        setImeEnabled(false);
        setImeDefault(false);
    }

    private void setImeEnabled(boolean enabled) {
        if (!enabled) {
            shadowImm.setEnabledInputMethodInfoList(Collections.emptyList());
            return;
        }
        InputMethodInfo info = new InputMethodInfo(
                context.getPackageName(),
                MyKeyboardService.class.getName(),
                "EMON KEYBOARD",
                MainActivity.class.getName());
        shadowImm.setEnabledInputMethodInfoList(Collections.singletonList(info));
    }

    private void setImeDefault(boolean isDefault) {
        String val = isDefault
                ? new ComponentName(context, MyKeyboardService.class).flattenToShortString()
                : "com.other.keyboard/.OtherIme";
        Settings.Secure.putString(context.getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD, val);
    }

    @Test
    public void freshInstallRedirectsMainActivityToSetup() {
        assertFalse(KeyboardPrefs.isSetupDone(context));
        ActivityController<MainActivity> controller = Robolectric.buildActivity(MainActivity.class).create();
        MainActivity main = controller.get();
        assertTrue(main.isFinishing());
        Intent next = Shadows.shadowOf(main).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(SetupActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test
    public void alreadyEnabledAndDefaultSkipsSetupAndOpensHomeActive() {
        setImeEnabled(true);
        setImeDefault(true);
        MainActivity main = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertFalse(main.isFinishing());
        assertTrue(KeyboardPrefs.isSetupDone(context));

        TextView badge = main.getWindow().getDecorView().findViewWithTag("status_badge_text");
        View hint = main.getWindow().getDecorView().findViewWithTag("status_incomplete_hint");
        assertEquals("সক্রিয়", badge.getText().toString());
        assertEquals(View.GONE, hint.getVisibility());
    }

    @Test
    public void fullThreeStepSetupFlowAndReopenDirectToHome() {
        assertEquals(SetupActivity.STEP_ENABLE, SetupActivity.computeInitialStep(false, false));
        assertEquals(SetupActivity.STEP_SELECT_DEFAULT, SetupActivity.computeInitialStep(true, false));
        assertEquals(SetupActivity.STEP_TEST, SetupActivity.computeInitialStep(true, true));

        ActivityController<SetupActivity> controller = Robolectric.buildActivity(SetupActivity.class)
                .create().start().resume();
        SetupActivity setup = controller.get();
        View decor = setup.getWindow().getDecorView();

        // Step 1 initial state
        assertEquals(SetupActivity.STEP_ENABLE, setup.getCurrentStep());
        assertEquals("কিবোর্ড চালু করুন", ((TextView) decor.findViewWithTag("setup_step_title")).getText().toString());
        assertEquals("চালু করুন", ((Button) decor.findViewWithTag("setup_primary_button")).getText().toString());
        assertEquals(View.VISIBLE, decor.findViewWithTag("setup_skip_button").getVisibility());
        assertEquals(View.GONE, decor.findViewWithTag("setup_hint_text").getVisibility());

        // Tap enable -> opens system input method settings; returning still disabled shows hint
        decor.findViewWithTag("setup_primary_button").performClick();
        Intent settingsIntent = Shadows.shadowOf(setup).getNextStartedActivity();
        assertNotNull(settingsIntent);
        assertEquals(Settings.ACTION_INPUT_METHOD_SETTINGS, settingsIntent.getAction());

        controller.pause().resume();
        assertEquals(SetupActivity.STEP_ENABLE, setup.getCurrentStep());
        assertEquals(View.VISIBLE, decor.findViewWithTag("setup_hint_text").getVisibility());
        assertEquals("এখনো চালু হয়নি, আবার চেষ্টা করুন",
                ((TextView) decor.findViewWithTag("setup_hint_text")).getText().toString());

        // User enables keyboard -> resume automatically advances to Step 2
        setImeEnabled(true);
        controller.pause().resume();
        assertEquals(SetupActivity.STEP_SELECT_DEFAULT, setup.getCurrentStep());
        assertEquals("ডিফল্ট কিবোর্ড করুন", ((TextView) decor.findViewWithTag("setup_step_title")).getText().toString());
        assertEquals("সিলেক্ট করুন", ((Button) decor.findViewWithTag("setup_primary_button")).getText().toString());
        assertEquals(View.GONE, decor.findViewWithTag("setup_skip_button").getVisibility());
        assertEquals(View.GONE, decor.findViewWithTag("setup_hint_text").getVisibility());

        // Tap select -> returning still NOT default shows hint
        decor.findViewWithTag("setup_primary_button").performClick();
        controller.pause().resume();
        assertEquals(SetupActivity.STEP_SELECT_DEFAULT, setup.getCurrentStep());
        assertEquals(View.VISIBLE, decor.findViewWithTag("setup_hint_text").getVisibility());

        // User selects EMON as default -> auto advances to Step 3
        setImeDefault(true);
        controller.pause().resume();
        assertEquals(SetupActivity.STEP_TEST, setup.getCurrentStep());
        assertEquals("পরীক্ষা করুন", ((TextView) decor.findViewWithTag("setup_step_title")).getText().toString());
        EditText testBox = decor.findViewWithTag("setup_test_input");
        assertEquals(View.VISIBLE, testBox.getVisibility());
        assertEquals("এখানে টাইপ করুন...", testBox.getHint().toString());
        assertEquals("শেষ করুন ✓", ((Button) decor.findViewWithTag("setup_primary_button")).getText().toString());

        // Finish setup -> saves setup_done = true and opens MainActivity
        decor.findViewWithTag("setup_primary_button").performClick();
        assertTrue(KeyboardPrefs.isSetupDone(context));
        assertTrue(setup.isFinishing());
        Intent homeIntent = Shadows.shadowOf(setup).getNextStartedActivity();
        assertNotNull(homeIntent);
        assertEquals(MainActivity.class.getName(), homeIntent.getComponent().getClassName());

        // Reopen app -> opens home directly, no setup redirect
        MainActivity reopened = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertFalse(reopened.isFinishing());
        assertEquals("সক্রিয়",
                ((TextView) reopened.getWindow().getDecorView().findViewWithTag("status_badge_text")).getText().toString());
    }

    @Test
    public void skipOpensHomeWithOffStatusAndTapReopensSetup() {
        SetupActivity setup = Robolectric.buildActivity(SetupActivity.class).create().start().resume().get();
        setup.getWindow().getDecorView().findViewWithTag("setup_skip_button").performClick();
        assertFalse(KeyboardPrefs.isSetupDone(context));
        Intent skipIntent = Shadows.shadowOf(setup).getNextStartedActivity();
        assertNotNull(skipIntent);
        assertTrue(skipIntent.getBooleanExtra(SetupActivity.EXTRA_SKIPPED_SETUP, false));

        // MainActivity launched from Skip stays open, shows বন্ধ + incomplete hint
        MainActivity main = Robolectric.buildActivity(MainActivity.class, skipIntent)
                .create().start().resume().get();
        assertFalse(main.isFinishing());
        View decor = main.getWindow().getDecorView();
        assertEquals("বন্ধ", ((TextView) decor.findViewWithTag("status_badge_text")).getText().toString());
        assertEquals(View.VISIBLE, decor.findViewWithTag("status_incomplete_hint").getVisibility());

        // Tapping status hint opens SetupActivity again
        decor.findViewWithTag("status_incomplete_hint").performClick();
        Intent reopenSetup = Shadows.shadowOf(main).getNextStartedActivity();
        assertNotNull(reopenSetup);
        assertEquals(SetupActivity.class.getName(), reopenSetup.getComponent().getClassName());
    }

    @Test
    public void laterDisabledShowsRedOffBadgeOnHomeAndOpensSetupOnTap() {
        KeyboardPrefs.setSetupDone(context, true);
        setImeEnabled(false);
        setImeDefault(false);

        MainActivity main = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertFalse(main.isFinishing());
        View decor = main.getWindow().getDecorView();
        assertEquals("বন্ধ", ((TextView) decor.findViewWithTag("status_badge_text")).getText().toString());
        assertEquals(View.VISIBLE, decor.findViewWithTag("status_incomplete_hint").getVisibility());

        decor.findViewWithTag("status_incomplete_hint").performClick();
        Intent reopenSetup = Shadows.shadowOf(main).getNextStartedActivity();
        assertNotNull(reopenSetup);
        assertEquals(SetupActivity.class.getName(), reopenSetup.getComponent().getClassName());
    }
}
