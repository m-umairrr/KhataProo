package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.firebase.auth.FirebaseAuth;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.remote.FirebaseSyncManager;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.SecurityHelper;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class SettingsBackupActivity extends BaseActivity {

    private KhataRepository repo;
    private SessionManager session;
    private TextView tvSyncDetail, tvAccountInfo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings_backup);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.setHeader));
        repo = KhataRepository.getInstance(this);
        session = repo.getSession();

        tvSyncDetail = findViewById(R.id.tvSyncStatusDetail);
        tvAccountInfo = findViewById(R.id.tvAccountInfo);
        refreshStatusText();

        SwitchMaterial switchAutoSync = findViewById(R.id.switchAutoSync);
        switchAutoSync.setChecked(session.isAutoSyncEnabled());
        switchAutoSync.setOnCheckedChangeListener((btn, checked) -> session.setAutoSyncEnabled(checked));

        SwitchMaterial switchBio = findViewById(R.id.switchBiometric);
        switchBio.setChecked(session.isBiometricEnabled());
        switchBio.setOnCheckedChangeListener((btn, checked) -> {
            if (checked && !SecurityHelper.isBiometricAvailable(this)) {
                btn.setChecked(false);
                Toast.makeText(this, "No biometric/device lock set up on this device", Toast.LENGTH_SHORT).show();
                return;
            }
            session.setBiometricEnabled(checked);
            Toast.makeText(this, checked ? "Quick-Lock enabled" : "Quick-Lock disabled", Toast.LENGTH_SHORT).show();
        });

        MaterialButtonToggleGroup langToggle = findViewById(R.id.setLangToggle);
        String curLang = session.getLanguage();
        if ("ur".equals(curLang)) langToggle.check(R.id.btnSetLangUr);
        else if ("roman".equals(curLang)) langToggle.check(R.id.btnSetLangRoman);
        else langToggle.check(R.id.btnSetLangEn);

        langToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String newLang = checkedId == R.id.btnSetLangUr ? "ur"
                : (checkedId == R.id.btnSetLangRoman ? "roman" : "en");
            if (!newLang.equals(session.getLanguage())) {
                session.setLanguage(newLang);
                Toast.makeText(this, "Language updated!", Toast.LENGTH_SHORT).show();
                Intent restart = new Intent(this, MainActivity.class);
                restart.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(restart);
            }
        });

        findViewById(R.id.btnSetBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSetSyncNow).setOnClickListener(v -> syncNow());
        findViewById(R.id.btnSetBackupCloud).setOnClickListener(v -> backupToFirebaseStorage());
        findViewById(R.id.btnSetRestoreCloud).setOnClickListener(v -> restoreFromFirebaseStorage());
        findViewById(R.id.btnSetExportLocal).setOnClickListener(v -> exportLocalJson());
        findViewById(R.id.btnEditBusinessProfile).setOnClickListener(v ->
            startActivity(new Intent(this, BusinessSetupActivity.class)));
        findViewById(R.id.btnSetLogout).setOnClickListener(v -> confirmLogout());
    }

    private void refreshStatusText() {
        int pending = repo.getDb().countPendingSync();
        tvSyncDetail.setText("Last sync: " + FormatUtil.relativeTime(session.getLastSyncAt())
            + "  •  " + pending + " queued items");
        String mode = session.isDemoMode() ? "Offline Demo" : "Firebase Cloud";
        tvAccountInfo.setText(session.getUserEmail() + "  •  " + mode);
    }

    private void syncNow() {
        FirebaseSyncManager.syncPendingChanges(this, (success, count, message) -> {
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();
            refreshStatusText();
            repo.refreshAll();
        });
    }

    private void backupToFirebaseStorage() {
        String json = repo.getDb().exportDatabaseJson();
        StorageHelper.uploadJsonBackup(this, json, new StorageHelper.OnStorageCallback() {
            @Override public void onProgress(int percent) {}
            @Override public void onSuccess(String urlOrPath, boolean uploadedToCloud) {
                Toast.makeText(SettingsBackupActivity.this,
                    "Cloud backup uploaded to Firebase Storage!", Toast.LENGTH_LONG).show();
                refreshStatusText();
            }
            @Override public void onError(String message) {
                Toast.makeText(SettingsBackupActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void restoreFromFirebaseStorage() {
        StorageHelper.downloadLatestJsonBackup(this, new StorageHelper.OnDownloadCallback() {
            @Override public void onSuccess(String jsonContent) {
                boolean ok = repo.getDb().restoreDatabaseJson(jsonContent);
                repo.refreshAll();
                refreshStatusText();
                Toast.makeText(SettingsBackupActivity.this,
                    ok ? "Restored from Firebase Storage backup!" : "Backup format error", Toast.LENGTH_LONG).show();
            }
            @Override public void onError(String message) {
                Toast.makeText(SettingsBackupActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void exportLocalJson() {
        try {
            File dir = new File(getCacheDir(), "backups");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "khatapro_backup_" + System.currentTimeMillis() + ".json");
            String json = repo.getDb().exportDatabaseJson();
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write(json.getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(this, "Local backup saved: " + f.getName(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Export error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
            .setTitle("Sign Out")
            .setMessage("Your local offline database remains safely stored on this device.")
            .setPositiveButton("Sign Out", (d, w) -> {
                try {
                    FirebaseAuth.getInstance().signOut();
                } catch (Exception ignored) {}
                session.clearAuth();
                Intent i = new Intent(this, LoginActivity.class);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                startActivity(i);
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
