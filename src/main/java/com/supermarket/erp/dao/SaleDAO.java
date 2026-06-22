package com.supermarket.erp.dao;

import com.supermarket.erp.models.Sale;
import com.supermarket.erp.models.SaleItem;
import com.supermarket.erp.models.LoyaltyCustomer;
import java.util.List;

public interface SaleDAO {
    // Transactional Sales finalize
    boolean finalizeSale(Sale sale, List<SaleItem> items, double amountPaid, String transRef);
    
    // Loyalty Customers
    LoyaltyCustomer getCustomerByPhone(String phone);
    boolean createCustomer(LoyaltyCustomer customer);
    boolean addLoyaltyPoints(int customerId, int points);
    List<LoyaltyCustomer> getAllCustomers();
    
    // History
    List<Sale> getAllSales();
    List<SaleItem> getSaleItems(int saleId);
}
