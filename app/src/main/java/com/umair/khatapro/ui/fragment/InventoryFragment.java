package com.umair.khatapro.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class InventoryFragment extends Fragment {

    private KhataRepository repo;
    private ProductAdapter adapter;
    private List<Product> allProducts = new ArrayList<>();
    private String currentQuery = "";
    private int currentFilter = R.id.chipInvAll;
    private TextView tvSummary;
    private View emptyState;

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
        emptyState = v.findViewById(R.id.emptyProducts);

        RecyclerView rv = v.findViewById(R.id.rvProducts);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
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
                    .setPositiveButton("Delete", (d, w) -> {
                        repo.deleteProduct(product.id);
                        Toast.makeText(requireContext(), product.name + " deleted", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            }
        });
        rv.setAdapter(adapter);

        EditText etSearch = v.findViewById(R.id.etSearchProduct);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                currentQuery = s.toString().trim().toLowerCase(Locale.ROOT);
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
            tvSummary.setText(allProducts.size() + " items  •  " + lowCount + " low  •  Value "
                + FormatUtil.money(repo.getSession().getCurrency(), totalVal));
            applyFilter();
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
