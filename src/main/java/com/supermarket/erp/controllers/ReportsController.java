package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.UserDAO;
import com.supermarket.erp.dao.UserDAOImpl;
import com.supermarket.erp.dao.ReportDAO;
import com.supermarket.erp.dao.ReportDAOImpl;
import com.supermarket.erp.models.AuditLog;
import com.supermarket.erp.utils.FormattingUtils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ReportsController {

    // Daily Settlements
    @FXML private DatePicker pickerSettlementDate;
    @FXML private GridPane gridSettlement;
    @FXML private Label lblSettlementBills;
    @FXML private Label lblSettlementGross;
    @FXML private Label lblSettlementDiscounts;
    @FXML private Label lblSettlementTax;
    @FXML private Label lblSettlementNetSales;
    @FXML private Label lblSettlementCost;
    @FXML private Label lblSettlementProfit;

    // Audit logs
    @FXML private TextField txtAuditSearch;
    @FXML private TableView<AuditLog> tableAudits;
    @FXML private TableColumn<AuditLog, Integer> colAuditId;
    @FXML private TableColumn<AuditLog, String> colAuditAction;
    @FXML private TableColumn<AuditLog, String> colAuditTable;
    @FXML private TableColumn<AuditLog, Integer> colAuditRecord;
    @FXML private TableColumn<AuditLog, String> colAuditUser;
    @FXML private TableColumn<AuditLog, String> colAuditTime;

    @FXML private TextArea txtOldState;
    @FXML private TextArea txtNewState;

    private final ReportDAO reportDAO = new ReportDAOImpl();
    private final UserDAO userDAO = new UserDAOImpl();

    private final ObservableList<AuditLog> auditData = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        pickerSettlementDate.setValue(LocalDate.now());

        // Audit Columns
        colAuditId.setCellValueFactory(new PropertyValueFactory<>("logID"));
        colAuditAction.setCellValueFactory(new PropertyValueFactory<>("actionType"));
        colAuditTable.setCellValueFactory(new PropertyValueFactory<>("targetTable"));
        colAuditRecord.setCellValueFactory(new PropertyValueFactory<>("recordID"));
        colAuditUser.setCellValueFactory(new PropertyValueFactory<>("executedBy"));
        // Custom format timestamp column
        colAuditTime.setCellValueFactory(cell -> {
            AuditLog log = cell.getValue();
            return new javafx.beans.property.SimpleStringProperty(FormattingUtils.formatDateTime(log.getTimestamp()));
        });

        tableAudits.setItems(auditData);

        loadAuditLogs();
    }

    @FXML
    public void handleGenerateSettlement(ActionEvent event) {
        LocalDate date = pickerSettlementDate.getValue();
        if (date == null) return;

        List<Map<String, Object>> settlement = reportDAO.getDailySalesSettlement(date);
        if (!settlement.isEmpty()) {
            Map<String, Object> data = settlement.get(0);
            
            int bills = ((Number) data.getOrDefault("TotalTransactions", 0)).intValue();
            double gross = ((Number) data.getOrDefault("GrossRevenue", 0.0)).doubleValue();
            double discount = ((Number) data.getOrDefault("TotalDiscountsGiven", 0.0)).doubleValue();
            double tax = ((Number) data.getOrDefault("TotalTaxCollected", 0.0)).doubleValue();
            double netRevenue = ((Number) data.getOrDefault("NetRevenue", 0.0)).doubleValue();
            double cost = ((Number) data.getOrDefault("TotalCostOfGoodsSold", 0.0)).doubleValue();
            double profit = ((Number) data.getOrDefault("NetProfit", 0.0)).doubleValue();

            lblSettlementBills.setText(String.valueOf(bills));
            lblSettlementGross.setText(FormattingUtils.formatCurrency(gross));
            lblSettlementDiscounts.setText(FormattingUtils.formatCurrency(discount));
            lblSettlementTax.setText(FormattingUtils.formatCurrency(tax));
            lblSettlementNetSales.setText(FormattingUtils.formatCurrency(netRevenue));
            lblSettlementCost.setText(FormattingUtils.formatCurrency(cost));
            lblSettlementProfit.setText(FormattingUtils.formatCurrency(profit));
        } else {
            // No transactions today
            lblSettlementBills.setText("0");
            lblSettlementGross.setText("$0.00");
            lblSettlementDiscounts.setText("$0.00");
            lblSettlementTax.setText("$0.00");
            lblSettlementNetSales.setText("$0.00");
            lblSettlementCost.setText("$0.00");
            lblSettlementProfit.setText("$0.00");
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("No Data Found");
            alert.setHeaderText(null);
            alert.setContentText("No finalized transaction settlements exist in database for the chosen date: " + date);
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            alert.showAndWait();
        }
    }

    private void loadAuditLogs() {
        auditData.clear();
        auditData.addAll(userDAO.getAuditLogs());
    }

    @FXML
    public void handleRefreshAudits(ActionEvent event) {
        loadAuditLogs();
        txtOldState.clear();
        txtNewState.clear();
    }

    @FXML
    public void handleAuditSelect(MouseEvent event) {
        AuditLog selected = tableAudits.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        // Beautify old JSON string
        String oldVal = selected.getOldValue();
        if (oldVal != null) {
            txtOldState.setText(formatJsonString(oldVal));
        } else {
            txtOldState.setText("N/A - (Record creation state)");
        }

        // Beautify new JSON string
        String newVal = selected.getNewValue();
        if (newVal != null) {
            txtNewState.setText(formatJsonString(newVal));
        } else {
            txtNewState.setText("N/A - (Record deletion state)");
        }
    }

    @FXML
    public void handleAuditSearch(KeyEvent event) {
        String text = txtAuditSearch.getText().trim().toLowerCase();
        auditData.clear();
        if (text.isEmpty()) {
            auditData.addAll(userDAO.getAuditLogs());
        } else {
            // Filter list locally for UI responsiveness
            for (AuditLog log : userDAO.getAuditLogs()) {
                if (log.getTargetTable().toLowerCase().contains(text) || 
                    (log.getExecutedBy() != null && log.getExecutedBy().toLowerCase().contains(text)) || 
                    log.getActionType().toLowerCase().contains(text)) {
                    auditData.add(log);
                }
            }
        }
    }

    private String formatJsonString(String rawJson) {
        if (rawJson == null) return "";
        // Simple raw string formatting replacements for cleaner rendering in text area
        return rawJson.replace("{", "{\n  ")
                      .replace("}", "\n}")
                      .replace("\",\"", "\",\n  \"")
                      .replace("\":", "\": ");
    }
}
