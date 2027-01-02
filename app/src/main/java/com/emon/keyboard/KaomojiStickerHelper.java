package com.emon.keyboard;

import android.content.ClipDescription;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;

import androidx.core.content.FileProvider;
import androidx.core.view.inputmethod.EditorInfoCompat;
import androidx.core.view.inputmethod.InputConnectionCompat;
import androidx.core.view.inputmethod.InputContentInfoCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Generates transparent rounded-pill PNG stickers for kaomoji at runtime,
 * caches them under cacheDir/kaomoji_stickers/, and sends them via
 * InputConnectionCompat.commitContent (image/png) when supported by the target app.
 */
public final class KaomojiStickerHelper {

    public static final String MIME_IMAGE_PNG = "image/png";
    public static final String CACHE_SUBDIR = "kaomoji_stickers";
    public static final String FILE_PROVIDER_SUFFIX = ".fileprovider";

    // Sticker visual palette (light cream-teal pill with crisp dark face text)
    public static final int PILL_FILL_COLOR = Color.parseColor("#E8F6F3");
    public static final int PILL_BORDER_COLOR = Color.parseColor("#B5DDD6");
    public static final int FACE_TEXT_COLOR = Color.parseColor("#0F172A");

    private static final int CANVAS_HEIGHT = 240;
    private static final int MIN_CANVAS_WIDTH = 440;
    private static final int MAX_CANVAS_WIDTH = 680;
    private static final int OUTER_MARGIN = 14;
    private static final int PILL_HORIZONTAL_PADDING = 44;
    private static final float BASE_FONT_SIZE_PX = 84f;
    private static final float MIN_FONT_SIZE_PX = 38f;
    private static final int MAX_CACHED_STICKERS = 120;

    private KaomojiStickerHelper() {
    }

    /**
     * Checks whether the current EditorInfo declares support for image/png (or image/*)
     * rich content insertion via commitContent.
     */
    public static boolean supportsPngCommitContent(EditorInfo info) {
        if (info == null) {
            return false;
        }
        String[] mimeTypes = EditorInfoCompat.getContentMimeTypes(info);
        if (mimeTypes == null || mimeTypes.length == 0) {
            return false;
        }
        for (String mime : mimeTypes) {
            if (mime == null) {
                continue;
            }
            String normalized = mime.trim().toLowerCase(Locale.US);
            if (ClipDescription.compareMimeTypes(normalized, MIME_IMAGE_PNG)
                    || MIME_IMAGE_PNG.equals(normalized)
                    || "image/*".equals(normalized)
                    || "*/*".equals(normalized)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Renders a crisp high-resolution ARGB_8888 Bitmap with a transparent background,
     * light cream/teal rounded pill shape, and the kaomoji face centered in big dark text.
     */
    public static Bitmap renderStickerBitmap(String kaomoji) {
        String text = kaomoji != null ? kaomoji.trim() : "";
        if (text.isEmpty()) {
            text = "(◕‿◕)";
        }

        Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        textPaint.setColor(FACE_TEXT_COLOR);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(BASE_FONT_SIZE_PX);

        float textWidth = textPaint.measureText(text);
        int desiredWidth = Math.round(textWidth) + (PILL_HORIZONTAL_PADDING * 2) + (OUTER_MARGIN * 2);
        int width = Math.max(MIN_CANVAS_WIDTH, Math.min(MAX_CANVAS_WIDTH, desiredWidth));
        int height = CANVAS_HEIGHT;

        float maxTextWidth = width - (OUTER_MARGIN * 2) - (PILL_HORIZONTAL_PADDING * 2);
        float fontSize = BASE_FONT_SIZE_PX;
        while (fontSize > MIN_FONT_SIZE_PX && textPaint.measureText(text) > maxTextWidth) {
            fontSize -= 2f;
            textPaint.setTextSize(fontSize);
        }

        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.TRANSPARENT);

        Canvas canvas = new Canvas(bitmap);
        RectF pillRect = new RectF(
                OUTER_MARGIN,
                OUTER_MARGIN,
                width - OUTER_MARGIN,
                height - OUTER_MARGIN
        );
        float cornerRadius = pillRect.height() / 2f;

        Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(PILL_FILL_COLOR);
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, fillPaint);

        Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);
        borderPaint.setColor(PILL_BORDER_COLOR);
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, borderPaint);

        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float centerX = pillRect.centerX();
        float baselineY = pillRect.centerY() - ((fm.ascent + fm.descent) / 2f);
        canvas.drawText(text, centerX, baselineY, textPaint);

        return bitmap;
    }

    /**
     * Renders (or reuses cached) PNG sticker file inside cacheDir/kaomoji_stickers/.
     */
    public static File renderAndSaveToCache(Context context, String kaomoji) throws IOException {
        File dir = new File(context.getCacheDir(), CACHE_SUBDIR);
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Unable to create kaomoji cache directory");
        }
        String fileName = "k_" + shortHash(kaomoji) + ".png";
        File outFile = new File(dir, fileName);
        if (outFile.exists() && outFile.length() > 0L) {
            return outFile;
        }

        pruneCacheIfNeeded(dir);

        Bitmap bitmap = renderStickerBitmap(kaomoji);
        File tmpFile = new File(dir, fileName + ".tmp");
        try (FileOutputStream fos = new FileOutputStream(tmpFile)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                throw new IOException("Failed to encode kaomoji sticker PNG");
            }
            fos.flush();
        } finally {
            bitmap.recycle();
        }

        if (!tmpFile.renameTo(outFile)) {
            // Fallback write directly if rename fails on a given filesystem
            try {
                if (outFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    outFile.delete();
                }
                if (!tmpFile.renameTo(outFile)) {
                    throw new IOException("Unable to finalize cached sticker file");
                }
            } finally {
                if (tmpFile.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    tmpFile.delete();
                }
            }
        }
        return outFile;
    }

    public static String getAuthority(Context context) {
        return context.getPackageName() + FILE_PROVIDER_SUFFIX;
    }

    public static Uri getContentUri(Context context, File file) {
        return FileProvider.getUriForFile(context, getAuthority(context), file);
    }

    /**
     * Attempts to send the kaomoji as a transparent PNG sticker via InputConnectionCompat.commitContent.
     * Returns true if committed to the target app, or false so the caller can fall back to text.
     */
    public static boolean sendKaomojiSticker(Context context,
                                             InputConnection ic,
                                             EditorInfo editorInfo,
                                             String kaomoji) {
        if (context == null || ic == null || editorInfo == null || kaomoji == null || kaomoji.isEmpty()) {
            return false;
        }
        if (!supportsPngCommitContent(editorInfo)) {
            return false;
        }
        try {
            File pngFile = renderAndSaveToCache(context, kaomoji);
            Uri contentUri = getContentUri(context, pngFile);
            ClipDescription description = new ClipDescription(
                    kaomoji,
                    new String[]{MIME_IMAGE_PNG}
            );
            InputContentInfoCompat inputContentInfo = new InputContentInfoCompat(
                    contentUri,
                    description,
                    null
            );

            int flags = 0;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
                flags |= InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION;
            } else if (editorInfo.packageName != null && !editorInfo.packageName.isEmpty()) {
                try {
                    context.grantUriPermission(
                            editorInfo.packageName,
                            contentUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    );
                } catch (Exception ignored) {
                }
            }

            return InputConnectionCompat.commitContent(ic, editorInfo, inputContentInfo, flags, null);
        } catch (Throwable t) {
            android.util.Log.w("KaomojiSticker", "Failed to send kaomoji sticker", t);
            return false;
        }
    }

    private static void pruneCacheIfNeeded(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length < MAX_CACHED_STICKERS) {
            return;
        }
        java.util.Arrays.sort(files, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        int toDelete = files.length - (MAX_CACHED_STICKERS / 2);
        for (int i = 0; i < toDelete; i++) {
            //noinspection ResultOfMethodCallIgnored
            files[i].delete();
        }
    }

    private static String shortHash(String input) {
        String safe = input != null ? input : "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(safe.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                sb.append(String.format(Locale.US, "%02x", digest[i] & 0xFF));
            }
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(safe.hashCode());
        }
    }
}
