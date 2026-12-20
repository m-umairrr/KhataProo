package com.umair.khatapro.util;

import android.view.View;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Reusable WindowInsets helper for clean edge-to-edge layout on Android 7–15.
 * Always adds insets on top of the view's initial XML padding so repeated
 * inset dispatches never double-pad.
 */
public final class InsetsHelper {

    private InsetsHelper() {}

    public static void applyStatusBarPadding(View view) {
        applySystemBarPadding(view, true, false);
    }

    public static void applyNavBarPadding(View view) {
        applySystemBarPadding(view, false, true);
    }

    public static void applySystemBarPadding(View view, boolean applyTop, boolean applyBottom) {
        if (view == null) return;
        final int initLeft = view.getPaddingLeft();
        final int initTop = view.getPaddingTop();
        final int initRight = view.getPaddingRight();
        final int initBottom = view.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(view, (v, insets) -> {
            Insets bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout()
            );
            v.setPadding(
                initLeft + bars.left,
                initTop + (applyTop ? bars.top : 0),
                initRight + bars.right,
                initBottom + (applyBottom ? bars.bottom : 0)
            );
            return insets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
