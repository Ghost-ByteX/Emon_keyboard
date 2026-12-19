package com.emon.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

/**
 * Interactive crop canvas locked to the exact aspect ratio of EMON KEYBOARD.
 * Supports smooth drag-to-pan and pinch-to-zoom, strictly clamped so the photo
 * always covers the entire crop frame with no blank gaps.
 * Renders a live sample keyboard overlay inside the crop frame so users can see
 * the exact final look before applying.
 */
public class PhotoCropView extends View {

    private static final float MAX_ZOOM_MULTIPLIER = 5.0f;
    private static final int MAX_OUTPUT_WIDTH_PX = 1080;

    private Bitmap sourceBitmap;
    private final Matrix drawMatrix = new Matrix();
    private final Paint bitmapPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private final Paint outsideMaskPaint = new Paint();
    private final Paint scrimPaint = new Paint();
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cornerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stripPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint keyTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF cropFrame = new RectF();
    private final RectF tempRect = new RectF();

    private float targetAspectRatio = 1.42f;
    private float minScale = 1f;
    private float maxScale = 5f;
    private float currentScale = 1f;
    private float transX = 0f;
    private float transY = 0f;
    private boolean initializedTransform = false;

    private float lastTouchX = 0f;
    private float lastTouchY = 0f;
    private int activePointerId = MotionEvent.INVALID_POINTER_ID;
    private boolean wasScaling = false;
    private final ScaleGestureDetector scaleDetector;

    // Preview styling
    private KeyboardTheme theme = KeyboardTheme.DARK_TEAL;
    private int darknessPercent = KeyboardPrefs.DEFAULT_BG_DARKNESS;
    private int keyOpacityPercent = 72;
    private int cornerRadiusDp = KeyboardPrefs.DEFAULT_CORNER_RADIUS_DP;
    private boolean borderEnabled = KeyboardPrefs.DEFAULT_BORDER_ENABLED;
    private boolean showKeyPreview = true;

    public PhotoCropView(Context context) {
        super(context);
        outsideMaskPaint.setColor(Color.parseColor("#BF05080F"));
        outsideMaskPaint.setStyle(Paint.Style.FILL);

        borderPaint.setColor(Color.parseColor("#FF2DD4BF"));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dpF(2f));

        cornerPaint.setColor(Color.parseColor("#FF2DD4BF"));
        cornerPaint.setStyle(Paint.Style.STROKE);
        cornerPaint.setStrokeWidth(dpF(4f));
        cornerPaint.setStrokeCap(Paint.Cap.ROUND);

        keyStrokePaint.setStyle(Paint.Style.STROKE);
        keyStrokePaint.setStrokeWidth(dpF(1f));

        keyTextPaint.setTypeface(Typeface.DEFAULT_BOLD);
        keyTextPaint.setTextAlign(Paint.Align.CENTER);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                if (sourceBitmap == null || cropFrame.isEmpty()) {
                    return false;
                }
                float factor = detector.getScaleFactor();
                float prevScale = currentScale;
                float nextScale = Math.max(minScale, Math.min(maxScale, currentScale * factor));
                if (Math.abs(nextScale - prevScale) < 0.0001f) {
                    return false;
                }

                float focusX = detector.getFocusX();
                float focusY = detector.getFocusY();
                float scaleRatio = nextScale / prevScale;

                transX = focusX - (focusX - transX) * scaleRatio;
                transY = focusY - (focusY - transY) * scaleRatio;
                currentScale = nextScale;
                clampTranslation();
                invalidate();
                return true;
            }
        });
    }

    /**
     * Computes a realistic portrait keyboard width/height aspect ratio from display metrics and preferences.
     */
    public static float computeKeyboardAspectRatio(int screenWidthPx, float density,
                                                   int heightPercent, int bottomPaddingDp) {
        float safeDensity = Math.max(1f, density);
        float widthDp = Math.max(300f, screenWidthPx / safeDensity);
        float scale = Math.max(0.75f, Math.min(1.35f, heightPercent / 100f));
        // Toolbar (46dp) + suggestion bar (42dp) + 5 rows (42+46+46+46+48 = 228dp) * scale + spacing (28dp) + bottom padding
        float heightDp = 46f + 42f + (228f * scale) + 28f + Math.max(0, bottomPaddingDp);
        float ratio = widthDp / Math.max(180f, heightDp);
        return Math.max(1.05f, Math.min(2.2f, ratio));
    }

    /**
     * Pure helper that computes clamped source bitmap pixel coordinates for a crop frame.
     */
    public static Rect computeSourceCropRect(int bmpW, int bmpH, RectF frame,
                                             float scale, float tx, float ty) {
        if (bmpW <= 0 || bmpH <= 0 || frame == null || frame.isEmpty() || scale <= 0f) {
            return new Rect(0, 0, Math.max(0, bmpW), Math.max(0, bmpH));
        }
        int left = Math.round((frame.left - tx) / scale);
        int top = Math.round((frame.top - ty) / scale);
        int right = Math.round((frame.right - tx) / scale);
        int bottom = Math.round((frame.bottom - ty) / scale);

        left = Math.max(0, Math.min(bmpW - 1, left));
        top = Math.max(0, Math.min(bmpH - 1, top));
        right = Math.max(left + 1, Math.min(bmpW, right));
        bottom = Math.max(top + 1, Math.min(bmpH, bottom));
        return new Rect(left, top, right, bottom);
    }

    public void setImageBitmap(Bitmap bitmap, float keyboardAspectRatio) {
        this.sourceBitmap = bitmap;
        if (keyboardAspectRatio > 0.5f) {
            this.targetAspectRatio = keyboardAspectRatio;
        }
        this.initializedTransform = false;
        computeCropFrame(getWidth(), getHeight());
        initTransformIfReady();
        invalidate();
    }

    public void setPreviewStyle(KeyboardTheme theme, int darknessPercent, int keyTransparencyPercent,
                                int cornerRadiusDp, boolean borderEnabled) {
        this.theme = theme != null ? theme : KeyboardTheme.DARK_TEAL;
        this.darknessPercent = Math.max(0, Math.min(85, darknessPercent));
        // Show translucent preview so the photo framing stays clearly visible while reflecting key look
        int previewTrans = keyTransparencyPercent == 0 ? 28 : keyTransparencyPercent;
        this.keyOpacityPercent = Math.max(25, Math.min(95, 100 - previewTrans));
        this.cornerRadiusDp = Math.max(0, Math.min(24, cornerRadiusDp));
        this.borderEnabled = borderEnabled;
        this.borderPaint.setColor(this.theme.accentColor);
        this.cornerPaint.setColor(this.theme.accentColor);
        invalidate();
    }

    public void setShowKeyPreview(boolean show) {
        this.showKeyPreview = show;
        invalidate();
    }

    public void resetCrop() {
        this.initializedTransform = false;
        initTransformIfReady();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        computeCropFrame(w, h);
        initTransformIfReady();
    }

    private void computeCropFrame(int viewW, int viewH) {
        if (viewW <= 0 || viewH <= 0) {
            cropFrame.setEmpty();
            return;
        }
        float padH = dpF(16f);
        float padV = dpF(24f);
        float availW = Math.max(100f, viewW - 2f * padH);
        float availH = Math.max(100f, viewH - 2f * padV);

        float frameW = availW;
        float frameH = frameW / targetAspectRatio;
        if (frameH > availH) {
            frameH = availH;
            frameW = frameH * targetAspectRatio;
        }

        float left = (viewW - frameW) / 2f;
        float top = (viewH - frameH) / 2f;
        cropFrame.set(left, top, left + frameW, top + frameH);
    }

    private void initTransformIfReady() {
        if (sourceBitmap == null || cropFrame.isEmpty() || initializedTransform) {
            return;
        }
        float bmpW = sourceBitmap.getWidth();
        float bmpH = sourceBitmap.getHeight();
        if (bmpW <= 0f || bmpH <= 0f) {
            return;
        }

        float scaleX = cropFrame.width() / bmpW;
        float scaleY = cropFrame.height() / bmpH;
        minScale = Math.max(scaleX, scaleY);
        maxScale = minScale * MAX_ZOOM_MULTIPLIER;
        currentScale = minScale;

        transX = cropFrame.centerX() - (bmpW * currentScale) / 2f;
        transY = cropFrame.centerY() - (bmpH * currentScale) / 2f;
        clampTranslation();
        initializedTransform = true;
    }

    private void clampTranslation() {
        if (sourceBitmap == null || cropFrame.isEmpty()) {
            return;
        }
        float drawnW = sourceBitmap.getWidth() * currentScale;
        float drawnH = sourceBitmap.getHeight() * currentScale;

        float minTx = cropFrame.right - drawnW;
        float maxTx = cropFrame.left;
        if (transX < minTx) transX = minTx;
        if (transX > maxTx) transX = maxTx;

        float minTy = cropFrame.bottom - drawnH;
        float maxTy = cropFrame.top;
        if (transY < minTy) transY = minTy;
        if (transY > maxTy) transY = maxTy;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (sourceBitmap == null || cropFrame.isEmpty()) {
            return super.onTouchEvent(event);
        }

        scaleDetector.onTouchEvent(event);
        boolean scalingNow = scaleDetector.isInProgress();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activePointerId = event.getPointerId(0);
                lastTouchX = event.getX();
                lastTouchY = event.getY();
                wasScaling = false;
                return true;

            case MotionEvent.ACTION_POINTER_DOWN:
                wasScaling = true;
                return true;

            case MotionEvent.ACTION_MOVE:
                if (scalingNow) {
                    wasScaling = true;
                    return true;
                }
                int pointerIndex = event.findPointerIndex(activePointerId);
                if (pointerIndex < 0) {
                    return true;
                }
                float x = event.getX(pointerIndex);
                float y = event.getY(pointerIndex);
                if (!wasScaling) {
                    transX += (x - lastTouchX);
                    transY += (y - lastTouchY);
                    clampTranslation();
                    invalidate();
                }
                lastTouchX = x;
                lastTouchY = y;
                wasScaling = false;
                return true;

            case MotionEvent.ACTION_POINTER_UP:
                int upIndex = event.getActionIndex();
                int upId = event.getPointerId(upIndex);
                if (upId == activePointerId) {
                    int newIndex = (upIndex == 0) ? 1 : 0;
                    if (newIndex < event.getPointerCount()) {
                        activePointerId = event.getPointerId(newIndex);
                        lastTouchX = event.getX(newIndex);
                        lastTouchY = event.getY(newIndex);
                    }
                }
                wasScaling = true;
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointerId = MotionEvent.INVALID_POINTER_ID;
                wasScaling = false;
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.parseColor("#FF060A12"));

        if (sourceBitmap != null && !sourceBitmap.isRecycled()) {
            drawMatrix.reset();
            drawMatrix.postScale(currentScale, currentScale);
            drawMatrix.postTranslate(transX, transY);
            canvas.drawBitmap(sourceBitmap, drawMatrix, bitmapPaint);
        }

        if (cropFrame.isEmpty()) {
            return;
        }

        // Dim area outside the crop frame using 4 safe rectangles
        float vw = getWidth();
        float vh = getHeight();
        canvas.drawRect(0f, 0f, vw, cropFrame.top, outsideMaskPaint);
        canvas.drawRect(0f, cropFrame.bottom, vw, vh, outsideMaskPaint);
        canvas.drawRect(0f, cropFrame.top, cropFrame.left, cropFrame.bottom, outsideMaskPaint);
        canvas.drawRect(cropFrame.right, cropFrame.top, vw, cropFrame.bottom, outsideMaskPaint);

        // Clip preview contents strictly inside the crop frame
        canvas.save();
        canvas.clipRect(cropFrame);

        // Darkness overlay preview
        scrimPaint.setColor(KeyboardBackgroundHelper.createDarknessOverlayColor(darknessPercent));
        canvas.drawRect(cropFrame, scrimPaint);

        if (showKeyPreview) {
            drawSampleKeyboardOverlay(canvas);
        }
        canvas.restore();

        // Crop border & L-shaped corner handles
        canvas.drawRect(cropFrame, borderPaint);
        drawCornerHandles(canvas);
    }

    private void drawCornerHandles(Canvas canvas) {
        float len = Math.min(dpF(20f), Math.min(cropFrame.width(), cropFrame.height()) * 0.14f);
        float l = cropFrame.left;
        float t = cropFrame.top;
        float r = cropFrame.right;
        float b = cropFrame.bottom;

        // Top-left
        canvas.drawLine(l, t, l + len, t, cornerPaint);
        canvas.drawLine(l, t, l, t + len, cornerPaint);
        // Top-right
        canvas.drawLine(r - len, t, r, t, cornerPaint);
        canvas.drawLine(r, t, r, t + len, cornerPaint);
        // Bottom-left
        canvas.drawLine(l, b, l + len, b, cornerPaint);
        canvas.drawLine(l, b - len, l, b, cornerPaint);
        // Bottom-right
        canvas.drawLine(r - len, b, r, b, cornerPaint);
        canvas.drawLine(r, b - len, r, b, cornerPaint);
    }

    private void drawSampleKeyboardOverlay(Canvas canvas) {
        float fL = cropFrame.left;
        float fT = cropFrame.top;
        float fW = cropFrame.width();
        float fH = cropFrame.height();

        float toolbarH = fH * 0.14f;
        float suggestH = fH * 0.115f;
        float bodyTop = fT + toolbarH + suggestH;
        float bodyH = fH - toolbarH - suggestH;
        float padH = fW * 0.014f;
        float keyGap = Math.max(dpF(2f), fW * 0.008f);
        float radiusPx = Math.min(dpF(cornerRadiusDp) * 0.85f, fH * 0.06f);

        // Translucent toolbar strip
        stripPaint.setColor(KeyboardTheme.applyOpacity(theme.stripBgColor, Math.max(25, keyOpacityPercent / 2)));
        canvas.drawRect(fL, fT, fL + fW, fT + toolbarH, stripPaint);

        String[] chips = {"EN", "বাংলা", "Avro", "📋", "?123"};
        float[] chipWeights = {1f, 1.15f, 1.05f, 0.85f, 1f};
        drawWeightedRow(canvas, chips, chipWeights, fL + padH, fT + toolbarH * 0.16f,
                fW - 2f * padH, toolbarH * 0.68f, keyGap, radiusPx, 2, -1,
                Math.min(radiusPx, dpF(12f)), fH * 0.044f, true);

        // Suggestion bar
        stripPaint.setColor(KeyboardTheme.applyOpacity(theme.suggestionBgColor, Math.max(25, keyOpacityPercent / 2)));
        canvas.drawRect(fL, fT + toolbarH, fL + fW, bodyTop, stripPaint);

        String[] suggestions = {"আমি", "বাংলা", "ভালোবাসি"};
        float slotW = fW / 3f;
        keyTextPaint.setTextSize(Math.max(dpF(8f), fH * 0.044f));
        for (int i = 0; i < 3; i++) {
            float cx = fL + slotW * (i + 0.5f);
            float cy = fT + toolbarH + suggestH / 2f - (keyTextPaint.descent() + keyTextPaint.ascent()) / 2f;
            keyTextPaint.setColor(i == 1 ? theme.accentColor : theme.keyTextColor);
            canvas.drawText(suggestions[i], cx, cy, keyTextPaint);
        }

        // 4 compact sample rows representing full keyboard height
        float rowGap = bodyH * 0.045f;
        float rowH = (bodyH - rowGap * 5f) / 4f;
        float r0Top = bodyTop + rowGap;
        float r1Top = r0Top + rowH + rowGap;
        float r2Top = r1Top + rowH + rowGap;
        float r3Top = r2Top + rowH + rowGap;
        float letterSize = Math.max(dpF(8f), rowH * 0.42f);

        String[] row0 = {"Q", "W", "E", "R", "T", "Y", "U", "I", "O", "P"};
        drawEqualRow(canvas, row0, fL + padH, r0Top, fW - 2f * padH, rowH, keyGap, radiusPx, letterSize);

        String[] row1 = {"ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ", "ঝ"};
        float inset = fW * 0.04f;
        drawEqualRow(canvas, row1, fL + padH + inset, r1Top, fW - 2f * (padH + inset), rowH, keyGap, radiusPx, letterSize);

        String[] row2 = {"⇧", "Z", "X", "C", "V", "B", "N", "M", "⌫"};
        float[] w2 = {1.35f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1.35f};
        drawWeightedRow(canvas, row2, w2, fL + padH, r2Top, fW - 2f * padH, rowH, keyGap, radiusPx,
                -1, -1, radiusPx, letterSize * 0.95f, false);

        String[] row3 = {"।", "😊", ",", "Avro • বাংলা", ".", "↵"};
        float[] w3 = {1f, 1f, 0.9f, 3.6f, 0.9f, 1.4f};
        drawWeightedRow(canvas, row3, w3, fL + padH, r3Top, fW - 2f * padH, rowH, keyGap, radiusPx,
                5, 3, radiusPx, letterSize * 0.85f, false);
    }

    private void drawEqualRow(Canvas canvas, String[] labels, float x, float y, float w, float h,
                              float gap, float radiusPx, float textSize) {
        float keyW = (w - gap * (labels.length - 1)) / labels.length;
        keyTextPaint.setTextSize(textSize);
        keyStrokePaint.setColor(theme.keyBorderColor);
        for (int i = 0; i < labels.length; i++) {
            float kx = x + i * (keyW + gap);
            tempRect.set(kx, y, kx + keyW, y + h);
            keyFillPaint.setColor(KeyboardTheme.applyOpacity(theme.keyNormalColor, keyOpacityPercent));
            canvas.drawRoundRect(tempRect, radiusPx, radiusPx, keyFillPaint);
            if (borderEnabled) {
                canvas.drawRoundRect(tempRect, radiusPx, radiusPx, keyStrokePaint);
            }
            keyTextPaint.setColor(theme.keyTextColor);
            float cy = tempRect.centerY() - (keyTextPaint.descent() + keyTextPaint.ascent()) / 2f;
            canvas.drawText(labels[i], tempRect.centerX(), cy, keyTextPaint);
        }
    }

    private void drawWeightedRow(Canvas canvas, String[] labels, float[] weights, float x, float y,
                                 float w, float h, float gap, float radiusPx,
                                 int accentIndex, int normalIndex, float specialRadiusPx,
                                 float textSize, boolean toolbarStyle) {
        float totalW = 0f;
        for (float wt : weights) totalW += wt;
        float usableW = w - gap * (labels.length - 1);
        float cursorX = x;
        keyTextPaint.setTextSize(textSize);
        keyStrokePaint.setColor(theme.keyBorderColor);

        for (int i = 0; i < labels.length; i++) {
            float kw = usableW * (weights[i] / totalW);
            tempRect.set(cursorX, y, cursorX + kw, y + h);

            boolean isAccent = (i == accentIndex);
            boolean isNormal = (i == normalIndex);
            int baseColor = isAccent ? theme.accentColor
                    : (isNormal ? theme.keyNormalColor
                    : (toolbarStyle && i < 3 ? theme.chipInactiveColor : theme.keySpecialColor));
            int textColor = isAccent ? theme.accentTextColor
                    : (isNormal ? theme.keyHintColor
                    : (toolbarStyle && i < 3 ? theme.keyHintColor : theme.keyTextColor));

            float r = isAccent ? radiusPx : specialRadiusPx;
            keyFillPaint.setColor(KeyboardTheme.applyOpacity(baseColor, keyOpacityPercent));
            canvas.drawRoundRect(tempRect, r, r, keyFillPaint);
            if (borderEnabled) {
                canvas.drawRoundRect(tempRect, r, r, keyStrokePaint);
            }

            keyTextPaint.setColor(textColor);
            float cy = tempRect.centerY() - (keyTextPaint.descent() + keyTextPaint.ascent()) / 2f;
            canvas.drawText(labels[i], tempRect.centerX(), cy, keyTextPaint);

            cursorX += kw + gap;
        }
    }

    /**
     * Extracts ONLY the region inside the crop frame from the source bitmap.
     */
    public Bitmap getCroppedBitmap() {
        if (sourceBitmap == null || sourceBitmap.isRecycled() || cropFrame.isEmpty()) {
            return null;
        }
        Rect src = computeSourceCropRect(
                sourceBitmap.getWidth(),
                sourceBitmap.getHeight(),
                cropFrame,
                currentScale,
                transX,
                transY
        );
        try {
            Bitmap cropped = Bitmap.createBitmap(
                    sourceBitmap, src.left, src.top, src.width(), src.height()
            );
            if (cropped.getWidth() > MAX_OUTPUT_WIDTH_PX) {
                int outH = Math.max(1, Math.round(cropped.getHeight() * (MAX_OUTPUT_WIDTH_PX / (float) cropped.getWidth())));
                Bitmap scaled = Bitmap.createScaledBitmap(cropped, MAX_OUTPUT_WIDTH_PX, outH, true);
                if (scaled != cropped) {
                    cropped.recycle();
                }
                return scaled;
            }
            return cropped;
        } catch (Exception e) {
            return null;
        }
    }

    private float dpF(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
