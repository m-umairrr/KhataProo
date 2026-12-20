package com.umair.khatapro.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;

public class ExpenseAdapter extends RecyclerView.Adapter<ExpenseAdapter.VH> {

    public interface OnExpenseLongClick {
        void onLongClick(Expense expense);
    }

    private final List<Expense> items = new ArrayList<>();
    private final String currency;
    private final OnExpenseLongClick longClick;

    public ExpenseAdapter(String currency, OnExpenseLongClick longClick) {
        this.currency = currency;
        this.longClick = longClick;
    }

    public void submitList(List<Expense> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_expense, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Expense e = items.get(pos);
        h.tvTitle.setText(e.title);
        String cloud = (e.receiptUrl != null && !e.receiptUrl.isEmpty()) ? "  •  Receipt" : "";
        h.tvMeta.setText(e.category + "  •  " + FormatUtil.date(e.createdAt) + cloud);
        h.tvAmount.setText("− " + FormatUtil.money(currency, e.amount));
        h.itemView.setOnLongClickListener(v -> {
            if (longClick != null) longClick.onLongClick(e);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvTitle, tvMeta, tvAmount;
        VH(@NonNull View v) {
            super(v);
            tvTitle = v.findViewById(R.id.tvExpTitle);
            tvMeta = v.findViewById(R.id.tvExpMeta);
            tvAmount = v.findViewById(R.id.tvExpAmount);
        }
    }
}
