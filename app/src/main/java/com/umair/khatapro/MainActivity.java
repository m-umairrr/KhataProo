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
            bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        KhataRepository.getInstance(this).refreshAll();
    }

    public void switchTab(int menuItemId) {
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(menuItemId);
        }
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
            .beginTransaction()
            .setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out)
            .replace(R.id.fragmentContainer, fragment)
            .commit();
    }
}
