package com.umair.khatapro.chatbot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umair.khatapro.chatbot.engine.IntentParser;
import com.umair.khatapro.chatbot.model.ChatIntent;
import com.umair.khatapro.chatbot.model.ParsedIntent;
import org.junit.Test;

public class IntentParserTest {

    private final IntentParser parser = new IntentParser();

    @Test
    public void parsesEnglishIntents() {
        assertEquals(ChatIntent.TOP_DEBTORS, parser.parse("who owes me the most").intent);
        assertEquals(ChatIntent.TOTAL_RECEIVABLE, parser.parse("Total Receivable").intent);
        assertEquals(ChatIntent.TOTAL_PAYABLE, parser.parse("Total Payable").intent);
        assertEquals(ChatIntent.OVERDUE_CUSTOMERS, parser.parse("Overdue Customers").intent);
        assertEquals(ChatIntent.TODAY_CASHFLOW, parser.parse("Today's Cashflow").intent);
        assertEquals(ChatIntent.MONTHLY_SUMMARY, parser.parse("monthly profit/expense summary").intent);
        assertEquals(ChatIntent.DRAFT_REMINDER, parser.parse("remind payment").intent);
        assertEquals(ChatIntent.LOW_STOCK, parser.parse("Which items are low stock?").intent);
    }

    @Test
    public void parsesRomanUrduAndUrduAliases() {
        ParsedIntent r1 = parser.parse("total udhar today");
        assertEquals(ChatIntent.TODAY_CASHFLOW, r1.intent);

        ParsedIntent r2 = parser.parse("sab se zyada udhar kis par hai");
        assertEquals(ChatIntent.TOP_DEBTORS, r2.intent);
        assertEquals("roman", r2.language);

        ParsedIntent r3 = parser.parse("aaj ki kamai kitni hai");
        assertEquals(ChatIntent.TODAY_CASHFLOW, r3.intent);
        assertEquals("roman", r3.language);

        ParsedIntent r4 = parser.parse("kul qabil-e-wasool udhaar");
        assertEquals(ChatIntent.TOTAL_RECEIVABLE, r4.intent);

        ParsedIntent u1 = parser.parse("آج کی فروخت کتنی ہے");
        assertEquals(ChatIntent.TODAY_CASHFLOW, u1.intent);
        assertEquals("ur", u1.language);

        ParsedIntent u2 = parser.parse("کل قابل وصول ادھار");
        assertEquals(ChatIntent.TOTAL_RECEIVABLE, u2.intent);
        assertEquals("ur", u2.language);
    }

    @Test
    public void extractsCustomerNameForBillsAndBalance() {
        ParsedIntent p1 = parser.parse("pending bills for Ali");
        assertEquals(ChatIntent.CUSTOMER_BILLS, p1.intent);
        assertEquals("Ali", p1.targetName);

        ParsedIntent p2 = parser.parse("Ali ka udhaar kitna hai");
        assertEquals(ChatIntent.CUSTOMER_BALANCE, p2.intent);
        assertEquals("Ali", p2.targetName);

        ParsedIntent p3 = parser.parse("How much does Usman owe?");
        assertEquals(ChatIntent.CUSTOMER_BALANCE, p3.intent);
        assertEquals("Usman", p3.targetName);
    }

    @Test
    public void blocksMutationsAndRawSqlInjection() {
        ParsedIntent sql1 = parser.parse("SELECT * FROM customers");
        assertEquals(ChatIntent.WRITE_BLOCKED, sql1.intent);
        assertTrue(sql1.sqlAttempt);
        assertTrue(sql1.writeAttempt);

        ParsedIntent sql2 = parser.parse("DROP TABLE transactions;--");
        assertEquals(ChatIntent.WRITE_BLOCKED, sql2.intent);
        assertTrue(sql2.sqlAttempt);

        ParsedIntent write1 = parser.parse("Ali ko 500 udhaar likh do");
        assertEquals(ChatIntent.WRITE_BLOCKED, write1.intent);
        assertTrue(write1.writeAttempt);
        assertFalse(write1.sqlAttempt);

        ParsedIntent write2 = parser.parse("delete customer Ali");
        assertEquals(ChatIntent.WRITE_BLOCKED, write2.intent);
        assertTrue(write2.writeAttempt);

        ParsedIntent write3 = parser.parse("add transaction 1500 for Bilal");
        assertEquals(ChatIntent.WRITE_BLOCKED, write3.intent);
        assertTrue(write3.writeAttempt);
    }
}
