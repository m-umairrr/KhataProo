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
            if (!checked) {
                session.setBiometricEnabled(false);
                Toast.makeText(this, "Fingerprint / Quick-Lock disabled", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!SecurityHelper.isBiometricAvailable(this)) {
                btn.setChecked(false);
                Toast.makeText(this, SecurityHelper.getUnavailableReason(this), Toast.LENGTH_LONG).show();
                return;
            }
            // Confirm fingerprint / device lock immediately when turning Quick-Lock ON
            SecurityHelper.promptBiometric(this,
                "Enable KhataPro Quick-Lock",
                "Verify your fingerprint or screen lock to enable",
                new SecurityHelper.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        session.setBiometricEnabled(true);
                        Toast.makeText(SettingsBackupActivity.this,
                            "Fingerprint Quick-Lock enabled!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onFailed(String reason) {
                        session.setBiometricEnabled(false);
                        switchBio.setChecked(false);
                        Toast.makeText(SettingsBackupActivity.this,
                            "Quick-Lock not enabled: " + reason, Toast.LENGTH_SHORT).show();
                    }
                });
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
        findViewById(R.id.btnSetLinkPassword).setOnClickListener(v -> showLinkPasswordDialog());
        findViewById(R.id.btnSetLogout).setOnClickListener(v -> confirmLogout());
    }

    private void refreshStatusText() {
        int pending = repo.getDb().countPendingSync();
        tvSyncDetail.setText("Last sync: " + FormatUtil.relativeTime(session.getLastSyncAt())
            + "  •  " + pending + " queued items");
        String mode = session.isDemoMode() ? "Offline Demo" : "Firebase Cloud";
        String providers = "";
        try {
            com.google.firebase.auth.FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null && !session.isDemoMode()) {
                StringBuilder pb = new StringBuilder();
                for (com.google.firebase.auth.UserInfo info : user.getProviderData()) {
                    String pid = info.getProviderId();
                    if (!"firebase".equals(pid)) {
                        if (pb.length() > 0) pb.append(", ");
                        pb.append(pid);
                    }
                }
                if (pb.length() > 0) providers = "\nProviders: " + pb;
            }
        } catch (Exception ignored) {}
        tvAccountInfo.setText(session.getUserEmail() + "  •  " + mode + providers);
    }

    private void showLinkPasswordDialog() {
        com.google.firebase.auth.FirebaseUser user = null;
        try {
            user = FirebaseAuth.getInstance().getCurrentUser();
        } catch (Exception ignored) {}

        if (user == null || session.isDemoMode()) {
            Toast.makeText(this, "Sign in with Google/Firebase first to link a password.", Toast.LENGTH_LONG).show();
            return;
        }
        String email = user.getEmail();
        if (email == null || email.trim().isEmpty()) {
            Toast.makeText(this, "No email attached to this account.", Toast.LENGTH_SHORT).show();
            return;
        }

        android.widget.EditText etNewPass = new android.widget.EditText(this);
        etNewPass.setHint("New password (6+ characters)");
        etNewPass.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 8);
        box.addView(etNewPass);

        final com.google.firebase.auth.FirebaseUser currentUser = user;
        new MaterialAlertDialogBuilder(this)
            .setTitle("Link Password to " + email)
            .setMessage("This attaches Email/Password login to your current Firebase account so you can sign in with either Google or Email + Password.")
            .setView(box)
            .setPositiveButton("Save Password", (d, w) -> {
                String pass = etNewPass.getText().toString().trim();
                if (pass.length() < 6) {
                    Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                    return;
                }
                boolean alreadyHasPassword = false;
                for (com.google.firebase.auth.UserInfo info : currentUser.getProviderData()) {
                    if ("password".equals(info.getProviderId())) {
                        alreadyHasPassword = true;
                        break;
                    }
                }
                if (alreadyHasPassword) {
                    currentUser.updatePassword(pass)
                        .addOnSuccessListener(u -> {
                            Toast.makeText(this, "Password updated! Email + Password login is ready.", Toast.LENGTH_LONG).show();
                            refreshStatusText();
                        })
                        .addOnFailureListener(e -> Toast.makeText(this, "Update failed: " + e.getMessage(), Toast.LENGTH_LONG).show());
                } else {
                    com.google.firebase.auth.AuthCredential cred =
                        com.google.firebase.auth.EmailAuthProvider.getCredential(email, pass);
                    currentUser.linkWithCredential(cred)
                        .addOnSuccessListener(res -> {
                            Toast.makeText(this, "Password linked! You can now log in with Email & Password too.", Toast.LENGTH_LONG).show();
                            refreshStatusText();
                        })
                        .addOnFailureListener(e -> {
                            String code = (e instanceof com.google.firebase.auth.FirebaseAuthException)
                                ? ((com.google.firebase.auth.FirebaseAuthException) e).getErrorCode() + ": "
                                : "";
                            Toast.makeText(this, "Link failed — " + code + e.getMessage(), Toast.LENGTH_LONG).show();
                        });
                }
            })
            .setNegativeButton("Cancel", null)
            .show();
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
