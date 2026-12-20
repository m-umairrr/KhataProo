package com.umair.khatapro.data.model;

public class TransactionEntry {
    public static final String TYPE_UDHAAR = "UDHAAR";   // Credit given (customer owes more)
    public static final String TYPE_PAYMENT = "PAYMENT"; // Cash received (reduces balance)

    public String id;
    public String customerId;
    public String customerName;
    public String type; // UDHAAR or PAYMENT
    public double amount;
    public String note;
    public String receiptUrl; // Firebase Storage URL or local URI
    public String source; // "KEYPAD", "VOICE", "POS"
    public long createdAt;
    public long updatedAt;
    public String syncStatus;

    // Transient running balance for ledger view
    public double runningBalance;

    public TransactionEntry() {}

    public TransactionEntry(String id, String customerId, String customerName, String type,
                            double amount, String note, String receiptUrl, String source,
                            long createdAt, long updatedAt, String syncStatus) {
        this.id = id;
        this.customerId = customerId;
        this.customerName = customerName;
        this.type = type;
        this.amount = amount;
        this.note = note;
        this.receiptUrl = receiptUrl;
        this.source = source;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.syncStatus = syncStatus;
    }

    public boolean isUdhaar() {
        return TYPE_UDHAAR.equals(type);
    }
}
