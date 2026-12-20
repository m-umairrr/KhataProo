package com.umair.khatapro;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.adapter.ExpenseAdapter;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;

public class ExpensesActivity extends BaseActivity {

    private KhataRepository repo;
    private ExpenseAdapter adapter;
    private TextView tvTotalMonth;
    private String pendingReceiptUrl = "";

    private final ActivityResultLauncher<String> pickExpenseReceipt =
        registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                StorageHelper.uploadImage(this, uri, "expense_receipts", url -> pendingReceiptUrl = url);
            }
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_expenses);

        InsetsHelper.applyStatusBarPadding(findViewById(R.id.expHeader));
        repo = KhataRepository.getInstance(this);
        tvTotalMonth = findViewById(R.id.tvExpTotalMonth);

        RecyclerView rv = findViewById(R.id.rvExpenses);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ExpenseAdapter(repo.getSession().getCurrency(), expense -> {
            new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Expense?")
                .setMessage("Remove \"" + expense.title + "\"?")
                .setPositiveButton("Delete", (d, w) -> repo.deleteExpense(expense.id))
                .setNegativeButton("Cancel", null)
                .show();
        });
        rv.setAdapter(adapter);

        findViewById(R.id.btnExpBack).setOnClickListener(v -> finish());
        findViewById(R.id.fabAddExpense).setOnClickListener(v -> showAddExpenseDialog());

        repo.getExpenses().observe(this, list -> {
            adapter.submitList(list);
            double total = 0;
            if (list != null) {
                for (Expense e : list) total += e.amount;
            }
            tvTotalMonth.setText(FormatUtil.money(repo.getSession().getCurrency(), total));
        });
    }

    private void showAddExpenseDialog() {
        pendingReceiptUrl = "";
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etTitle = new EditText(this);
        etTitle.setHint("Expense Title (e.g. Electricity Bill) *");
        layout.addView(etTitle);

        EditText etAmount = new EditText(this);
        etAmount.setHint("Amount (Rs.) *");
        etAmount.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        layout.addView(etAmount);

        Spinner spCat = new Spinner(this);
        String[] cats = {"Rent", "Electricity", "Transport", "Salary", "Supplies", "Other"};
        spCat.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, cats));
        layout.addView(spCat);

        EditText etNote = new EditText(this);
        etNote.setHint("Note (optional)");
        layout.addView(etNote);

        new MaterialAlertDialogBuilder(this)
            .setTitle("Log Shop Expense")
            .setView(layout)
            .setNeutralButton("Attach Bill", (d, w) -> pickExpenseReceipt.launch("image/*"))
            .setPositiveButton("Save", (d, w) -> {
                String title = etTitle.getText().toString().trim();
                double amount;
                try {
                    amount = Double.parseDouble(etAmount.getText().toString().trim());
                } catch (NumberFormatException e) {
                    Toast.makeText(this, "Enter valid amount", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (title.isEmpty() || amount <= 0) {
                    Toast.makeText(this, "Title & positive amount required", Toast.LENGTH_SHORT).show();
                    return;
                }
                Expense exp = new Expense();
                exp.title = title;
                exp.category = String.valueOf(spCat.getSelectedItem());
                exp.amount = amount;
                exp.note = etNote.getText().toString().trim();
                exp.receiptUrl = pendingReceiptUrl;
                exp.createdAt = System.currentTimeMillis();
                repo.saveExpense(exp);
                Toast.makeText(this, "Expense logged!", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
