package com.umair.khatapro.data.local;

import android.content.Context;
import android.content.SharedPreferences;

public class SessionManager {
    private static final String PREF_NAME = "khatapro_session_prefs";

    private static final String KEY_SETUP_DONE = "setup_done";
    private static final String KEY_DEMO_MODE = "demo_mode";
    private static final String KEY_ROLE = "user_role";
    private static final String KEY_USER_EMAIL = "user_email";
    private static final String KEY_USER_UID = "user_uid";
    private static final String KEY_SHOP_NAME = "shop_name";
    private static final String KEY_SHOP_OWNER = "shop_owner";
    private static final String KEY_SHOP_PHONE = "shop_phone";
    private static final String KEY_SHOP_ADDRESS = "shop_address";
    private static final String KEY_CURRENCY = "currency";
    private static final String KEY_OPENING_CASH = "opening_cash";
    private static final String KEY_LANGUAGE = "language"; // en, roman, ur
    private static final String KEY_THEME_MODE = "theme_mode"; // light, dark
    private static final String KEY_SHOP_LOGO_URL = "shop_logo_url";
    private static final String KEY_BIOMETRIC_ENABLED = "biometric_enabled";
    private static final String KEY_PIN_CODE = "pin_code";
    private static final String KEY_AUTO_SYNC = "auto_sync";
    private static final String KEY_LAST_SYNC_AT = "last_sync_at";
    private static final String KEY_LAST_BACKUP_URL = "last_backup_url";
    private static final String KEY_SEEDED = "db_seeded";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSetupDone() {
        return prefs.getBoolean(KEY_SETUP_DONE, false);
    }

    public void setSetupDone(boolean done) {
        prefs.edit().putBoolean(KEY_SETUP_DONE, done).apply();
    }

    public boolean isDemoMode() {
        return prefs.getBoolean(KEY_DEMO_MODE, false);
    }

    public void setDemoMode(boolean demo) {
        prefs.edit().putBoolean(KEY_DEMO_MODE, demo).apply();
    }

    public String getRole() {
        return prefs.getString(KEY_ROLE, "owner");
    }

    public void setRole(String role) {
        prefs.edit().putString(KEY_ROLE, role).apply();
    }

    public boolean isOwner() {
        return true; // Unified account role with full access
    }

    public String getUserEmail() {
        return prefs.getString(KEY_USER_EMAIL, "owner@khatapro.pk");
    }

    public void setUserEmail(String email) {
        prefs.edit().putString(KEY_USER_EMAIL, email).apply();
    }

    public String getUserUid() {
        return prefs.getString(KEY_USER_UID, "local_demo_owner");
    }

    public void setUserUid(String uid) {
        prefs.edit().putString(KEY_USER_UID, uid).apply();
    }

    public String getShopName() {
        return prefs.getString(KEY_SHOP_NAME, "Madina Kiryana Store");
    }

    public void setShopName(String name) {
        prefs.edit().putString(KEY_SHOP_NAME, name).apply();
    }

    public String getShopOwner() {
        return prefs.getString(KEY_SHOP_OWNER, "Umair Saqib");
    }

    public void setShopOwner(String owner) {
        prefs.edit().putString(KEY_SHOP_OWNER, owner).apply();
    }

    public String getShopPhone() {
        return prefs.getString(KEY_SHOP_PHONE, "0300-1234567");
    }

    public void setShopPhone(String phone) {
        prefs.edit().putString(KEY_SHOP_PHONE, phone).apply();
    }

    public String getShopAddress() {
        return prefs.getString(KEY_SHOP_ADDRESS, "Main Bazar, Islamabad");
    }

    public void setShopAddress(String address) {
        prefs.edit().putString(KEY_SHOP_ADDRESS, address).apply();
    }

    public String getCurrency() {
        return prefs.getString(KEY_CURRENCY, "Rs.");
    }

    public void setCurrency(String currency) {
        prefs.edit().putString(KEY_CURRENCY, currency).apply();
    }

    public double getOpeningCash() {
        try {
            return Double.parseDouble(prefs.getString(KEY_OPENING_CASH, "25000"));
        } catch (NumberFormatException e) {
            return 25000.0;
        }
    }

    public void setOpeningCash(double cash) {
        prefs.edit().putString(KEY_OPENING_CASH, String.valueOf(cash)).apply();
    }

    public String getLanguage() {
        return prefs.getString(KEY_LANGUAGE, "en");
    }

    public void setLanguage(String lang) {
        prefs.edit().putString(KEY_LANGUAGE, lang).apply();
    }

    public String getThemeMode() {
        return prefs.getString(KEY_THEME_MODE, "light");
    }

    public void setThemeMode(String mode) {
        prefs.edit().putString(KEY_THEME_MODE, "dark".equals(mode) ? "dark" : "light").commit();
    }

    public boolean isDarkMode() {
        return "dark".equals(getThemeMode());
    }

    public String getShopLogoUrl() {
        return prefs.getString(KEY_SHOP_LOGO_URL, "");
    }

    public void setShopLogoUrl(String url) {
        prefs.edit().putString(KEY_SHOP_LOGO_URL, url).apply();
    }

    public boolean isBiometricEnabled() {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false);
    }

    public void setBiometricEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply();
    }

    public String getPinCode() {
        return prefs.getString(KEY_PIN_CODE, "");
    }

    public void setPinCode(String pin) {
        prefs.edit().putString(KEY_PIN_CODE, pin).apply();
    }

    public boolean isAutoSyncEnabled() {
        return prefs.getBoolean(KEY_AUTO_SYNC, true);
    }

    public void setAutoSyncEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply();
    }

    public long getLastSyncAt() {
        return prefs.getLong(KEY_LAST_SYNC_AT, 0L);
    }

    public void setLastSyncAt(long ts) {
        prefs.edit().putLong(KEY_LAST_SYNC_AT, ts).apply();
    }

    public String getLastBackupUrl() {
        return prefs.getString(KEY_LAST_BACKUP_URL, "");
    }

    public void setLastBackupUrl(String url) {
        prefs.edit().putString(KEY_LAST_BACKUP_URL, url).apply();
    }

    public boolean isSeeded() {
        return prefs.getBoolean(KEY_SEEDED, false);
    }

    public void setSeeded(boolean seeded) {
        prefs.edit().putBoolean(KEY_SEEDED, seeded).apply();
    }

    public void clearAuth() {
        prefs.edit()
            .putBoolean(KEY_DEMO_MODE, false)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_USER_UID)
            .apply();
    }

    // ---------- Local Offline Account Storage (when placeholder google-services.json is used) ----------

    public boolean saveLocalAccount(String email, String passwordHash, String role) {
        String key = "local_acct_" + email.trim().toLowerCase();
        if (prefs.contains(key)) return false;
        prefs.edit().putString(key, passwordHash + "|" + role).apply();
        return true;
    }

    /** Returns role ("owner"/"staff") if email+password hash match, otherwise null. */
    public String verifyLocalAccount(String email, String passwordHash) {
        String key = "local_acct_" + email.trim().toLowerCase();
        String stored = prefs.getString(key, null);
        if (stored == null) return null;
        String[] parts = stored.split("\\|", 2);
        if (parts.length != 2) return null;
        return parts[0].equals(passwordHash) ? parts[1] : null;
    }

    public boolean hasLocalAccount(String email) {
        return prefs.contains("local_acct_" + email.trim().toLowerCase());
    }
}
