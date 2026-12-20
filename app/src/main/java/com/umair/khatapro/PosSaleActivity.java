package com.umair.khatapro;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.Invoice;
import com.umair.khatapro.data.model.InvoiceItem;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PdfExportHelper;
import com.umair.khatapro.util.ShareHelper;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PosSaleActivity extends BaseActivity {

    private KhataRepository repo;
    private List<Product> products = new ArrayList<>();
    private List<Customer> customers = new ArrayList<>();
    private final Map<String, Integer> cart = new HashMap<>();

    private MaterialButtonToggleGroup payToggle;
    private Spinner spinnerCustomer;
    private TextView tvItemsCount, tvGrandTotal;
    private PosAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pos_sale);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.posHeader));
        InsetsHelper.applyNavBarPadding(findViewById(R.id.posBottomBar));

        repo = KhataRepository.getInstance(this);
        products = repo.getDb().getAllProducts();
        customers = repo.getDb().getAllCustomers();

        payToggle = findViewById(R.id.posPayModeToggle);
        spinnerCustomer = findViewById(R.id.spinnerPosCustomer);
        tvItemsCount = findViewById(R.id.tvPosItemsCount);
        tvGrandTotal = findViewById(R.id.tvPosGrandTotal);

        List<String> custNames = new ArrayList<>();
        for (Customer c : customers) custNames.add(c.name);
        spinnerCustomer.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, custNames));

        payToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            spinnerCustomer.setVisibility(checkedId == R.id.btnPosUdhaar ? View.VISIBLE : View.GONE);
        });

        RecyclerView rv = findViewById(R.id.rvPosProducts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PosAdapter();
        rv.setAdapter(adapter);

        findViewById(R.id.btnPosBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnPosCheckout).setOnClickListener(v -> checkout());
        updateTotals();
    }

    private void updateTotals() {
        int count = 0;
        double total = 0;
        for (Product p : products) {
            int q = cart.getOrDefault(p.id, 0);
            count += q;
            total += q * p.salePrice;
        }
        tvItemsCount.setText(count + " items selected");
        tvGrandTotal.setText(FormatUtil.money(repo.getSession().getCurrency(), total));
    }

    private void checkout() {
        Invoice inv = new Invoice();
        double subtotal = 0;
        for (Product p : products) {
            int q = cart.getOrDefault(p.id, 0);
            if (q > 0) {
                InvoiceItem item = new InvoiceItem(null, null, p.id, p.name, q, p.salePrice, p.purchasePrice);
                inv.items.add(item);
                subtotal += item.lineTotal;
            }
        }
        if (inv.items.isEmpty()) {
            Toast.makeText(this, "Select at least one item to bill", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean isUdhaar = (payToggle.getCheckedButtonId() == R.id.btnPosUdhaar);
        inv.paymentMode = isUdhaar ? "UDHAAR" : "CASH";
        if (isUdhaar && !customers.isEmpty()) {
            Customer c = customers.get(spinnerCustomer.getSelectedItemPosition());
            inv.customerId = c.id;
            inv.customerName = c.name;
        } else {
            inv.customerName = "Walk-in Customer";
        }
        inv.subtotal = subtotal;
        inv.discount = 0;
        inv.total = subtotal;
        inv.createdAt = System.currentTimeMillis();

        Invoice saved = repo.getDb().saveInvoiceAndDeductStock(inv);
        repo.refreshAll();
        showInvoiceReadyDialog(saved);
    }

    private void showInvoiceReadyDialog(Invoice inv) {
        String curr = repo.getSession().getCurrency();
        new MaterialAlertDialogBuilder(this)
            .setTitle("Invoice " + inv.invoiceNumber + " Created!")
            .setMessage("Billed To: " + inv.customerName
                + "\nPayment Mode: " + inv.paymentMode
                + "\nTotal: " + FormatUtil.money(curr, inv.total)
                + "\n\nInventory stock has been updated automatically.")
            .setPositiveButton("Share PDF", (d, w) -> {
                try {
                    File pdf = PdfExportHelper.exportInvoicePdf(this, inv);
                    ShareHelper.sharePdfFile(this, pdf, inv.invoiceNumber);
                } catch (Exception e) {
                    Toast.makeText(this, "PDF error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                }
                finish();
            })
            .setNeutralButton("WhatsApp", (d, w) -> {
                String msg = "*" + repo.getSession().getShopName() + "* — Invoice " + inv.invoiceNumber
                    + "\nCustomer: " + inv.customerName
                    + "\nMode: " + inv.paymentMode
                    + "\nTotal: *" + FormatUtil.money(curr, inv.total) + "*"
                    + "\nThank you for shopping! (KhataPro)";
                ShareHelper.shareWhatsAppText(this, "", msg);
                finish();
            })
            .setNegativeButton("Done", (d, w) -> finish())
            .setCancelable(false)
            .show();
    }

    class PosAdapter extends RecyclerView.Adapter<PosAdapter.VH> {
        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pos_product, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            Product p = products.get(pos);
            int q = cart.getOrDefault(p.id, 0);
            h.tvName.setText(p.name);
            h.tvPrice.setText(FormatUtil.money(repo.getSession().getCurrency(), p.salePrice)
                + "  •  " + p.stockQty + " " + p.unit + " in stock");
            h.tvQty.setText(String.valueOf(q));

            h.btnPlus.setOnClickListener(v -> {
                int cur = cart.getOrDefault(p.id, 0);
                if (cur >= p.stockQty) {
                    Toast.makeText(PosSaleActivity.this, "Max available stock reached", Toast.LENGTH_SHORT).show();
                    return;
                }
                cart.put(p.id, cur + 1);
                h.tvQty.setText(String.valueOf(cur + 1));
                updateTotals();
            });

            h.btnMinus.setOnClickListener(v -> {
                int cur = cart.getOrDefault(p.id, 0);
                if (cur > 0) {
                    cart.put(p.id, cur - 1);
                    h.tvQty.setText(String.valueOf(cur - 1));
                    updateTotals();
                }
            });
        }

        @Override public int getItemCount() { return products.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvPrice, tvQty;
            View btnPlus, btnMinus;
            VH(@NonNull View v) {
                super(v);
                tvName = v.findViewById(R.id.tvPosName);
                tvPrice = v.findViewById(R.id.tvPosPrice);
                tvQty = v.findViewById(R.id.tvPosQty);
                btnPlus = v.findViewById(R.id.btnPosPlus);
                btnMinus = v.findViewById(R.id.btnPosMinus);
            }
        }
    }
}
