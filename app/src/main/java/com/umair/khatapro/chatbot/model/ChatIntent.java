package com.umair.khatapro.chatbot.model;

/**
 * Typed read-only intents supported by the deterministic KhataPro ledger engine.
 * Transaction mutations (credit/debit/delete/SQL) are strictly blocked from
 * auto-execution and mapped to WRITE_BLOCKED for human-in-the-loop guidance.
 */
public enum ChatIntent {
    TOTAL_RECEIVABLE,
    TOTAL_PAYABLE,
    TOP_DEBTORS,
    OVERDUE_CUSTOMERS,
    TODAY_CASHFLOW,
    MONTHLY_SUMMARY,
    CUSTOMER_BALANCE,
    CUSTOMER_BILLS,
    DRAFT_REMINDER,
    LOW_STOCK,
    EXPENSE_SUMMARY,
    FAQ_HELP,
    WRITE_BLOCKED,
    UNKNOWN
}
