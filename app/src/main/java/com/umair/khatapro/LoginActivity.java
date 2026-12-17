package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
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
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private CredentialManager credentialManager;
    private TextInputEditText etEmail, etPassword;
    private MaterialButtonToggleGroup roleToggleGroup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        credentialManager = CredentialManager.create(this);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        roleToggleGroup = findViewById(R.id.roleToggleGroup);

        findViewById(R.id.btnLogin).setOnClickListener(v -> loginWithEmail());
        findViewById(R.id.btnRegister).setOnClickListener(v -> registerWithEmail());
        findViewById(R.id.btnGoogleSignIn).setOnClickListener(v -> startGoogleSignIn());
    }

    private String getSelectedRole() {
        return (roleToggleGroup.getCheckedButtonId() == R.id.btnRoleStaff) ? "staff" : "owner";
    }

    private void loginWithEmail() {
        String email = String.valueOf(etEmail.getText()).trim();
        String pass = String.valueOf(etPassword.getText()).trim();

        if (email.isEmpty() || pass.length() < 6) {
            Toast.makeText(this, "Enter valid email & 6+ char password", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> verifyRoleAndRedirect(authResult.getUser()))
            .addOnFailureListener(e -> Toast.makeText(this, "Login Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void registerWithEmail() {
        String email = String.valueOf(etEmail.getText()).trim();
        String pass = String.valueOf(etPassword.getText()).trim();

        if (email.isEmpty() || pass.length() < 6) {
            Toast.makeText(this, "Enter valid email & 6+ char password", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, pass)
            .addOnSuccessListener(authResult -> saveUserRole(authResult.getUser(), getSelectedRole()))
            .addOnFailureListener(e -> Toast.makeText(this, "Signup Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void startGoogleSignIn() {
        GetGoogleIdOption googleIdOption = new GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(getString(R.string.default_web_client_id))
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
                db.collection("users").document(user.getUid()).get()
                    .addOnSuccessListener(doc -> {
                        if (doc.exists() && doc.contains("role")) {
                            navigateToDashboard(doc.getString("role"));
                        } else {
                            saveUserRole(user, getSelectedRole());
                        }
                    });
            })
            .addOnFailureListener(e -> Toast.makeText(this, "Firebase Auth Failed", Toast.LENGTH_SHORT).show());
    }

    private void saveUserRole(FirebaseUser user, String role) {
        Map<String, Object> userData = new HashMap<>();
        userData.put("uid", user.getUid());
        userData.put("email", user.getEmail());
        userData.put("role", role);

        db.collection("users").document(user.getUid()).set(userData)
            .addOnSuccessListener(unused -> navigateToDashboard(role));
    }

    private void verifyRoleAndRedirect(FirebaseUser user) {
        db.collection("users").document(user.getUid()).get()
            .addOnSuccessListener(doc -> {
                String savedRole = doc.getString("role");
                if (savedRole != null && !savedRole.equals(getSelectedRole())) {
                    Toast.makeText(this, "Redirecting to your registered " + savedRole + " account", Toast.LENGTH_SHORT).show();
                }
                navigateToDashboard(savedRole != null ? savedRole : getSelectedRole());
            });
    }

    private void navigateToDashboard(String role) {
        Intent intent = "staff".equals(role)
            ? new Intent(this, StaffDashboardActivity.class)
            : new Intent(this, OwnerDashboardActivity.class);
        startActivity(intent);
        finish();
    }
}
