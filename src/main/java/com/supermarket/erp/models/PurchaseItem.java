package com.supermarket.erp.models;

public class PurchaseItem {
    private int purchaseID;
    private int productID;
    private int quantity;
    private double costPrice;

    // Helper Join values
    private String productName;
    private String sku;

    public PurchaseItem() {}

    public int getPurchaseID() { return purchaseID; }
    public void setPurchaseID(int purchaseID) { this.purchaseID = purchaseID; }

    public int getProductID() { return productID; }
    public void setProductID(int productID) { this.productID = productID; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getCostPrice() { return costPrice; }
    public void setCostPrice(double costPrice) { this.costPrice = costPrice; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
}
