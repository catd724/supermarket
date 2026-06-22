package com.supermarket.erp.models;

public class SaleItem {
    private int saleID;
    private int productID;
    private int quantity;
    private double costPrice;
    private double retailPrice;
    private double unitDiscount;
    private double totalPrice;

    // Helper Join values
    private String productName;
    private String sku;

    public SaleItem() {}

    public int getSaleID() { return saleID; }
    public void setSaleID(int saleID) { this.saleID = saleID; }

    public int getProductID() { return productID; }
    public void setProductID(int productID) { this.productID = productID; }

    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }

    public double getCostPrice() { return costPrice; }
    public void setCostPrice(double costPrice) { this.costPrice = costPrice; }

    public double getRetailPrice() { return retailPrice; }
    public void setRetailPrice(double retailPrice) { this.retailPrice = retailPrice; }

    public double getUnitDiscount() { return unitDiscount; }
    public void setUnitDiscount(double unitDiscount) { this.unitDiscount = unitDiscount; }

    public double getTotalPrice() { return totalPrice; }
    public void setTotalPrice(double totalPrice) { this.totalPrice = totalPrice; }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }
}
