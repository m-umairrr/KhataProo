package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.bumptech.glide.Glide;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.util.InsetsHelper;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class BusinessSetupActivity extends BaseActivity {

    private SessionManager session;
    private TextInputEditText etShopName, etOwnerName, etShopPhone, etShopAddress, etCurrency, etOpeningCash;
    private MaterialButtonToggleGroup langToggleGroup;
    private ImageView ivShopLogo;
    private TextView tvLogoStatus;

    private final ActivityResultLauncher<String> pickLogoLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                tvLogoStatus.setText("Uploading to Firebase Storage...");
                StorageHelper.uploadImageWithProgress(this, uri, "shop_logos", new StorageHelper.OnStorageCallback() {
                    @Override
                    public void onProgress(int percent) {
                        tvLogoStatus.setText("Uploading... " + percent + "%");
                    }

                    @Override
                    public void onSuccess(String urlOrPath, boolean uploadedToCloud) {
                        session.setShopLogoUrl(urlOrPath);
                        tvLogoStatus.setText(uploadedToCloud
                            ? "Logo saved in Firebase Storage"
                            : "Logo saved locally");
                        ivShopLogo.setPadding(0, 0, 0, 0);
                        Glide.with(BusinessSetupActivity.this).load(urlOrPath).circleCrop().into(ivShopLogo);
                    }

                    @Override
                    public void onError(String message) {
                        session.setShopLogoUrl(uri.toString());
                        tvLogoStatus.setText("Saved locally");
                        ivShopLogo.setPadding(0, 0, 0, 0);
                        Glide.with(BusinessSetupActivity.this).load(uri).circleCrop().into(ivShopLogo);
                    }
                });
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_business_setup);

        WindowInsetsControllerCompat ctrl = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (ctrl != null) ctrl.setAppearanceLightStatusBars(true);
        InsetsHelper.applySystemBarPadding(findViewById(R.id.setupRoot), true, true);

        session = new SessionManager(this);

        etShopName = findViewById(R.id.etShopName);
        etOwnerName = findViewById(R.id.etOwnerName);
        etShopPhone = findViewById(R.id.etShopPhone);
        etShopAddress = findViewById(R.id.etShopAddress);
        etCurrency = findViewById(R.id.etCurrency);
        etOpeningCash = findViewById(R.id.etOpeningCash);
        langToggleGroup = findViewById(R.id.langToggleGroup);
        ivShopLogo = findViewById(R.id.ivShopLogo);
        tvLogoStatus = findViewById(R.id.tvLogoStatus);

        // Pre-fill existing profile
        etShopName.setText(session.getShopName());
        etOwnerName.setText(session.getShopOwner());
        etShopPhone.setText(session.getShopPhone());
        etShopAddress.setText(session.getShopAddress());
        etCurrency.setText(session.getCurrency());
        etOpeningCash.setText(String.valueOf((long) session.getOpeningCash()));

        String lang = session.getLanguage();
        if ("ur".equals(lang)) langToggleGroup.check(R.id.btnLangUr);
        else if ("roman".equals(lang)) langToggleGroup.check(R.id.btnLangRoman);
        else langToggleGroup.check(R.id.btnLangEn);

        if (!session.getShopLogoUrl().isEmpty()) {
            ivShopLogo.setPadding(0, 0, 0, 0);
            Glide.with(this).load(session.getShopLogoUrl()).circleCrop().into(ivShopLogo);
        }

        findViewById(R.id.btnUploadLogo).setOnClickListener(v -> pickLogoLauncher.launch("image/*"));
        findViewById(R.id.btnFinishSetup).setOnClickListener(v -> saveAndContinue());
    }

    private void saveAndContinue() {
        String shopName = String.valueOf(etShopName.getText()).trim();
        if (shopName.isEmpty()) {
            Toast.makeText(this, "Please enter your shop name", Toast.LENGTH_SHORT).show();
            return;
        }
        session.setShopName(shopName);
        session.setShopOwner(String.valueOf(etOwnerName.getText()).trim());
        session.setShopPhone(String.valueOf(etShopPhone.getText()).trim());
        session.setShopAddress(String.valueOf(etShopAddress.getText()).trim());
        String curr = String.valueOf(etCurrency.getText()).trim();
        session.setCurrency(curr.isEmpty() ? "Rs." : curr);

        try {
            double opening = Double.parseDouble(String.valueOf(etOpeningCash.getText()).trim());
            session.setOpeningCash(opening);
        } catch (NumberFormatException ignored) {}

        int checked = langToggleGroup.getCheckedButtonId();
        if (checked == R.id.btnLangUr) session.setLanguage("ur");
        else if (checked == R.id.btnLangRoman) session.setLanguage("roman");
        else session.setLanguage("en");

        session.setSetupDone(true);

        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
