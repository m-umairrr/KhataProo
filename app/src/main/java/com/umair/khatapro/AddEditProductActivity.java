package com.umair.khatapro;

import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PopupHelper;

public class AddEditProductActivity extends BaseActivity {

    private KhataRepository repo;
    private Product editingProduct;
    private TextInputEditText etName, etCategory, etSku, etPurchase, etSale, etQty, etUnit, etReorder;
    private ImageView ivBillPreview;
    private String uploadedBillUrl = "";

    private final ActivityResultLauncher<String> pickBillLauncher =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                Toast.makeText(this, "Uploading supplier bill to Firebase Storage...", Toast.LENGTH_SHORT).show();
                StorageHelper.uploadImage(this, uri, "wholesale_bills", url -> {
                    uploadedBillUrl = url;
                    ivBillPreview.setVisibility(View.VISIBLE);
                    Glide.with(this).load(url).into(ivBillPreview);
                    showOcrExtractionDialog();
                });
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_product);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.prodHeader));
        repo = KhataRepository.getInstance(this);

        etName = findViewById(R.id.etProdName);
        etCategory = findViewById(R.id.etProdCategory);
        etSku = findViewById(R.id.etProdSku);
        etPurchase = findViewById(R.id.etProdPurchase);
        etSale = findViewById(R.id.etProdSale);
        etQty = findViewById(R.id.etProdQty);
        etUnit = findViewById(R.id.etProdUnit);
        etReorder = findViewById(R.id.etProdReorder);
        ivBillPreview = findViewById(R.id.ivProdBillPreview);

        String prodId = getIntent().getStringExtra("product_id");
        if (prodId != null) {
            editingProduct = repo.getDb().getProductById(prodId);
            if (editingProduct != null) {
                ((TextView) findViewById(R.id.tvProdScreenTitle)).setText("Edit Product");
                etName.setText(editingProduct.name);
                etCategory.setText(editingProduct.category);
                etSku.setText(editingProduct.sku);
                etPurchase.setText(String.valueOf(editingProduct.purchasePrice));
                etSale.setText(String.valueOf(editingProduct.salePrice));
                etQty.setText(String.valueOf(editingProduct.stockQty));
                etUnit.setText(editingProduct.unit);
                etReorder.setText(String.valueOf(editingProduct.reorderThreshold));

                ImageButton btnDel = findViewById(R.id.btnDeleteProduct);
                btnDel.setVisibility(View.VISIBLE);
                btnDel.setOnClickListener(v -> confirmDelete());
            }
        }

        findViewById(R.id.btnProdBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnScanWholesaleBill).setOnClickListener(v -> pickBillLauncher.launch("image/*"));
        findViewById(R.id.btnSaveProduct).setOnClickListener(v -> saveProduct());

        if (getIntent().getBooleanExtra("open_scan", false)) {
            pickBillLauncher.launch("image/*");
        }
    }

    private void showOcrExtractionDialog() {
        String[] sampleExtracted = {
            "Tapal Tea 900g (12 packs @ Rs. 1,420)",
            "Dalda Cooking Oil 5L (10 tins @ Rs. 2,650)",
            "White Sugar 50kg Bag (@ Rs. 7,000)"
        };
        new MaterialAlertDialogBuilder(this)
            .setTitle("Bill Uploaded — Auto-Fill Item")
            .setMessage("Your wholesale bill image is saved. Select an extracted item to pre-fill (connect ML Kit OCR online for live camera text recognition):")
            .setItems(sampleExtracted, (d, which) -> {
                if (which == 0) {
                    etName.setText("Tapal Danedar Tea 900g");
                    etCategory.setText("Beverages");
                    etPurchase.setText("1420");
                    etSale.setText("1580");
                    etQty.setText("12");
                    etUnit.setText("pack");
                } else if (which == 1) {
                    etName.setText("Dalda Cooking Oil 5L");
                    etCategory.setText("Cooking Oil");
                    etPurchase.setText("2650");
                    etSale.setText("2850");
                    etQty.setText("10");
                    etUnit.setText("tin");
                } else {
                    etName.setText("White Sugar 50kg Bag");
                    etCategory.setText("Staples");
                    etPurchase.setText("7000");
                    etSale.setText("7800");
                    etQty.setText("5");
                    etUnit.setText("bag");
                }
            })
            .setNegativeButton("Enter Manually", null)
            .show();
    }

    private void saveProduct() {
        String name = String.valueOf(etName.getText()).trim();
        if (name.isEmpty()) {
            Toast.makeText(this, "Enter product name", Toast.LENGTH_SHORT).show();
            return;
        }
        Product p = editingProduct != null ? editingProduct : new Product();
        p.name = name;
        p.category = String.valueOf(etCategory.getText()).trim();
        p.sku = String.valueOf(etSku.getText()).trim();
        p.unit = String.valueOf(etUnit.getText()).trim();
        if (p.unit.isEmpty()) p.unit = "pcs";
        if (!uploadedBillUrl.isEmpty()) p.imageUrl = uploadedBillUrl;

        try {
            p.purchasePrice = Double.parseDouble(String.valueOf(etPurchase.getText()).trim());
            p.salePrice = Double.parseDouble(String.valueOf(etSale.getText()).trim());
            p.stockQty = Integer.parseInt(String.valueOf(etQty.getText()).trim());
            p.reorderThreshold = Integer.parseInt(String.valueOf(etReorder.getText()).trim());
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Enter valid numbers for prices & stock", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean isUpdate = (editingProduct != null);
        View btnSave = findViewById(R.id.btnSaveProduct);
        btnSave.setEnabled(false);
        repo.saveProduct(p, new KhataRepository.OnResultCallback() {
            @Override
            public void onSuccess() {
                btnSave.setEnabled(true);
                PopupHelper.showSuccessPopup(
                    AddEditProductActivity.this,
                    isUpdate ? "Updated" : "Success",
                    isUpdate ? "Updated Successfully!" : "Inventory Item Added Successfully!",
                    () -> finish()
                );
            }

            @Override
            public void onError(Exception e) {
                btnSave.setEnabled(true);
                Toast.makeText(AddEditProductActivity.this, "Error saving product: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmDelete() {
        if (editingProduct == null) return;
        new MaterialAlertDialogBuilder(this)
            .setTitle("Delete Product?")
            .setMessage("Remove \"" + editingProduct.name + "\" from inventory?")
            .setPositiveButton("Delete", (d, w) -> repo.deleteProduct(editingProduct.id, new KhataRepository.OnResultCallback() {
                @Override
                public void onSuccess() {
                    PopupHelper.showSuccessPopup(
                        AddEditProductActivity.this,
                        "Deleted",
                        "Deleted Successfully!",
                        () -> finish()
                    );
                }

                @Override
                public void onError(Exception e) {
                    Toast.makeText(AddEditProductActivity.this, "Error deleting product: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }))
            .setNegativeButton("Cancel", null)
            .show();
    }
}
