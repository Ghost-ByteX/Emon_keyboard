package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class EmonKeyboardRobolectricTest {

    @Test
    public void appNameMatchesEmonKeyboard() {
        Context context = ApplicationProvider.getApplicationContext();
        String appName = context.getString(R.string.app_name);
        assertEquals("EMON KEYBOARD", appName);
    }

    @Test
    public void mainActivityRendersSuccessfully() {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).create().start().resume().get();
        assertNotNull(activity);
        assertTrue(activity.getPackageName().equals("com.emon.keyboard"));
    }
}
