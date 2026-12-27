package com.umair.khatapro.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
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
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.umair.khatapro.CustomerLedgerActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.adapter.CustomerAdapter;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PopupHelper;
import com.umair.khatapro.util.ThemeHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomersFragment extends Fragment {

    private KhataRepository repo;
    private CustomerAdapter adapter;
    private List<Customer> allCustomers = new ArrayList<>();
    private String currentQuery = "";
    private int currentFilter = R.id.chipCustAll;
    private TextView tvSummary, tvStatTotal, tvStatOwes, tvStatRisk;
    private View emptyState;
    private boolean firstBind = true;
    private RecyclerView rvCustomers;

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
        tvStatTotal = v.findViewById(R.id.tvCustStatTotal);
        tvStatOwes = v.findViewById(R.id.tvCustStatOwes);
        tvStatRisk = v.findViewById(R.id.tvCustStatRisk);
        emptyState = v.findViewById(R.id.emptyCustomers);

        ImageButton btnCustTheme = v.findViewById(R.id.btnCustTheme);
        ThemeHelper.updateThemeButton(btnCustTheme, requireContext());
        btnCustTheme.setOnClickListener(x -> ThemeHelper.showThemeMenu(requireContext(), x));

        rvCustomers = v.findViewById(R.id.rvCustomers);
        rvCustomers.setLayoutManager(new LinearLayoutManager(requireContext()));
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
        rvCustomers.setAdapter(adapter);

        EditText etSearch = v.findViewById(R.id.etSearchCustomer);
        ImageButton btnClear = v.findViewById(R.id.btnClearCustSearch);
        btnClear.setOnClickListener(x -> etSearch.setText(""));
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                btnClear.setVisibility(currentQuery.isEmpty() ? View.GONE : View.VISIBLE);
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

        v.findViewById(R.id.pillCustStatAll).setOnClickListener(x -> chipGroup.check(R.id.chipCustAll));
        v.findViewById(R.id.pillCustStatOwes).setOnClickListener(x -> chipGroup.check(R.id.chipCustOwes));
        v.findViewById(R.id.pillCustStatRisk).setOnClickListener(x -> chipGroup.check(R.id.chipCustOverdue));

        v.findViewById(R.id.fabAddCustomer).setOnClickListener(x -> showCustomerDialog(null));

        repo.getCustomers().observe(getViewLifecycleOwner(), list -> {
            allCustomers = list != null ? list : new ArrayList<>();
            double totalRec = 0;
            int owesCount = 0;
            int riskCount = 0;
            for (Customer c : allCustomers) {
                if (c.balance > 0) {
                    totalRec += c.balance;
                    owesCount++;
                    if ("HIGH".equals(c.riskLevel)) riskCount++;
                }
            }
            tvSummary.setText("Receivable: " + FormatUtil.money(repo.getSession().getCurrency(), totalRec));
            tvStatTotal.setText(String.valueOf(allCustomers.size()));
            tvStatOwes.setText(String.valueOf(owesCount));
            tvStatRisk.setText(String.valueOf(riskCount));
            applyFilter();
            if (firstBind && rvCustomers != null) {
                firstBind = false;
                rvCustomers.scheduleLayoutAnimation();
            }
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
        float d = getResources().getDisplayMetrics().density;
        LinearLayout layout = new LinearLayout(requireContext());
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding((int) (20 * d), (int) (12 * d), (int) (20 * d), (int) (4 * d));

        TextInputLayout tilName = new TextInputLayout(requireContext(), null, com.google.android.material.R.attr.textInputOutlinedStyle);
        tilName.setHint("Customer Name *");
        tilName.setBoxCornerRadii(12 * d, 12 * d, 12 * d, 12 * d);
        TextInputEditText etName = new TextInputEditText(requireContext());
        if (isEdit) etName.setText(existing.name);
        tilName.addView(etName);
        layout.addView(tilName);

        TextInputLayout tilPhone = new TextInputLayout(requireContext(), null, com.google.android.material.R.attr.textInputOutlinedStyle);
        tilPhone.setHint("Phone Number (WhatsApp reminders)");
        tilPhone.setBoxCornerRadii(12 * d, 12 * d, 12 * d, 12 * d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = (int) (10 * d);
        tilPhone.setLayoutParams(lp);
        TextInputEditText etPhone = new TextInputEditText(requireContext());
        etPhone.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        if (isEdit) etPhone.setText(existing.phone);
        tilPhone.addView(etPhone);
        layout.addView(tilPhone);

        TextInputLayout tilAddr = new TextInputLayout(requireContext(), null, com.google.android.material.R.attr.textInputOutlinedStyle);
        tilAddr.setHint("Address / Area (optional)");
        tilAddr.setBoxCornerRadii(12 * d, 12 * d, 12 * d, 12 * d);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp2.topMargin = (int) (10 * d);
        tilAddr.setLayoutParams(lp2);
        TextInputEditText etAddr = new TextInputEditText(requireContext());
        if (isEdit) etAddr.setText(existing.address);
        tilAddr.addView(etAddr);
        layout.addView(tilAddr);

        new MaterialAlertDialogBuilder(requireContext())
            .setTitle(isEdit ? "Edit Customer" : "Add New Customer")
            .setView(layout)
            .setPositiveButton(isEdit ? "Update" : "Save", (dialog, w) -> {
                String name = String.valueOf(etName.getText()).trim();
                if (name.isEmpty()) {
                    Toast.makeText(requireContext(), "Customer name is required", Toast.LENGTH_SHORT).show();
                    return;
                }
                Customer c = isEdit ? existing : new Customer();
                c.name = name;
                c.phone = String.valueOf(etPhone.getText()).trim();
                c.address = String.valueOf(etAddr.getText()).trim();
                c.syncStatus = "PENDING";
                repo.saveCustomer(c, new KhataRepository.OnResultCallback() {
                    @Override
                    public void onSuccess() {
                        if (!isAdded()) return;
                        PopupHelper.showSuccessPopup(
                            requireContext(),
                            isEdit ? "Updated" : "Success",
                            isEdit ? "Updated Successfully!" : "Khata Added Successfully!"
                        );
                    }

                    @Override
                    public void onError(Exception e) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Error saving customer: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void confirmDeleteCustomer(Customer customer) {
        new MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Customer?")
            .setMessage("Remove \"" + customer.name + "\" and all their ledger transactions?")
            .setPositiveButton("Delete", (d, w) -> repo.deleteCustomer(customer.id, new KhataRepository.OnResultCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    PopupHelper.showSuccessPopup(
                        requireContext(),
                        "Deleted",
                        "Deleted Successfully!"
                    );
                }

                @Override
                public void onError(Exception e) {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), "Delete failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }))
            .setNegativeButton("Cancel", null)
            .show();
    }
}
