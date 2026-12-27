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
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.AddEditProductActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.adapter.ProductAdapter;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PopupHelper;
import com.umair.khatapro.util.ThemeHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryFragment extends Fragment {

    private KhataRepository repo;
    private ProductAdapter adapter;
    private List<Product> allProducts = new ArrayList<>();
    private String currentQuery = "";
    private int currentFilter = R.id.chipInvAll;
    private TextView tvSummary, tvStatTotal, tvStatLow, tvStatValue;
    private View emptyState;
    private boolean firstBind = true;
    private RecyclerView rvProducts;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inventory, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        repo = KhataRepository.getInstance(requireContext());
        InsetsHelper.applyStatusBarPadding(v.findViewById(R.id.invHeader));
        tvSummary = v.findViewById(R.id.tvInvSummary);
        tvStatTotal = v.findViewById(R.id.tvInvStatTotal);
        tvStatLow = v.findViewById(R.id.tvInvStatLow);
        tvStatValue = v.findViewById(R.id.tvInvStatValue);
        emptyState = v.findViewById(R.id.emptyProducts);

        ImageButton btnInvTheme = v.findViewById(R.id.btnInvTheme);
        ThemeHelper.updateThemeButton(btnInvTheme, requireContext());
        btnInvTheme.setOnClickListener(x -> ThemeHelper.showThemeMenu(requireContext(), x));

        rvProducts = v.findViewById(R.id.rvProducts);
        rvProducts.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ProductAdapter(repo.getSession().getCurrency(), new ProductAdapter.OnProductActionListener() {
            @Override
            public void onEdit(Product product) {
                Intent i = new Intent(requireContext(), AddEditProductActivity.class);
                i.putExtra("product_id", product.id);
                startActivity(i);
            }

            @Override
            public void onDelete(Product product) {
                new MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete Product?")
                    .setMessage("Remove \"" + product.name + "\" from inventory?")
                    .setPositiveButton("Delete", (d, w) -> repo.deleteProduct(product.id, new KhataRepository.OnResultCallback() {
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
        });
        rvProducts.setAdapter(adapter);

        EditText etSearch = v.findViewById(R.id.etSearchProduct);
        ImageButton btnClear = v.findViewById(R.id.btnClearInvSearch);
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

        ChipGroup chipGroup = v.findViewById(R.id.chipGroupInvFilter);
        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                currentFilter = checkedIds.get(0);
                applyFilter();
            }
        });

        v.findViewById(R.id.pillInvStatAll).setOnClickListener(x -> chipGroup.check(R.id.chipInvAll));
        v.findViewById(R.id.pillInvStatLow).setOnClickListener(x -> chipGroup.check(R.id.chipInvLow));

        v.findViewById(R.id.fabAddProduct).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), AddEditProductActivity.class)));

        repo.getProducts().observe(getViewLifecycleOwner(), list -> {
            allProducts = list != null ? list : new ArrayList<>();
            double totalVal = 0;
            int lowCount = 0;
            for (Product p : allProducts) {
                totalVal += p.getStockValue();
                if (p.isLowStock()) lowCount++;
            }
            String formattedVal = FormatUtil.money(repo.getSession().getCurrency(), totalVal);
            tvSummary.setText("Track quantities, stock alerts & value");
            tvStatTotal.setText(String.valueOf(allProducts.size()));
            tvStatLow.setText(String.valueOf(lowCount));
            tvStatValue.setText(formattedVal);
            applyFilter();
            if (firstBind && rvProducts != null) {
                firstBind = false;
                rvProducts.scheduleLayoutAnimation();
            }
        });
    }

    private void applyFilter() {
        List<Product> filtered = new ArrayList<>();
        for (Product p : allProducts) {
            if (currentFilter == R.id.chipInvLow && !p.isLowStock()) continue;
            if (currentFilter == R.id.chipInvStaples && !"Staples".equalsIgnoreCase(p.category)) continue;
            if (currentFilter == R.id.chipInvBeverages && !"Beverages".equalsIgnoreCase(p.category)) continue;
            if (currentFilter == R.id.chipInvDairy && !"Dairy".equalsIgnoreCase(p.category)) continue;

            if (!currentQuery.isEmpty()) {
                boolean matchName = p.name.toLowerCase(Locale.ROOT).contains(currentQuery);
                boolean matchCat = p.category != null && p.category.toLowerCase(Locale.ROOT).contains(currentQuery);
                boolean matchSku = p.sku != null && p.sku.toLowerCase(Locale.ROOT).contains(currentQuery);
                if (!matchName && !matchCat && !matchSku) continue;
            }
            filtered.add(p);
        }
        adapter.submitList(filtered);
        if (emptyState != null) {
            emptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        }
    }
}
