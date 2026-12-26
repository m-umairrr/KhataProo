package com.umair.khatapro.util;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

public class LocaleHelper {
    public static Context applyLanguage(Context context, String langCode) {
        String localeLang = "ur".equals(langCode) ? "ur" : "en";
        Locale locale = new Locale(localeLang);
        Locale.setDefault(locale);

        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        return context.createConfigurationContext(config);
    }

    /**
     * Applies both the saved app locale and Light/Dark uiMode in a single Configuration
     * so createConfigurationContext() never overwrites AppCompat's night mode.
     */
    public static Context applyLanguageAndTheme(Context context, String langCode, boolean darkMode) {
        String localeLang = "ur".equals(langCode) ? "ur" : "en";
        Locale locale = new Locale(localeLang);
        Locale.setDefault(locale);

        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        config.setLayoutDirection(locale);
        int nightFlag = darkMode ? Configuration.UI_MODE_NIGHT_YES : Configuration.UI_MODE_NIGHT_NO;
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightFlag;
        return context.createConfigurationContext(config);
    }

    public static String getDisplayName(String code) {
        if ("ur".equals(code)) return "اردو (Urdu)";
        if ("roman".equals(code)) return "Roman Urdu";
        return "English";
    }

    public static String tr(String lang, String en, String roman, String ur) {
        if ("ur".equals(lang)) return ur;
        if ("roman".equals(lang)) return roman;
        return en;
    }
}
