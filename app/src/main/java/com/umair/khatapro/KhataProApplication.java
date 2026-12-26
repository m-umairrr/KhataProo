package com.umair.khatapro;

import android.app.Application;
import com.umair.khatapro.util.ThemeHelper;

public class KhataProApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize saved Light/Dark theme before any Activity is created
        ThemeHelper.applyTheme(this);
    }
}
