package com.supermarket.erp.dao;

import com.supermarket.erp.database.ConnectionManager;
import com.supermarket.erp.models.Sale;
import com.supermarket.erp.models.SaleItem;
import com.supermarket.erp.models.LoyaltyCustomer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class SaleDAOImpl implements SaleDAO {

    @Override
    public boolean finalizeSale(Sale sale, List<SaleItem> items, double amountPaid, String transRef) {
        Connection conn = null;
        try {
            conn = ConnectionManager.getConnection();
            conn.setAutoCommit(false); // Enable manual transaction control

            // 1. Call sp_CreateSaleHeader stored procedure
            String callHeader = "{call dbo.sp_CreateSaleHeader(?, ?, ?, ?, ?, ?, ?, ?, ?, ?)}";
            int saleId = -1;
            try (CallableStatement cs = conn.prepareCall(callHeader)) {
                cs.setString(1, sale.getInvoiceNumber());
                cs.setInt(2, sale.getUserID());
                if (sale.getCustomerID() != null) {
                    cs.setInt(3, sale.getCustomerID());
                } else {
                    cs.setNull(3, Types.INTEGER);
                }
                cs.setDouble(4, sale.getSubTotal());
                cs.setDouble(5, sale.getTaxAmount());
                cs.setDouble(6, sale.getTotalDiscount());
                cs.setDouble(7, sale.getNetAmount());
                cs.setString(8, sale.getPaymentMethod());
                cs.setString(9, sale.getTerminalID());
                cs.registerOutParameter(10, Types.INTEGER);
                
                cs.execute();
                saleId = cs.getInt(10);
                sale.setSaleID(saleId);
            }

            if (saleId == -1) {
                conn.rollback();
                return false;
            }

            // 2. Call sp_AddSaleItem stored procedure for each item in batch
            String callItem = "{call dbo.sp_AddSaleItem(?, ?, ?, ?, ?, ?, ?)}";
            try (CallableStatement csItem = conn.prepareCall(callItem)) {
                for (SaleItem item : items) {
                    csItem.setInt(1, saleId);
                    csItem.setInt(2, item.getProductID());
                    csItem.setInt(3, item.getQuantity());
                    csItem.setDouble(4, item.getCostPrice());
                    csItem.setDouble(5, item.getRetailPrice());
                    csItem.setDouble(6, item.getUnitDiscount());
                    csItem.setDouble(7, item.getTotalPrice());
                    csItem.addBatch();
                }
                csItem.executeBatch();
            }

            // 3. Record Payment transaction
            String paySql = "INSERT INTO dbo.Payments (SaleID, PaymentMethod, AmountPaid, TransactionRef, PaymentDate) VALUES (?, ?, ?, ?, GETDATE())";
            try (PreparedStatement psPay = conn.prepareStatement(paySql)) {
                psPay.setInt(1, saleId);
                psPay.setString(2, sale.getPaymentMethod());
                psPay.setDouble(3, amountPaid);
                psPay.setString(4, transRef);
                psPay.executeUpdate();
            }

            // 4. Update Loyalty points (1 point per $10 spent)
            if (sale.getCustomerID() != null) {
                int pointsEarned = (int) (sale.getNetAmount() / 10.0);
                if (pointsEarned > 0) {
                    String loyaltySql = "UPDATE dbo.LoyaltyCustomers SET LoyaltyPoints = LoyaltyPoints + ? WHERE CustomerID = ?";
                    try (PreparedStatement psLoyalty = conn.prepareStatement(loyaltySql)) {
                        psLoyalty.setInt(1, pointsEarned);
                        psLoyalty.setInt(2, sale.getCustomerID());
                        psLoyalty.executeUpdate();
                    }
                }
            }

            conn.commit(); // Commit all steps atomically
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try {
                    conn.rollback(); // Rollback on failure
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
        return false;
    }

    @Override
    public LoyaltyCustomer getCustomerByPhone(String phone) {
        String query = "SELECT CustomerID, FullName, Phone, Email, LoyaltyPoints, CreatedAt FROM dbo.LoyaltyCustomers WHERE Phone = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LoyaltyCustomer customer = new LoyaltyCustomer();
                    customer.setCustomerID(rs.getInt("CustomerID"));
                    customer.setFullName(rs.getString("FullName"));
                    customer.setPhone(rs.getString("Phone"));
                    customer.setEmail(rs.getString("Email"));
                    customer.setLoyaltyPoints(rs.getInt("LoyaltyPoints"));
                    customer.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
                    return customer;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean createCustomer(LoyaltyCustomer customer) {
        String sql = "INSERT INTO dbo.LoyaltyCustomers (FullName, Phone, Email, LoyaltyPoints, CreatedAt) VALUES (?, ?, ?, ?, GETDATE())";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, customer.getFullName());
            ps.setString(2, customer.getPhone());
            ps.setString(3, customer.getEmail());
            ps.setInt(4, customer.getLoyaltyPoints());
            int affected = ps.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        customer.setCustomerID(rs.getInt(1));
                        return true;
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean addLoyaltyPoints(int customerId, int points) {
        String sql = "UPDATE dbo.LoyaltyCustomers SET LoyaltyPoints = LoyaltyPoints + ? WHERE CustomerID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, points);
            ps.setInt(2, customerId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<LoyaltyCustomer> getAllCustomers() {
        List<LoyaltyCustomer> list = new ArrayList<>();
        String query = "SELECT CustomerID, FullName, Phone, Email, LoyaltyPoints, CreatedAt FROM dbo.LoyaltyCustomers ORDER BY FullName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LoyaltyCustomer c = new LoyaltyCustomer();
                c.setCustomerID(rs.getInt("CustomerID"));
                c.setFullName(rs.getString("FullName"));
                c.setPhone(rs.getString("Phone"));
                c.setEmail(rs.getString("Email"));
                c.setLoyaltyPoints(rs.getInt("LoyaltyPoints"));
                c.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Sale> getAllSales() {
        List<Sale> list = new ArrayList<>();
        String query = "SELECT s.*, u.FullName AS CashierName, c.FullName AS CustomerName " +
                       "FROM dbo.Sales s " +
                       "INNER JOIN dbo.Users u ON s.UserID = u.UserID " +
                       "LEFT JOIN dbo.LoyaltyCustomers c ON s.CustomerID = c.CustomerID " +
                       "ORDER BY s.SaleDate DESC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Sale s = new Sale();
                s.setSaleID(rs.getInt("SaleID"));
                s.setInvoiceNumber(rs.getString("InvoiceNumber"));
                s.setUserID(rs.getInt("UserID"));
                int custId = rs.getInt("CustomerID");
                s.setCustomerID(rs.wasNull() ? null : custId);
                s.setSaleDate(rs.getTimestamp("SaleDate").toLocalDateTime());
                s.setSubTotal(rs.getDouble("SubTotal"));
                s.setTaxAmount(rs.getDouble("TaxAmount"));
                s.setTotalDiscount(rs.getDouble("TotalDiscount"));
                s.setNetAmount(rs.getDouble("NetAmount"));
                s.setPaymentMethod(rs.getString("PaymentMethod"));
                s.setTerminalID(rs.getString("TerminalID"));
                s.setCashierName(rs.getString("CashierName"));
                s.setCustomerName(rs.getString("CustomerName"));
                list.add(s);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<SaleItem> getSaleItems(int saleId) {
        List<SaleItem> list = new ArrayList<>();
        String query = "SELECT si.*, p.ProductName, p.SKU " +
                       "FROM dbo.SaleItems si " +
                       "INNER JOIN dbo.Products p ON si.ProductID = p.ProductID " +
                       "WHERE si.SaleID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, saleId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SaleItem item = new SaleItem();
                    item.setSaleID(rs.getInt("SaleID"));
                    item.setProductID(rs.getInt("ProductID"));
                    item.setQuantity(rs.getInt("Quantity"));
                    item.setCostPrice(rs.getDouble("CostPrice"));
                    item.setRetailPrice(rs.getDouble("RetailPrice"));
                    item.setUnitDiscount(rs.getDouble("UnitDiscount"));
                    item.setTotalPrice(rs.getDouble("TotalPrice"));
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
