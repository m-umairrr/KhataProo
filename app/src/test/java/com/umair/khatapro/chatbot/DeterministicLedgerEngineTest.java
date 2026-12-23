package com.umair.khatapro.chatbot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.umair.khatapro.chatbot.data.LedgerDataSource;
import com.umair.khatapro.chatbot.engine.DeterministicLedgerEngine;
import com.umair.khatapro.chatbot.engine.IntentParser;
import com.umair.khatapro.chatbot.engine.LocalFaqRetriever;
import com.umair.khatapro.chatbot.model.ActionCard;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.model.ParsedIntent;
import com.umair.khatapro.chatbot.security.PrivacyRedactor;
import com.umair.khatapro.data.model.Customer;
import com.umair.khatapro.data.model.DashboardSummary;
import com.umair.khatapro.data.model.Expense;
import com.umair.khatapro.data.model.Product;
import com.umair.khatapro.data.model.TransactionEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Test;

public class DeterministicLedgerEngineTest {

    private final IntentParser parser = new IntentParser();

    private static class FakeLedgerDataSource implements LedgerDataSource {
        final List<Customer> customers;
        final List<TransactionEntry> transactions;
        final DashboardSummary summary;

        FakeLedgerDataSource(List<Customer> customers, List<TransactionEntry> transactions, DashboardSummary summary) {
            this.customers = customers;
            this.transactions = transactions;
            this.summary = summary;
        }

        @Override public DashboardSummary getDashboardSummary() { return summary; }
        @Override public List<Customer> getAllCustomers() { return customers; }
        @Override public List<TransactionEntry> getTransactionsForCustomer(String customerId) {
            List<TransactionEntry> out = new ArrayList<>();
            for (TransactionEntry t : transactions) {
                if (customerId.equals(t.customerId)) out.add(t);
            }
            return out;
        }
        @Override public List<Product> getAllProducts() { return Collections.emptyList(); }
        @Override public List<Expense> getAllExpenses() { return Collections.emptyList(); }
        @Override public String getShopName() { return "Madina Kiryana Store"; }
        @Override public String getCurrency() { return "Rs."; }
    }

    private FakeLedgerDataSource sampleSource() {
        Customer aliRaza = new Customer("c1", "Ali Raza", "03001234567", "", 4200, 1700000000000L, 1700000000000L, "SYNCED");
        aliRaza.riskLevel = "HIGH";
        aliRaza.daysSinceLastPayment = 25;

        Customer aliKhan = new Customer("c2", "Ali Khan", "03219876543", "", 1500, 1700000000000L, 1700000000000L, "SYNCED");
        aliKhan.riskLevel = "LOW";
        aliKhan.daysSinceLastPayment = 3;

        Customer usman = new Customer("c3", "Usman Traders", "03335554443", "", -800, 1700000000000L, 1700000000000L, "SYNCED");

        TransactionEntry t1 = new TransactionEntry("t1", "c1", "Ali Raza", "UDHAAR", 4200, "Ration bill", "", "KEYPAD", 1700000000000L, 1700000000000L, "SYNCED");
        DashboardSummary s = new DashboardSummary();
        s.totalUdhaarReceivable = 5700;
        s.totalAdvancePayable = 800;
        s.todaySales = 14500;
        s.todayExpenses = 1200;
        s.todayProfit = 1850;
        s.highRiskCount = 1;
        s.topDebtors = Arrays.asList(aliRaza, aliKhan);
        return new FakeLedgerDataSource(Arrays.asList(aliRaza, aliKhan, usman), Collections.singletonList(t1), s);
    }

    @Test
    public void formatsExactBalancesAndTotalsDeterministically() {
        DeterministicLedgerEngine engine = new DeterministicLedgerEngine(sampleSource());

        ChatMessage rec = engine.execute(parser.parse("Total Receivable"));
        assertNotNull(rec);
        assertTrue(rec.text.contains("Rs. 5,700"));
        assertFalse(rec.metricCards.isEmpty());
        assertEquals("Rs. 5,700", rec.metricCards.get(0).value);
        assertFalse(rec.sourceChips.isEmpty());

        ChatMessage pay = engine.execute(parser.parse("Total Payable"));
        assertNotNull(pay);
        assertTrue(pay.text.contains("Rs. 800"));

        ChatMessage today = engine.execute(parser.parse("Today's Cashflow"));
        assertNotNull(today);
        assertTrue(today.text.contains("Rs. 14,500"));
        assertTrue(today.text.contains("Rs. 1,200"));
        assertTrue(today.text.contains("Rs. 1,850"));
    }

    @Test
    public void disambiguatesWhenTwoCustomersShareName() {
        DeterministicLedgerEngine engine = new DeterministicLedgerEngine(sampleSource());
        ChatMessage reply = engine.execute(parser.parse("pending bills for Ali"));
        assertNotNull(reply);
        assertTrue(reply.text.contains("2 customers matching"));
        int disambigCount = 0;
        for (ActionCard card : reply.actionCards) {
            if (ActionCard.TYPE_DISAMBIGUATE.equals(card.type)) disambigCount++;
        }
        assertEquals(2, disambigCount);
    }

    @Test
    public void exactCustomerNameReturnsBillsAndReminderAction() {
        DeterministicLedgerEngine engine = new DeterministicLedgerEngine(sampleSource());
        ChatMessage reply = engine.execute(parser.parse("pending bills for Ali Raza"));
        assertNotNull(reply);
        assertTrue(reply.text.contains("Rs. 4,200"));
        assertTrue(reply.text.contains("Ration bill"));
        assertTrue(reply.actionCards.stream().anyMatch(a -> ActionCard.TYPE_DRAFT_REMINDER.equals(a.type)));
    }

    @Test
    public void readOnlyGuardrailNeverMutatesData() {
        FakeLedgerDataSource source = sampleSource();
        DeterministicLedgerEngine engine = new DeterministicLedgerEngine(source);
        ParsedIntent blocked = parser.parse("delete Ali Raza");
        ChatMessage reply = engine.execute(blocked);
        assertNotNull(reply);
        assertTrue(reply.isError);
        assertEquals(3, source.customers.size()); // unchanged!
        assertEquals(1, source.transactions.size()); // unchanged!
    }

    @Test
    public void handlesEmptyLedgerGracefully() {
        FakeLedgerDataSource empty = new FakeLedgerDataSource(
            Collections.emptyList(), Collections.emptyList(), new DashboardSummary());
        DeterministicLedgerEngine engine = new DeterministicLedgerEngine(empty);

        ChatMessage r1 = engine.execute(parser.parse("Total Receivable"));
        assertNotNull(r1);
        assertTrue(r1.text.toLowerCase().contains("no customers"));

        ChatMessage r2 = engine.execute(parser.parse("Draft Reminder"));
        assertNotNull(r2);
        assertTrue(r2.text.toLowerCase().contains("no pending"));
    }

    @Test
    public void privacyRedactorMasksPiiAndAmounts() {
        String raw = "Call 03001234567 or email test@example.com CNIC 35202-1234567-1 owes Rs. 4,200";
        String redacted = PrivacyRedactor.redactForExport(raw);
        assertFalse(redacted.contains("03001234567"));
        assertFalse(redacted.contains("test@example.com"));
        assertFalse(redacted.contains("35202-1234567-1"));
        assertFalse(redacted.contains("4,200"));
        assertTrue(redacted.contains("[PHONE_REDACTED]"));
        assertTrue(redacted.contains("[EMAIL_REDACTED]"));
        assertTrue(redacted.contains("[CNIC_REDACTED]"));
        assertTrue(redacted.contains("[AMOUNT_REDACTED]"));
    }

    @Test
    public void localTfIdfFaqRetrievesRelevantHelp() {
        LocalFaqRetriever faq = new LocalFaqRetriever();
        LocalFaqRetriever.FaqMatch m = faq.retrieve("does it work offline in airplane mode without wifi");
        assertNotNull(m);
        assertTrue(m.answer.toLowerCase().contains("airplane mode"));
    }
}
