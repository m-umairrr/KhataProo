package com.umair.khatapro.util;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.graphics.Color;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.databinding.DialogSuccessPopupBinding;

/**
 * Reusable custom animated success popup dialog (uses ViewBinding).
 * Only used after confirmed database saves/updates/deletes in targeted Khata/Inventory screens.
 */
public final class PopupHelper {

    private PopupHelper() {}

    public static void showSuccessPopup(Context context, String title, String message) {
        showSuccessPopup(context, title, message, null);
    }

    public static void showSuccessPopup(
        Context context,
        String title,
        String message,
        @Nullable Runnable onOkDismiss
    ) {
        if (context == null) return;
        Activity activity = findActivity(context);
        if (activity != null && (activity.isFinishing() || activity.isDestroyed())) {
            return;
        }
        Context dialogContext = activity != null ? activity : context;

        DialogSuccessPopupBinding binding =
            DialogSuccessPopupBinding.inflate(LayoutInflater.from(dialogContext));
        binding.tvPopupTitle.setText(title);
        binding.tvPopupMessage.setText(message);

        AlertDialog dialog = new MaterialAlertDialogBuilder(dialogContext)
            .setView(binding.getRoot())
            .setCancelable(false)
            .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        binding.btnPopupOk.setOnClickListener(v -> {
            dialog.dismiss();
            if (onOkDismiss != null) {
                onOkDismiss.run();
            }
        });

        dialog.setOnShowListener(d -> {
            View iconHalo = binding.successIconContainer;
            iconHalo.setScaleX(0.5f);
            iconHalo.setScaleY(0.5f);
            iconHalo.setAlpha(0f);
            iconHalo.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(320)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .start();

            Drawable drawable = binding.ivSuccessTick.getDrawable();
            if (drawable instanceof Animatable) {
                ((Animatable) drawable).start();
            }
        });

        dialog.show();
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
