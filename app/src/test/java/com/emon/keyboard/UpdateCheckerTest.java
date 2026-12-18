package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateCheckerTest {

    @Test
    public void comparesVersionsNumerically() {
        assertTrue(UpdateChecker.compareVersions("1.5", "1.4") > 0);
        assertTrue(UpdateChecker.compareVersions("v2.0", "1.9.9") > 0);
        assertTrue(UpdateChecker.compareVersions("1.10", "1.4") > 0);
        assertEquals(0, UpdateChecker.compareVersions("v1.4", "1.4"));
        assertTrue(UpdateChecker.compareVersions("1.3", "1.4") < 0);
    }

    @Test
    public void validatesHttpsDownloadUrls() {
        assertTrue(UpdateChecker.isSafeHttpsUrl("https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v1.5/app.apk"));
        assertFalse(UpdateChecker.isSafeHttpsUrl("http://example.com/app.apk"));
        assertFalse(UpdateChecker.isSafeHttpsUrl("javascript:alert(1)"));
        assertFalse(UpdateChecker.isSafeHttpsUrl(""));
    }
}
