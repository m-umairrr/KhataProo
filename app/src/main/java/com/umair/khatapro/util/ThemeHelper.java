package com.umair.khatapro.util;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.R;
import com.umair.khatapro.data.local.SessionManager;

/**
 * Manages Light / Dark theme preference persistence and instant Telegram-style
 * snapshot cross-fade theme switching with zero blank flash or delay.
 */
public final class ThemeHelper {

    public static final String MODE_LIGHT = "light";
    public static final String MODE_DARK = "dark";

    private static Bitmap pendingSnapshot;

    private ThemeHelper() {}

    public static boolean isDarkMode(Context context) {
        return new SessionManager(context).isDarkMode();
    }

    public static int getDesiredNightMode(Context context) {
        return isDarkMode(context)
            ? AppCompatDelegate.MODE_NIGHT_YES
            : AppCompatDelegate.MODE_NIGHT_NO;
    }

    public static void applyTheme(Context context) {
        int desired = getDesiredNightMode(context);
        if (AppCompatDelegate.getDefaultNightMode() != desired) {
            AppCompatDelegate.setDefaultNightMode(desired);
        }
    }

    public static void setThemeMode(Context context, String mode) {
        boolean dark = MODE_DARK.equals(mode);
        String normalized = dark ? MODE_DARK : MODE_LIGHT;
        SessionManager session = new SessionManager(context);
        session.setThemeMode(normalized);

        int desired = dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO;
        Activity activity = findActivity(context);

        if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            captureSnapshot(activity);
        }

        boolean globalChanged = AppCompatDelegate.getDefaultNightMode() != desired;
        if (globalChanged) {
            AppCompatDelegate.setDefaultNightMode(desired);
        } else if (activity != null && !activity.isFinishing() && !activity.isDestroyed()) {
            activity.recreate();
        }
    }

    private static void captureSnapshot(Activity activity) {
        clearPendingSnapshot();
        try {
            View decor = activity.getWindow().getDecorView();
            int w = decor.getWidth();
            int h = decor.getHeight();
            if (w <= 0 || h <= 0) return;

            // Half-res capture is fast (~2ms), low memory, and looks razor-sharp during a 200ms fade
            int sw = Math.max(1, w / 2);
            int sh = Math.max(1, h / 2);
            Bitmap bmp = Bitmap.createBitmap(sw, sh, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            canvas.scale(sw / (float) w, sh / (float) h);
            decor.draw(canvas);
            pendingSnapshot = bmp;
        } catch (Throwable ignored) {
            clearPendingSnapshot();
        }
    }

    public static void playPendingCrossFade(Activity activity) {
        final Bitmap bmp = pendingSnapshot;
        if (bmp == null || bmp.isRecycled()) {
            pendingSnapshot = null;
            return;
        }
        pendingSnapshot = null;

        ViewGroup decor = (ViewGroup) activity.getWindow().getDecorView();
        ImageView overlay = new ImageView(activity);
        overlay.setImageBitmap(bmp);
        overlay.setScaleType(ImageView.ScaleType.FIT_XY);
        overlay.setClickable(false);
        overlay.setFocusable(false);
        decor.addView(overlay, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ));

        // Wait one frame so the new theme renders underneath before dissolving the old snapshot
        overlay.post(() -> overlay.animate()
            .alpha(0f)
            .setDuration(220)
            .setInterpolator(new FastOutSlowInInterpolator())
            .withEndAction(() -> {
                decor.removeView(overlay);
                overlay.setImageDrawable(null);
                if (!bmp.isRecycled()) {
                    bmp.recycle();
                }
            })
            .start());
    }

    public static void clearPendingSnapshot() {
        if (pendingSnapshot != null) {
            if (!pendingSnapshot.isRecycled()) {
                pendingSnapshot.recycle();
            }
            pendingSnapshot = null;
        }
    }

    public static void updateThemeButton(ImageButton button, Context context) {
        if (button == null) return;
        boolean dark = isDarkMode(context);
        button.setImageResource(dark ? R.drawable.ic_sun : R.drawable.ic_moon);
        button.setContentDescription(context.getString(dark ? R.string.theme_light : R.string.theme_dark));
    }

    public static void showThemeMenu(Context context, @Nullable View anchor) {
        if (anchor != null) {
            anchor.animate().scaleX(0.90f).scaleY(0.90f).setDuration(70)
                .withEndAction(() -> anchor.animate().scaleX(1f).scaleY(1f).setDuration(100).start())
                .start();
        }
        Activity activity = findActivity(context);
        Context dialogContext = activity != null ? activity : context;
        boolean dark = isDarkMode(dialogContext);
        String[] options = new String[]{
            dialogContext.getString(R.string.theme_light),
            dialogContext.getString(R.string.theme_dark)
        };
        int checkedItem = dark ? 1 : 0;

        new MaterialAlertDialogBuilder(dialogContext)
            .setTitle(dialogContext.getString(R.string.theme_option))
            .setSingleChoiceItems(options, checkedItem, (dialog, which) -> {
                dialog.dismiss();
                String selectedMode = (which == 1) ? MODE_DARK : MODE_LIGHT;
                if (selectedMode.equals(dark ? MODE_DARK : MODE_LIGHT)) {
                    return;
                }
                setThemeMode(dialogContext, selectedMode);
            })
            .setNegativeButton(dialogContext.getString(R.string.cancel), null)
            .show();
    }

    @Nullable
    private static Activity findActivity(@Nullable Context context) {
        while (context instanceof ContextWrapper) {
            if (context instanceof Activity) {
                return (Activity) context;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return null;
    }
}
