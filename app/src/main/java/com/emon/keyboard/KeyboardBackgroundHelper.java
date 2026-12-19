package com.emon.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Copies, caches, and blurs a user-selected background photo stored strictly inside app-private files.
 * Zero storage permissions are required because photos come from the Android Photo Picker.
 */
public final class KeyboardBackgroundHelper {

    public static final String BG_FILE_NAME = "keyboard_bg.jpg";
    private static final int MAX_SAVED_DIMENSION = 1080;
    private static final int BLUR_THUMB_WIDTH = 220;

    private static String cachedKey = null;
    private static Bitmap cachedBitmap = null;

    private KeyboardBackgroundHelper() {
    }

    public static File getBackgroundFile(Context context) {
        return new File(context.getApplicationContext().getFilesDir(), BG_FILE_NAME);
    }

    public static boolean hasSavedPhoto(Context context) {
        String path = KeyboardPrefs.getBgPhotoUri(context);
        if (path == null || path.isEmpty()) {
            return false;
        }
        File file = getBackgroundFile(context);
        return file.exists() && file.length() > 0;
    }

    /**
     * Copies the picked photo URI into private app storage (downscaled for low memory use).
     * Returns true on success.
     */
    public static boolean savePhotoFromUri(Context context, Uri uri) {
        if (uri == null) {
            return false;
        }
        try {
            // 1. Read bounds only
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    return false;
                }
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int sampleSize = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / sampleSize > MAX_SAVED_DIMENSION) {
                sampleSize *= 2;
            }

            // 2. Decode downsampled bitmap
            BitmapFactory.Options decodeOpts = new BitmapFactory.Options();
            decodeOpts.inSampleSize = sampleSize;
            Bitmap decoded;
            try (InputStream is = context.getContentResolver().openInputStream(uri)) {
                if (is == null) {
                    return false;
                }
                decoded = BitmapFactory.decodeStream(is, null, decodeOpts);
            }
            if (decoded == null) {
                return false;
            }

            File outFile = getBackgroundFile(context);
            try (FileOutputStream fos = new FileOutputStream(outFile)) {
                decoded.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                fos.flush();
            }
            decoded.recycle();

            invalidateCache();
            KeyboardPrefs.setBgPhotoUri(context, outFile.getAbsolutePath());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static void removeSavedPhoto(Context context) {
        invalidateCache();
        File file = getBackgroundFile(context);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
        KeyboardPrefs.setBgPhotoUri(context, "");
    }

    public static void invalidateCache() {
        cachedKey = null;
        cachedBitmap = null;
    }

    /**
     * Loads and caches the background bitmap with the requested blur radius (0..25).
     */
    public static Bitmap loadBackgroundBitmap(Context context, int blurRadius) {
        if (!hasSavedPhoto(context)) {
            invalidateCache();
            return null;
        }
        File file = getBackgroundFile(context);
        int clampedBlur = Math.max(0, Math.min(25, blurRadius));
        String key = file.getAbsolutePath() + "@" + file.lastModified() + "#blur=" + clampedBlur;
        if (key.equals(cachedKey) && cachedBitmap != null && !cachedBitmap.isRecycled()) {
            return cachedBitmap;
        }

        try {
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            Bitmap raw = BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
            if (raw == null) {
                return null;
            }

            Bitmap result = raw;
            if (clampedBlur > 0) {
                int targetW = Math.min(BLUR_THUMB_WIDTH, Math.max(64, raw.getWidth()));
                int targetH = Math.max(48, Math.round(raw.getHeight() * (targetW / (float) raw.getWidth())));
                Bitmap small = Bitmap.createScaledBitmap(raw, targetW, targetH, true);
                result = fastBoxBlur(small, Math.max(1, Math.round(clampedBlur * 0.65f)));
                if (small != raw && small != result) {
                    small.recycle();
                }
                if (raw != result) {
                    raw.recycle();
                }
            }

            cachedKey = key;
            cachedBitmap = result;
            return result;
        } catch (Exception e) {
            return null;
        }
    }

    public static int createDarknessOverlayColor(int darknessPercent) {
        int clamped = Math.max(0, Math.min(90, darknessPercent));
        int alpha = Math.round(255f * (clamped / 100f));
        return Color.argb(alpha, 0, 0, 0);
    }

    /**
     * Fast 2-pass separable box blur in pure Java (works smoothly on API 24–37 without RenderScript).
     */
    private static Bitmap fastBoxBlur(Bitmap src, int radius) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (w <= 0 || h <= 0 || radius <= 0) {
            return src;
        }

        int[] in = new int[w * h];
        int[] tmp = new int[w * h];
        int[] out = new int[w * h];
        src.getPixels(in, 0, w, 0, 0, w, h);

        int[] srcArr = in;
        for (int pass = 0; pass < 2; pass++) {
            // Horizontal pass
            for (int y = 0; y < h; y++) {
                int rowOffset = y * w;
                int rSum = 0, gSum = 0, bSum = 0;
                int window = radius * 2 + 1;

                for (int x = -radius; x <= radius; x++) {
                    int cx = Math.max(0, Math.min(w - 1, x));
                    int p = srcArr[rowOffset + cx];
                    rSum += (p >> 16) & 0xFF;
                    gSum += (p >> 8) & 0xFF;
                    bSum += p & 0xFF;
                }

                for (int x = 0; x < w; x++) {
                    tmp[rowOffset + x] = 0xFF000000
                            | ((rSum / window) << 16)
                            | ((gSum / window) << 8)
                            | (bSum / window);

                    int addX = Math.min(w - 1, x + radius + 1);
                    int subX = Math.max(0, x - radius);
                    int pAdd = srcArr[rowOffset + addX];
                    int pSub = srcArr[rowOffset + subX];
                    rSum += ((pAdd >> 16) & 0xFF) - ((pSub >> 16) & 0xFF);
                    gSum += ((pAdd >> 8) & 0xFF) - ((pSub >> 8) & 0xFF);
                    bSum += (pAdd & 0xFF) - (pSub & 0xFF);
                }
            }

            // Vertical pass
            for (int x = 0; x < w; x++) {
                int rSum = 0, gSum = 0, bSum = 0;
                int window = radius * 2 + 1;

                for (int y = -radius; y <= radius; y++) {
                    int cy = Math.max(0, Math.min(h - 1, y));
                    int p = tmp[cy * w + x];
                    rSum += (p >> 16) & 0xFF;
                    gSum += (p >> 8) & 0xFF;
                    bSum += p & 0xFF;
                }

                for (int y = 0; y < h; y++) {
                    out[y * w + x] = 0xFF000000
                            | ((rSum / window) << 16)
                            | ((gSum / window) << 8)
                            | (bSum / window);

                    int addY = Math.min(h - 1, y + radius + 1);
                    int subY = Math.max(0, y - radius);
                    int pAdd = tmp[addY * w + x];
                    int pSub = tmp[subY * w + x];
                    rSum += ((pAdd >> 16) & 0xFF) - ((pSub >> 16) & 0xFF);
                    gSum += ((pAdd >> 8) & 0xFF) - ((pSub >> 8) & 0xFF);
                    bSum += (pAdd & 0xFF) - (pSub & 0xFF);
                }
            }
            srcArr = out;
        }

        Bitmap blurred = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        blurred.setPixels(out, 0, w, 0, 0, w, h);
        return blurred;
    }
}
