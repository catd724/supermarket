package com.supermarket.erp.dao;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ReportDAO {
    // Settlements
    List<Map<String, Object>> getDailySalesSettlement(LocalDate date);
    List<Map<String, Object>> getMonthlyCategoryPerformance(int year, int month);
    
    // KPI metrics
    int getActiveSkusCount();
    Map<String, Double> getTodayStats(); // "Revenue", "Profit", "Transactions"
    Map<String, Integer> getWarningCounts(); // "LowStock", "Expired", "NearExpiry"
    
    // Charts bindings
    Map<String, Double> getCategorySalesDistribution();
    List<Map<String, Object>> getRecentSalesTrend(); // Date, Revenue, Profit
}
