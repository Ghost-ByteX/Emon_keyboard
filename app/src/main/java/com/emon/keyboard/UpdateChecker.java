package com.emon.keyboard;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checks GitHub Releases API for newer versions of Ghost-ByteX/Emon_keyboard.
 */
public final class UpdateChecker {

    public static final String LATEST_RELEASE_API =
            "https://api.github.com/repos/Ghost-ByteX/Emon_keyboard/releases/latest";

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
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);
                conn.setRequestProperty("Accept", "application/vnd.github+json");
                conn.setRequestProperty("User-Agent", "EMON-KEYBOARD/" + currentVersionName);

                int code = conn.getResponseCode();
                if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                    // Repository has no published release yet -> treat as up-to-date
                    ReleaseInfo none = new ReleaseInfo(currentVersionName, "", false);
                    postToMain(() -> callback.onResult(none));
                    return;
                }
                if (code < 200 || code >= 300) {
                    final String err = "HTTP " + code;
                    postToMain(() -> callback.onError(err));
                    return;
                }

                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }

                JSONObject json = new JSONObject(body.toString());
                String tag = json.optString("tag_name", "").trim();
                String normalizedRemote = normalizeVersion(tag);
                String htmlUrl = json.optString("html_url", "").trim();
                String apkUrl = extractApkDownloadUrl(json);
                String bestUrl = isSafeHttpsUrl(apkUrl) ? apkUrl : (isSafeHttpsUrl(htmlUrl) ? htmlUrl : "");

                boolean newer = !normalizedRemote.isEmpty()
                        && compareVersions(normalizedRemote, currentVersionName) > 0;
                ReleaseInfo info = new ReleaseInfo(
                        normalizedRemote.isEmpty() ? tag : normalizedRemote,
                        bestUrl,
                        newer
                );
                postToMain(() -> callback.onResult(info));
            } catch (Exception e) {
                final String msg = e.getMessage() != null ? e.getMessage() : "Network error";
                postToMain(() -> callback.onError(msg));
            } finally {
                if (conn != null) {
                    conn.disconnect();
                }
            }
        });
    }

    private static String extractApkDownloadUrl(JSONObject releaseJson) {
        JSONArray assets = releaseJson.optJSONArray("assets");
        if (assets == null) {
            return "";
        }
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset == null) {
                continue;
            }
            String name = asset.optString("name", "").toLowerCase(Locale.US);
            String downloadUrl = asset.optString("browser_download_url", "").trim();
            if (name.endsWith(".apk") && isSafeHttpsUrl(downloadUrl)) {
                return downloadUrl;
            }
        }
        return "";
    }

    public static boolean isSafeHttpsUrl(String url) {
        return url != null && url.toLowerCase(Locale.US).startsWith("https://");
    }

    public static String normalizeVersion(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        while (!s.isEmpty() && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) {
            s = s.substring(1).trim();
        }
        return s;
    }

    /**
     * Compares two dot-separated version strings (e.g., "1.10" vs "1.4").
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
}
