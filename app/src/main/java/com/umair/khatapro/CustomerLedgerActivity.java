package com.umair.khatapro;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.TransactionEntry;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.adapter.TransactionAdapter;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PdfExportHelper;
import com.umair.khatapro.util.PopupHelper;
import com.umair.khatapro.util.ShareHelper;
import java.io.File;
import java.util.List;

public class CustomerLedgerActivity extends BaseActivity {

    private KhataRepository repo;
    private String customerId;
    private Customer customer;
    private List<TransactionEntry> transactions;
    private TransactionAdapter adapter;

    private TextView tvName, tvPhone, tvRisk, tvBalance, tvBalLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_ledger);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.ledgerHeader));
        InsetsHelper.applyNavBarPadding(findViewById(R.id.ledgerBottomBar));

        repo = KhataRepository.getInstance(this);
        customerId = getIntent().getStringExtra("customer_id");
        if (customerId == null) {
            finish();
            return;
        }

        tvName = findViewById(R.id.tvLedgerCustName);
        tvPhone = findViewById(R.id.tvLedgerCustPhone);
        tvRisk = findViewById(R.id.tvLedgerRiskBadge);
        tvBalance = findViewById(R.id.tvLedgerBalance);
        tvBalLabel = findViewById(R.id.tvLedgerBalLabel);

        RecyclerView rv = findViewById(R.id.rvLedgerTx);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(repo.getSession().getCurrency(), tx -> {
            new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Transaction?")
                .setMessage("Remove this entry of " + FormatUtil.money(repo.getSession().getCurrency(), tx.amount) + "?")
                .setPositiveButton("Delete", (d, w) -> repo.deleteTransaction(tx.id, customerId, new KhataRepository.OnResultCallback() {
                    @Override
                    public void onSuccess() {
                        loadData();
                        PopupHelper.showSuccessPopup(
                            CustomerLedgerActivity.this,
                            "Deleted",
                            "Deleted Successfully!"
                        );
                    }

                    @Override
                    public void onError(Exception e) {
                        Toast.makeText(CustomerLedgerActivity.this, "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }))
                .setNegativeButton("Cancel", null)
                .show();
        });
        rv.setAdapter(adapter);

        findViewById(R.id.btnLedgerBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnGiveUdhaar).setOnClickListener(v -> openAddTx(TransactionEntry.TYPE_UDHAAR));
        findViewById(R.id.btnGotPayment).setOnClickListener(v -> openAddTx(TransactionEntry.TYPE_PAYMENT));
        findViewById(R.id.btnLedgerPdf).setOnClickListener(v -> exportPdf());
        findViewById(R.id.btnLedgerWhatsApp).setOnClickListener(v -> sendWhatsAppReminder());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    private void loadData() {
        customer = repo.getDb().getCustomerById(customerId);
        if (customer == null) {
            finish();
            return;
        }
        String curr = repo.getSession().getCurrency();
        tvName.setText(customer.name);
        tvPhone.setText(customer.phone == null || customer.phone.isEmpty() ? "No phone added" : customer.phone);
        tvRisk.setText(customer.riskLevel + " RISK");

        if (customer.balance > 0) {
            tvBalLabel.setText("Net Receivable (Customer Owes)");
            tvBalance.setText(FormatUtil.money(curr, customer.balance));
        } else if (customer.balance < 0) {
            tvBalLabel.setText("Advance Paid");
            tvBalance.setText(FormatUtil.money(curr, Math.abs(customer.balance)));
        } else {
            tvBalLabel.setText("Account Settled");
            tvBalance.setText(FormatUtil.money(curr, 0));
        }

        transactions = repo.getDb().getTransactionsForCustomer(customerId);
        adapter.submitList(transactions);
    }

    private void openAddTx(String type) {
        Intent i = new Intent(this, AddTransactionActivity.class);
        i.putExtra("customer_id", customerId);
        i.putExtra("tx_type", type);
        startActivity(i);
    }

    private void exportPdf() {
        if (customer == null) return;
        try {
            File pdf = PdfExportHelper.exportCustomerLedger(this, customer, transactions);
            ShareHelper.sharePdfFile(this, pdf, customer.name + " Khata Statement");
        } catch (Exception e) {
            Toast.makeText(this, "PDF Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void sendWhatsAppReminder() {
        if (customer == null) return;
        String curr = repo.getSession().getCurrency();
        String shop = repo.getSession().getShopName();
        String msg;
        if (customer.balance > 0) {
            msg = "Assalam-o-Alaikum " + customer.name + ",\n"
                + "Gentle reminder from *" + shop + "*: Your pending udhaar balance is *"
                + FormatUtil.money(curr, customer.balance) + "*.\n"
                + "Kindly clear it at your earliest convenience. JazakAllah!\n(Sent via KhataPro)";
        } else {
            msg = "Assalam-o-Alaikum " + customer.name + ",\n"
                + "Thank you! Your account at *" + shop + "* is currently settled.\n(Sent via KhataPro)";
        }
        ShareHelper.shareWhatsAppText(this, customer.phone, msg);
    }
}
