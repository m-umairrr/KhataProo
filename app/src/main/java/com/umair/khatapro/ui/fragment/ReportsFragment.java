package com.umair.khatapro.ui.fragment;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.umair.khatapro.CustomerLedgerActivity;
import com.umair.khatapro.R;
import com.umair.khatapro.StorageHelper;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.repository.KhataRepository;
import com.umair.khatapro.ui.view.ExpensePieChartView;
import com.umair.khatapro.ui.view.RevenueChartView;
import com.umair.khatapro.util.FormatUtil;
import com.umair.khatapro.util.InsetsHelper;
import com.umair.khatapro.util.PdfExportHelper;
import com.umair.khatapro.util.ShareHelper;
import com.umair.khatapro.util.ThemeHelper;
import java.io.File;

public class ReportsFragment extends Fragment {

    private KhataRepository repo;
    private DashboardSummary latestSummary;

    private TextView tvMonthSales, tvMonthExpenses, tvMonthProfit, tvSlowStock, tvMarginPill;
    private LinearLayout topDebtorsContainer;
    private RevenueChartView barChart;
    private ExpensePieChartView pieChart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        repo = KhataRepository.getInstance(requireContext());
        InsetsHelper.applyStatusBarPadding(v.findViewById(R.id.repHeader));

        ImageButton btnRepTheme = v.findViewById(R.id.btnRepTheme);
        ThemeHelper.updateThemeButton(btnRepTheme, requireContext());
        btnRepTheme.setOnClickListener(x -> ThemeHelper.showThemeMenu(requireContext(), x));

        tvMonthSales = v.findViewById(R.id.tvRepMonthSales);
        tvMonthExpenses = v.findViewById(R.id.tvRepMonthExpenses);
        tvMonthProfit = v.findViewById(R.id.tvRepMonthProfit);
        tvSlowStock = v.findViewById(R.id.tvRepSlowStock);
        tvMarginPill = v.findViewById(R.id.tvRepMarginPill);
        topDebtorsContainer = v.findViewById(R.id.containerTopDebtors);
        barChart = v.findViewById(R.id.repBarChart);
        pieChart = v.findViewById(R.id.repPieChart);

        v.findViewById(R.id.btnExportReportPdf).setOnClickListener(x -> exportAndSharePdf());
        v.findViewById(R.id.btnUploadReportCloud).setOnClickListener(x -> uploadReportToFirebase());

        repo.getSummary().observe(getViewLifecycleOwner(), s -> {
            latestSummary = s;
            bindSummary(s);
        });
    }

    private void bindSummary(DashboardSummary s) {
        if (s == null || !isAdded()) return;
        String curr = repo.getSession().getCurrency();
        tvMonthSales.setText(FormatUtil.money(curr, s.monthSales));
        tvMonthExpenses.setText(FormatUtil.money(curr, s.monthExpenses));
        tvMonthProfit.setText(FormatUtil.money(curr, s.monthProfit));
        if (tvMarginPill != null) {
            if (s.monthSales > 0) {
                int margin = (int) Math.round((s.monthProfit / s.monthSales) * 100.0);
                tvMarginPill.setVisibility(View.VISIBLE);
                tvMarginPill.setText("● Net Margin: " + margin + "%");
            } else {
                tvMarginPill.setVisibility(View.GONE);
            }
        }
        barChart.setData(s.last7DaysSales, s.last7DaysExpenses, s.last7DaysLabels);
        pieChart.setData(s.expensesByCategory);

        // Structured clickable Top Debtors cards
        topDebtorsContainer.removeAllViews();
        if (s.topDebtors.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("All customer khatas are settled!");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
            empty.setPadding(8, 12, 8, 12);
            topDebtorsContainer.addView(empty);
        } else {
            LayoutInflater inflater = LayoutInflater.from(requireContext());
            int[] bgs = {R.color.avatar_bg_1, R.color.avatar_bg_2, R.color.avatar_bg_3, R.color.avatar_bg_4, R.color.avatar_bg_5};
            int[] fgs = {R.color.avatar_fg_1, R.color.avatar_fg_2, R.color.avatar_fg_3, R.color.avatar_fg_4, R.color.avatar_fg_5};
            int idx = 0;
            for (Customer c : s.topDebtors) {
                View card = inflater.inflate(R.layout.item_customer, topDebtorsContainer, false);
                View actionRow = card.findViewById(R.id.customerActionRow);
                if (actionRow != null) actionRow.setVisibility(View.GONE);
                TextView tvAvatar = card.findViewById(R.id.tvCustAvatar);
                TextView tvName = card.findViewById(R.id.tvCustName);
                TextView tvPhone = card.findViewById(R.id.tvCustPhone);
                TextView tvRisk = card.findViewById(R.id.tvCustRiskPill);
                TextView tvBal = card.findViewById(R.id.tvCustBalance);
                TextView tvHint = card.findViewById(R.id.tvCustBalanceHint);

                tvAvatar.setText(c.getInitials());
                tvAvatar.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), bgs[idx % bgs.length])));
                tvAvatar.setTextColor(ContextCompat.getColor(requireContext(), fgs[idx % fgs.length]));
                idx++;

                tvName.setText(c.name);
                tvPhone.setText(c.daysSinceLastPayment + " days since payment");
                tvBal.setText(FormatUtil.money(curr, c.balance));
                tvBal.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger_red));
                tvHint.setText("Receivable");

                tvRisk.setVisibility(View.VISIBLE);
                tvRisk.setText(c.riskLevel + " RISK");
                if ("HIGH".equals(c.riskLevel)) {
                    tvRisk.setBackgroundResource(R.drawable.bg_pill_red);
                    tvRisk.setTextColor(ContextCompat.getColor(requireContext(), R.color.danger_dark));
                } else if ("MEDIUM".equals(c.riskLevel)) {
                    tvRisk.setBackgroundResource(R.drawable.bg_pill_amber);
                    tvRisk.setTextColor(ContextCompat.getColor(requireContext(), R.color.accent_gold_dark));
                } else {
                    tvRisk.setBackgroundResource(R.drawable.bg_pill_green);
                    tvRisk.setTextColor(ContextCompat.getColor(requireContext(), R.color.primary_dark));
                }

                card.setOnClickListener(v -> {
                    Intent i = new Intent(requireContext(), CustomerLedgerActivity.class);
                    i.putExtra("customer_id", c.id);
                    startActivity(i);
                });
                topDebtorsContainer.addView(card);
            }
        }

        if (s.slowMovingProducts.isEmpty()) {
            tvSlowStock.setText("No slow-moving stock detected. Great turnover!");
        } else {
            StringBuilder sb = new StringBuilder();
            for (Product p : s.slowMovingProducts) {
                sb.append("•  ").append(p.name)
                    .append("  —  ").append(p.stockQty).append(" ").append(p.unit)
                    .append(" (").append((int) p.soldLast30Days).append(" sold in 30d)\n");
            }
            tvSlowStock.setText(sb.toString().trim());
        }
    }

    private void exportAndSharePdf() {
        if (latestSummary == null) return;
        try {
            File pdf = PdfExportHelper.exportBusinessReport(requireContext(), latestSummary);
            ShareHelper.sharePdfFile(requireContext(), pdf, "KhataPro Business Report");
        } catch (Exception e) {
            Toast.makeText(requireContext(), "PDF error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void uploadReportToFirebase() {
        if (latestSummary == null) return;
        try {
            File pdf = PdfExportHelper.exportBusinessReport(requireContext(), latestSummary);
            StorageHelper.uploadPdfFile(requireContext(), Uri.fromFile(pdf),
                "report_" + System.currentTimeMillis() + ".pdf",
                new StorageHelper.OnStorageCallback() {
                    @Override public void onProgress(int percent) {}
                    @Override public void onSuccess(String urlOrPath, boolean uploadedToCloud) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(),
                            uploadedToCloud ? "Report uploaded to Firebase Storage!" : "Report saved locally (connect Firebase to upload).",
                            Toast.LENGTH_LONG).show();
                    }
                    @Override public void onError(String message) {
                        if (!isAdded()) return;
                        Toast.makeText(requireContext(), "Upload failed: " + message, Toast.LENGTH_LONG).show();
                    }
                });
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
