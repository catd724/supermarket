package com.supermarket.erp.dao;

import com.supermarket.erp.models.Supplier;
import com.supermarket.erp.models.Purchase;
import com.supermarket.erp.models.PurchaseItem;
import java.util.List;

public interface SupplierDAO {
    List<Supplier> getAllSuppliers();
    boolean addSupplier(Supplier supplier);
    boolean updateSupplier(Supplier supplier);
    Supplier getSupplierById(int supplierId);
    
    // Restocking PO operations
    boolean createPurchaseOrder(Purchase purchase, List<PurchaseItem> items);
    boolean receivePurchaseOrder(int purchaseId); // Calls sp_ReceivePurchaseOrder
    List<Purchase> getAllPurchases();
    List<PurchaseItem> getPurchaseItems(int purchaseId);
}
