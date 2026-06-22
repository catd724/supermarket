package com.supermarket.erp.models;

import java.time.LocalDateTime;

public class Purchase {
    private int purchaseID;
    private int supplierID;
    private LocalDateTime orderDate;
    private LocalDateTime receivedDate;
    private double totalAmount;
    private String status;

    // Helper Join values
    private String supplierName;

    public Purchase() {}

    public int getPurchaseID() { return purchaseID; }
    public void setPurchaseID(int purchaseID) { this.purchaseID = purchaseID; }

    public int getSupplierID() { return supplierID; }
    public void setSupplierID(int supplierID) { this.supplierID = supplierID; }

    public LocalDateTime getOrderDate() { return orderDate; }
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }

    public LocalDateTime getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDateTime receivedDate) { this.receivedDate = receivedDate; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }
}
