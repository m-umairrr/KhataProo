package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;

/**
 * Legacy redirect: Shopkeeper and Staff roles have been merged into a single unified account.
 */
public class StaffDashboardActivity extends BaseActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
