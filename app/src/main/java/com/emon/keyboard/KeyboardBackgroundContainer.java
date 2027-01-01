package com.emon.keyboard;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Container whose measured height is STRICTLY determined by its foreground content child
 * (toolbar + suggestion bar + keys + bottom padding).
 *
 * The background photo ImageView and darkness scrim overlay are measured and laid out
 * to EXACTLY match that content size — never inflating the keyboard height or covering
 * the app content above the keyboard.
 */
public class KeyboardBackgroundContainer extends FrameLayout {

    private final ImageView bgImageView;
    private final View scrimOverlay;
    private View contentView;
    private float topCornerRadiusPx = 0f;

    public KeyboardBackgroundContainer(Context context) {
        super(context);
        setClipChildren(true);
        setClipToPadding(true);
        setClipToOutline(true);
        setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                if (topCornerRadiusPx > 0f) {
                    outline.setRoundRect(0, 0, view.getWidth(),
                            view.getHeight() + Math.round(topCornerRadiusPx), topCornerRadiusPx);
                } else {
                    outline.setRect(0, 0, view.getWidth(), view.getHeight());
                }
            }
        });

        bgImageView = new ImageView(context);
        bgImageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bgImageView.setAdjustViewBounds(false);
        bgImageView.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        bgImageView.setVisibility(GONE);
        addView(bgImageView, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        scrimOverlay = new View(context);
        scrimOverlay.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        scrimOverlay.setVisibility(GONE);
        addView(scrimOverlay, new LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));
    }

    public void setContentView(View content) {
        if (this.contentView != null) {
            removeView(this.contentView);
        }
        this.contentView = content;
        if (content != null) {
            addView(content, new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            ));
        }
    }

    public void applyBackgroundPhoto(Bitmap bitmap, int darknessPercent) {
        if (bitmap != null && !bitmap.isRecycled()) {
            bgImageView.setImageBitmap(bitmap);
            bgImageView.setVisibility(VISIBLE);
            scrimOverlay.setBackgroundColor(
                    KeyboardBackgroundHelper.createDarknessOverlayColor(darknessPercent)
            );
            scrimOverlay.setVisibility(VISIBLE);
        } else {
            clearBackgroundPhoto();
        }
        requestLayout();
    }

    public void clearBackgroundPhoto() {
        bgImageView.setImageDrawable(null);
        bgImageView.setVisibility(GONE);
        scrimOverlay.setVisibility(GONE);
        requestLayout();
    }

    public void setTopCornerRadiusPx(float radiusPx) {
        this.topCornerRadiusPx = Math.max(0f, radiusPx);
        invalidateOutline();
    }

    public ImageView getBgImageView() {
        return bgImageView;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);

        int measuredWidth = (widthMode == MeasureSpec.EXACTLY) ? widthSize : 0;
        int measuredHeight = 0;

        if (contentView != null && contentView.getVisibility() != GONE) {
            int childHeightSpec;
            if (heightMode == MeasureSpec.UNSPECIFIED) {
                childHeightSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED);
            } else {
                childHeightSpec = MeasureSpec.makeMeasureSpec(heightSize, MeasureSpec.AT_MOST);
            }
            contentView.measure(widthMeasureSpec, childHeightSpec);
            measuredWidth = resolveSize(contentView.getMeasuredWidth(), widthMeasureSpec);
            measuredHeight = contentView.getMeasuredHeight();
            if (heightMode == MeasureSpec.AT_MOST && measuredHeight > heightSize) {
                measuredHeight = heightSize;
            } else if (heightMode == MeasureSpec.EXACTLY) {
                measuredHeight = heightSize;
            }
        } else if (heightMode == MeasureSpec.EXACTLY) {
            measuredHeight = heightSize;
        }

        int exactWSpec = MeasureSpec.makeMeasureSpec(measuredWidth, MeasureSpec.EXACTLY);
        int exactHSpec = MeasureSpec.makeMeasureSpec(measuredHeight, MeasureSpec.EXACTLY);
        if (bgImageView.getVisibility() != GONE) {
            bgImageView.measure(exactWSpec, exactHSpec);
        }
        if (scrimOverlay.getVisibility() != GONE) {
            scrimOverlay.measure(exactWSpec, exactHSpec);
        }

        setMeasuredDimension(measuredWidth, measuredHeight);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int width = right - left;
        int height = bottom - top;
        if (bgImageView.getVisibility() != GONE) {
            bgImageView.layout(0, 0, width, height);
        }
        if (scrimOverlay.getVisibility() != GONE) {
            scrimOverlay.layout(0, 0, width, height);
        }
        if (contentView != null && contentView.getVisibility() != GONE) {
            contentView.layout(0, 0, width, height);
        }
    }
}
