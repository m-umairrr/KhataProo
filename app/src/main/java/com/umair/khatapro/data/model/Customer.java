package com.umair.khatapro.data.model;

public class Customer {
    public String id;
    public String name;
    public String phone;
    public String address;
    public double balance; // positive = customer owes shopkeeper (receivable/udhaar)
    public long lastTransactionAt;
    public long updatedAt;
    public String syncStatus; // "SYNCED", "PENDING", "DELETED"

    // Transient computed analytics fields
    public String riskLevel = "LOW"; // LOW, MEDIUM, HIGH
    public int daysSinceLastPayment = 0;

    public Customer() {}

    public Customer(String id, String name, String phone, String address, double balance,
                    long lastTransactionAt, long updatedAt, String syncStatus) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.balance = balance;
        this.lastTransactionAt = lastTransactionAt;
        this.updatedAt = updatedAt;
        this.syncStatus = syncStatus;
    }

    public String getInitials() {
        if (name == null || name.trim().isEmpty()) return "?";
        String[] parts = name.trim().split("\\s+");
        if (parts.length >= 2) {
            return ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase();
        }
        return name.trim().substring(0, Math.min(2, name.trim().length())).toUpperCase();
    }
}
