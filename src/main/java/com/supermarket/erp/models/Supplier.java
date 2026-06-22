package com.supermarket.erp.models;

import java.time.LocalDateTime;

public class Supplier {
    private int supplierID;
    private String companyName;
    private String contactPerson;
    private String taxID;
    private String address;
    private String phone;
    private String email;
    private LocalDateTime createdAt;

    public Supplier() {}

    public Supplier(int supplierID, String companyName, String contactPerson, String taxID, String address, String phone, String email) {
        this.supplierID = supplierID;
        this.companyName = companyName;
        this.contactPerson = contactPerson;
        this.taxID = taxID;
        this.address = address;
        this.phone = phone;
        this.email = email;
    }

    public int getSupplierID() { return supplierID; }
    public void setSupplierID(int supplierID) { this.supplierID = supplierID; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }

    public String getTaxID() { return taxID; }
    public void setTaxID(String taxID) { this.taxID = taxID; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return companyName;
    }
}
