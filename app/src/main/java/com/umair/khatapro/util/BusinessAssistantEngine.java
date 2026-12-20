package com.umair.khatapro.util;

import com.umair.khatapro.data.local.KhataDatabaseHelper;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Product;
import java.util.Locale;

public class BusinessAssistantEngine {

    public static String answer(String question, KhataDatabaseHelper db, String currency) {
        if (question == null || question.trim().isEmpty()) {
            return "Ask me anything about your shop! For example:\n• \"How much did I earn today?\"\n• \"Who owes me the most?\"\n• \"Which items are low stock?\"\n• \"What are my expenses?\"";
        }
        String q = question.toLowerCase(Locale.ROOT);
        DashboardSummary s = db.getDashboardSummary();

        // Today's earnings / profit / sales
        if (containsAny(q, "earn", "profit", "kamai", "munafa", "today", "aaj", "sale", "faroqht", "sell")) {
            return "Today's Business Snapshot:\n"
                + "• Sales: " + FormatUtil.money(currency, s.todaySales) + "\n"
                + "• Expenses: " + FormatUtil.money(currency, s.todayExpenses) + "\n"
                + "• Est. Net Profit: " + FormatUtil.money(currency, s.todayProfit) + "\n\n"
                + (s.todayProfit >= 0
                    ? "Great job! Your shop is profitable today."
                    : "Note: Today's recorded expenses exceed gross margin so far.");
        }

        // Who owes me the most / debtors / udhaar
        if (containsAny(q, "owe", "most", "debt", "udhaar", "udhar", "zyada", "kis", "overdue", "risk", "recover")) {
            if (s.topDebtors.isEmpty()) {
                return "All customer khatas are settled! Total receivable is " + FormatUtil.money(currency, 0) + ".";
            }
            StringBuilder sb = new StringBuilder();
            sb.append("Total Receivable Udhaar: ").append(FormatUtil.money(currency, s.totalUdhaarReceivable))
                .append("\nHigh-Risk Overdue Accounts: ").append(s.highRiskCount).append("\n\nTop Debtors:\n");
            int idx = 1;
            for (Customer c : s.topDebtors) {
                sb.append(idx++).append(". ").append(c.name)
                    .append(" — ").append(FormatUtil.money(currency, c.balance))
                    .append(" (").append(c.riskLevel).append(" RISK, ")
                    .append(c.daysSinceLastPayment).append("d)\n");
            }
            sb.append("\nTip: Send a 1-tap WhatsApp reminder to your High-Risk accounts today.");
            return sb.toString();
        }

        // Low stock / reorder / inventory
        if (containsAny(q, "stock", "low", "khatam", "item", "product", "inventory", "maal", "reorder", "finish")) {
            if (s.lowStockProducts.isEmpty()) {
                return "All items are healthy! Total inventory value is " + FormatUtil.money(currency, s.totalStockValue) + ".";
            }
            StringBuilder sb = new StringBuilder();
            sb.append(s.lowStockCount).append(" items need reordering soon (Total Stock Value: ")
                .append(FormatUtil.money(currency, s.totalStockValue)).append("):\n\n");
            int limit = Math.min(5, s.lowStockProducts.size());
            for (int i = 0; i < limit; i++) {
                Product p = s.lowStockProducts.get(i);
                int days = p.getEstimatedDaysToStockout();
                sb.append("• ").append(p.name).append(": ").append(p.stockQty).append(" ").append(p.unit)
                    .append(days < 999 ? " (out in ~" + days + "d)" : " (low)")
                    .append("\n");
            }
            return sb.toString();
        }

        // Expenses
        if (containsAny(q, "expense", "kharcha", "cost", "rent", "bill", "electricity")) {
            StringBuilder sb = new StringBuilder();
            sb.append("Monthly Expenses: ").append(FormatUtil.money(currency, s.monthExpenses))
                .append("\nToday's Expenses: ").append(FormatUtil.money(currency, s.todayExpenses)).append("\n\n");
            if (!s.expensesByCategory.isEmpty()) {
                sb.append("Breakdown:\n");
                for (String cat : s.expensesByCategory.keySet()) {
                    sb.append("• ").append(cat).append(": ")
                        .append(FormatUtil.money(currency, s.expensesByCategory.get(cat))).append("\n");
                }
            }
            return sb.toString();
        }

        // Default full overview
        return "Here is your quick KhataPro summary:\n"
            + "• Total Udhaar Receivable: " + FormatUtil.money(currency, s.totalUdhaarReceivable) + "\n"
            + "• Today's Sales: " + FormatUtil.money(currency, s.todaySales) + "\n"
            + "• Est. Net Profit (Today): " + FormatUtil.money(currency, s.todayProfit) + "\n"
            + "• Monthly Profit: " + FormatUtil.money(currency, s.monthProfit) + "\n"
            + "• Stock Value: " + FormatUtil.money(currency, s.totalStockValue) + " (" + s.lowStockCount + " low)\n"
            + "• Pending Cloud Sync: " + s.pendingSyncCount + " items\n\n"
            + "Try asking: \"Who owes me the most?\" or \"Which items are low stock?\"";
    }

    private static boolean containsAny(String text, String... keys) {
        for (String k : keys) {
            if (text.contains(k)) return true;
        }
        return false;
    }
}
