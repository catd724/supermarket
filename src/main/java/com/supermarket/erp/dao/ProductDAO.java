package com.supermarket.erp.dao;

import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.Category;
import com.supermarket.erp.models.Brand;
import com.supermarket.erp.models.SystemAlert;
import java.util.List;

public interface ProductDAO {
    boolean addProduct(Product product);
    boolean updateProduct(Product product);
    boolean deleteProduct(int productId);
    Product getProductById(int productId);
    Product getProductBySku(String sku);
    List<Product> getAllProducts();
    List<Product> searchProducts(String query);
    
    // Categories
    List<Category> getAllCategories();
    boolean addCategory(Category category);
    
    // Brands
    List<Brand> getAllBrands();
    boolean addBrand(Brand brand);
    
    // Database views queries
    List<Product> getLowStockProducts();
    List<Product> getNearExpiryProducts();
    List<SystemAlert> getActiveAlerts();
    boolean markAlertAsRead(int alertId);
}
