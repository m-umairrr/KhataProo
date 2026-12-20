package com.umair.khatapro.data.model;

public class Expense {
    public String id;
    public String title;
    public String category; // Rent, Electricity, Transport, Salary, Supplies, Other
    public double amount;
    public String note;
    public String receiptUrl; // Firebase Storage URL
    public long createdAt;
    public String syncStatus;

    public Expense() {}

    public Expense(String id, String title, String category, double amount, String note,
                   String receiptUrl, long createdAt, String syncStatus) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.amount = amount;
        this.note = note;
        this.receiptUrl = receiptUrl;
        this.createdAt = createdAt;
        this.syncStatus = syncStatus;
    }
}
