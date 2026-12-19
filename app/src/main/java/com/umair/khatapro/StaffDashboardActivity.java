package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.util.InsetsHelper;

public class StaffDashboardActivity extends BaseActivity {

    private SessionManager session;
    private ImageView ivReceiptPreview;

    private final ActivityResultLauncher<String> staffUploadLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                Toast.makeText(this, "Uploading delivery bill to Firebase Storage...", Toast.LENGTH_SHORT).show();
                StorageHelper.uploadImage(this, uri, "staff_receipts", downloadUrl -> {
                    ivReceiptPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(downloadUrl).into(ivReceiptPreview);
                });
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_staff_dashboard);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.staffHeader));
        session = new SessionManager(this);
        ivReceiptPreview = findViewById(R.id.ivStaffReceiptPreview);

        TextView tvStaffEmail = findViewById(R.id.tvStaffEmail);
        tvStaffEmail.setText("Staff: " + session.getUserEmail() + "  •  " + session.getShopName());

        findViewById(R.id.btnStaffNewSale).setOnClickListener(v ->
            startActivity(new Intent(this, PosSaleActivity.class))
        );

        findViewById(R.id.btnStaffAddUdhaar).setOnClickListener(v ->
            startActivity(new Intent(this, AddTransactionActivity.class))
        );

        findViewById(R.id.btnStaffUploadBill).setOnClickListener(v ->
            staffUploadLauncher.launch("image/*")
        );

        findViewById(R.id.btnStaffLogout).setOnClickListener(v -> {
            try {
                FirebaseAuth.getInstance().signOut();
            } catch (Exception ignored) {}
            session.clearAuth();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }
}
