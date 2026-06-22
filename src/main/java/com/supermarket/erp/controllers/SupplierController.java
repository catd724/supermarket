package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.ProductDAO;
import com.supermarket.erp.dao.ProductDAOImpl;
import com.supermarket.erp.dao.SupplierDAO;
import com.supermarket.erp.dao.SupplierDAOImpl;
import com.supermarket.erp.models.Supplier;
import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.Purchase;
import com.supermarket.erp.models.PurchaseItem;
import com.supermarket.erp.utils.FormattingUtils;
import com.supermarket.erp.utils.ValidationUtils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.MouseEvent;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SupplierController {

    // Suppliers FXML
    @FXML private TableView<Supplier> tableSuppliers;
    @FXML private TableColumn<Supplier, String> colSupplierName;
    @FXML private TableColumn<Supplier, String> colSupplierPoc;
    @FXML private TableColumn<Supplier, String> colSupplierPhone;
    @FXML private TableColumn<Supplier, String> colSupplierEmail;

    @FXML private TextField txtSupplierName;
    @FXML private TextField txtSupplierPoc;
    @FXML private TextField txtSupplierPhone;
    @FXML private TextField txtSupplierEmail;

    // PO FXML
    @FXML private TableView<Purchase> tablePurchases;
    @FXML private TableColumn<Purchase, Integer> colPoId;
    @FXML private TableColumn<Purchase, String> colPoSupplier;
    @FXML private TableColumn<Purchase, String> colPoDate;
    @FXML private TableColumn<Purchase, Double> colPoTotal;
    @FXML private TableColumn<Purchase, String> colPoStatus;

    @FXML private ComboBox<Product> comboPoProduct;
    @FXML private TextField txtPoQty;
    @FXML private TextField txtPoCost;
    
    @FXML private TableView<PurchaseItem> tablePoCart;
    @FXML private TableColumn<PurchaseItem, String> colPoCartName;
    @FXML private TableColumn<PurchaseItem, Integer> colPoCartQty;
    @FXML private TableColumn<PurchaseItem, Double> colPoCartCost;
    @FXML private TableColumn<PurchaseItem, Double> colPoCartSubtotal;

    @FXML private Label lblPoTotalAmount;

    private final SupplierDAO supplierDAO = new SupplierDAOImpl();
    private final ProductDAO productDAO = new ProductDAOImpl();

    private final ObservableList<Supplier> supplierData = FXCollections.observableArrayList();
    private final ObservableList<Purchase> purchaseData = FXCollections.observableArrayList();
    private final ObservableList<PurchaseItem> poCartData = FXCollections.observableArrayList();

    private Supplier selectedSupplier = null;
    private Purchase selectedPurchase = null;

    @FXML
    public void initialize() {
        // Suppliers Mapping
        colSupplierName.setCellValueFactory(new PropertyValueFactory<>("companyName"));
        colSupplierPoc.setCellValueFactory(new PropertyValueFactory<>("contactPerson"));
        colSupplierPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colSupplierEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        tableSuppliers.setItems(supplierData);

        // PO Mapping
        colPoId.setCellValueFactory(new PropertyValueFactory<>("purchaseID"));
        colPoSupplier.setCellValueFactory(new PropertyValueFactory<>("supplierName"));
        colPoDate.setCellValueFactory(new PropertyValueFactory<>("orderDate"));
        colPoTotal.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        colPoStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        tablePurchases.setItems(purchaseData);

        // PO Cart mapping
        colPoCartName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colPoCartQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        colPoCartCost.setCellValueFactory(new PropertyValueFactory<>("costPrice"));
        // Custom cell mapping for PO Cart subtotal
        colPoCartSubtotal.setCellValueFactory(cell -> {
            PurchaseItem pi = cell.getValue();
            return new javafx.beans.property.SimpleDoubleProperty(pi.getQuantity() * pi.getCostPrice()).asObject();
        });
        tablePoCart.setItems(poCartData);

        loadSuppliers();
        loadPurchases();
        loadProductsDropdown();
    }

    private void loadSuppliers() {
        supplierData.clear();
        supplierData.addAll(supplierDAO.getAllSuppliers());
    }

    private void loadPurchases() {
        purchaseData.clear();
        purchaseData.addAll(supplierDAO.getAllPurchases());
    }

    private void loadProductsDropdown() {
        comboPoProduct.setItems(FXCollections.observableArrayList(productDAO.getAllProducts()));
    }

    @FXML
    public void handleSupplierSelect(MouseEvent event) {
        selectedSupplier = tableSuppliers.getSelectionModel().getSelectedItem();
        if (selectedSupplier == null) return;

        txtSupplierName.setText(selectedSupplier.getCompanyName());
        txtSupplierPoc.setText(selectedSupplier.getContactPerson());
        txtSupplierPhone.setText(selectedSupplier.getPhone());
        txtSupplierEmail.setText(selectedSupplier.getEmail());
    }

    @FXML
    public void handleSaveSupplier(ActionEvent event) {
        String name = txtSupplierName.getText().trim();
        String poc = txtSupplierPoc.getText().trim();
        String phone = txtSupplierPhone.getText().trim();
        String email = txtSupplierEmail.getText().trim();

        if (name.isEmpty() || poc.isEmpty() || phone.isEmpty() || email.isEmpty()) {
            showError("Fields Required", "Please fill in all fields.");
            return;
        }

        if (!ValidationUtils.isValidEmail(email)) {
            showError("Email Syntax Error", "Please provide a valid email format.");
            return;
        }

        boolean success;
        if (selectedSupplier == null) {
            Supplier s = new Supplier(0, name, poc, null, null, phone, email);
            success = supplierDAO.addSupplier(s);
        } else {
            selectedSupplier.setCompanyName(name);
            selectedSupplier.setContactPerson(poc);
            selectedSupplier.setPhone(phone);
            selectedSupplier.setEmail(email);
            success = supplierDAO.updateSupplier(selectedSupplier);
        }

        if (success) {
            loadSuppliers();
            clearSupplierForm();
        } else {
            showError("Database Error", "Failed to save supplier details.");
        }
    }

    @FXML
    public void handleClearSupplierForm(ActionEvent event) {
        clearSupplierForm();
    }

    private void clearSupplierForm() {
        selectedSupplier = null;
        txtSupplierName.clear();
        txtSupplierPoc.clear();
        txtSupplierPhone.clear();
        txtSupplierEmail.clear();
        tableSuppliers.getSelectionModel().clearSelection();
    }

    @FXML
    public void handlePurchaseSelect(MouseEvent event) {
        selectedPurchase = tablePurchases.getSelectionModel().getSelectedItem();
    }

    @FXML
    public void handleAddToPoCart(ActionEvent event) {
        Product prod = comboPoProduct.getValue();
        String rawQty = txtPoQty.getText().trim();
        String rawCost = txtPoCost.getText().trim();

        if (prod == null || rawQty.isEmpty() || rawCost.isEmpty()) {
            showError("Missing Restock Inputs", "Please select a product and provide quantity + cost price.");
            return;
        }

        try {
            int qty = Integer.parseInt(rawQty);
            double cost = Double.parseDouble(rawCost);

            if (qty <= 0 || cost < 0) {
                showError("Range Exception", "Quantity must be > 0 and cost must be >= 0.");
                return;
            }

            // Check if product is already in PO cart
            for (PurchaseItem pi : poCartData) {
                if (pi.getProductID() == prod.getProductID()) {
                    pi.setQuantity(pi.getQuantity() + qty);
                    pi.setCostPrice(cost); // Update to latest cost
                    tablePoCart.refresh();
                    calculatePoTotal();
                    return;
                }
            }

            PurchaseItem pi = new PurchaseItem();
            pi.setProductID(prod.getProductID());
            pi.setQuantity(qty);
            pi.setCostPrice(cost);
            pi.setProductName(prod.getProductName());
            pi.setSku(prod.getSku());
            poCartData.add(pi);

            calculatePoTotal();
            txtPoQty.clear();
            txtPoCost.clear();
        } catch (NumberFormatException e) {
            showError("Input Parsing Exception", "Please check numbers formatting.");
        }
    }

    private void calculatePoTotal() {
        double total = 0.0;
        for (PurchaseItem pi : poCartData) {
            total += pi.getQuantity() * pi.getCostPrice();
        }
        lblPoTotalAmount.setText("Total Amount: " + FormattingUtils.formatCurrency(total));
    }

    @FXML
    public void handleClearPoCart(ActionEvent event) {
        poCartData.clear();
        calculatePoTotal();
    }

    @FXML
    public void handleSubmitPO(ActionEvent event) {
        Supplier sup = tableSuppliers.getSelectionModel().getSelectedItem();
        if (sup == null) {
            showError("Supplier Required", "Please select a supplier from the directory first.");
            return;
        }

        if (poCartData.isEmpty()) {
            showError("Empty Restock Cart", "Add items to the PO list before submitting.");
            return;
        }

        double total = 0.0;
        for (PurchaseItem pi : poCartData) {
            total += pi.getQuantity() * pi.getCostPrice();
        }

        Purchase po = new Purchase();
        po.setSupplierID(sup.getSupplierID());
        po.setTotalAmount(total);
        po.setStatus("PENDING");

        boolean success = supplierDAO.createPurchaseOrder(po, new ArrayList<>(poCartData));
        if (success) {
            loadPurchases();
            poCartData.clear();
            calculatePoTotal();
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Purchase Order Submitted");
            alert.setHeaderText("PO #" + po.getPurchaseID() + " created.");
            alert.setContentText("Status is PENDING. Tap 'Mark Received' once physical goods arrive.");
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            alert.showAndWait();
        } else {
            showError("Database Error", "Failed to submit restocking purchase order.");
        }
    }

    @FXML
    public void handleReceiveShipment(ActionEvent event) {
        Purchase selected = tablePurchases.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Selection Required", "Select a PENDING purchase order from the table list first.");
            return;
        }

        if (!selected.getStatus().equals("PENDING")) {
            showError("Reconciliation Error", "This restocking PO is already marked: " + selected.getStatus());
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Restock Shipment Inward");
        alert.setHeaderText("Confirm inventory replenishment for PO #" + selected.getPurchaseID());
        alert.setContentText("This will increase stock quantities and recalculate products Cost Prices using Weighted Cost Averaging. Proceed?");
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

        Optional<ButtonType> opt = alert.showAndWait();
        if (opt.isPresent() && opt.get() == ButtonType.OK) {
            boolean success = supplierDAO.receivePurchaseOrder(selected.getPurchaseID());
            if (success) {
                loadPurchases();
                Alert info = new Alert(Alert.AlertType.INFORMATION);
                info.setTitle("Replenishment Completed");
                info.setHeaderText("Weighted Cost Averaging executed.");
                info.setContentText("Product stock levels and margins have been recalculated in the database.");
                info.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
                info.showAndWait();
            } else {
                showError("Reconciliation Failure", "Failed to execute restocking procedure.");
            }
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Logistics Failure");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        alert.showAndWait();
    }
}
