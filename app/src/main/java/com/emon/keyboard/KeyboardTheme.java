package com.emon.keyboard;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Built-in themes and reusable key-drawable builders for EMON KEYBOARD.
 */
public final class KeyboardTheme {

    public static final String ID_DARK_TEAL = "dark_teal";
    public static final String ID_AMOLED_BLACK = "amoled_black";
    public static final String ID_LIGHT_WHITE = "light_white";
    public static final String ID_PURPLE_NIGHT = "purple_night";
    public static final String ID_BLUE_OCEAN = "blue_ocean";
    public static final String ID_PINK_ROSE = "pink_rose";
    public static final String ID_GREEN_FOREST = "green_forest";
    public static final String ID_ORANGE_SUNSET = "orange_sunset";

    public final String id;
    public final String displayName;
    public final int bgColor;
    public final int stripBgColor;
    public final int suggestionBgColor;
    public final int dividerColor;
    public final int keyNormalColor;
    public final int keyNormalPressedColor;
    public final int keySpecialColor;
    public final int keySpecialPressedColor;
    public final int keyTextColor;
    public final int keyHintColor;
    public final int accentColor;
    public final int accentPressedColor;
    public final int accentTextColor;
    public final int chipInactiveColor;
    public final int keyBorderColor;
    public final int popupBgColor;
    public final int popupTextColor;
    public final boolean isLight;

    private KeyboardTheme(
            String id,
            String displayName,
            int bgColor,
            int stripBgColor,
            int suggestionBgColor,
            int dividerColor,
            int keyNormalColor,
            int keyNormalPressedColor,
            int keySpecialColor,
            int keySpecialPressedColor,
            int keyTextColor,
            int keyHintColor,
            int accentColor,
            int accentPressedColor,
            int accentTextColor,
            int chipInactiveColor,
            int keyBorderColor,
            int popupBgColor,
            int popupTextColor,
            boolean isLight
    ) {
        this.id = id;
        this.displayName = displayName;
        this.bgColor = bgColor;
        this.stripBgColor = stripBgColor;
        this.suggestionBgColor = suggestionBgColor;
        this.dividerColor = dividerColor;
        this.keyNormalColor = keyNormalColor;
        this.keyNormalPressedColor = keyNormalPressedColor;
        this.keySpecialColor = keySpecialColor;
        this.keySpecialPressedColor = keySpecialPressedColor;
        this.keyTextColor = keyTextColor;
        this.keyHintColor = keyHintColor;
        this.accentColor = accentColor;
        this.accentPressedColor = accentPressedColor;
        this.accentTextColor = accentTextColor;
        this.chipInactiveColor = chipInactiveColor;
        this.keyBorderColor = keyBorderColor;
        this.popupBgColor = popupBgColor;
        this.popupTextColor = popupTextColor;
        this.isLight = isLight;
    }

    public static final KeyboardTheme DARK_TEAL = new KeyboardTheme(
            ID_DARK_TEAL, "Default Dark Teal",
            Color.parseColor("#FF10141B"),
            Color.parseColor("#FF10141B"),
            Color.parseColor("#FF10141B"),
            Color.parseColor("#FF232C3B"),
            Color.parseColor("#FF222936"),
            Color.parseColor("#FF2F3A4D"),
            Color.parseColor("#FF1A212D"),
            Color.parseColor("#FF273142"),
            Color.parseColor("#FFFFFFFF"),
            Color.parseColor("#FF94A3B8"),
            Color.parseColor("#FF14B8A6"),
            Color.parseColor("#FF2DD4BF"),
            Color.parseColor("#FFFFFFFF"),
            Color.parseColor("#FF1A212D"),
            Color.parseColor("#18FFFFFF"),
            Color.parseColor("#FF222936"),
            Color.parseColor("#FFFFFFFF"),
            false
    );

    public static final KeyboardTheme AMOLED_BLACK = new KeyboardTheme(
            ID_AMOLED_BLACK, "Pure Black (AMOLED)",
            Color.parseColor("#FF000000"),
            Color.parseColor("#FF060606"),
            Color.parseColor("#FF050505"),
            Color.parseColor("#FF1A1A1A"),
            Color.parseColor("#FF141414"),
            Color.parseColor("#FF262626"),
            Color.parseColor("#FF0C0C0C"),
            Color.parseColor("#FF1E1E1E"),
            Color.parseColor("#FFF8FAFC"),
            Color.parseColor("#FF8E8E93"),
            Color.parseColor("#FF2DD4BF"),
            Color.parseColor("#FF0D9488"),
            Color.parseColor("#FF000000"),
            Color.parseColor("#FF171717"),
            Color.parseColor("#28FFFFFF"),
            Color.parseColor("#FF222222"),
            Color.parseColor("#FFFFFFFF"),
            false
    );

    public static final KeyboardTheme LIGHT_WHITE = new KeyboardTheme(
            ID_LIGHT_WHITE, "Light White",
            Color.parseColor("#FFE7ECF2"),
            Color.parseColor("#FFDEE5EE"),
            Color.parseColor("#FFEDF1F7"),
            Color.parseColor("#FFCBD5E1"),
            Color.parseColor("#FFFFFFFF"),
            Color.parseColor("#FFE2E8F0"),
            Color.parseColor("#FFD2DBE6"),
            Color.parseColor("#FFBCC8D6"),
            Color.parseColor("#FF0F172A"),
            Color.parseColor("#FF64748B"),
            Color.parseColor("#FF0F766E"),
            Color.parseColor("#FF115E59"),
            Color.parseColor("#FFFFFFFF"),
            Color.parseColor("#FFCBD5E1"),
            Color.parseColor("#300F172A"),
            Color.parseColor("#FFFFFFFF"),
            Color.parseColor("#FF0F172A"),
            true
    );

    public static final KeyboardTheme PURPLE_NIGHT = new KeyboardTheme(
            ID_PURPLE_NIGHT, "Purple Night",
            Color.parseColor("#FF140F24"),
            Color.parseColor("#FF1C1532"),
            Color.parseColor("#FF17112B"),
            Color.parseColor("#FF2E2252"),
            Color.parseColor("#FF2A2049"),
            Color.parseColor("#FF3E306B"),
            Color.parseColor("#FF1E1636"),
            Color.parseColor("#FF2F2354"),
            Color.parseColor("#FFF5F3FF"),
            Color.parseColor("#FFC4B5FD"),
            Color.parseColor("#FFA855F7"),
            Color.parseColor("#FF7E22CE"),
            Color.parseColor("#FF130B24"),
            Color.parseColor("#FF251B42"),
            Color.parseColor("#30C4B5FD"),
            Color.parseColor("#FF3B2C66"),
            Color.parseColor("#FFF5F3FF"),
            false
    );

    public static final KeyboardTheme BLUE_OCEAN = new KeyboardTheme(
            ID_BLUE_OCEAN, "Blue Ocean",
            Color.parseColor("#FF0B192C"),
            Color.parseColor("#FF0F223B"),
            Color.parseColor("#FF0D1D33"),
            Color.parseColor("#FF1E3A5F"),
            Color.parseColor("#FF183454"),
            Color.parseColor("#FF254D7A"),
            Color.parseColor("#FF112640"),
            Color.parseColor("#FF1C3B61"),
            Color.parseColor("#FFF0F9FF"),
            Color.parseColor("#FF93C5FD"),
            Color.parseColor("#FF38BDF8"),
            Color.parseColor("#FF0284C7"),
            Color.parseColor("#FF082032"),
            Color.parseColor("#FF152D4A"),
            Color.parseColor("#307DD3FC"),
            Color.parseColor("#FF1E4068"),
            Color.parseColor("#FFF0F9FF"),
            false
    );

    public static final KeyboardTheme PINK_ROSE = new KeyboardTheme(
            ID_PINK_ROSE, "Pink Rose",
            Color.parseColor("#FF1F101A"),
            Color.parseColor("#FF291622"),
            Color.parseColor("#FF24121E"),
            Color.parseColor("#FF47253B"),
            Color.parseColor("#FF3A1E30"),
            Color.parseColor("#FF522C45"),
            Color.parseColor("#FF2B1523"),
            Color.parseColor("#FF422136"),
            Color.parseColor("#FFFFF1F2"),
            Color.parseColor("#FFF9A8D4"),
            Color.parseColor("#FFF472B6"),
            Color.parseColor("#FFDB2777"),
            Color.parseColor("#FF2A0919"),
            Color.parseColor("#FF351B2C"),
            Color.parseColor("#30F9A8D4"),
            Color.parseColor("#FF522B45"),
            Color.parseColor("#FFFFF1F2"),
            false
    );

    public static final KeyboardTheme GREEN_FOREST = new KeyboardTheme(
            ID_GREEN_FOREST, "Green Forest",
            Color.parseColor("#FF0B1C16"),
            Color.parseColor("#FF10261E"),
            Color.parseColor("#FF0D211A"),
            Color.parseColor("#FF1F4236"),
            Color.parseColor("#FF19382D"),
            Color.parseColor("#FF265344"),
            Color.parseColor("#FF122921"),
            Color.parseColor("#FF1D4034"),
            Color.parseColor("#FFECFDF5"),
            Color.parseColor("#FF86EFAC"),
            Color.parseColor("#FF34D399"),
            Color.parseColor("#FF059669"),
            Color.parseColor("#FF052016"),
            Color.parseColor("#FF163228"),
            Color.parseColor("#3086EFAC"),
            Color.parseColor("#FF244F40"),
            Color.parseColor("#FFECFDF5"),
            false
    );

    public static final KeyboardTheme ORANGE_SUNSET = new KeyboardTheme(
            ID_ORANGE_SUNSET, "Orange Sunset",
            Color.parseColor("#FF1F130B"),
            Color.parseColor("#FF2A1A0F"),
            Color.parseColor("#FF24160D"),
            Color.parseColor("#FF4A2E1B"),
            Color.parseColor("#FF3D2616"),
            Color.parseColor("#FF573620"),
            Color.parseColor("#FF2D1B0F"),
            Color.parseColor("#FF452A18"),
            Color.parseColor("#FFFFF7ED"),
            Color.parseColor("#FFFDBA74"),
            Color.parseColor("#FFFB923C"),
            Color.parseColor("#FFEA580C"),
            Color.parseColor("#FF2B1204"),
            Color.parseColor("#FF362113"),
            Color.parseColor("#30FDBA74"),
            Color.parseColor("#FF573620"),
            Color.parseColor("#FFFFF7ED"),
            false
    );

    private static final List<KeyboardTheme> ALL_THEMES = Collections.unmodifiableList(Arrays.asList(
            DARK_TEAL,
            AMOLED_BLACK,
            LIGHT_WHITE,
            PURPLE_NIGHT,
            BLUE_OCEAN,
            PINK_ROSE,
            GREEN_FOREST,
            ORANGE_SUNSET
    ));

    public static List<KeyboardTheme> allThemes() {
        return ALL_THEMES;
    }

    public static KeyboardTheme getById(String id) {
        if (id == null || id.isEmpty()) {
            return DARK_TEAL;
        }
        for (KeyboardTheme theme : ALL_THEMES) {
            if (theme.id.equals(id)) {
                return theme;
            }
        }
        return DARK_TEAL;
    }

    /**
     * Applies an opacity percentage (0..100) to the RGB color, keeping transparent colors transparent.
     */
    public static int applyOpacity(int color, int opacityPercent) {
        if (color == Color.TRANSPARENT) {
            return Color.TRANSPARENT;
        }
        int clamped = Math.max(0, Math.min(100, opacityPercent));
        int baseAlpha = Color.alpha(color);
        int newAlpha = Math.round(baseAlpha * (clamped / 100f));
        return Color.argb(newAlpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    /**
     * Returns ripple highlight color matching the theme accent.
     */
    public static int rippleColor(KeyboardTheme theme) {
        return applyOpacity(theme.accentColor, 24);
    }

    /**
     * Creates a styled key drawable respecting theme, corner radius, border toggle, and opacity.
     */
    public static Drawable createKeyDrawable(
            KeyboardTheme theme,
            int normalColor,
            int pressedColor,
            int cornerRadiusPx,
            boolean borderEnabled,
            int strokeWidthPx,
            int opacityPercent
    ) {
        int resolvedNormal = applyOpacity(normalColor, opacityPercent);
        int resolvedPressed = applyOpacity(pressedColor, Math.min(100, opacityPercent + 15));

        GradientDrawable normal = new GradientDrawable();
        normal.setShape(GradientDrawable.RECTANGLE);
        normal.setCornerRadius(cornerRadiusPx);
        normal.setColor(resolvedNormal);
        if (borderEnabled && normalColor != Color.TRANSPARENT) {
            normal.setStroke(Math.max(1, strokeWidthPx), theme.keyBorderColor);
        }

        GradientDrawable pressed = new GradientDrawable();
        pressed.setShape(GradientDrawable.RECTANGLE);
        pressed.setCornerRadius(cornerRadiusPx);
        pressed.setColor(resolvedPressed);
        if (borderEnabled && normalColor != Color.TRANSPARENT) {
            pressed.setStroke(Math.max(1, strokeWidthPx), theme.accentColor);
        }

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{}, normal);

        return new RippleDrawable(ColorStateList.valueOf(rippleColor(theme)), states, pressed);
    }

    public static Drawable createRoundedDrawable(int fillColor, int strokeColor, int strokeWidthPx, int radiusPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radiusPx);
        drawable.setColor(fillColor);
        if (strokeColor != Color.TRANSPARENT && strokeWidthPx > 0) {
            drawable.setStroke(strokeWidthPx, strokeColor);
        }
        return drawable;
    }

    public static Drawable createEnterGradientDrawable(KeyboardTheme theme, int cornerRadiusPx, int opacityPercent) {
        int start = applyOpacity(theme.accentColor, opacityPercent);
        int end = applyOpacity(theme.accentPressedColor, opacityPercent);
        GradientDrawable normal = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{start, end}
        );
        normal.setShape(GradientDrawable.RECTANGLE);
        normal.setCornerRadius(cornerRadiusPx);

        GradientDrawable pressed = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{end, start}
        );
        pressed.setShape(GradientDrawable.RECTANGLE);
        pressed.setCornerRadius(cornerRadiusPx);
        pressed.setStroke(2, Color.parseColor("#66FFFFFF"));

        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[]{}, normal);

        return new RippleDrawable(ColorStateList.valueOf(Color.parseColor("#33FFFFFF")), states, pressed);
    }

    public static Drawable createKeyboardShellDrawable(KeyboardTheme theme, int topRadiusPx, int borderWidthPx) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadii(new float[]{
                topRadiusPx, topRadiusPx,
                topRadiusPx, topRadiusPx,
                0f, 0f,
                0f, 0f
        });
        drawable.setColor(theme.bgColor);
        if (borderWidthPx > 0) {
            drawable.setStroke(borderWidthPx, applyOpacity(theme.accentColor, 48));
        }
        return drawable;
    }
}
