package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class StaffDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    private final ActivityResultLauncher<String> staffUploadLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                StorageHelper.uploadImage(this, uri, "staff_receipts", downloadUrl ->
                    Toast.makeText(this, "Receipt saved for Owner review!", Toast.LENGTH_SHORT).show()
                );
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_dashboard);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        TextView tvStaffEmail = findViewById(R.id.tvStaffEmail);
        if (user != null) {
            tvStaffEmail.setText("Staff: " + user.getEmail());
        }

        findViewById(R.id.btnStaffNewSale).setOnClickListener(v ->
            Toast.makeText(this, "Opening POS Billing Screen...", Toast.LENGTH_SHORT).show()
        );

        findViewById(R.id.btnStaffAddUdhaar).setOnClickListener(v ->
            Toast.makeText(this, "Opening Customer Udhaar Entry...", Toast.LENGTH_SHORT).show()
        );

        findViewById(R.id.btnStaffUploadBill).setOnClickListener(v ->
            staffUploadLauncher.launch("image/*")
        );

        findViewById(R.id.btnStaffLogout).setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
