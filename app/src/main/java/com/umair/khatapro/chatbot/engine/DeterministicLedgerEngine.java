package com.umair.khatapro.chatbot.engine;

import com.umair.khatapro.chatbot.data.LedgerDataSource;
import com.umair.khatapro.chatbot.model.ActionCard;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.model.MetricCard;
import com.umair.khatapro.chatbot.model.ParsedIntent;
import com.umair.khatapro.chatbot.model.SourceChip;
import com.umair.khatapro.chatbot.security.PrivacyRedactor;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Source of Truth for ALL monetary calculations in the KhataPro AI chatbot.
 * Never hallucinates numbers, never runs raw SQL, never mutates data.
 */
public class DeterministicLedgerEngine {

    public static final String ENGINE_TAG = "Deterministic Ledger";

    private final LedgerDataSource dataSource;

    public DeterministicLedgerEngine(LedgerDataSource dataSource) {
        this.dataSource = dataSource;
    }

    public ChatMessage execute(ParsedIntent parsed) {
        String curr = safeCurrency();
        List<Customer> customers = safeList(dataSource.getAllCustomers());
        DashboardSummary summary = dataSource.getDashboardSummary();
        if (summary == null) summary = new DashboardSummary();

        switch (parsed.intent) {
            case WRITE_BLOCKED:
                return buildWriteBlockedResponse(parsed);
            case TOTAL_RECEIVABLE:
                return buildTotalReceivable(summary, customers, curr, parsed.language);
            case TOTAL_PAYABLE:
                return buildTotalPayable(summary, customers, curr);
            case TOP_DEBTORS:
                return buildTopDebtors(summary, curr);
            case OVERDUE_CUSTOMERS:
                return buildOverdueCustomers(customers, curr);
            case TODAY_CASHFLOW:
                return buildTodayCashflow(summary, curr, parsed.language);
            case MONTHLY_SUMMARY:
                return buildMonthlySummary(summary, curr);
            case CUSTOMER_BALANCE:
                return buildCustomerDetail(parsed.targetName, customers, curr, false);
            case CUSTOMER_BILLS:
                return buildCustomerDetail(parsed.targetName, customers, curr, true);
            case DRAFT_REMINDER:
                return buildDraftReminder(parsed.targetName, customers, curr);
            case LOW_STOCK:
                return buildLowStock(curr);
            case EXPENSE_SUMMARY:
                return buildExpenseSummary(summary, curr);
            default:
                return null; // hand off to local TF-IDF FAQ / optional on-device LLM
        }
    }

    private ChatMessage buildWriteBlockedResponse(ParsedIntent parsed) {
        String text;
        if (parsed.sqlAttempt) {
            text = "Security guardrail: Raw SQL queries are strictly blocked. This assistant only runs verified, read-only ledger queries.";
        } else {
            text = "Read-only safety guardrail: I never automatically add, edit, or delete credit/debit entries from chat.\n\nTo record or change a transaction safely with confirmation, open the Add Khata screen below.";
        }
        ChatMessage msg = ChatMessage.bot(text, "Safety Guardrail");
        msg.isError = true;
        if (!parsed.sqlAttempt) {
            msg.actionCards.add(new ActionCard(
                ActionCard.TYPE_OPEN_ADD_TX,
                "Record Entry Manually",
                "Review customer, amount & type before saving",
                "Open Add Khata"
            ));
        }
        return msg;
    }

    private ChatMessage buildTotalReceivable(DashboardSummary s, List<Customer> customers, String curr, String lang) {
        int owingCount = 0;
        for (Customer c : customers) {
            if (c.balance > 0) owingCount++;
        }
        if (customers.isEmpty()) {
            return emptyLedgerMessage("No customers found in your khata yet. Add a customer to track receivables.");
        }
        String intro = "ur".equals(lang)
            ? "آپ کا کل قابل وصول ادھار: " + FormatUtil.money(curr, s.totalUdhaarReceivable)
            : "roman".equals(lang)
                ? "Aap ka kul qabil-e-wasool udhaar " + FormatUtil.money(curr, s.totalUdhaarReceivable) + " hai (" + owingCount + " customers)."
                : "Your exact total receivable (udhaar) is " + FormatUtil.money(curr, s.totalUdhaarReceivable) + " across " + owingCount + " customer(s).";

        ChatMessage msg = ChatMessage.bot(intro, ENGINE_TAG);
        msg.metricCards.add(new MetricCard("Total Receivable", FormatUtil.money(curr, s.totalUdhaarReceivable), owingCount + " owing accounts", MetricCard.TONE_DANGER));
        msg.metricCards.add(new MetricCard("High-Risk Overdue", String.valueOf(s.highRiskCount), "accounts flagged", s.highRiskCount > 0 ? MetricCard.TONE_WARNING : MetricCard.TONE_POSITIVE));
        msg.sourceChips.add(new SourceChip("Customers: " + customers.size(), SourceChip.TYPE_SUMMARY, ""));
        for (int i = 0; i < Math.min(3, s.topDebtors.size()); i++) {
            Customer d = s.topDebtors.get(i);
            msg.sourceChips.add(new SourceChip(d.name + " • " + FormatUtil.money(curr, d.balance), SourceChip.TYPE_CUSTOMER, d.id));
        }
        if (!s.topDebtors.isEmpty()) {
            Customer top = s.topDebtors.get(0);
            msg.actionCards.add(buildReminderAction(top, curr));
        }
        return msg;
    }

    private ChatMessage buildTotalPayable(DashboardSummary s, List<Customer> customers, String curr) {
        int advCount = 0;
        for (Customer c : customers) {
            if (c.balance < 0) advCount++;
        }
        String text = advCount == 0
            ? "You currently owe " + FormatUtil.money(curr, 0) + " in customer advances/payables."
            : "Total payable (customer advances) is " + FormatUtil.money(curr, s.totalAdvancePayable) + " across " + advCount + " account(s).";
        ChatMessage msg = ChatMessage.bot(text, ENGINE_TAG);
        msg.metricCards.add(new MetricCard("Total Payable", FormatUtil.money(curr, s.totalAdvancePayable), advCount + " advance account(s)", MetricCard.TONE_POSITIVE));
        msg.sourceChips.add(new SourceChip("Checked " + customers.size() + " ledgers", SourceChip.TYPE_SUMMARY, ""));
        return msg;
    }

    private ChatMessage buildTopDebtors(DashboardSummary s, String curr) {
        if (s.topDebtors.isEmpty()) {
            return emptyLedgerMessage("All customer khatas are currently settled! Total receivable is " + FormatUtil.money(curr, 0) + ".");
        }
        StringBuilder sb = new StringBuilder("Top customers who owe you the most:\n");
        ChatMessage msg = ChatMessage.bot("", ENGINE_TAG);
        int rank = 1;
        for (Customer c : s.topDebtors) {
            sb.append(rank++).append(". ").append(c.name)
                .append(" — ").append(FormatUtil.money(curr, c.balance))
                .append(" (").append(c.riskLevel).append(" risk, ").append(c.daysSinceLastPayment).append("d)\n");
            msg.sourceChips.add(new SourceChip(c.name + " • " + FormatUtil.date(c.lastTransactionAt), SourceChip.TYPE_CUSTOMER, c.id));
        }
        msg.text = sb.toString().trim();
        Customer top = s.topDebtors.get(0);
        msg.metricCards.add(new MetricCard("Highest Debtor", FormatUtil.money(curr, top.balance), top.name, MetricCard.TONE_DANGER));
        msg.actionCards.add(buildOpenLedgerAction(top, curr));
        msg.actionCards.add(buildReminderAction(top, curr));
        return msg;
    }

    private ChatMessage buildOverdueCustomers(List<Customer> customers, String curr) {
        List<Customer> overdue = new ArrayList<>();
        double overdueTotal = 0;
        for (Customer c : customers) {
            if (c.balance > 0 && ("HIGH".equalsIgnoreCase(c.riskLevel) || "MEDIUM".equalsIgnoreCase(c.riskLevel))) {
                overdue.add(c);
                overdueTotal += c.balance;
            }
        }
        if (overdue.isEmpty()) {
            ChatMessage msg = ChatMessage.bot("No overdue or high-risk accounts right now. Great credit recovery!", ENGINE_TAG);
            msg.metricCards.add(new MetricCard("Overdue Balance", FormatUtil.money(curr, 0), "0 flagged", MetricCard.TONE_POSITIVE));
            return msg;
        }
        overdue.sort((a, b) -> Double.compare(b.balance, a.balance));
        StringBuilder sb = new StringBuilder("Overdue accounts needing follow-up (" + overdue.size() + "):\n");
        ChatMessage msg = ChatMessage.bot("", ENGINE_TAG);
        for (Customer c : overdue) {
            sb.append("• ").append(c.name)
                .append(" — ").append(FormatUtil.money(curr, c.balance))
                .append(" [").append(c.riskLevel).append(", ").append(c.daysSinceLastPayment).append("d since payment]\n");
            msg.sourceChips.add(new SourceChip(c.name + " (" + c.daysSinceLastPayment + "d)", SourceChip.TYPE_CUSTOMER, c.id));
        }
        msg.text = sb.toString().trim();
        msg.metricCards.add(new MetricCard("Overdue Total", FormatUtil.money(curr, overdueTotal), overdue.size() + " account(s)", MetricCard.TONE_WARNING));
        msg.actionCards.add(buildReminderAction(overdue.get(0), curr));
        return msg;
    }

    private ChatMessage buildTodayCashflow(DashboardSummary s, String curr, String lang) {
        String title = "roman".equals(lang)
            ? "Aaj ka exact business cashflow:"
            : "Today's exact cashflow summary:";
        ChatMessage msg = ChatMessage.bot(
            title + "\n• Sales: " + FormatUtil.money(curr, s.todaySales)
                + "\n• Expenses: " + FormatUtil.money(curr, s.todayExpenses)
                + "\n• Est. Net Profit: " + FormatUtil.money(curr, s.todayProfit),
            ENGINE_TAG
        );
        msg.metricCards.add(new MetricCard("Today's Sales", FormatUtil.money(curr, s.todaySales), "POS & bills", MetricCard.TONE_INFO));
        msg.metricCards.add(new MetricCard("Today's Expenses", FormatUtil.money(curr, s.todayExpenses), "Overheads", MetricCard.TONE_DANGER));
        msg.metricCards.add(new MetricCard("Est. Net Profit", FormatUtil.money(curr, s.todayProfit),
            s.todayProfit >= 0 ? "Positive day" : "Expenses > margin",
            s.todayProfit >= 0 ? MetricCard.TONE_POSITIVE : MetricCard.TONE_WARNING));
        msg.sourceChips.add(new SourceChip("Source: Today's local ledger", SourceChip.TYPE_SUMMARY, ""));
        return msg;
    }

    private ChatMessage buildMonthlySummary(DashboardSummary s, String curr) {
        double margin = s.monthSales > 0 ? (s.monthProfit * 100.0) / s.monthSales : 0.0;
        String text = String.format(Locale.US,
            "30-Day Business Summary:\n• Sales: %s\n• Expenses: %s\n• Est. Net Profit: %s (%.1f%% margin)\n• Receivable Udhaar: %s",
            FormatUtil.money(curr, s.monthSales),
            FormatUtil.money(curr, s.monthExpenses),
            FormatUtil.money(curr, s.monthProfit),
            margin,
            FormatUtil.money(curr, s.totalUdhaarReceivable)
        );
        ChatMessage msg = ChatMessage.bot(text, ENGINE_TAG);
        msg.metricCards.add(new MetricCard("30d Sales", FormatUtil.money(curr, s.monthSales), "Gross revenue", MetricCard.TONE_INFO));
        msg.metricCards.add(new MetricCard("30d Expenses", FormatUtil.money(curr, s.monthExpenses), s.expensesByCategory.size() + " categories", MetricCard.TONE_DANGER));
        msg.metricCards.add(new MetricCard("30d Net Profit", FormatUtil.money(curr, s.monthProfit),
            String.format(Locale.US, "%.1f%% margin", margin),
            s.monthProfit >= 0 ? MetricCard.TONE_POSITIVE : MetricCard.TONE_WARNING));
        msg.actionCards.add(new ActionCard(ActionCard.TYPE_OPEN_EXPENSES, "Review Expenses", "Inspect overhead breakdown", "Open Expenses"));
        return msg;
    }

    private ChatMessage buildCustomerDetail(String queryName, List<Customer> customers, String curr, boolean showBills) {
        if (customers.isEmpty()) {
            return emptyLedgerMessage("Your customer khata is empty. Add customers first to look up balances.");
        }
        List<Customer> matches = findMatchingCustomers(queryName, customers);
        if (matches.isEmpty()) {
            ChatMessage msg = ChatMessage.bot(
                queryName.isEmpty()
                    ? "Which customer would you like to check? Type a name, e.g. \"pending bills for Ali\"."
                    : "I couldn't find any customer matching \"" + queryName + "\". Please pick from your customer list below:",
                ENGINE_TAG
            );
            for (int i = 0; i < Math.min(4, customers.size()); i++) {
                msg.actionCards.add(buildDisambiguateAction(customers.get(i), curr, showBills));
            }
            return msg;
        }

        // Disambiguate explicitly when 2+ customers share a name!
        if (matches.size() > 1) {
            ChatMessage msg = ChatMessage.bot(
                "Found " + matches.size() + " customers matching \"" + queryName + "\". Please select the exact account so I show the right balance:",
                ENGINE_TAG
            );
            for (Customer c : matches) {
                msg.actionCards.add(buildDisambiguateAction(c, curr, showBills));
                msg.sourceChips.add(new SourceChip(c.name + " • " + PrivacyRedactor.maskPhone(c.phone), SourceChip.TYPE_CUSTOMER, c.id));
            }
            return msg;
        }

        Customer c = matches.get(0);
        List<TransactionEntry> txs = safeList(dataSource.getTransactionsForCustomer(c.id));
        String status = c.balance > 0 ? "owes you " + FormatUtil.money(curr, c.balance)
            : (c.balance < 0 ? "has an advance of " + FormatUtil.money(curr, Math.abs(c.balance)) : "is fully settled (Rs. 0)");

        StringBuilder sb = new StringBuilder();
        sb.append(c.name).append(" ").append(status).append(".\n");
        sb.append("Risk: ").append(c.riskLevel).append("  •  Total entries: ").append(txs.size());

        if (showBills && !txs.isEmpty()) {
            sb.append("\n\nRecent Ledger Entries:");
            int limit = Math.min(5, txs.size());
            for (int i = 0; i < limit; i++) {
                TransactionEntry tx = txs.get(i);
                sb.append("\n• ").append(FormatUtil.date(tx.createdAt))
                    .append(" — ").append(tx.isUdhaar() ? "+" : "−")
                    .append(FormatUtil.money(curr, tx.amount));
                if (tx.note != null && !tx.note.isEmpty()) sb.append(" (").append(tx.note).append(")");
            }
        }

        ChatMessage msg = ChatMessage.bot(sb.toString(), ENGINE_TAG);
        msg.metricCards.add(new MetricCard(
            c.name,
            FormatUtil.money(curr, Math.abs(c.balance)),
            c.balance > 0 ? "Receivable (" + c.riskLevel + ")" : (c.balance < 0 ? "Advance payable" : "Settled"),
            c.balance > 0 ? MetricCard.TONE_DANGER : MetricCard.TONE_POSITIVE
        ));
        msg.sourceChips.add(new SourceChip(c.name + " • " + txs.size() + " tx • Last: " + FormatUtil.date(c.lastTransactionAt), SourceChip.TYPE_CUSTOMER, c.id));
        msg.actionCards.add(buildOpenLedgerAction(c, curr));
        if (c.balance > 0) msg.actionCards.add(buildReminderAction(c, curr));
        return msg;
    }

    private ChatMessage buildDraftReminder(String targetName, List<Customer> customers, String curr) {
        List<Customer> debtors = new ArrayList<>();
        for (Customer c : customers) {
            if (c.balance > 0) debtors.add(c);
        }
        debtors.sort((a, b) -> Double.compare(b.balance, a.balance));

        if (debtors.isEmpty()) {
            return emptyLedgerMessage("No pending udhaar balances to send reminders for!");
        }

        Customer selected;
        if (targetName != null && !targetName.isEmpty()) {
            List<Customer> matches = findMatchingCustomers(targetName, debtors);
            if (matches.size() > 1) {
                ChatMessage msg = ChatMessage.bot(
                    "Multiple customers with balance match \"" + targetName + "\". Choose who should receive the payment reminder:",
                    ENGINE_TAG
                );
                for (Customer c : matches) {
                    ActionCard card = buildDisambiguateAction(c, curr, false);
                    card.suggestedQuery = "Draft reminder for " + c.name;
                    msg.actionCards.add(card);
                }
                return msg;
            }
            if (matches.isEmpty()) {
                selected = debtors.get(0);
            } else {
                selected = matches.get(0);
            }
        } else {
            selected = debtors.get(0);
        }

        String draft = buildReminderText(selected, curr);
        ChatMessage msg = ChatMessage.bot(
            "Here is a polite payment reminder draft for " + selected.name + " (" + FormatUtil.money(curr, selected.balance)
                + "). Nothing is sent until you tap Confirm & Share:",
            ENGINE_TAG
        );
        msg.metricCards.add(new MetricCard(selected.name, FormatUtil.money(curr, selected.balance),
            selected.daysSinceLastPayment + " days pending", MetricCard.TONE_WARNING));
        msg.sourceChips.add(new SourceChip(selected.name + " • " + PrivacyRedactor.maskPhone(selected.phone), SourceChip.TYPE_CUSTOMER, selected.id));
        msg.actionCards.add(buildReminderAction(selected, curr));
        msg.actionCards.add(buildOpenLedgerAction(selected, curr));
        return msg;
    }

    private ChatMessage buildLowStock(String curr) {
        List<Product> products = safeList(dataSource.getAllProducts());
        if (products.isEmpty()) {
            return emptyLedgerMessage("No products added to inventory yet.");
        }
        List<Product> low = new ArrayList<>();
        for (Product p : products) {
            if (p.isLowStock()) low.add(p);
        }
        if (low.isEmpty()) {
            ChatMessage msg = ChatMessage.bot("All " + products.size() + " inventory items are above their reorder thresholds!", ENGINE_TAG);
            msg.metricCards.add(new MetricCard("Low Stock Items", "0", products.size() + " total SKUs", MetricCard.TONE_POSITIVE));
            return msg;
        }
        StringBuilder sb = new StringBuilder(low.size() + " product(s) need reordering:\n");
        ChatMessage msg = ChatMessage.bot("", ENGINE_TAG);
        for (int i = 0; i < Math.min(6, low.size()); i++) {
            Product p = low.get(i);
            int days = p.getEstimatedDaysToStockout();
            sb.append("• ").append(p.name).append(": ").append(p.stockQty).append(" ").append(p.unit)
                .append(days < 999 ? " (out in ~" + days + "d)" : " (reorder)").append("\n");
            msg.sourceChips.add(new SourceChip(p.name + " (" + p.stockQty + " " + p.unit + ")", SourceChip.TYPE_PRODUCT, p.id));
        }
        msg.text = sb.toString().trim();
        msg.metricCards.add(new MetricCard("Low Stock", String.valueOf(low.size()), "of " + products.size() + " items", MetricCard.TONE_WARNING));
        msg.actionCards.add(new ActionCard(ActionCard.TYPE_OPEN_INVENTORY, "Open Inventory", "Review reorder levels & bills", "View Stock"));
        return msg;
    }

    private ChatMessage buildExpenseSummary(DashboardSummary s, String curr) {
        List<Expense> expenses = safeList(dataSource.getAllExpenses());
        if (expenses.isEmpty() && s.monthExpenses <= 0) {
            return emptyLedgerMessage("No expenses recorded yet. Log shop overheads in the Expenses screen.");
        }
        StringBuilder sb = new StringBuilder("Expense Summary:\n• Today: " + FormatUtil.money(curr, s.todayExpenses)
            + "\n• Last 30 Days: " + FormatUtil.money(curr, s.monthExpenses));
        if (!s.expensesByCategory.isEmpty()) {
            sb.append("\n\nBy Category:");
            for (Map.Entry<String, Double> e : s.expensesByCategory.entrySet()) {
                sb.append("\n• ").append(e.getKey()).append(": ").append(FormatUtil.money(curr, e.getValue()));
            }
        }
        ChatMessage msg = ChatMessage.bot(sb.toString(), ENGINE_TAG);
        msg.metricCards.add(new MetricCard("Today", FormatUtil.money(curr, s.todayExpenses), "Daily overhead", MetricCard.TONE_WARNING));
        msg.metricCards.add(new MetricCard("30 Days", FormatUtil.money(curr, s.monthExpenses), expenses.size() + " entries", MetricCard.TONE_DANGER));
        msg.actionCards.add(new ActionCard(ActionCard.TYPE_OPEN_EXPENSES, "Manage Expenses", "Add or review receipts", "Open Expenses"));
        return msg;
    }

    public List<Customer> findMatchingCustomers(String queryName, List<Customer> customers) {
        List<Customer> exact = new ArrayList<>();
        List<Customer> partial = new ArrayList<>();
        if (queryName == null || queryName.trim().isEmpty()) return exact;
        String q = queryName.trim().toLowerCase(Locale.ROOT);
        for (Customer c : customers) {
            if (c.name == null) continue;
            String n = c.name.trim().toLowerCase(Locale.ROOT);
            if (n.equals(q)) {
                exact.add(c);
            } else if (n.contains(q) || n.startsWith(q)) {
                partial.add(c);
            }
        }
        return !exact.isEmpty() ? exact : partial;
    }

    private ActionCard buildOpenLedgerAction(Customer c, String curr) {
        ActionCard card = new ActionCard(ActionCard.TYPE_OPEN_LEDGER,
            "Open " + c.name + "'s Ledger",
            "Balance: " + FormatUtil.money(curr, c.balance),
            "Open Ledger");
        card.entityId = c.id;
        card.entityName = c.name;
        return card;
    }

    private ActionCard buildReminderAction(Customer c, String curr) {
        ActionCard card = new ActionCard(ActionCard.TYPE_DRAFT_REMINDER,
            "Draft Reminder for " + c.name,
            "Confirm before opening WhatsApp (" + PrivacyRedactor.maskPhone(c.phone) + ")",
            "Review & Send");
        card.entityId = c.id;
        card.entityName = c.name;
        card.phone = c.phone;
        card.draftMessage = buildReminderText(c, curr);
        return card;
    }

    private ActionCard buildDisambiguateAction(Customer c, String curr, boolean showBills) {
        ActionCard card = new ActionCard(ActionCard.TYPE_DISAMBIGUATE,
            c.name,
            PrivacyRedactor.maskPhone(c.phone) + " • " + FormatUtil.money(curr, c.balance),
            "Select");
        card.entityId = c.id;
        card.entityName = c.name;
        card.suggestedQuery = (showBills ? "Pending bills for " : "Balance of ") + c.name;
        return card;
    }

    private String buildReminderText(Customer c, String curr) {
        String shop = dataSource.getShopName();
        if (shop == null || shop.trim().isEmpty()) shop = "KhataPro Store";
        return "Assalam-o-Alaikum " + c.name + ",\n"
            + "Gentle reminder from *" + shop + "*: Your pending udhaar balance is *"
            + FormatUtil.money(curr, c.balance) + "*.\n"
            + "Kindly clear it at your earliest convenience. JazakAllah!";
    }

    private ChatMessage emptyLedgerMessage(String text) {
        ChatMessage msg = ChatMessage.bot(text, ENGINE_TAG);
        msg.sourceChips.add(new SourceChip("Empty ledger result", SourceChip.TYPE_SUMMARY, ""));
        return msg;
    }

    private String safeCurrency() {
        String c = dataSource.getCurrency();
        return (c == null || c.trim().isEmpty()) ? "Rs." : c;
    }

    private <T> List<T> safeList(List<T> list) {
        return list != null ? list : new ArrayList<>();
    }
}
