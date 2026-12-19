package com.emon.keyboard;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Manual crop screen for custom keyboard background photos.
 * Shows the photo locked inside a keyboard-aspect-ratio crop frame with sample keys
 * overlaid so the user can drag & pinch-zoom to see the exact final look before applying.
 */
public class PhotoCropActivity extends Activity {

    public static final String EXTRA_SOURCE_MODE = "source_mode";
    public static final String MODE_PENDING = "pending";
    public static final String MODE_ORIGINAL = "original";

    private int colorBg;
    private int colorCardBorder;
    private int colorTeal;
    private int colorTextPrimary;
    private int colorTextSecondary;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private PhotoCropView cropView;
    private Bitmap loadedBitmap;
    private Button btnApply;
    private Button btnCancel;
    private boolean isPendingMode = false;
    private boolean savedSuccessfully = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(false);
        insetsController.setAppearanceLightNavigationBars(false);

        colorBg = ContextCompat.getColor(this, R.color.bg_midnight);
        colorCardBorder = ContextCompat.getColor(this, R.color.surface_card_border);
        colorTeal = ContextCompat.getColor(this, R.color.accent_teal);
        colorTextPrimary = ContextCompat.getColor(this, R.color.text_primary);
        colorTextSecondary = ContextCompat.getColor(this, R.color.text_secondary);

        String mode = getIntent().getStringExtra(EXTRA_SOURCE_MODE);
        isPendingMode = MODE_PENDING.equals(mode);

        setContentView(buildContentView());
        loadSourcePhoto();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (isPendingMode && !savedSuccessfully) {
            KeyboardBackgroundHelper.clearPendingPhoto(this);
        }
        if (loadedBitmap != null && !loadedBitmap.isRecycled()) {
            loadedBitmap.recycle();
            loadedBitmap = null;
        }
        super.onDestroy();
    }

    private View buildContentView() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#FF060A12"));

        // Header bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(Color.parseColor("#FF0B111A"));
        header.setPadding(dp(16), dp(12), dp(16), dp(10));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText(R.string.crop_screen_title);
        title.setTextColor(colorTextPrimary);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btnReset = new TextView(this);
        btnReset.setText(R.string.btn_crop_reset);
        btnReset.setTextColor(colorTeal);
        btnReset.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        btnReset.setTypeface(Typeface.DEFAULT_BOLD);
        btnReset.setGravity(Gravity.CENTER);
        btnReset.setMinHeight(dp(40));
        btnReset.setPadding(dp(10), dp(4), dp(10), dp(4));
        btnReset.setTag("crop_reset_button");
        btnReset.setOnClickListener(v -> {
            if (cropView != null) {
                cropView.resetCrop();
            }
        });
        titleRow.addView(btnReset);
        header.addView(titleRow);

        TextView hint = new TextView(this);
        hint.setText(R.string.crop_hint);
        hint.setTextColor(colorTextSecondary);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        hint.setPadding(0, dp(2), 0, 0);
        header.addView(hint);

        root.addView(header, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        View topDiv = new View(this);
        topDiv.setBackgroundColor(colorCardBorder);
        root.addView(topDiv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ));

        // Interactive crop area with sample keyboard preview inside the frame
        cropView = new PhotoCropView(this);
        cropView.setPreviewStyle(
                KeyboardPrefs.getActiveTheme(this),
                KeyboardPrefs.getBgDarkness(this),
                KeyboardPrefs.getKeyTransparencyPercent(this),
                KeyboardPrefs.getKeyCornerRadiusDp(this),
                KeyboardPrefs.isKeyBorderEnabled(this)
        );
        root.addView(cropView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ));

        View botDiv = new View(this);
        botDiv.setBackgroundColor(colorCardBorder);
        root.addView(botDiv, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)
        ));

        // Bottom button bar: [বাতিল] [ক্রপ করে সেট করো]
        LinearLayout bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.HORIZONTAL);
        bottomBar.setGravity(Gravity.CENTER_VERTICAL);
        bottomBar.setBackgroundColor(Color.parseColor("#FF0B111A"));
        bottomBar.setPadding(dp(16), dp(12), dp(16), dp(16));

        btnCancel = createSecondaryButton(getString(R.string.btn_crop_cancel));
        btnCancel.setTag("crop_cancel_button");
        btnCancel.setOnClickListener(v -> cancelAndFinish());
        LinearLayout.LayoutParams cancelLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        cancelLp.setMargins(0, 0, dp(6), 0);
        bottomBar.addView(btnCancel, cancelLp);

        btnApply = createPrimaryButton(getString(R.string.btn_crop_apply));
        btnApply.setTag("crop_apply_button");
        btnApply.setEnabled(false);
        btnApply.setOnClickListener(v -> cropAndApply());
        LinearLayout.LayoutParams applyLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.4f);
        applyLp.setMargins(dp(6), 0, 0, 0);
        bottomBar.addView(btnApply, applyLp);

        root.addView(bottomBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            header.setPadding(
                    dp(16) + bars.left,
                    dp(12) + bars.top,
                    dp(16) + bars.right,
                    dp(10)
            );
            bottomBar.setPadding(
                    dp(16) + bars.left,
                    dp(12),
                    dp(16) + bars.right,
                    dp(16) + bars.bottom
            );
            return windowInsets;
        });

        return root;
    }

    private void loadSourcePhoto() {
        File sourceFile = isPendingMode
                ? KeyboardBackgroundHelper.getPendingPhotoFile(this)
                : KeyboardBackgroundHelper.getRecropSourceFile(this);

        if (sourceFile == null || !sourceFile.exists() || sourceFile.length() == 0) {
            Toast.makeText(this, R.string.crop_error, Toast.LENGTH_LONG).show();
            cancelAndFinish();
            return;
        }

        DisplayMetrics dm = getResources().getDisplayMetrics();
        float aspect = PhotoCropView.computeKeyboardAspectRatio(
                dm.widthPixels,
                dm.density,
                KeyboardPrefs.getHeightPercent(this),
                KeyboardPrefs.getBottomPaddingDp(this)
        );

        executor.execute(() -> {
            Bitmap bmp = KeyboardBackgroundHelper.loadBitmapForCrop(sourceFile);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (bmp != null && !bmp.isRecycled()) {
                        bmp.recycle();
                    }
                    return;
                }
                if (bmp == null) {
                    Toast.makeText(this, R.string.crop_error, Toast.LENGTH_LONG).show();
                    cancelAndFinish();
                    return;
                }
                loadedBitmap = bmp;
                cropView.setImageBitmap(bmp, aspect);
                btnApply.setEnabled(true);
            });
        });
    }

    private void cropAndApply() {
        if (cropView == null || loadedBitmap == null) {
            return;
        }
        btnApply.setEnabled(false);
        btnCancel.setEnabled(false);
        btnApply.setText(R.string.crop_saving);

        Bitmap cropped = cropView.getCroppedBitmap();
        if (cropped == null) {
            btnApply.setEnabled(true);
            btnCancel.setEnabled(true);
            btnApply.setText(R.string.btn_crop_apply);
            Toast.makeText(this, R.string.crop_error, Toast.LENGTH_LONG).show();
            return;
        }

        executor.execute(() -> {
            boolean ok = KeyboardBackgroundHelper.saveCroppedBitmap(
                    getApplicationContext(), cropped, isPendingMode
            );
            if (!cropped.isRecycled()) {
                cropped.recycle();
            }
            if (ok && KeyboardPrefs.getKeyTransparencyPercent(getApplicationContext()) == 0) {
                KeyboardPrefs.setKeyTransparencyPercent(getApplicationContext(), 28);
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (ok) {
                    savedSuccessfully = true;
                    setResult(RESULT_OK);
                    finish();
                } else {
                    btnApply.setEnabled(true);
                    btnCancel.setEnabled(true);
                    btnApply.setText(R.string.btn_crop_apply);
                    Toast.makeText(this, R.string.crop_error, Toast.LENGTH_LONG).show();
                }
            });
        });
    }

    private void cancelAndFinish() {
        if (isPendingMode) {
            KeyboardBackgroundHelper.clearPendingPhoto(this);
        }
        setResult(RESULT_CANCELED);
        finish();
    }

    private Button createPrimaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(Color.parseColor("#FF0B111A"));
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setBackground(createButtonRippleDrawable(colorTeal, Color.TRANSPARENT, dp(12)));
        return button;
    }

    private Button createSecondaryButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextColor(colorTeal);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        button.setTypeface(Typeface.DEFAULT_BOLD);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setBackground(createButtonRippleDrawable(Color.parseColor("#1A2DD4BF"), colorTeal, dp(12)));
        return button;
    }

    private Drawable createButtonRippleDrawable(int fillColor, int strokeColor, int radiusPx) {
        GradientDrawable content = new GradientDrawable();
        content.setShape(GradientDrawable.RECTANGLE);
        content.setCornerRadius(radiusPx);
        content.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT) {
            content.setStroke(dp(1), strokeColor);
        }
        return new RippleDrawable(
                ColorStateList.valueOf(Color.parseColor("#33FFFFFF")),
                content,
                null
        );
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
