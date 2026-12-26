package com.umair.khatapro;

import android.os.Bundle;
import androidx.fragment.app.Fragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.fragment.CustomersFragment;
import com.umair.khatapro.ui.fragment.DashboardFragment;
import com.umair.khatapro.ui.fragment.InventoryFragment;
import com.umair.khatapro.ui.fragment.ReportsFragment;
import com.umair.khatapro.util.InsetsHelper;

public class MainActivity extends BaseActivity {

    private BottomNavigationView bottomNav;
    private boolean lockedOnBackground = false;
    private boolean biometricPromptShowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNav = findViewById(R.id.bottomNav);
        InsetsHelper.applyNavBarPadding(bottomNav);
        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                loadFragment(new DashboardFragment());
                return true;
            } else if (id == R.id.nav_customers) {
                loadFragment(new CustomersFragment());
                return true;
            } else if (id == R.id.nav_inventory) {
                loadFragment(new InventoryFragment());
                return true;
            } else if (id == R.id.nav_reports) {
                loadFragment(new ReportsFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            int openTab = getIntent().getIntExtra("open_tab", R.id.nav_home);
            bottomNav.setSelectedItemId(openTab);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (!isChangingConfigurations()
            && KhataRepository.getInstance(this).getSession().isBiometricEnabled()) {
            lockedOnBackground = true;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        KhataRepository.getInstance(this).refreshAll();

        if (lockedOnBackground && !biometricPromptShowing
            && KhataRepository.getInstance(this).getSession().isBiometricEnabled()
            && com.umair.khatapro.util.SecurityHelper.isBiometricAvailable(this)) {
            biometricPromptShowing = true;
            com.umair.khatapro.util.SecurityHelper.promptBiometric(this,
                "Unlock KhataPro",
                "Verify your fingerprint or screen lock to continue",
                new com.umair.khatapro.util.SecurityHelper.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        lockedOnBackground = false;
                        biometricPromptShowing = false;
                    }

                    @Override
                    public void onFailed(String reason) {
                        biometricPromptShowing = false;
                        finish();
                    }
                });
        }
    }

    public void switchTab(int menuItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(menuItemId);
        }
    }

    public int getSelectedTabId() {
        return bottomNav != null ? bottomNav.getSelectedItemId() : R.id.nav_home;
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
            .beginTransaction()
            .setCustomAnimations(R.anim.fragment_enter, R.anim.fragment_exit)
            .replace(R.id.fragmentContainer, fragment)
            .commit();
    }
}
