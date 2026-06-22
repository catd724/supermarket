package com.supermarket.erp.dao;

import com.supermarket.erp.database.ConnectionManager;
import com.supermarket.erp.models.Supplier;
import com.supermarket.erp.models.Purchase;
import com.supermarket.erp.models.PurchaseItem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SupplierDAOImpl implements SupplierDAO {

    @Override
    public List<Supplier> getAllSuppliers() {
        List<Supplier> list = new ArrayList<>();
        String sql = "SELECT * FROM dbo.Suppliers ORDER BY CompanyName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Supplier s = new Supplier();
                s.setSupplierID(rs.getInt("SupplierID"));
                s.setCompanyName(rs.getString("CompanyName"));
                s.setContactPerson(rs.getString("ContactPerson"));
                s.setTaxID(rs.getString("TaxID"));
                s.setAddress(rs.getString("Address"));
                s.setPhone(rs.getString("Phone"));
                s.setEmail(rs.getString("Email"));
                s.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
                list.add(s);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean addSupplier(Supplier s) {
        String sql = "INSERT INTO dbo.Suppliers (CompanyName, ContactPerson, TaxID, Address, Phone, Email, CreatedAt) VALUES (?, ?, ?, ?, ?, ?, GETDATE())";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getCompanyName());
            ps.setString(2, s.getContactPerson());
            ps.setString(3, s.getTaxID());
            ps.setString(4, s.getAddress());
            ps.setString(5, s.getPhone());
            ps.setString(6, s.getEmail());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean updateSupplier(Supplier s) {
        String sql = "UPDATE dbo.Suppliers SET CompanyName = ?, ContactPerson = ?, TaxID = ?, Address = ?, Phone = ?, Email = ? WHERE SupplierID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getCompanyName());
            ps.setString(2, s.getContactPerson());
            ps.setString(3, s.getTaxID());
            ps.setString(4, s.getAddress());
            ps.setString(5, s.getPhone());
            ps.setString(6, s.getEmail());
            ps.setInt(7, s.getSupplierID());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public Supplier getSupplierById(int supplierId) {
        String sql = "SELECT * FROM dbo.Suppliers WHERE SupplierID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, supplierId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Supplier s = new Supplier();
                    s.setSupplierID(rs.getInt("SupplierID"));
                    s.setCompanyName(rs.getString("CompanyName"));
                    s.setContactPerson(rs.getString("ContactPerson"));
                    s.setTaxID(rs.getString("TaxID"));
                    s.setAddress(rs.getString("Address"));
                    s.setPhone(rs.getString("Phone"));
                    s.setEmail(rs.getString("Email"));
                    s.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
                    return s;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean createPurchaseOrder(Purchase purchase, List<PurchaseItem> items) {
        String insertPurchase = "INSERT INTO dbo.Purchases (SupplierID, OrderDate, TotalAmount, Status) VALUES (?, GETDATE(), ?, 'PENDING')";
        String insertItem = "INSERT INTO dbo.PurchaseItems (PurchaseID, ProductID, Quantity, CostPrice) VALUES (?, ?, ?, ?)";
        
        Connection conn = null;
        try {
            conn = ConnectionManager.getConnection();
            conn.setAutoCommit(false);
            
            int purchaseId = -1;
            try (PreparedStatement ps = conn.prepareStatement(insertPurchase, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, purchase.getSupplierID());
                ps.setDouble(2, purchase.getTotalAmount());
                ps.executeUpdate();
                
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        purchaseId = rs.getInt(1);
                    }
                }
            }
            
            if (purchaseId == -1) {
                conn.rollback();
                return false;
            }
            
            try (PreparedStatement psItem = conn.prepareStatement(insertItem)) {
                for (PurchaseItem item : items) {
                    psItem.setInt(1, purchaseId);
                    psItem.setInt(2, item.getProductID());
                    psItem.setInt(3, item.getQuantity());
                    psItem.setDouble(4, item.getCostPrice());
                    psItem.addBatch();
                }
                psItem.executeBatch();
            }
            
            conn.commit();
            purchase.setPurchaseID(purchaseId);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return false;
    }

    @Override
    public boolean receivePurchaseOrder(int purchaseId) {
        // Calls the stored procedure to average unit cost and add inventory quantity
        String runSp = "{call dbo.sp_ReceivePurchaseOrder(?)}";
        try (Connection conn = ConnectionManager.getConnection();
             CallableStatement cs = conn.prepareCall(runSp)) {
            cs.setInt(1, purchaseId);
            cs.execute();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<Purchase> getAllPurchases() {
        List<Purchase> list = new ArrayList<>();
        String sql = "SELECT p.*, s.CompanyName FROM dbo.Purchases p " +
                     "INNER JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID " +
                     "ORDER BY p.OrderDate DESC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Purchase p = new Purchase();
                p.setPurchaseID(rs.getInt("PurchaseID"));
                p.setSupplierID(rs.getInt("SupplierID"));
                p.setTotalAmount(rs.getDouble("TotalAmount"));
                p.setStatus(rs.getString("Status"));
                p.setOrderDate(rs.getTimestamp("OrderDate").toLocalDateTime());
                
                Timestamp recTs = rs.getTimestamp("ReceivedDate");
                if (recTs != null) {
                    p.setReceivedDate(recTs.toLocalDateTime());
                }
                
                p.setSupplierName(rs.getString("CompanyName"));
                list.add(p);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<PurchaseItem> getPurchaseItems(int purchaseId) {
        List<PurchaseItem> list = new ArrayList<>();
        String sql = "SELECT pi.*, p.ProductName, p.SKU FROM dbo.PurchaseItems pi " +
                     "INNER JOIN dbo.Products p ON pi.ProductID = p.ProductID " +
                     "WHERE pi.PurchaseID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, purchaseId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    PurchaseItem item = new PurchaseItem();
                    item.setPurchaseID(rs.getInt("PurchaseID"));
                    item.setProductID(rs.getInt("ProductID"));
                    item.setQuantity(rs.getInt("Quantity"));
                    item.setCostPrice(rs.getDouble("CostPrice"));
                    item.setProductName(rs.getString("ProductName"));
                    item.setSku(rs.getString("SKU"));
                    list.add(item);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
