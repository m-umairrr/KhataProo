package com.umair.khatapro.data.model;

public class InvoiceItem {
    public String id;
    public String invoiceId;
    public String productId;
    public String productName;
    public int quantity;
    public double unitPrice;
    public double unitCost;
    public double lineTotal;

    public InvoiceItem() {}

    public InvoiceItem(String id, String invoiceId, String productId, String productName,
                       int quantity, double unitPrice, double unitCost) {
        this.id = id;
        this.invoiceId = invoiceId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.unitCost = unitCost;
        this.lineTotal = quantity * unitPrice;
    }
}
