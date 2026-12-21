package com.umair.khatapro.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.CustomerLedgerActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.adapter.CustomerAdapter;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomersFragment extends Fragment {

    private KhataRepository repo;
    private CustomerAdapter adapter;
    private List<Customer> allCustomers = new ArrayList<>();
    private String currentQuery = "";
    private int currentFilter = R.id.chipCustAll;
    private TextView tvSummary;
    private View emptyState;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_customers, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        repo = KhataRepository.getInstance(requireContext());
        InsetsHelper.applyStatusBarPadding(v.findViewById(R.id.custHeader));
        tvSummary = v.findViewById(R.id.tvCustTotalSummary);
        emptyState = v.findViewById(R.id.emptyCustomers);

        RecyclerView rv = v.findViewById(R.id.rvCustomers);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new CustomerAdapter(repo.getSession().getCurrency(), new CustomerAdapter.OnCustomerActionListener() {
            @Override
            public void onClick(Customer customer) {
                Intent i = new Intent(requireContext(), CustomerLedgerActivity.class);
                i.putExtra("customer_id", customer.id);
                startActivity(i);
            }

            @Override
            public void onEdit(Customer customer) {
                showCustomerDialog(customer);
            }

            @Override
            public void onDelete(Customer customer) {
                confirmDeleteCustomer(customer);
            }
        });
        rv.setAdapter(adapter);

        EditText etSearch = v.findViewById(R.id.etSearchCustomer);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilter();
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        ChipGroup chipGroup = v.findViewById(R.id.chipGroupCustFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                currentFilter = checkedIds.get(0);
                applyFilter();
            }
        });

        v.findViewById(R.id.fabAddCustomer).setOnClickListener(x -> showCustomerDialog(null));

        repo.getCustomers().observe(getViewLifecycleOwner(), list -> {
            allCustomers = list != null ? list : new ArrayList<>();
            double totalRec = 0;
            for (Customer c : allCustomers) {
                if (c.balance > 0) totalRec += c.balance;
            }
            tvSummary.setText("Receivable: " + FormatUtil.money(repo.getSession().getCurrency(), totalRec)
                + "  •  " + allCustomers.size() + " customers");
            applyFilter();
        });
    }

    private void applyFilter() {
        List<Customer> filtered = new ArrayList<>();
        for (Customer c : allCustomers) {
            if (currentFilter == R.id.chipCustOwes && c.balance <= 0) continue;
            if (currentFilter == R.id.chipCustOverdue && !("HIGH".equals(c.riskLevel) && c.balance > 0)) continue;
            if (currentFilter == R.id.chipCustSettled && c.balance != 0) continue;
            if (!currentQuery.isEmpty()) {
                boolean matchName = c.name.toLowerCase(Locale.ROOT).contains(currentQuery);
                boolean matchPhone = c.phone != null && c.phone.toLowerCase(Locale.ROOT).contains(currentQuery);
                if (!matchName && !matchPhone) continue;
            }
            filtered.add(c);
        }
        adapter.submitList(filtered);
        if (emptyState != null) {
            emptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }

    private void showCustomerDialog(@Nullable Customer existing) {
        boolean isEdit = (existing != null);
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(48, 24, 48, 8);

        EditText etName = new EditText(requireContext());
        etName.setHint("Customer Name *");
        if (isEdit) etName.setText(existing.name);
        layout.addView(etName);

        EditText etPhone = new EditText(requireContext());
        etPhone.setHint("Phone Number (for WhatsApp reminders)");
        etPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        if (isEdit) etPhone.setText(existing.phone);
        layout.addView(etPhone);

        EditText etAddr = new EditText(requireContext());
        etAddr.setHint("Address / Area (optional)");
        if (isEdit) etAddr.setText(existing.address);
        layout.addView(etAddr);

        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(isEdit ? "Edit Customer" : "Add New Customer")
            .setView(layout)
            .setPositiveButton(isEdit ? "Update" : "Save", (d, w) -> {
                String name = etName.getText().toString().trim();
                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Customer name is required", Toast.LENGTH_SHORT).show();
                    return;
                }
                Customer c = isEdit ? existing : new Customer();
                c.name = name;
                c.phone = etPhone.getText().toString().trim();
                c.address = etAddr.getText().toString().trim();
                c.syncStatus = "PENDING";
                repo.saveCustomer(c);
                Toast.makeText(requireContext(),
                    isEdit ? name + " updated!" : name + " added to Khata!",
                    Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void confirmDeleteCustomer(Customer customer) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Customer?")
            .setMessage("Remove \"" + customer.name + "\" and all their ledger transactions?")
            .setPositiveButton("Delete", (d, w) -> {
                repo.deleteCustomer(customer.id);
                Toast.makeText(requireContext(), customer.name + " deleted", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
    }
}
