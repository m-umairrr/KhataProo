package com.umair.khatapro.util;

import android.content.Context;
import com.umair.khatapro.R;

/**
 * Checks whether the bundled google-services.json contains real Firebase
 * credentials or the initial build placeholder dummy key.
 */
public final class FirebaseConfigHelper {

    private FirebaseConfigHelper() {}

    public static boolean isFirebaseConfigured(Context context) {
        try {
            int resId = context.getResources().getIdentifier(
                "google_api_key", "string", context.getPackageName()
            );
            if (resId == 0) return false;
            String apiKey = context.getString(resId).trim();
            if (apiKey.isEmpty()) return false;
            String lower = apiKey.toLowerCase();
            return !lower.contains("dummy")
                && !lower.contains("replacewith")
                && !lower.contains("placeholder")
                && !lower.contains("your_");
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isGoogleSignInConfigured(Context context) {
        try {
            String webClientId = context.getString(R.string.default_web_client_id).trim();
            if (webClientId.isEmpty()) return false;
            String lower = webClientId.toLowerCase();
            return !lower.contains("paste_your")
                && !lower.contains("placeholder")
                && !lower.contains("your_");
        } catch (Exception e) {
            return false;
        }
    }
}
