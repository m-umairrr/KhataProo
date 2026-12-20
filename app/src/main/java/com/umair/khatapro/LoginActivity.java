package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialException;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.PhoneAuthCredential;
import com.google.firebase.auth.PhoneAuthOptions;
import com.google.firebase.auth.PhoneAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.util.FirebaseConfigHelper;
import com.umair.khatapro.util.InsetsHelper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

public class LoginActivity extends BaseActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private CredentialManager credentialManager;
    private SessionManager session;
    private boolean firebaseConfigured;

    private TextInputEditText etEmail, etPassword, etPhone, etOtp;
    private TextInputLayout tilOtp;
    private MaterialButton btnSendOtp;
    private MaterialButtonToggleGroup roleToggleGroup, authMethodToggle;
    private View layoutEmailAuth, layoutPhoneAuth, cardFirebaseNotice;

    private String verificationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.loginHeader));
        session = new SessionManager(this);
        firebaseConfigured = FirebaseConfigHelper.isFirebaseConfigured(this);

        if (firebaseConfigured) {
            try {
                mAuth = FirebaseAuth.getInstance();
                db = FirebaseFirestore.getInstance();
            } catch (Exception ignored) {
                firebaseConfigured = false;
            }
        }
        credentialManager = CredentialManager.create(this);

        cardFirebaseNotice = findViewById(R.id.cardFirebaseNotice);
        if (cardFirebaseNotice != null) {
            cardFirebaseNotice.setVisibility(firebaseConfigured ? View.GONE : View.VISIBLE);
            cardFirebaseNotice.setOnClickListener(v -> showFirebaseSetupDialog());
        }

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etPhone = findViewById(R.id.etPhone);
        etOtp = findViewById(R.id.etOtp);
        tilOtp = findViewById(R.id.tilOtp);
        btnSendOtp = findViewById(R.id.btnSendOtp);
        roleToggleGroup = findViewById(R.id.roleToggleGroup);
        authMethodToggle = findViewById(R.id.authMethodToggle);
        layoutEmailAuth = findViewById(R.id.layoutEmailAuth);
        layoutPhoneAuth = findViewById(R.id.layoutPhoneAuth);

        authMethodToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            boolean isPhone = (checkedId == R.id.btnTabPhone);
            layoutEmailAuth.setVisibility(isPhone ? View.GONE : View.VISIBLE);
            layoutPhoneAuth.setVisibility(isPhone ? View.VISIBLE : View.GONE);
        });

        findViewById(R.id.btnLogin).setOnClickListener(v -> loginWithEmail());
        findViewById(R.id.btnRegister).setOnClickListener(v -> registerWithEmail());
        btnSendOtp.setOnClickListener(v -> handlePhoneOtp());
        findViewById(R.id.btnGoogleSignIn).setOnClickListener(v -> startGoogleSignIn());
        findViewById(R.id.btnOfflineDemo).setOnClickListener(v -> startOfflineDemoMode());
    }

    private String getSelectedRole() {
        return (roleToggleGroup.getCheckedButtonId() == R.id.btnRoleStaff) ? "staff" : "owner";
    }

    private void startOfflineDemoMode() {
        String role = getSelectedRole();
        session.setDemoMode(true);
        session.setRole(role);
        session.setUserUid("local_demo_" + role);
        session.setUserEmail("staff".equals(role) ? "staff@khatapro.pk" : "owner@khatapro.pk");
        Toast.makeText(this, "Offline Demo Mode active (" + role + ")", Toast.LENGTH_SHORT).show();
        navigateAfterAuth(role);
    }

    private void loginWithEmail() {
        String email = String.valueOf(etEmail.getText()).trim().toLowerCase(Locale.ROOT);
        String pass = String.valueOf(etPassword.getText()).trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || pass.length() < 6) {
            Toast.makeText(this, "Enter a valid email & 6+ char password", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!firebaseConfigured || mAuth == null) {
            String role = session.verifyLocalAccount(email, hashPassword(email, pass));
            if (role != null) {
                completeLocalAuth(email, role, "Signed in (Local Offline Account)");
            } else if (!session.hasLocalAccount(email)) {
                Toast.makeText(this, "Account not found locally. Tap 'Create Account' first!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Incorrect password for local account.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        mAuth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> verifyRoleAndRedirect(authResult.getUser()))
            .addOnFailureListener(e -> {
                if (isInvalidApiKeyError(e)) {
                    showFirebaseSetupDialog();
                } else {
                    Toast.makeText(this, "Login failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
    }

    private void registerWithEmail() {
        String email = String.valueOf(etEmail.getText()).trim().toLowerCase(Locale.ROOT);
        String pass = String.valueOf(etPassword.getText()).trim();

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches() || pass.length() < 6) {
            Toast.makeText(this, "Enter a valid email & 6+ char password", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!firebaseConfigured || mAuth == null) {
            String role = getSelectedRole();
            boolean created = session.saveLocalAccount(email, hashPassword(email, pass), role);
            if (!created) {
                Toast.makeText(this, "Local account already exists. Tap 'Login' instead!", Toast.LENGTH_SHORT).show();
                return;
            }
            completeLocalAuth(email, role, "Local offline account created!");
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> saveUserRole(authResult.getUser(), getSelectedRole()))
            .addOnFailureListener(e -> {
                if (isInvalidApiKeyError(e)) {
                    showFirebaseSetupDialog();
                } else {
                    Toast.makeText(this, "Signup failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
    }

    private void completeLocalAuth(String email, String role, String message) {
        session.setDemoMode(true); // ensures cloud sync safely waits for real Firebase config
        session.setRole(role);
        session.setUserUid("local_" + Math.abs(email.hashCode()));
        session.setUserEmail(email);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        navigateAfterAuth(role);
    }

    private void handlePhoneOtp() {
        if (!firebaseConfigured || mAuth == null) {
            showFirebaseSetupDialog();
            return;
        }
        if (verificationId == null) {
            String phone = String.valueOf(etPhone.getText()).trim();
            if (phone.length() < 10 || !phone.startsWith("+")) {
                Toast.makeText(this, "Enter phone with country code e.g. +923001234567", Toast.LENGTH_SHORT).show();
                return;
            }
            PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        signInWithPhoneCredential(credential);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        if (isInvalidApiKeyError(e)) showFirebaseSetupDialog();
                        else Toast.makeText(LoginActivity.this, "OTP Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }

                    @Override
                    public void onCodeSent(@NonNull String id, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        verificationId = id;
                        tilOtp.setVisibility(View.VISIBLE);
                        btnSendOtp.setText(R.string.verify_otp);
                        Toast.makeText(LoginActivity.this, "OTP sent! Enter the 6-digit code.", Toast.LENGTH_SHORT).show();
                    }
                })
                .build();
            PhoneAuthProvider.verifyPhoneNumber(options);
        } else {
            String code = String.valueOf(etOtp.getText()).trim();
            if (code.length() < 6) {
                Toast.makeText(this, "Enter valid 6-digit OTP", Toast.LENGTH_SHORT).show();
                return;
            }
            PhoneAuthCredential credential = PhoneAuthProvider.getCredential(verificationId, code);
            signInWithPhoneCredential(credential);
        }
    }

    private void signInWithPhoneCredential(PhoneAuthCredential credential) {
        mAuth.signInWithCredential(credential)
            .addOnSuccessListener(res -> {
                FirebaseUser user = res.getUser();
                if (user != null) saveUserRole(user, getSelectedRole());
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Invalid OTP: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void startGoogleSignIn() {
        if (!firebaseConfigured || !FirebaseConfigHelper.isGoogleSignInConfigured(this)) {
            showFirebaseSetupDialog();
            return;
        }
        String webClientId = getString(R.string.default_web_client_id);
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build();

        credentialManager.getCredentialAsync(
            this,
            request,
            new CancellationSignal(),
            ContextCompat.getMainExecutor(this),
            new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                @Override
                public void onResult(GetCredentialResponse result) {
                    Credential credential = result.getCredential();
                    if (credential instanceof CustomCredential &&
                        credential.getType().equals(GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)) {
                        GoogleIdTokenCredential idTokenCredential = GoogleIdTokenCredential.createFrom(credential.getData());
                        firebaseAuthWithGoogle(idTokenCredential.getIdToken());
                    }
                }

                @Override
                public void onError(@NonNull GetCredentialException e) {
                    Toast.makeText(LoginActivity.this, "Google Sign-In Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
            }
        );
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
            .addOnSuccessListener(authResult -> {
                FirebaseUser user = authResult.getUser();
                if (user == null) return;
                db.collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.contains("role")) {
                            session.setDemoMode(false);
                            session.setRole(doc.getString("role"));
                            session.setUserUid(user.getUid());
                            if (user.getEmail() != null) session.setUserEmail(user.getEmail());
                            navigateAfterAuth(doc.getString("role"));
                        } else {
                            saveUserRole(user, getSelectedRole());
                        }
                    });
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Firebase Auth Failed", Toast.LENGTH_SHORT).show());
    }

    private void saveUserRole(FirebaseUser user, String role) {
        if (user == null) return;
        session.setDemoMode(false);
        session.setRole(role);
        session.setUserUid(user.getUid());
        session.setUserEmail(user.getEmail() != null ? user.getEmail() : user.getPhoneNumber());

        Map<String, Object> userData = new HashMap<>();
        userData.put("uid", user.getUid());
        userData.put("email", user.getEmail());
        userData.put("phone", user.getPhoneNumber());
        userData.put("role", role);

        db.collection("users").document(user.getUid()).set(userData)
            .addOnSuccessListener(unused -> navigateAfterAuth(role))
            .addOnFailureListener(e -> navigateAfterAuth(role));
    }

    private void verifyRoleAndRedirect(FirebaseUser user) {
        if (user == null) return;
        session.setDemoMode(false);
        session.setUserUid(user.getUid());
        session.setUserEmail(user.getEmail() != null ? user.getEmail() : user.getPhoneNumber());

        db.collection("users").document(user.getUid()).get()
            .addOnSuccessListener(doc -> {
                String savedRole = doc.getString("role");
                String finalRole = savedRole != null ? savedRole : getSelectedRole();
                session.setRole(finalRole);
                navigateAfterAuth(finalRole);
            })
            .addOnFailureListener(e -> {
                session.setRole(getSelectedRole());
                navigateAfterAuth(getSelectedRole());
            });
    }

    private void navigateAfterAuth(String role) {
        Intent intent;
        if ("staff".equalsIgnoreCase(role)) {
            intent = new Intent(this, StaffDashboardActivity.class);
        } else if (!session.isSetupDone()) {
            intent = new Intent(this, BusinessSetupActivity.class);
        } else {
            intent = new Intent(this, MainActivity.class);
        }
        startActivity(intent);
        finish();
    }

    private boolean isInvalidApiKeyError(Exception e) {
        if (e == null || e.getMessage() == null) return false;
        String msg = e.getMessage().toLowerCase(Locale.ROOT);
        return msg.contains("api key not valid") || msg.contains("invalid api key");
    }

    private void showFirebaseSetupDialog() {
        new MaterialAlertDialogBuilder(this)
            .setTitle("Connect Real Firebase Project")
            .setMessage("Your app currently uses a placeholder API key in app/google-services.json.\n\n"
                + "To enable live Firebase Auth, Google Sign-In, Phone OTP, Firestore & Storage:\n"
                + "1. Open console.firebase.google.com and create a project.\n"
                + "2. Add Android app with package: com.umair.khatapro\n"
                + "3. Download google-services.json and replace app/google-services.json.\n"
                + "4. Enable Email/Password, Phone, Google Auth, Firestore & Storage.\n"
                + "5. Paste your Web Client ID into default_web_client_id in strings.xml.\n\n"
                + "Meanwhile, Email Login/Signup works offline as a local account, or tap Continue Offline.")
            .setPositiveButton("Continue Offline", (d, w) -> startOfflineDemoMode())
            .setNegativeButton("OK", null)
            .show();
    }

    private String hashPassword(String email, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String salted = "KhataProSalt:" + email + ":" + password;
            byte[] digest = md.digest(salted.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format(Locale.US, "%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString((email + password).hashCode());
        }
    }
}
