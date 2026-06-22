package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.ProductDAO;
import com.supermarket.erp.dao.ProductDAOImpl;
import com.supermarket.erp.dao.SaleDAO;
import com.supermarket.erp.dao.SaleDAOImpl;
import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.Sale;
import com.supermarket.erp.models.SaleItem;
import com.supermarket.erp.models.LoyaltyCustomer;
import com.supermarket.erp.models.ShiftSession;
import com.supermarket.erp.utils.SessionContext;
import com.supermarket.erp.utils.FormattingUtils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.text.Font;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class POSController {

    @FXML private TextField txtSkuSearch;
    @FXML private TextField txtCustomerPhone;
    @FXML private Label lblCustomerInfo;

    @FXML private TableView<SaleItem> tableCart;
    @FXML private TableColumn<SaleItem, String> colSku;
    @FXML private TableColumn<SaleItem, String> colProductName;
    @FXML private TableColumn<SaleItem, Double> colPrice;
    @FXML private TableColumn<SaleItem, Integer> colQuantity;
    @FXML private TableColumn<SaleItem, Double> colDiscount;
    @FXML private TableColumn<SaleItem, Double> colTotal;

    @FXML private Label lblSubtotal;
    @FXML private Label lblTax;
    @FXML private Label lblDiscountAmount;
    @FXML private Label lblGrandTotal;

    @FXML private ComboBox<String> comboPayment;
    @FXML private TextField txtCashReceived;
    @FXML private Label lblChangeDue;

    @FXML private Button btnCheckout;

    private final ProductDAO productDAO = new ProductDAOImpl();
    private final SaleDAO saleDAO = new SaleDAOImpl();

    private final ObservableList<SaleItem> cartData = FXCollections.observableArrayList();
    private LoyaltyCustomer currentCustomer = null;

    @FXML
    public void initialize() {
        // Table cell mappings
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colProductName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colPrice.setCellValueFactory(new PropertyValueFactory<>("retailPrice"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colDiscount.setCellValueFactory(new PropertyValueFactory<>("unitDiscount"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("totalPrice"));

        tableCart.setItems(cartData);

        // Populate Payment options
        comboPayment.setItems(FXCollections.observableArrayList("CASH", "CREDIT_CARD", "DEBIT_CARD", "DIGITAL_WALLET"));
        comboPayment.setValue("CASH");

        // Input listen for cash calculation
        txtCashReceived.textProperty().addListener((obs, oldVal, newVal) -> calculateChange());
        
        clearPOSState();
    }

    @FXML
    public void handleSkuSearch(ActionEvent event) {
        String sku = txtSkuSearch.getText().trim();
        if (sku.isEmpty()) return;

        Product product = productDAO.getProductBySku(sku);
        if (product == null) {
            // Try searching by name if exact SKU matches nothing
            List<Product> matches = productDAO.searchProducts(sku);
            if (!matches.isEmpty()) {
                product = matches.get(0);
            }
        }

        if (product != null) {
            addProductToCart(product);
        } else {
            showError("Product Not Found", "No registered product matches: " + sku);
        }
        txtSkuSearch.clear();
    }

    private void addProductToCart(Product p) {
        // Expiry validations for perishables
        if (p.isPerishable() && p.getExpiryDate() != null) {
            if (p.getExpiryDate().isBefore(LocalDate.now())) {
                showError("Expired Product Blocked", "Product '" + p.getProductName() + "' expired on " + p.getExpiryDate() + " and cannot be sold.");
                return;
            }
        }

        // Out of stock warning
        if (p.getStockQuantity() <= 0) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Stock Deficiency Warning");
            alert.setHeaderText("Item is out of stock in registry.");
            alert.setContentText("Proceed with checkout anyway?");
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            Optional<ButtonType> opt = alert.showAndWait();
            if (opt.isEmpty() || opt.get() != ButtonType.OK) {
                return;
            }
        }

        // Check if item exists in cart already
        for (SaleItem item : cartData) {
            if (item.getProductID() == p.getProductID()) {
                item.setQuantity(item.getQuantity() + 1);
                item.setTotalPrice((item.getRetailPrice() - item.getUnitDiscount()) * item.getQuantity());
                tableCart.refresh();
                calculateTotals();
                return;
            }
        }

        // Add fresh item
        SaleItem item = new SaleItem();
        item.setProductID(p.getProductID());
        item.setSku(p.getSku());
        item.setProductName(p.getProductName());
        item.setCostPrice(p.getCostPrice());
        item.setRetailPrice(p.getRetailPrice());
        item.setQuantity(1);
        item.setUnitDiscount(0.0);
        item.setTotalPrice(p.getRetailPrice());
        cartData.add(item);
        
        calculateTotals();
    }

    @FXML
    public void handleCustomerLookup(ActionEvent event) {
        String phone = txtCustomerPhone.getText().trim();
        if (phone.isEmpty()) return;

        LoyaltyCustomer customer = saleDAO.getCustomerByPhone(phone);
        if (customer != null) {
            currentCustomer = customer;
            lblCustomerInfo.setText(customer.getFullName() + " (Points: " + customer.getLoyaltyPoints() + ")");
            lblCustomerInfo.setStyle("-fx-text-fill: #00adb5;");
        } else {
            // Prompt to create profile
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Customer Registration");
            alert.setHeaderText("No active loyalty profile found for: " + phone);
            alert.setContentText("Would you like to register a new loyalty membership?");
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

            Optional<ButtonType> opt = alert.showAndWait();
            if (opt.isPresent() && opt.get() == ButtonType.OK) {
                promptRegisterCustomer(phone);
            }
        }
    }

    private void promptRegisterCustomer(String phone) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("New Member Profile");
        dialog.setHeaderText("Enter Customer Full Name:");
        dialog.setContentText("Name:");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

        Optional<String> nameOpt = dialog.showAndWait();
        if (nameOpt.isPresent() && !nameOpt.get().trim().isEmpty()) {
            LoyaltyCustomer c = new LoyaltyCustomer();
            c.setFullName(nameOpt.get().trim());
            c.setPhone(phone);
            c.setLoyaltyPoints(0);
            
            boolean success = saleDAO.createCustomer(c);
            if (success) {
                currentCustomer = c;
                lblCustomerInfo.setText(c.getFullName() + " (Points: 0)");
                lblCustomerInfo.setStyle("-fx-text-fill: #21bf73;");
            } else {
                showError("Database Failure", "Failed to persist member profile.");
            }
        }
    }

    private void calculateTotals() {
        double subtotal = 0.0;
        double discount = 0.0;

        for (SaleItem item : cartData) {
            subtotal += item.getRetailPrice() * item.getQuantity();
            discount += item.getUnitDiscount() * item.getQuantity();
        }

        // Apply dynamic tax (10% VAT)
        double taxable = subtotal - discount;
        double tax = taxable * 0.10;
        double grandTotal = taxable + tax;

        lblSubtotal.setText(FormattingUtils.formatCurrency(subtotal));
        lblDiscountAmount.setText(FormattingUtils.formatCurrency(discount));
        lblTax.setText(FormattingUtils.formatCurrency(tax));
        lblGrandTotal.setText(FormattingUtils.formatCurrency(grandTotal));

        calculateChange();
    }

    private void calculateChange() {
        try {
            double grandTotal = getGrandTotalAmount();
            String rawCash = txtCashReceived.getText().trim();
            if (rawCash.isEmpty()) {
                lblChangeDue.setText("$0.00");
                return;
            }
            double cash = Double.parseDouble(rawCash);
            double change = cash - grandTotal;
            lblChangeDue.setText(FormattingUtils.formatCurrency(Math.max(0, change)));
        } catch (NumberFormatException e) {
            lblChangeDue.setText("Invalid input");
        }
    }

    private double getGrandTotalAmount() {
        String cleanText = lblGrandTotal.getText().replaceAll("[$,]", "");
        return Double.parseDouble(cleanText);
    }

    @FXML
    public void handleIncreaseQty(ActionEvent event) {
        SaleItem selected = tableCart.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        selected.setQuantity(selected.getQuantity() + 1);
        selected.setTotalPrice((selected.getRetailPrice() - selected.getUnitDiscount()) * selected.getQuantity());
        tableCart.refresh();
        calculateTotals();
    }

    @FXML
    public void handleDecreaseQty(ActionEvent event) {
        SaleItem selected = tableCart.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        if (selected.getQuantity() > 1) {
            selected.setQuantity(selected.getQuantity() - 1);
            selected.setTotalPrice((selected.getRetailPrice() - selected.getUnitDiscount()) * selected.getQuantity());
        } else {
            cartData.remove(selected);
        }
        tableCart.refresh();
        calculateTotals();
    }

    @FXML
    public void handleRemoveItem(ActionEvent event) {
        SaleItem selected = tableCart.getSelectionModel().getSelectedItem();
        if (selected != null) {
            cartData.remove(selected);
            calculateTotals();
        }
    }

    @FXML
    public void handleClearCart(ActionEvent event) {
        cartData.clear();
        calculateTotals();
    }

    @FXML
    public void handleCheckout(ActionEvent event) {
        if (cartData.isEmpty()) {
            showError("Empty Cart", "Cannot finalize transaction without items.");
            return;
        }

        ShiftSession activeShift = SessionContext.getInstance().getCurrentShift();
        if (activeShift == null) {
            showError("Shift Closed", "No active shift register found. Please start a shift session first.");
            return;
        }

        // Finalize calculations
        double subtotal = 0.0;
        double discount = 0.0;
        for (SaleItem item : cartData) {
            subtotal += item.getRetailPrice() * item.getQuantity();
            discount += item.getUnitDiscount() * item.getQuantity();
        }
        double taxable = subtotal - discount;
        double tax = taxable * 0.10;
        double netAmount = taxable + tax;

        // Verify cash payment covers netAmount
        double cashPaid = netAmount;
        if (comboPayment.getValue().equals("CASH")) {
            try {
                cashPaid = Double.parseDouble(txtCashReceived.getText().trim());
                if (cashPaid < netAmount) {
                    showError("Insufficient Cash", "Amount paid does not cover invoice total.");
                    return;
                }
            } catch (NumberFormatException e) {
                showError("Cash Input Required", "Please enter a valid amount paid in the Cash Received box.");
                return;
            }
        }

        // Create Sale object
        Sale sale = new Sale();
        sale.setInvoiceNumber("INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        sale.setUserID(SessionContext.getInstance().getCurrentUser().getUserID());
        sale.setCustomerID(currentCustomer != null ? currentCustomer.getCustomerID() : null);
        sale.setSubTotal(subtotal);
        sale.setTaxAmount(tax);
        sale.setTotalDiscount(discount);
        sale.setNetAmount(netAmount);
        sale.setPaymentMethod(comboPayment.getValue());
        sale.setTerminalID(activeShift.getTerminalID());

        String transRef = comboPayment.getValue().equals("CASH") ? null : "TXN-" + System.currentTimeMillis();

        // final checks
        boolean success = saleDAO.finalizeSale(sale, new ArrayList<>(cartData), cashPaid, transRef);
        if (success) {
            showReceipt(sale, cartData, cashPaid, cashPaid - netAmount);
            clearPOSState();
        } else {
            showError("Checkout Failure", "Database rejected transaction. Rollback completed.");
        }
    }

    private void showReceipt(Sale sale, List<SaleItem> items, double paid, double change) {
        StringBuilder receipt = new StringBuilder();
        receipt.append("=========================================\n");
        receipt.append("       ENTERPRISE SUPERMARKET INC.       \n");
        receipt.append("           TAX INVOICE RECEIPT           \n");
        receipt.append("=========================================\n");
        receipt.append(String.format("Invoice No:  %s\n", sale.getInvoiceNumber()));
        receipt.append(String.format("Date:        %s\n", FormattingUtils.formatDateTime(LocalDateTime.now())));
        receipt.append(String.format("Terminal:    %s\n", sale.getTerminalID()));
        receipt.append(String.format("Cashier ID:  %s\n", SessionContext.getInstance().getCurrentUser().getFullName()));
        receipt.append("-----------------------------------------\n");
        receipt.append(String.format("%-22s %-5s %-10s\n", "Item Description", "Qty", "Total Price"));
        receipt.append("-----------------------------------------\n");
        
        for (SaleItem item : items) {
            String name = item.getProductName();
            if (name.length() > 20) name = name.substring(0, 18) + "..";
            receipt.append(String.format("%-22s %-5d %-10s\n", name, item.getQuantity(), FormattingUtils.formatCurrency(item.getTotalPrice())));
        }
        
        receipt.append("-----------------------------------------\n");
        receipt.append(String.format("%-28s %-10s\n", "Subtotal:", FormattingUtils.formatCurrency(sale.getSubTotal())));
        receipt.append(String.format("%-28s %-10s\n", "Tax (10% VAT):", FormattingUtils.formatCurrency(sale.getTaxAmount())));
        receipt.append(String.format("%-28s %-10s\n", "Discounts:", FormattingUtils.formatCurrency(sale.getTotalDiscount())));
        receipt.append(String.format("%-28s %-10s\n", "GRAND TOTAL:", FormattingUtils.formatCurrency(sale.getNetAmount())));
        receipt.append("-----------------------------------------\n");
        receipt.append(String.format("%-28s %-10s\n", "Payment Mode:", sale.getPaymentMethod()));
        receipt.append(String.format("%-28s %-10s\n", "Amount Paid:", FormattingUtils.formatCurrency(paid)));
        receipt.append(String.format("%-28s %-10s\n", "Change Due:", FormattingUtils.formatCurrency(Math.max(0, change))));
        
        if (currentCustomer != null) {
            receipt.append("-----------------------------------------\n");
            receipt.append(String.format("Customer:    %s\n", currentCustomer.getFullName()));
            receipt.append(String.format("Points:      %d (New points added!)\n", currentCustomer.getLoyaltyPoints() + (int)(sale.getNetAmount()/10.0)));
        }
        
        receipt.append("=========================================\n");
        receipt.append("        THANK YOU FOR SHOPPING!          \n");
        receipt.append("=========================================\n");

        TextArea textArea = new TextArea(receipt.toString());
        textArea.setEditable(false);
        textArea.setFont(Font.font("Courier New", 12));
        textArea.setPrefHeight(450);
        textArea.setPrefWidth(380);

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Receipt Terminal Output");
        alert.setHeaderText("Checkout Complete! Printing invoice receipt...");
        alert.getDialogPane().setContent(textArea);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        alert.showAndWait();
    }

    private void clearPOSState() {
        cartData.clear();
        currentCustomer = null;
        lblCustomerInfo.setText("(Walk-in Customer)");
        lblCustomerInfo.setStyle("-fx-text-fill: -text-secondary;");
        txtCustomerPhone.clear();
        txtSkuSearch.clear();
        txtCashReceived.clear();
        lblChangeDue.setText("$0.00");
        calculateTotals();
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Transaction Error");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        alert.showAndWait();
    }
}
