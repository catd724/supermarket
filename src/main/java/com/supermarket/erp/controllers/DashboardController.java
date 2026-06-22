package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.ProductDAO;
import com.supermarket.erp.dao.ProductDAOImpl;
import com.supermarket.erp.dao.ReportDAO;
import com.supermarket.erp.dao.ReportDAOImpl;
import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.SystemAlert;
import com.supermarket.erp.utils.FormattingUtils;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DashboardController {

    @FXML private Label lblRevenueToday;
    @FXML private Label lblProfitToday;
    @FXML private Label lblTransactionsToday;
    @FXML private Label lblActiveSKUs;

    @FXML private ListView<String> listAlerts;
    @FXML private LineChart<String, Number> chartSalesTrend;
    @FXML private PieChart chartCategories;

    private final ReportDAO reportDAO = new ReportDAOImpl();
    private final ProductDAO productDAO = new ProductDAOImpl();
    
    // Create a cached thread pool for asynchronous background tasks
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    @FXML
    public void initialize() {
        loadKPIs();
        loadAlerts();
        loadTrendChart();
        loadPieChart();
    }
    
    // Call this method on application shutdown to gracefully terminate threads
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }

    private void loadKPIs() {
        executorService.submit(() -> {
            int activeSkus = reportDAO.getActiveSkusCount();
            Map<String, Double> todayStats = reportDAO.getTodayStats();
            
            Platform.runLater(() -> {
                lblActiveSKUs.setText(String.valueOf(activeSkus));
                lblRevenueToday.setText(FormattingUtils.formatCurrency(todayStats.getOrDefault("Revenue", 0.0)));
                lblProfitToday.setText(FormattingUtils.formatCurrency(todayStats.getOrDefault("Profit", 0.0)));
                
                double trans = todayStats.getOrDefault("Transactions", 0.0);
                lblTransactionsToday.setText(String.valueOf((int) trans));
            });
        });
    }

    private void loadAlerts() {
        executorService.submit(() -> {
            List<Product> lowStock = productDAO.getLowStockProducts();
            List<Product> nearExpiry = productDAO.getNearExpiryProducts();
            List<SystemAlert> dbAlerts = productDAO.getActiveAlerts();

            ObservableList<String> alerts = FXCollections.observableArrayList();
            
            // Format Alerts
            for (SystemAlert dbAlert : dbAlerts) {
                alerts.add("🔔 ALERT: " + dbAlert.getAlertMessage());
            }
            
            for (Product p : lowStock) {
                alerts.add("⚠️ LOW STOCK: " + p.getProductName() + " (SKU: " + p.getSku() + ") - Qty: " + p.getStockQuantity() + " (Min: " + p.getMinimumStockLevel() + ")");
            }

            for (Product p : nearExpiry) {
                String status = p.getExpiryDate().isBefore(LocalDate.now()) ? "EXPIRED" : "NEAR EXPIRY";
                alerts.add("⏰ " + status + ": " + p.getProductName() + " (SKU: " + p.getSku() + ") - Exp: " + FormattingUtils.formatDate(p.getExpiryDate()) + " (Qty: " + p.getStockQuantity() + ")");
            }

            if (alerts.isEmpty()) {
                alerts.add("✅ System nominal. No alerts generated.");
            }

            Platform.runLater(() -> listAlerts.setItems(alerts));
        });
    }

    private void loadTrendChart() {
        executorService.submit(() -> {
            List<Map<String, Object>> trendData = reportDAO.getRecentSalesTrend();
            
            Platform.runLater(() -> {
                chartSalesTrend.getData().clear();
                
                XYChart.Series<String, Number> revenueSeries = new XYChart.Series<>();
                revenueSeries.setName("Revenue ($)");
                
                XYChart.Series<String, Number> profitSeries = new XYChart.Series<>();
                profitSeries.setName("Net Profit ($)");

                for (Map<String, Object> point : trendData) {
                    String date = (String) point.get("Date");
                    double rev = (double) point.get("Revenue");
                    double prof = (double) point.get("Profit");
                    
                    revenueSeries.getData().add(new XYChart.Data<>(date, rev));
                    profitSeries.getData().add(new XYChart.Data<>(date, prof));
                }

                chartSalesTrend.getData().addAll(revenueSeries, profitSeries);
            });
        });
    }

    private void loadPieChart() {
        executorService.submit(() -> {
            Map<String, Double> dist = reportDAO.getCategorySalesDistribution();
            
            Platform.runLater(() -> {
                chartCategories.getData().clear();
                ObservableList<PieChart.Data> pieData = FXCollections.observableArrayList();
                
                for (Map.Entry<String, Double> entry : dist.entrySet()) {
                    if (entry.getValue() > 0) {
                        pieData.add(new PieChart.Data(entry.getKey() + " (" + FormattingUtils.formatCurrency(entry.getValue()) + ")", entry.getValue()));
                    }
                }
                
                chartCategories.setData(pieData);
            });
        });
    }
}
