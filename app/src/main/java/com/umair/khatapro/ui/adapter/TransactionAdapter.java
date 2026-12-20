package com.umair.khatapro.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.TransactionEntry;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.VH> {

    public interface OnTransactionLongClick {
        void onLongClick(TransactionEntry tx);
    }

    private final List<TransactionEntry> items = new ArrayList<>();
    private final String currency;
    private final OnTransactionLongClick longClickListener;

    public TransactionAdapter(String currency, OnTransactionLongClick longClickListener) {
        this.currency = currency;
        this.longClickListener = longClickListener;
    }

    public void submitList(List<TransactionEntry> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_transaction, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        TransactionEntry tx = items.get(pos);
        String note = (tx.note == null || tx.note.isEmpty())
            ? (tx.isUdhaar() ? "Udhaar Given" : "Payment Received")
            : tx.note;
        h.tvNote.setText(note);
        h.tvDate.setText(FormatUtil.dateTime(tx.createdAt));

        if (tx.source != null && !"KEYPAD".equalsIgnoreCase(tx.source)) {
            h.tvBadge.setVisibility(View.VISIBLE);
            h.tvBadge.setText(tx.source.toUpperCase());
        } else if ("PENDING".equals(tx.syncStatus)) {
            h.tvBadge.setVisibility(View.VISIBLE);
            h.tvBadge.setText("QUEUED");
        } else {
            h.tvBadge.setVisibility(View.GONE);
        }

        if (tx.isUdhaar()) {
            h.ivIcon.setImageResource(R.drawable.ic_arrow_up);
            h.ivIcon.setBackgroundResource(R.drawable.bg_pill_red);
            h.tvAmount.setText("+ " + FormatUtil.money(currency, tx.amount));
            h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_red));
        } else {
            h.ivIcon.setImageResource(R.drawable.ic_arrow_down);
            h.ivIcon.setBackgroundResource(R.drawable.bg_pill_green);
            h.tvAmount.setText("− " + FormatUtil.money(currency, tx.amount));
            h.tvAmount.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.income_green));
        }
        h.tvRunning.setText("Bal: " + FormatUtil.money(currency, tx.runningBalance));

        h.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) longClickListener.onLongClick(tx);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvNote, tvDate, tvBadge, tvAmount, tvRunning;
        VH(@NonNull View v) {
            super(v);
            ivIcon = v.findViewById(R.id.ivTxIcon);
            tvNote = v.findViewById(R.id.tvTxNote);
            tvDate = v.findViewById(R.id.tvTxDate);
            tvBadge = v.findViewById(R.id.tvTxBadge);
            tvAmount = v.findViewById(R.id.tvTxAmount);
            tvRunning = v.findViewById(R.id.tvTxRunning);
        }
    }
}
