package com.umair.khatapro.data.model;

public class Product {
    public String id;
    public String name;
    public String category;
    public String sku;
    public String unit; // pcs, kg, bag, bottle, pack, box
    public double purchasePrice;
    public double salePrice;
    public int stockQty;
    public int reorderThreshold;
    public double soldLast30Days;
    public String imageUrl; // Optional Firebase Storage URL
    public long updatedAt;
    public String syncStatus;

    public Product() {}

    public Product(String id, String name, String category, String sku, String unit,
                   double purchasePrice, double salePrice, int stockQty, int reorderThreshold,
                   double soldLast30Days, String imageUrl, long updatedAt, String syncStatus) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.sku = sku;
        this.unit = unit;
        this.purchasePrice = purchasePrice;
        this.salePrice = salePrice;
        this.stockQty = stockQty;
        this.reorderThreshold = reorderThreshold;
        this.soldLast30Days = soldLast30Days;
        this.imageUrl = imageUrl;
        this.updatedAt = updatedAt;
        this.syncStatus = syncStatus;
    }

    public boolean isLowStock() {
        return stockQty <= reorderThreshold;
    }

    public int getEstimatedDaysToStockout() {
        double dailyVelocity = soldLast30Days / 30.0;
        if (dailyVelocity <= 0.05) return 999;
        return Math.max(0, (int) Math.floor(stockQty / dailyVelocity));
    }

    public double getStockValue() {
        return stockQty * purchasePrice;
    }

    public double getMarginPerUnit() {
        return salePrice - purchasePrice;
    }
}
