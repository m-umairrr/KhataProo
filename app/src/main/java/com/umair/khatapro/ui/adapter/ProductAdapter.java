package com.umair.khatapro.ui.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.VH> {

    public interface OnProductActionListener {
        void onEdit(Product product);
        void onDelete(Product product);
    }

    private final List<Product> items = new ArrayList<>();
    private final String currency;
    private final OnProductActionListener listener;

    public ProductAdapter(String currency, OnProductActionListener listener) {
        this.currency = currency;
        this.listener = listener;
    }

    public void submitList(List<Product> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Product p = items.get(pos);
        h.tvName.setText(p.name);
        h.tvMeta.setText(p.category + "  •  Buy " + FormatUtil.money(currency, p.purchasePrice)
            + "  •  Sell " + FormatUtil.money(currency, p.salePrice));
        h.tvStock.setText(String.valueOf(p.stockQty));
        h.tvUnit.setText(p.unit);
        h.tvSkuHint.setText(p.sku != null && !p.sku.isEmpty()
            ? "SKU: " + p.sku
            : "Reorder at " + p.reorderThreshold + " " + p.unit);

        int healthyRef = Math.max(10, p.reorderThreshold * 3);
        int pct = Math.min(100, Math.max(6, (int) ((p.stockQty * 100.0) / healthyRef)));
        h.pbStock.setProgress(pct);

        int daysLeft = p.getEstimatedDaysToStockout();
        if (p.isLowStock()) {
            int color = ContextCompat.getColor(h.itemView.getContext(), R.color.danger_red);
            h.tvStock.setTextColor(color);
            h.pbStock.setProgressTintList(ColorStateList.valueOf(color));
            h.tvForecast.setBackgroundResource(R.drawable.bg_pill_red);
            h.tvForecast.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_dark));
            h.tvForecast.setText(daysLeft < 999
                ? "LOW STOCK • Out in ~" + daysLeft + " days"
                : "LOW STOCK • Reorder now");
            h.ivIcon.setBackgroundResource(R.drawable.bg_squircle_red);
            h.ivIcon.setImageTintList(ColorStateList.valueOf(color));
        } else if (daysLeft <= 14) {
            int color = ContextCompat.getColor(h.itemView.getContext(), R.color.accent_gold);
            h.tvStock.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.accent_gold_dark));
            h.pbStock.setProgressTintList(ColorStateList.valueOf(color));
            h.tvForecast.setBackgroundResource(R.drawable.bg_pill_amber);
            h.tvForecast.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.accent_gold_dark));
            h.tvForecast.setText("Forecast: ~" + daysLeft + " days stock");
            h.ivIcon.setBackgroundResource(R.drawable.bg_squircle_amber);
            h.ivIcon.setImageTintList(ColorStateList.valueOf(color));
        } else {
            int color = ContextCompat.getColor(h.itemView.getContext(), R.color.primary_green);
            h.tvStock.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.primary_dark));
            h.pbStock.setProgressTintList(ColorStateList.valueOf(color));
            h.tvForecast.setBackgroundResource(R.drawable.bg_pill_green);
            h.tvForecast.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.primary_dark));
            h.tvForecast.setText("Healthy • Margin " + FormatUtil.money(currency, p.getMarginPerUnit()));
            h.ivIcon.setBackgroundResource(R.drawable.bg_squircle_green);
            h.ivIcon.setImageTintList(ColorStateList.valueOf(color));
        }

        h.itemView.setOnClickListener(v -> listener.onEdit(p));
        h.btnEdit.setOnClickListener(v -> listener.onEdit(p));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        ProgressBar pbStock;
        TextView tvName, tvMeta, tvForecast, tvStock, tvUnit, tvSkuHint;
        View btnEdit, btnDelete;
        VH(@NonNull View v) {
            super(v);
            ivIcon = v.findViewById(R.id.ivProdIcon);
            pbStock = v.findViewById(R.id.pbProdStock);
            tvName = v.findViewById(R.id.tvProdName);
            tvMeta = v.findViewById(R.id.tvProdMeta);
            tvForecast = v.findViewById(R.id.tvProdForecast);
            tvStock = v.findViewById(R.id.tvProdStock);
            tvUnit = v.findViewById(R.id.tvProdUnit);
            tvSkuHint = v.findViewById(R.id.tvProdSkuHint);
            btnEdit = v.findViewById(R.id.btnProdEdit);
            btnDelete = v.findViewById(R.id.btnProdDelete);
        }
    }
}
