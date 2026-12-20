package com.umair.khatapro.data.model;

import java.util.ArrayList;
import java.util.List;

public class Invoice {
    public String id;
    public String invoiceNumber;
    public String customerId; // nullable for walk-in cash
    public String customerName;
    public String paymentMode; // "CASH" or "UDHAAR"
    public double subtotal;
    public double discount;
    public double total;
    public double estimatedProfit;
    public String receiptUrl;
    public long createdAt;
    public String syncStatus;
    public List<InvoiceItem> items = new ArrayList<>();

    public Invoice() {}
}
