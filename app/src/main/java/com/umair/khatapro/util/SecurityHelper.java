package com.umair.khatapro.util;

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

    public static boolean isBiometricAvailable(FragmentActivity activity) {
        BiometricManager bm = BiometricManager.from(activity);
        int res = bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK
            | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
        return res == BiometricManager.BIOMETRIC_SUCCESS;
    }

    public static void promptBiometric(FragmentActivity activity, String title, String subtitle, AuthCallback callback) {
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK
                | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build();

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
                    if (callback != null) callback.onFailed("Authentication failed");
                }
            });
        prompt.authenticate(promptInfo);
    }
}
