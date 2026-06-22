package com.supermarket.erp.dao;

import com.supermarket.erp.database.ConnectionManager;
import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.Category;
import com.supermarket.erp.models.Brand;
import com.supermarket.erp.models.SystemAlert;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ProductDAOImpl implements ProductDAO {

    @Override
    public boolean addProduct(Product p) {
        String sql = "INSERT INTO dbo.Products (SKU, ProductName, Description, CategoryID, BrandID, SupplierID, CostPrice, RetailPrice, StockQuantity, MinimumStockLevel, IsPerishable, ExpiryDate, AisleLocation, ProductImage, CreatedAt, UpdatedAt) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, GETDATE(), GETDATE())";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getProductName());
            ps.setString(3, p.getDescription());
            if (p.getCategoryID() != null) ps.setInt(4, p.getCategoryID()); else ps.setNull(4, Types.INTEGER);
            if (p.getBrandID() != null) ps.setInt(5, p.getBrandID()); else ps.setNull(5, Types.INTEGER);
            if (p.getSupplierID() != null) ps.setInt(6, p.getSupplierID()); else ps.setNull(6, Types.INTEGER);
            ps.setDouble(7, p.getCostPrice());
            ps.setDouble(8, p.getRetailPrice());
            ps.setInt(9, p.getStockQuantity());
            ps.setInt(10, p.getMinimumStockLevel());
            ps.setBoolean(11, p.isPerishable());
            ps.setDate(12, p.getExpiryDate() != null ? Date.valueOf(p.getExpiryDate()) : null);
            ps.setString(13, p.getAisleLocation());
            ps.setBytes(14, p.getProductImage());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean updateProduct(Product p) {
        String sql = "UPDATE dbo.Products SET SKU = ?, ProductName = ?, Description = ?, CategoryID = ?, BrandID = ?, SupplierID = ?, CostPrice = ?, RetailPrice = ?, StockQuantity = ?, MinimumStockLevel = ?, IsPerishable = ?, ExpiryDate = ?, AisleLocation = ?, ProductImage = ?, UpdatedAt = GETDATE() WHERE ProductID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getSku());
            ps.setString(2, p.getProductName());
            ps.setString(3, p.getDescription());
            if (p.getCategoryID() != null) ps.setInt(4, p.getCategoryID()); else ps.setNull(4, Types.INTEGER);
            if (p.getBrandID() != null) ps.setInt(5, p.getBrandID()); else ps.setNull(5, Types.INTEGER);
            if (p.getSupplierID() != null) ps.setInt(6, p.getSupplierID()); else ps.setNull(6, Types.INTEGER);
            ps.setDouble(7, p.getCostPrice());
            ps.setDouble(8, p.getRetailPrice());
            ps.setInt(9, p.getStockQuantity());
            ps.setInt(10, p.getMinimumStockLevel());
            ps.setBoolean(11, p.isPerishable());
            ps.setDate(12, p.getExpiryDate() != null ? Date.valueOf(p.getExpiryDate()) : null);
            ps.setString(13, p.getAisleLocation());
            ps.setBytes(14, p.getProductImage());
            ps.setInt(15, p.getProductID());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public boolean deleteProduct(int productId) {
        String sql = "DELETE FROM dbo.Products WHERE ProductID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, productId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public Product getProductById(int productId) {
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.Products p " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID " +
                       "WHERE p.ProductID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToProduct(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public Product getProductBySku(String sku) {
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.Products p " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID " +
                       "WHERE p.SKU = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setString(1, sku);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToProduct(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<Product> getAllProducts() {
        List<Product> list = new ArrayList<>();
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.Products p " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID " +
                       "ORDER BY p.ProductName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToProduct(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Product> searchProducts(String text) {
        List<Product> list = new ArrayList<>();
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.Products p " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID " +
                       "WHERE p.SKU LIKE ? OR p.ProductName LIKE ? OR c.CategoryName LIKE ? " +
                       "ORDER BY p.ProductName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            String param = "%" + text + "%";
            ps.setString(1, param);
            ps.setString(2, param);
            ps.setString(3, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapResultSetToProduct(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        String query = "SELECT CategoryID, CategoryName, Description FROM dbo.Categories ORDER BY CategoryName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Category(
                    rs.getInt("CategoryID"),
                    rs.getString("CategoryName"),
                    rs.getString("Description")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean addCategory(Category category) {
        String sql = "INSERT INTO dbo.Categories (CategoryName, Description) VALUES (?, ?)";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, category.getCategoryName());
            ps.setString(2, category.getDescription());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<Brand> getAllBrands() {
        List<Brand> list = new ArrayList<>();
        String query = "SELECT BrandID, BrandName, Description FROM dbo.Brands ORDER BY BrandName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Brand(
                    rs.getInt("BrandID"),
                    rs.getString("BrandName"),
                    rs.getString("Description")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean addBrand(Brand brand) {
        String sql = "INSERT INTO dbo.Brands (BrandName, Description) VALUES (?, ?)";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, brand.getBrandName());
            ps.setString(2, brand.getDescription());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public List<Product> getLowStockProducts() {
        List<Product> list = new ArrayList<>();
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.vw_OutofStockProducts v " +
                       "INNER JOIN dbo.Products p ON v.ProductID = p.ProductID " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToProduct(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<Product> getNearExpiryProducts() {
        List<Product> list = new ArrayList<>();
        String query = "SELECT p.*, c.CategoryName, b.BrandName, s.CompanyName " +
                       "FROM dbo.vw_NearExpiryProducts v " +
                       "INNER JOIN dbo.Products p ON v.ProductID = p.ProductID " +
                       "LEFT JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                       "LEFT JOIN dbo.Brands b ON p.BrandID = b.BrandID " +
                       "LEFT JOIN dbo.Suppliers s ON p.SupplierID = s.SupplierID";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapResultSetToProduct(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<SystemAlert> getActiveAlerts() {
        List<SystemAlert> list = new ArrayList<>();
        String query = "SELECT AlertID, AlertType, AlertMessage, TargetID, IsRead, CreatedAt FROM dbo.SystemAlerts WHERE IsRead = 0 ORDER BY CreatedAt DESC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                SystemAlert alert = new SystemAlert();
                alert.setAlertID(rs.getInt("AlertID"));
                alert.setAlertType(rs.getString("AlertType"));
                alert.setAlertMessage(rs.getString("AlertMessage"));
                alert.setTargetID(rs.getInt("TargetID"));
                alert.setRead(rs.getBoolean("IsRead"));
                alert.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
                list.add(alert);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public boolean markAlertAsRead(int alertId) {
        String sql = "UPDATE dbo.SystemAlerts SET IsRead = 1 WHERE AlertID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, alertId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Product mapResultSetToProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.setProductID(rs.getInt("ProductID"));
        p.setSku(rs.getString("SKU"));
        p.setProductName(rs.getString("ProductName"));
        p.setDescription(rs.getString("Description"));
        
        int cat = rs.getInt("CategoryID");
        p.setCategoryID(rs.wasNull() ? null : cat);
        
        int brd = rs.getInt("BrandID");
        p.setBrandID(rs.wasNull() ? null : brd);
        
        int sup = rs.getInt("SupplierID");
        p.setSupplierID(rs.wasNull() ? null : sup);
        
        p.setCostPrice(rs.getDouble("CostPrice"));
        p.setRetailPrice(rs.getDouble("RetailPrice"));
        p.setStockQuantity(rs.getInt("StockQuantity"));
        p.setMinimumStockLevel(rs.getInt("MinimumStockLevel"));
        p.setPerishable(rs.getBoolean("IsPerishable"));
        
        Date expDate = rs.getDate("ExpiryDate");
        p.setExpiryDate(expDate != null ? expDate.toLocalDate() : null);
        
        p.setAisleLocation(rs.getString("AisleLocation"));
        p.setProductImage(rs.getBytes("ProductImage"));
        p.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
        p.setUpdatedAt(rs.getTimestamp("UpdatedAt").toLocalDateTime());
        
        // Join Helper Columns
        p.setCategoryName(rs.getString("CategoryName"));
        p.setBrandName(rs.getString("BrandName"));
        p.setSupplierName(rs.getString("CompanyName"));
        
        return p;
    }
}
