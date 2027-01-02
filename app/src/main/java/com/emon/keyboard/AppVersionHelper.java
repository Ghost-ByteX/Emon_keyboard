package com.emon.keyboard;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;

/**
 * Single source of truth for reading the actual installed app versionName and versionCode
 * dynamically from Android PackageManager (PackageInfo), avoiding hardcoded UI version strings.
 */
public final class AppVersionHelper {

    public static final class VersionInfo {
        public final String versionName;
        public final long versionCode;

        public VersionInfo(String versionName, long versionCode) {
            this.versionName = versionName;
            this.versionCode = versionCode;
        }
    }

    private AppVersionHelper() {
    }

    @SuppressWarnings("deprecation")
    public static VersionInfo getInstalledVersion(Context context) {
        if (context == null) {
            return new VersionInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE);
        }
        try {
            PackageManager pm = context.getPackageManager();
            String pkgName = context.getPackageName();
            PackageInfo info;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                info = pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(0));
            } else {
                info = pm.getPackageInfo(pkgName, 0);
            }
            String name = (info.versionName != null && !info.versionName.trim().isEmpty())
                    ? info.versionName.trim()
                    : BuildConfig.VERSION_NAME;
            long code = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
                    ? info.getLongVersionCode()
                    : info.versionCode;
            if (code <= 0) {
                code = BuildConfig.VERSION_CODE;
            }
            return new VersionInfo(name, code);
        } catch (PackageManager.NameNotFoundException | RuntimeException e) {
            return new VersionInfo(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE);
        }
    }

    public static String getVersionName(Context context) {
        return getInstalledVersion(context).versionName;
    }

    public static long getVersionCode(Context context) {
        return getInstalledVersion(context).versionCode;
    }
}
