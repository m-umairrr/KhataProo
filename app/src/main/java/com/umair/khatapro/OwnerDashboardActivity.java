package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class OwnerDashboardActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;
    private ImageView ivReceiptPreview;

    private final ActivityResultLauncher<String> pickReceiptLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                Toast.makeText(this, "Uploading receipt...", Toast.LENGTH_SHORT).show();
                StorageHelper.uploadImage(this, uri, "receipts", downloadUrl -> {
                    ivReceiptPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(downloadUrl).into(ivReceiptPreview);
                });
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_dashboard);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        TextView tvOwnerEmail = findViewById(R.id.tvOwnerEmail);
        ivReceiptPreview = findViewById(R.id.ivReceiptPreview);

        if (user != null) {
            tvOwnerEmail.setText("Logged in as: " + user.getEmail());
        }

        findViewById(R.id.btnUploadReceipt).setOnClickListener(v ->
            pickReceiptLauncher.launch("image/*")
        );

        findViewById(R.id.btnAddUdhaar).setOnClickListener(v ->
            Toast.makeText(this, "Opening Customer Khata Entry...", Toast.LENGTH_SHORT).show()
        );

        findViewById(R.id.btnOwnerLogout).setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
