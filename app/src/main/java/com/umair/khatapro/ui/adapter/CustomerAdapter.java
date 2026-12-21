package com.umair.khatapro.ui.adapter;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.umair.khatapro.R;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;

public class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.VH> {

    public interface OnCustomerActionListener {
        void onClick(Customer customer);
        void onEdit(Customer customer);
        void onDelete(Customer customer);
    }

    private static final int[] AVATAR_BGS = {
        R.color.avatar_bg_1, R.color.avatar_bg_2, R.color.avatar_bg_3,
        R.color.avatar_bg_4, R.color.avatar_bg_5, R.color.avatar_bg_6
    };
    private static final int[] AVATAR_FGS = {
        R.color.avatar_fg_1, R.color.avatar_fg_2, R.color.avatar_fg_3,
        R.color.avatar_fg_4, R.color.avatar_fg_5, R.color.avatar_fg_6
    };

    private final List<Customer> items = new ArrayList<>();
    private final String currency;
    private final OnCustomerActionListener listener;

    public CustomerAdapter(String currency, OnCustomerActionListener listener) {
        this.currency = currency;
        this.listener = listener;
    }

    public void submitList(List<Customer> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_customer, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        Customer c = items.get(pos);
        h.tvAvatar.setText(c.getInitials());
        int paletteIdx = Math.abs((c.name != null ? c.name.hashCode() : pos)) % AVATAR_BGS.length;
        h.tvAvatar.setBackgroundTintList(ColorStateList.valueOf(
            ContextCompat.getColor(h.itemView.getContext(), AVATAR_BGS[paletteIdx])));
        h.tvAvatar.setTextColor(ContextCompat.getColor(h.itemView.getContext(), AVATAR_FGS[paletteIdx]));

        h.tvName.setText(c.name);
        h.tvPhone.setText(c.phone == null || c.phone.isEmpty() ? "No phone" : c.phone);

        if (c.balance > 0) {
            h.tvBalance.setText(FormatUtil.money(currency, c.balance));
            h.tvBalance.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_red));
            h.tvHint.setText("Owes you");
        } else if (c.balance < 0) {
            h.tvBalance.setText(FormatUtil.money(currency, Math.abs(c.balance)));
            h.tvBalance.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.income_green));
            h.tvHint.setText("Advance");
        } else {
            h.tvBalance.setText(FormatUtil.money(currency, 0));
            h.tvBalance.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.text_muted));
            h.tvHint.setText("Settled");
        }

        if ("HIGH".equals(c.riskLevel) && c.balance > 0) {
            h.tvRisk.setVisibility(View.VISIBLE);
            h.tvRisk.setText("HIGH RISK • " + c.daysSinceLastPayment + "d");
            h.tvRisk.setBackgroundResource(R.drawable.bg_pill_red);
            h.tvRisk.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.danger_dark));
        } else if ("MEDIUM".equals(c.riskLevel) && c.balance > 0) {
            h.tvRisk.setVisibility(View.VISIBLE);
            h.tvRisk.setText("OVERDUE • " + c.daysSinceLastPayment + "d");
            h.tvRisk.setBackgroundResource(R.drawable.bg_pill_amber);
            h.tvRisk.setTextColor(ContextCompat.getColor(h.itemView.getContext(), R.color.accent_gold_dark));
        } else {
            h.tvRisk.setVisibility(View.GONE);
        }

        h.itemView.setOnClickListener(v -> listener.onClick(c));
        h.btnEdit.setOnClickListener(v -> listener.onEdit(c));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvAvatar, tvName, tvPhone, tvRisk, tvBalance, tvHint;
        View btnEdit, btnDelete;
        VH(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvCustAvatar);
            tvName = v.findViewById(R.id.tvCustName);
            tvPhone = v.findViewById(R.id.tvCustPhone);
            tvRisk = v.findViewById(R.id.tvCustRiskPill);
            tvBalance = v.findViewById(R.id.tvCustBalance);
            tvHint = v.findViewById(R.id.tvCustBalanceHint);
            btnEdit = v.findViewById(R.id.btnCustEdit);
            btnDelete = v.findViewById(R.id.btnCustDelete);
        }
    }
}
