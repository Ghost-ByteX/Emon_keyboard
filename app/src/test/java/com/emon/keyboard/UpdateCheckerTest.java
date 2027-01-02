package com.emon.keyboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.net.UnknownHostException;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36)
public class UpdateCheckerTest {

    @Test
    public void comparesVersionsNumericallyAndHandlesPrefixes() {
        assertTrue(UpdateChecker.compareVersions("1.5", "1.4") > 0);
        assertTrue(UpdateChecker.compareVersions("v2.0", "1.9.9") > 0);
        assertTrue(UpdateChecker.compareVersions("1.10", "1.4") > 0);
        assertEquals(0, UpdateChecker.compareVersions("v1.8", "1.8"));
        assertEquals(0, UpdateChecker.compareVersions("release-1.8", "1.8"));
        assertTrue(UpdateChecker.compareVersions("1.3", "1.4") < 0);
    }

    @Test
    public void validatesHttpsDownloadUrls() {
        assertTrue(UpdateChecker.isSafeHttpsUrl("https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v1.8/EMON-KEYBOARD.apk"));
        assertFalse(UpdateChecker.isSafeHttpsUrl("http://example.com/app.apk"));
        assertFalse(UpdateChecker.isSafeHttpsUrl("javascript:alert(1)"));
        assertFalse(UpdateChecker.isSafeHttpsUrl(""));
    }

    @Test
    public void usesExpectedEndpointAndHeaders() {
        assertEquals("https://api.github.com/repos/Ghost-ByteX/Emon_keyboard/releases/latest",
                UpdateChecker.LATEST_RELEASE_API);
        assertEquals("https://github.com/Ghost-ByteX/Emon_keyboard/releases/latest/download/EMON-KEYBOARD.apk",
                UpdateChecker.DIRECT_APK_DOWNLOAD_URL);
        assertEquals("EMON-KEYBOARD", UpdateChecker.HEADER_USER_AGENT);
        assertEquals("application/vnd.github+json", UpdateChecker.HEADER_ACCEPT);
        assertEquals("EMON-KEYBOARD.apk", UpdateChecker.PREFERRED_APK_ASSET_NAME);
    }

    @Test
    public void parsesReleaseJsonAndPrefersEmonKeyboardApk() throws Exception {
        String json = "{"
                + "\"tag_name\": \"v2.1\","
                + "\"html_url\": \"https://github.com/Ghost-ByteX/Emon_keyboard/releases/tag/v2.1\","
                + "\"assets\": ["
                + "  {\"name\": \"other.apk\", \"browser_download_url\": \"https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v2.1/other.apk\"},"
                + "  {\"name\": \"EMON-KEYBOARD.apk\", \"browser_download_url\": \"https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v2.1/EMON-KEYBOARD.apk\"}"
                + "]"
                + "}";

        UpdateChecker.ReleaseInfo info = UpdateChecker.parseReleaseJson(json, "1.8");
        assertTrue(info.isNewer);
        assertEquals("2.1", info.versionName);
        assertEquals("https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v2.1/EMON-KEYBOARD.apk",
                info.downloadUrl);

        UpdateChecker.ReleaseInfo same = UpdateChecker.parseReleaseJson(json, "2.1");
        assertFalse(same.isNewer);

        UpdateChecker.ReleaseInfo older = UpdateChecker.parseReleaseJson(json, "3.0");
        assertFalse(older.isNewer);

        String v4Json = "{"
                + "\"tag_name\": \"v4.2\","
                + "\"html_url\": \"https://github.com/Ghost-ByteX/Emon_keyboard/releases/tag/v4.2\","
                + "\"assets\": ["
                + "  {\"name\": \"EMON-KEYBOARD.apk\", \"browser_download_url\": \"https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v4.2/EMON-KEYBOARD.apk\"}"
                + "]"
                + "}";
        UpdateChecker.ReleaseInfo v4Same = UpdateChecker.parseReleaseJson(v4Json, "4.2");
        assertFalse(v4Same.isNewer);
        assertEquals("4.2", v4Same.versionName);
        assertEquals("https://github.com/Ghost-ByteX/Emon_keyboard/releases/download/v4.2/EMON-KEYBOARD.apk",
                v4Same.downloadUrl);
        UpdateChecker.ReleaseInfo v4Newer = UpdateChecker.parseReleaseJson(v4Json, "4.1");
        assertTrue(v4Newer.isNewer);
    }

    @Test
    public void formatsHttpAndExceptionErrorsWithDetails() {
        String httpErr = UpdateChecker.formatHttpError(403, "{\"message\":\"API rate limit exceeded\"}");
        assertEquals("HTTP 403: API rate limit exceeded", httpErr);

        String plainErr = UpdateChecker.formatHttpError(502, "Bad Gateway");
        assertEquals("HTTP 502: Bad Gateway", plainErr);

        String excErr = UpdateChecker.formatExceptionError(new UnknownHostException("api.github.com"));
        assertTrue(excErr.contains("UnknownHostException"));
        assertTrue(excErr.contains("api.github.com"));
    }
}
