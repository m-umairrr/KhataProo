package com.umair.khatapro.util;

import android.os.Build;
import androidx.annotation.NonNull;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;

public class SecurityHelper {

    public interface AuthCallback {
        void onSuccess();
        void onFailed(String reason);
    }

    private static int getSupportedAuthenticators() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return BiometricManager.Authenticators.BIOMETRIC_STRONG
                | BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
        }
        return BiometricManager.Authenticators.BIOMETRIC_WEAK;
    }

    public static boolean isBiometricAvailable(FragmentActivity activity) {
        return getBiometricStatus(activity) == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static int getBiometricStatus(FragmentActivity activity) {
        try {
            BiometricManager bm = BiometricManager.from(activity);
            return bm.canAuthenticate(getSupportedAuthenticators());
        } catch (Exception e) {
            return BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED;
        }
    }

    public static String getUnavailableReason(FragmentActivity activity) {
        int status = getBiometricStatus(activity);
        if (status == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
            return "No fingerprint or screen lock enrolled. Add one in Android Settings → Security.";
        }
        if (status == BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE) {
            return "This device does not have biometric hardware.";
        }
        if (status == BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE) {
            return "Biometric sensor is temporarily unavailable. Try again.";
        }
        return "Biometric / device lock is not available on this device.";
    }

    public static void promptBiometric(FragmentActivity activity, String title, String subtitle, AuthCallback callback) {
        BiometricPrompt.PromptInfo.Builder builder = new BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(getSupportedAuthenticators());

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            builder.setNegativeButtonText("Cancel");
        }

        BiometricPrompt prompt = new BiometricPrompt(activity,
            ContextCompat.getMainExecutor(activity),
            new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                    if (callback != null) callback.onSuccess();
                }

                @Override
                public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                    if (callback != null) callback.onFailed(errString.toString());
                }

                @Override
                public void onAuthenticationFailed() {
                    // Single misread finger — keep the system prompt open so the user can retry
                }
            });
        prompt.authenticate(builder.build());
    }
}
