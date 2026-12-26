package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.util.Patterns;
import android.view.View;
import android.widget.ImageButton;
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
import com.umair.khatapro.util.ThemeHelper;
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
    private MaterialButtonToggleGroup authMethodToggle;
    private View layoutEmailAuth, layoutPhoneAuth, cardFirebaseNotice;

    private String verificationId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.loginHeader));
        ImageButton btnLoginTheme = findViewById(R.id.btnLoginTheme);
        ThemeHelper.updateThemeButton(btnLoginTheme, this);
        btnLoginTheme.setOnClickListener(v -> ThemeHelper.showThemeMenu(this, v));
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
        findViewById(R.id.tvForgotPassword).setOnClickListener(v -> sendPasswordReset());
        btnSendOtp.setOnClickListener(v -> handlePhoneOtp());
        findViewById(R.id.btnGoogleSignIn).setOnClickListener(v -> startGoogleSignIn());
        findViewById(R.id.btnOfflineDemo).setOnClickListener(v -> startOfflineDemoMode());
    }

    private void startOfflineDemoMode() {
        session.setDemoMode(true);
        session.setRole("owner");
        session.setUserUid("local_demo_user");
        session.setUserEmail("owner@khatapro.pk");
        Toast.makeText(this, "Offline Demo Mode active", Toast.LENGTH_SHORT).show();
        navigateAfterAuth();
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
                completeLocalAuth(email, "Signed in (Local Offline Account)");
            } else if (!session.hasLocalAccount(email)) {
                Toast.makeText(this, "Account not found locally. Tap 'Create Account' first!", Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Incorrect password for local account.", Toast.LENGTH_SHORT).show();
            }
            return;
        }

        mAuth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> verifyAndRedirect(authResult.getUser()))
            .addOnFailureListener(e -> {
                String code = (e instanceof com.google.firebase.auth.FirebaseAuthException)
                    ? ((com.google.firebase.auth.FirebaseAuthException) e).getErrorCode()
                    : "UNKNOWN";
                if (isInvalidApiKeyError(e)) {
                    showFirebaseSetupDialog();
                } else if ("ERROR_OPERATION_NOT_ALLOWED".equals(code)) {
                    new MaterialAlertDialogBuilder(this)
                        .setTitle("Email/Password Provider Disabled")
                        .setMessage("Firebase reported: " + code + "\n\n"
                            + "Please open Firebase Console (khatapro-fb870) → Authentication → Sign-in method → Email/Password, enable it, and click Save.")
                        .setPositiveButton("Use Google Sign-In", (d, w) -> startGoogleSignIn())
                        .setNegativeButton("Close", null)
                        .show();
                } else if (isExpiredOrInvalidCredentialError(e)) {
                    new MaterialAlertDialogBuilder(this)
                        .setTitle("Email/Password Login Rejected")
                        .setMessage("Firebase error code: " + code + "\n"
                            + e.getMessage() + "\n\n"
                            + "Tip: Sign in with Google, then open Settings → Account → 'Set / Link Password for Email Login' to attach a password to your account, or tap Reset Password.")
                        .setPositiveButton("Use Google Sign-In", (d, w) -> startGoogleSignIn())
                        .setNeutralButton("Reset Password", (d, w) -> sendPasswordResetFor(email))
                        .setNegativeButton("Close", null)
                        .show();
                } else {
                    Toast.makeText(this, "Login failed (" + code + "): " + e.getMessage(), Toast.LENGTH_LONG).show();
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
            boolean created = session.saveLocalAccount(email, hashPassword(email, pass), "owner");
            if (!created) {
                Toast.makeText(this, "Local account already exists. Tap 'Login' instead!", Toast.LENGTH_SHORT).show();
                return;
            }
            completeLocalAuth(email, "Local offline account created!");
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> saveUserProfile(authResult.getUser()))
            .addOnFailureListener(e -> {
                if (isInvalidApiKeyError(e)) {
                    showFirebaseSetupDialog();
                } else if (e instanceof com.google.firebase.auth.FirebaseAuthUserCollisionException) {
                    Toast.makeText(this, "Account already exists. Tap 'Continue with Google' or 'Forgot Password'.", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "Signup failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
    }

    private void sendPasswordReset() {
        String email = String.valueOf(etEmail.getText()).trim().toLowerCase(Locale.ROOT);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, "Enter your email address first, then tap Forgot Password.", Toast.LENGTH_LONG).show();
            return;
        }
        sendPasswordResetFor(email);
    }

    private void sendPasswordResetFor(String email) {
        if (!firebaseConfigured || mAuth == null) {
            Toast.makeText(this, "Password reset requires live Firebase Auth.", Toast.LENGTH_SHORT).show();
            return;
        }
        mAuth.sendPasswordResetEmail(email)
            .addOnSuccessListener(unused ->
                Toast.makeText(this, "Password reset email sent to " + email + "!", Toast.LENGTH_LONG).show())
            .addOnFailureListener(e ->
                Toast.makeText(this, "Could not send reset email: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private boolean isExpiredOrInvalidCredentialError(Exception e) {
        if (e == null) return false;
        if (e instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException) return true;
        String msg = e.getMessage() != null ? e.getMessage().toLowerCase(Locale.ROOT) : "";
        return msg.contains("malformed or has expired")
            || msg.contains("incorrect, malformed")
            || msg.contains("invalid_login_credentials");
    }

    private void completeLocalAuth(String email, String message) {
        session.setDemoMode(true); // ensures cloud sync safely waits for real Firebase config
        session.setRole("owner");
        session.setUserUid("local_" + Math.abs(email.hashCode()));
        session.setUserEmail(email);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        navigateAfterAuth();
    }

    private void handlePhoneOtp() {
        if (!firebaseConfigured || mAuth == null) {
            showFirebaseSetupDialog();
            return;
        }
        if (verificationId == null) {
            String phone = String.valueOf(etPhone.getText()).trim().replaceAll("\\s+", "");
            if (phone.length() < 10 || !phone.startsWith("+")) {
                Toast.makeText(this, "Enter phone with country code e.g. +923001234567", Toast.LENGTH_SHORT).show();
                return;
            }
            btnSendOtp.setEnabled(false);
            btnSendOtp.setText("Sending OTP...");
            PhoneAuthOptions options = PhoneAuthOptions.newBuilder(mAuth)
                .setPhoneNumber(phone)
                .setTimeout(60L, TimeUnit.SECONDS)
                .setActivity(this)
                .setCallbacks(new PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
                    @Override
                    public void onVerificationCompleted(@NonNull PhoneAuthCredential credential) {
                        btnSendOtp.setEnabled(true);
                        btnSendOtp.setText(R.string.send_otp);
                        signInWithPhoneCredential(credential);
                    }

                    @Override
                    public void onVerificationFailed(@NonNull FirebaseException e) {
                        btnSendOtp.setEnabled(true);
                        btnSendOtp.setText(R.string.send_otp);
                        if (isInvalidApiKeyError(e)) {
                            showFirebaseSetupDialog();
                        } else {
                            String code = (e instanceof com.google.firebase.auth.FirebaseAuthException)
                                ? ((com.google.firebase.auth.FirebaseAuthException) e).getErrorCode()
                                : "FIREBASE_ERROR";
                            String msg = e.getMessage() != null ? e.getMessage() : "Unknown error";
                            new MaterialAlertDialogBuilder(LoginActivity.this)
                                .setTitle("Phone OTP Blocked (" + code + ")")
                                .setMessage(msg + "\n\nCommon causes & fixes in Firebase Console (khatapro-fb870):\n"
                                    + "1. Add debug SHA-1 AND SHA-256 in Project Settings → Your Android app.\n"
                                    + "2. Authentication → Settings → SMS region policy → Allow Pakistan (+92).\n"
                                    + "3. On free Spark plan, add a test phone number & code under Authentication → Sign-in method → Phone → Phone numbers for testing.\n"
                                    + "4. Confirm Blaze billing if sending real SMS OTPs.\n"
                                    + "5. Check Google Cloud Console → API key restrictions don't block Identity Toolkit / Play Integrity.")
                                .setPositiveButton("Use Google Sign-In", (d, w) -> startGoogleSignIn())
                                .setNegativeButton("Close", null)
                                .show();
                        }
                    }

                    @Override
                    public void onCodeSent(@NonNull String id, @NonNull PhoneAuthProvider.ForceResendingToken token) {
                        btnSendOtp.setEnabled(true);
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
                if (user != null) saveUserProfile(user);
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
                        try {
                            GoogleIdTokenCredential idTokenCredential = GoogleIdTokenCredential.createFrom(credential.getData());
                            Toast.makeText(LoginActivity.this, "Signing in with Google...", Toast.LENGTH_SHORT).show();
                            firebaseAuthWithGoogle(idTokenCredential.getIdToken());
                        } catch (Exception ex) {
                            Toast.makeText(LoginActivity.this, "Google token error: " + ex.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Toast.makeText(LoginActivity.this, "Unexpected credential type: " + credential.getType(), Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onError(@NonNull GetCredentialException e) {
                    Toast.makeText(LoginActivity.this, "Google Sign-In Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        );
    }

    private void firebaseAuthWithGoogle(String idToken) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        mAuth.signInWithCredential(credential)
            .addOnSuccessListener(authResult -> {
                FirebaseUser user = authResult.getUser();
                if (user == null) {
                    Toast.makeText(this, "Sign-in returned empty user.", Toast.LENGTH_LONG).show();
                    return;
                }
                // Enter the app immediately after Firebase Auth succeeds; sync profile in background
                saveUserProfile(user);
            })
            .addOnFailureListener(e ->
                Toast.makeText(this, "Google Firebase Auth Failed: " + e.getMessage(), Toast.LENGTH_LONG).show()
            );
    }

    private void saveUserProfile(FirebaseUser user) {
        if (user == null) return;
        session.setDemoMode(false);
        session.setRole("owner");
        session.setUserUid(user.getUid());
        String contact = user.getEmail() != null ? user.getEmail() : user.getPhoneNumber();
        session.setUserEmail(contact != null ? contact : "owner@khatapro.pk");

        if (db != null) {
            try {
                Map<String, Object> userData = new HashMap<>();
                userData.put("uid", user.getUid());
                userData.put("email", user.getEmail());
                userData.put("phone", user.getPhoneNumber());
                userData.put("role", "owner");
                userData.put("updatedAt", System.currentTimeMillis());

                // Fire-and-forget merge so missing Firestore DB or slow network never blocks login
                db.collection("users").document(user.getUid())
                    .set(userData, com.google.firebase.firestore.SetOptions.merge());
            } catch (Exception ignored) {}
        }

        navigateAfterAuth();
    }

    private void verifyAndRedirect(FirebaseUser user) {
        if (user == null) return;
        session.setDemoMode(false);
        session.setRole("owner");
        session.setUserUid(user.getUid());
        session.setUserEmail(user.getEmail() != null ? user.getEmail() : user.getPhoneNumber());
        navigateAfterAuth();
    }

    private void navigateAfterAuth() {
        Intent intent = !session.isSetupDone()
            ? new Intent(this, BusinessSetupActivity.class)
            : new Intent(this, MainActivity.class);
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
