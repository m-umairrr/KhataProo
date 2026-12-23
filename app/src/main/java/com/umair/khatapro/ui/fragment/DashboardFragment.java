package com.umair.khatapro.ui.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umair.khatapro.AddEditProductActivity;
import com.umair.khatapro.AddTransactionActivity;
import com.umair.khatapro.CustomerLedgerActivity;
import com.umair.khatapro.ExpensesActivity;
import com.umair.khatapro.MainActivity;
import com.umair.khatapro.PosSaleActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.SettingsBackupActivity;
import com.umair.khatapro.data.local.SessionManager;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import com.umair.khatapro.data.remote.FirebaseSyncManager;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.view.RevenueChartView;
import com.umair.khatapro.util.BusinessAssistantEngine;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import java.util.List;

public class DashboardFragment extends Fragment {

    private KhataRepository repo;
    private SessionManager session;

    private TextView tvShopName, tvSyncPill, tvTotalUdhaar, tvHighRiskBadge;
    private TextView tvTodaySales, tvTodayExpenses, tvTodayProfit, tvStockValue, tvCustomerCount;
    private TextView tvLowStockCount, tvLowStockList;
    private ImageView ivShopLogo;
    private RevenueChartView chart;
    private LinearLayout recentContainer;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        repo = KhataRepository.getInstance(requireContext());
        session = repo.getSession();

        InsetsHelper.applyStatusBarPadding(v.findViewById(R.id.dashHeader));

        ivShopLogo = v.findViewById(R.id.ivDashShopLogo);
        tvShopName = v.findViewById(R.id.tvDashShopName);
        tvSyncPill = v.findViewById(R.id.tvDashSyncPill);
        tvTotalUdhaar = v.findViewById(R.id.tvDashTotalUdhaar);
        tvHighRiskBadge = v.findViewById(R.id.tvDashHighRiskBadge);
        tvTodaySales = v.findViewById(R.id.tvDashTodaySales);
        tvTodayExpenses = v.findViewById(R.id.tvDashTodayExpenses);
        tvTodayProfit = v.findViewById(R.id.tvDashTodayProfit);
        tvStockValue = v.findViewById(R.id.tvDashStockValue);
        tvCustomerCount = v.findViewById(R.id.tvDashCustomerCount);
        tvLowStockCount = v.findViewById(R.id.tvDashLowStockCount);
        tvLowStockList = v.findViewById(R.id.tvDashLowStockList);
        chart = v.findViewById(R.id.dashRevenueChart);
        recentContainer = v.findViewById(R.id.containerRecentActivity);

        tvShopName.setText(session.getShopName());
        if (!session.getShopLogoUrl().isEmpty()) {
            ivShopLogo.setPadding(0, 0, 0, 0);
            Glide.with(this).load(session.getShopLogoUrl()).circleCrop().into(ivShopLogo);
        }

        v.findViewById(R.id.btnDashSync).setOnClickListener(x -> triggerSync());
        v.findViewById(R.id.btnDashSettings).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), SettingsBackupActivity.class)));

        v.findViewById(R.id.pillStockValue).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_inventory);
        });
        v.findViewById(R.id.pillCustomerCount).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_customers);
        });
        v.findViewById(R.id.tvSeeAllActivity).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_customers);
        });

        v.findViewById(R.id.qaPosSale).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), PosSaleActivity.class)));
        v.findViewById(R.id.qaAddKhata).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), AddTransactionActivity.class)));
        v.findViewById(R.id.qaVoiceKhata).setOnClickListener(x -> {
            Intent i = new Intent(requireContext(), AddTransactionActivity.class);
            i.putExtra("auto_voice", true);
            startActivity(i);
        });
        v.findViewById(R.id.qaExpenses).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), ExpensesActivity.class)));
        v.findViewById(R.id.qaScanBill).setOnClickListener(x -> {
            Intent i = new Intent(requireContext(), AddEditProductActivity.class);
            i.putExtra("open_scan", true);
            startActivity(i);
        });
        v.findViewById(R.id.qaBackup).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), SettingsBackupActivity.class)));

        v.findViewById(R.id.cardSmartAssistant).setOnClickListener(x ->
            startActivity(new Intent(requireContext(), com.umair.khatapro.chatbot.ui.ChatbotActivity.class)));
        v.findViewById(R.id.cardLowStockAlert).setOnClickListener(x -> {
            if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).switchTab(R.id.nav_inventory);
        });

        repo.getSummary().observe(getViewLifecycleOwner(), this::bindSummary);
    }

    private void bindSummary(DashboardSummary s) {
        if (s == null) return;
        String curr = session.getCurrency();
        tvTotalUdhaar.setText(FormatUtil.money(curr, s.totalUdhaarReceivable));
        tvTodaySales.setText(FormatUtil.money(curr, s.todaySales));
        tvTodayExpenses.setText(FormatUtil.money(curr, s.todayExpenses));
        tvTodayProfit.setText(FormatUtil.money(curr, s.todayProfit));
        tvStockValue.setText(FormatUtil.money(curr, s.totalStockValue));
        tvCustomerCount.setText(String.valueOf(s.totalCustomers));

        if (s.highRiskCount > 0) {
            tvHighRiskBadge.setVisibility(View.VISIBLE);
            tvHighRiskBadge.setText(s.highRiskCount + " Overdue");
        } else {
            tvHighRiskBadge.setVisibility(View.GONE);
        }

        String syncLabel = session.isDemoMode()
            ? "● Local  •  " + s.pendingSyncCount + " queued"
            : (s.pendingSyncCount > 0
                ? "● " + s.pendingSyncCount + " pending sync"
                : "● Synced • " + FormatUtil.relativeTime(session.getLastSyncAt()));
        tvSyncPill.setText(syncLabel);

        chart.setData(s.last7DaysSales, s.last7DaysExpenses, s.last7DaysLabels);

        tvLowStockCount.setText(s.lowStockCount + " items");
        if (s.lowStockProducts.isEmpty()) {
            tvLowStockList.setText("All products are well stocked!");
        } else {
            StringBuilder sb = new StringBuilder();
            int lim = Math.min(4, s.lowStockProducts.size());
            for (int i = 0; i < lim; i++) {
                Product p = s.lowStockProducts.get(i);
                int days = p.getEstimatedDaysToStockout();
                sb.append("•  ").append(p.name).append("  —  ").append(p.stockQty).append(" ").append(p.unit)
                    .append(days < 999 ? "  (out in ~" + days + "d)" : "  (low)");
                if (i < lim - 1) sb.append("\n");
            }
            tvLowStockList.setText(sb.toString());
        }

        populateRecentActivity(curr);
    }

    private void populateRecentActivity(String curr) {
        if (!isAdded() || recentContainer == null) return;
        recentContainer.removeAllViews();
        List<TransactionEntry> recent = repo.getDb().getRecentTransactions(4);
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        if (recent.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No recent transactions yet. Tap Add Khata or Voice AI to record your first entry.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            empty.setTextSize(13f);
            empty.setPadding(8, 12, 8, 12);
            recentContainer.addView(empty);
            return;
        }

        for (TransactionEntry tx : recent) {
            View row = inflater.inflate(R.layout.item_transaction, recentContainer, false);
            ImageView ivIcon = row.findViewById(R.id.ivTxIcon);
            TextView tvNote = row.findViewById(R.id.tvTxNote);
            TextView tvDate = row.findViewById(R.id.tvTxDate);
            TextView tvBadge = row.findViewById(R.id.tvTxBadge);
            TextView tvAmount = row.findViewById(R.id.tvTxAmount);
            TextView tvRunning = row.findViewById(R.id.tvTxRunning);

            String title = (tx.customerName != null && !tx.customerName.isEmpty())
                ? tx.customerName : "Customer";
            tvNote.setText(title);
            String desc = (tx.note == null || tx.note.isEmpty())
                ? FormatUtil.dateTime(tx.createdAt)
                : tx.note + "  •  " + FormatUtil.relativeTime(tx.createdAt);
            tvDate.setText(desc);
            tvRunning.setText(tx.isUdhaar() ? "Udhaar given" : "Payment got");

            if (tx.source != null && !"KEYPAD".equalsIgnoreCase(tx.source)) {
                tvBadge.setVisibility(View.VISIBLE);
                tvBadge.setText(tx.source.toUpperCase());
            } else {
                tvBadge.setVisibility(View.GONE);
            }

            if (tx.isUdhaar()) {
                ivIcon.setImageResource(R.drawable.ic_arrow_up);
                ivIcon.setBackgroundResource(R.drawable.bg_squircle_red);
                tvAmount.setText("+ " + FormatUtil.money(curr, tx.amount));
                tvAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger_red));
            } else {
                ivIcon.setImageResource(R.drawable.ic_arrow_down);
                ivIcon.setBackgroundResource(R.drawable.bg_squircle_green);
                tvAmount.setText("− " + FormatUtil.money(curr, tx.amount));
                tvAmount.setTextColor(ContextCompat.getColor(requireContext(), R.color.income_green));
            }

            row.setOnClickListener(v -> {
                Intent i = new Intent(requireContext(), CustomerLedgerActivity.class);
                i.putExtra("customer_id", tx.customerId);
                startActivity(i);
            });
            recentContainer.addView(row);
        }
    }

    private void triggerSync() {
        tvSyncPill.setText("● Syncing...");
        FirebaseSyncManager.syncPendingChanges(requireContext(), (success, count, message) -> {
            if (!isAdded()) return;
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            repo.refreshAll();
        });
    }

    private void openAssistantDialog() {
        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(48, 24, 48, 12);

        EditText etQuery = new EditText(requireContext());
        etQuery.setHint("e.g. Who owes me the most?");
        box.addView(etQuery);

        TextView tvAnswer = new TextView(requireContext());
        tvAnswer.setPadding(0, 28, 0, 8);
        tvAnswer.setTextSize(13.5f);
        tvAnswer.setLineSpacing(6f, 1f);
        tvAnswer.setText(BusinessAssistantEngine.answer("", repo.getDb(), session.getCurrency()));
        box.addView(tvAnswer);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
            .setTitle("KhataPro Smart Assistant")
            .setView(box)
            .setPositiveButton("Ask", null)
            .setNeutralButton("Today's Profit", null)
            .setNegativeButton("Close", null)
            .show();

        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String ans = BusinessAssistantEngine.answer(etQuery.getText().toString(), repo.getDb(), session.getCurrency());
            tvAnswer.setText(ans);
        });
        dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            etQuery.setText("How much did I earn today?");
            tvAnswer.setText(BusinessAssistantEngine.answer("How much did I earn today?", repo.getDb(), session.getCurrency()));
        });
    }
}
