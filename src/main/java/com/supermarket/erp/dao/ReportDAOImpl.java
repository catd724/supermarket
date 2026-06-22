package com.supermarket.erp.dao;

import com.supermarket.erp.database.ConnectionManager;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportDAOImpl implements ReportDAO {

    @Override
    public List<Map<String, Object>> getDailySalesSettlement(LocalDate date) {
        List<Map<String, Object>> result = new ArrayList<>();
        String query = "{call dbo.sp_DailySalesSettlement(?)}";
        try (Connection conn = ConnectionManager.getConnection();
             CallableStatement cs = conn.prepareCall(query)) {
            cs.setDate(1, Date.valueOf(date));
            try (ResultSet rs = cs.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int i = 1; i <= cols; i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getMonthlyCategoryPerformance(int year, int month) {
        List<Map<String, Object>> result = new ArrayList<>();
        String query = "{call dbo.sp_MonthlyCategoryPerformance(?, ?)}";
        try (Connection conn = ConnectionManager.getConnection();
             CallableStatement cs = conn.prepareCall(query)) {
            cs.setInt(1, year);
            cs.setInt(2, month);
            try (ResultSet rs = cs.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                int cols = meta.getColumnCount();
                while (rs.next()) {
                    Map<String, Object> row = new HashMap<>();
                    for (int i = 1; i <= cols; i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    result.add(row);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }

    @Override
    public int getActiveSkusCount() {
        String query = "SELECT COUNT(1) FROM dbo.Products";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    @Override
    public Map<String, Double> getTodayStats() {
        Map<String, Double> stats = new HashMap<>();
        stats.put("Revenue", 0.0);
        stats.put("Profit", 0.0);
        stats.put("Transactions", 0.0);
        
        String query = "SELECT " +
                       "  ISNULL(SUM(NetAmount), 0) AS Revenue, " +
                       "  ISNULL(SUM(dbo.fn_GetTotalTransactionProfit(SaleID)), 0) AS Profit, " +
                       "  COUNT(1) AS Transactions " +
                       "FROM dbo.Sales " +
                       "WHERE CAST(SaleDate AS DATE) = CAST(GETDATE() AS DATE)";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                stats.put("Revenue", rs.getDouble("Revenue"));
                stats.put("Profit", rs.getDouble("Profit"));
                stats.put("Transactions", (double) rs.getInt("Transactions"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return stats;
    }

    @Override
    public Map<String, Integer> getWarningCounts() {
        Map<String, Integer> warnings = new HashMap<>();
        warnings.put("LowStock", 0);
        warnings.put("Expired", 0);
        warnings.put("NearExpiry", 0);

        String lowStockQuery = "SELECT COUNT(1) FROM dbo.vw_OutofStockProducts";
        String expiredQuery = "SELECT COUNT(1) FROM dbo.Products WHERE IsPerishable = 1 AND ExpiryDate < CAST(GETDATE() AS DATE)";
        String nearExpiryQuery = "SELECT COUNT(1) FROM dbo.vw_NearExpiryProducts WHERE ExpiryDate >= CAST(GETDATE() AS DATE)";

        try (Connection conn = ConnectionManager.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(lowStockQuery);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) warnings.put("LowStock", rs.getInt(1));
            }
            try (PreparedStatement ps = conn.prepareStatement(expiredQuery);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) warnings.put("Expired", rs.getInt(1));
            }
            try (PreparedStatement ps = conn.prepareStatement(nearExpiryQuery);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) warnings.put("NearExpiry", rs.getInt(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return warnings;
    }

    @Override
    public Map<String, Double> getCategorySalesDistribution() {
        Map<String, Double> dist = new HashMap<>();
        String sql = "SELECT c.CategoryName, SUM(si.TotalPrice) AS Revenue " +
                     "FROM dbo.SaleItems si " +
                     "INNER JOIN dbo.Products p ON si.ProductID = p.ProductID " +
                     "INNER JOIN dbo.Categories c ON p.CategoryID = c.CategoryID " +
                     "GROUP BY c.CategoryName";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                dist.put(rs.getString("CategoryName"), rs.getDouble("Revenue"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return dist;
    }

    @Override
    public List<Map<String, Object>> getRecentSalesTrend() {
        List<Map<String, Object>> trend = new ArrayList<>();
        String sql = "SELECT LedgerDate, Revenue, Profit FROM dbo.SalesAnalyticsLedger " +
                     "WHERE LedgerDate >= DATEADD(day, -7, CAST(GETDATE() AS DATE)) " +
                     "ORDER BY LedgerDate ASC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Map<String, Object> point = new HashMap<>();
                point.put("Date", rs.getDate("LedgerDate").toString());
                point.put("Revenue", rs.getDouble("Revenue"));
                point.put("Profit", rs.getDouble("Profit"));
                trend.add(point);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return trend;
    }
}
