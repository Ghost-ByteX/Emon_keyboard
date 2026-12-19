package com.emon.keyboard;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checks GitHub Releases API for newer versions of Ghost-ByteX/Emon_keyboard.
 * Works on both WiFi and mobile data using HTTPS with explicit User-Agent and Accept headers.
 */
public final class UpdateChecker {

    private static final String TAG = "UpdateChecker";

    public static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/Ghost-ByteX/Emon_keyboard/releases/latest";
    public static final String DIRECT_APK_DOWNLOAD_URL =
            "https://github.com/Ghost-ByteX/Emon_keyboard/releases/latest/download/EMON-KEYBOARD.apk";
    public static final String HEADER_USER_AGENT = "EMON-KEYBOARD";
    public static final String HEADER_ACCEPT = "application/vnd.github+json";
    public static final String PREFERRED_APK_ASSET_NAME = "EMON-KEYBOARD.apk";

    private static final int CONNECT_TIMEOUT_MS = 15000;
    private static final int READ_TIMEOUT_MS = 15000;

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static Handler mainHandler;

    private static void postToMain(Runnable r) {
        if (mainHandler == null) {
            mainHandler = new Handler(Looper.getMainLooper());
        }
        mainHandler.post(r);
    }

    public static final class ReleaseInfo {
        public final String versionName;
        public final String downloadUrl;
        public final boolean isNewer;

        public ReleaseInfo(String versionName, String downloadUrl, boolean isNewer) {
            this.versionName = versionName;
            this.downloadUrl = downloadUrl;
            this.isNewer = isNewer;
        }
    }

    public interface Callback {
        void onResult(ReleaseInfo info);
        void onError(String message);
    }

    private UpdateChecker() {
    }

    public static void checkLatestRelease(String currentVersionName, Callback callback) {
        EXECUTOR.execute(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(LATEST_RELEASE_API);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(CONNECT_TIMEOUT_MS);
                conn.setReadTimeout(READ_TIMEOUT_MS);
                conn.setInstanceFollowRedirects(true);
                conn.setUseCaches(false);
                // GitHub API blocks requests without a User-Agent header.
                conn.setRequestProperty("User-Agent", HEADER_USER_AGENT);
                conn.setRequestProperty("Accept", HEADER_ACCEPT);

                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    logInfo("No published GitHub release found (HTTP 404); treating as up to date.");
                    ReleaseInfo none = new ReleaseInfo(currentVersionName, "", false);
                    postToMain(() -> callback.onResult(none));
                    return;
                }
                if (code < 200 || code >= 300) {
                    String errBody = readStreamSafely(conn.getErrorStream(), 512);
                    String errDetail = formatHttpError(code, errBody);
                    logError("Update check failed: " + errDetail, null);
                    postToMain(() -> callback.onError(errDetail));
                    return;
                }

                String responseBody = readStreamSafely(conn.getInputStream(), 256 * 1024);
                ReleaseInfo info = parseReleaseJson(responseBody, currentVersionName);
                logInfo("Update check succeeded: remote=" + info.versionName
                        + ", local=" + currentVersionName + ", isNewer=" + info.isNewer);
                postToMain(() -> callback.onResult(info));
            } catch (Exception e) {
                String msg = formatExceptionError(e);
                logError("Update check exception: " + msg, e);
                postToMain(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    /**
     * Parses a GitHub Releases API JSON response into a {@link ReleaseInfo}.
     * Prefers the asset named {@code EMON-KEYBOARD.apk}, then any {@code .apk} asset, then {@code html_url}.
     */
    public static ReleaseInfo parseReleaseJson(String jsonBody, String currentVersionName) throws Exception {
        if (jsonBody == null || jsonBody.trim().isEmpty()) {
            throw new IllegalStateException("Empty response body from GitHub API");
        }
        JSONObject json = new JSONObject(jsonBody);
        String tag = json.optString("tag_name", "").trim();
        String normalizedRemote = normalizeVersion(tag);
        String htmlUrl = json.optString("html_url", "").trim();
        String apkUrl = extractApkDownloadUrl(json);
        String bestUrl = isSafeHttpsUrl(apkUrl) ? apkUrl : (isSafeHttpsUrl(htmlUrl) ? htmlUrl : "");

        boolean newer = !normalizedRemote.isEmpty()
                && compareVersions(normalizedRemote, currentVersionName) > 0;
        return new ReleaseInfo(
                normalizedRemote.isEmpty() ? tag : normalizedRemote,
                bestUrl,
                newer
        );
    }

    private static String extractApkDownloadUrl(JSONObject releaseJson) {
        JSONArray assets = releaseJson.optJSONArray("assets");
        if (assets == null) {
            return "";
        }
        String fallbackApkUrl = "";
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) {
                continue;
            }
            String name = asset.optString("name", "").trim();
            String downloadUrl = asset.optString("browser_download_url", "").trim();
            if (!isSafeHttpsUrl(downloadUrl)) {
                continue;
            }
            if (name.equalsIgnoreCase(PREFERRED_APK_ASSET_NAME)) {
                return downloadUrl;
            }
            if (fallbackApkUrl.isEmpty() && name.toLowerCase(Locale.US).endsWith(".apk")) {
                fallbackApkUrl = downloadUrl;
            }
        }
        return fallbackApkUrl;
    }

    public static String formatHttpError(int statusCode, String errorBody) {
        String apiMessage = "";
        if (errorBody != null && !errorBody.trim().isEmpty()) {
            try {
                JSONObject json = new JSONObject(errorBody);
                apiMessage = json.optString("message", "").trim();
            } catch (Exception ignored) {
                apiMessage = errorBody.trim().replaceAll("\\s+", " ");
                if (apiMessage.length() > 140) {
                    apiMessage = apiMessage.substring(0, 140) + "...";
                }
            }
        }
        if (!apiMessage.isEmpty()) {
            return "HTTP " + statusCode + ": " + apiMessage;
        }
        return "HTTP " + statusCode;
    }

    public static String formatExceptionError(Throwable e) {
        if (e == null) {
            return "Unknown error";
        }
        String type = e.getClass().getSimpleName();
        String msg = e.getMessage();
        if (msg == null || msg.trim().isEmpty()) {
            return type;
        }
        return type + ": " + msg.trim();
    }

    private static String readStreamSafely(InputStream stream, int maxChars) throws Exception {
        if (stream == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            char[] buf = new char[1024];
            int read;
            while ((read = reader.read(buf)) != -1 && sb.length() < maxChars) {
                int remaining = maxChars - sb.length();
                sb.append(buf, 0, Math.min(read, remaining));
            }
        }
        return sb.toString();
    }

    public static boolean isSafeHttpsUrl(String url) {
        return url != null && url.toLowerCase(Locale.US).startsWith("https://");
    }

    public static String normalizeVersion(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        int firstDigit = -1;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                firstDigit = i;
                break;
            }
        }
        if (firstDigit < 0) {
            return s;
        }
        return s.substring(firstDigit).trim();
    }

    /**
     * Compares two dot-separated version strings (e.g., "1.10" vs "1.4", "v1.8" vs "1.8").
     * Returns > 0 if v1 > v2, < 0 if v1 < v2, or 0 if equal.
     */
    public static int compareVersions(String v1, String v2) {
        String n1 = normalizeVersion(v1);
        String n2 = normalizeVersion(v2);
        if (n1.isEmpty() && n2.isEmpty()) {
            return 0;
        }
        String[] parts1 = n1.split("[^0-9]+");
        String[] parts2 = n2.split("[^0-9]+");
        int maxLen = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < maxLen; i++) {
            int p1 = i < parts1.length && !parts1[i].isEmpty() ? parseSafeInt(parts1[i]) : 0;
            int p2 = i < parts2.length && !parts2[i].isEmpty() ? parseSafeInt(parts2[i]) : 0;
            if (p1 != p2) {
                return Integer.compare(p1, p2);
            }
        }
        return 0;
    }

    private static int parseSafeInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void logError(String message, Throwable t) {
        try {
            if (t != null) {
                Log.e(TAG, message, t);
            } else {
                Log.e(TAG, message);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void logInfo(String message) {
        try {
            Log.i(TAG, message);
        } catch (Throwable ignored) {
        }
    }
}
