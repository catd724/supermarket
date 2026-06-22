package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.ProductDAO;
import com.supermarket.erp.dao.ProductDAOImpl;
import com.supermarket.erp.dao.SupplierDAO;
import com.supermarket.erp.dao.SupplierDAOImpl;
import com.supermarket.erp.models.Product;
import com.supermarket.erp.models.Category;
import com.supermarket.erp.models.Brand;
import com.supermarket.erp.models.Supplier;
import com.supermarket.erp.utils.SessionContext;
import com.supermarket.erp.utils.ValidationUtils;
import com.supermarket.erp.utils.FormattingUtils;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.stage.FileChooser;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class InventoryController {

    @FXML private TextField txtSearch;
    @FXML private ComboBox<Category> comboCategoryFilter;

    @FXML private TableView<Product> tableProducts;
    @FXML private TableColumn<Product, String> colSku;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, String> colCategory;
    @FXML private TableColumn<Product, Double> colCost;
    @FXML private TableColumn<Product, Double> colRetail;
    @FXML private TableColumn<Product, Integer> colStock;
    @FXML private TableColumn<Product, String> colAisle;

    @FXML private TextField txtProductId;
    @FXML private TextField txtSku;
    @FXML private TextField txtProductName;
    @FXML private TextField txtDescription;
    @FXML private ComboBox<Category> comboCategory;
    @FXML private ComboBox<Brand> comboBrand;
    @FXML private ComboBox<Supplier> comboSupplier;
    @FXML private TextField txtCostPrice;
    @FXML private TextField txtRetailPrice;
    @FXML private TextField txtStockQty;
    @FXML private CheckBox checkPerishable;
    @FXML private DatePicker pickerExpiryDate;
    @FXML private TextField txtAisle;
    @FXML private ImageView imgProduct;

    @FXML private Button btnSave;
    @FXML private Button btnDelete;

    private final ProductDAO productDAO = new ProductDAOImpl();
    private final SupplierDAO supplierDAO = new SupplierDAOImpl();

    private final ObservableList<Product> productData = FXCollections.observableArrayList();
    private byte[] selectedImageBytes = null;

    @FXML
    public void initialize() {
        // Table cell mapping
        colSku.setCellValueFactory(new PropertyValueFactory<>("sku"));
        colName.setCellValueFactory(new PropertyValueFactory<>("productName"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        colCost.setCellValueFactory(new PropertyValueFactory<>("costPrice"));
        colRetail.setCellValueFactory(new PropertyValueFactory<>("retailPrice"));
        colStock.setCellValueFactory(new PropertyValueFactory<>("stockQuantity"));
        colAisle.setCellValueFactory(new PropertyValueFactory<>("aisleLocation"));

        tableProducts.setItems(productData);

        // Load DB collections
        loadTableData();
        loadDropdownData();

        // Access Controls: only admins can delete products
        if (!SessionContext.getInstance().hasRole("ADMIN")) {
            btnDelete.setDisable(true);
        }
    }

    private void loadTableData() {
        productData.clear();
        productData.addAll(productDAO.getAllProducts());
    }

    private void loadDropdownData() {
        List<Category> cats = productDAO.getAllCategories();
        List<Brand> brds = productDAO.getAllBrands();
        List<Supplier> sups = supplierDAO.getAllSuppliers();

        comboCategory.setItems(FXCollections.observableArrayList(cats));
        comboBrand.setItems(FXCollections.observableArrayList(brds));
        comboSupplier.setItems(FXCollections.observableArrayList(sups));

        // Filter Dropdown has an "All Categories" option
        ObservableList<Category> filterList = FXCollections.observableArrayList();
        Category allOption = new Category(0, "All Categories", "");
        filterList.add(allOption);
        filterList.addAll(cats);
        comboCategoryFilter.setItems(filterList);
        comboCategoryFilter.setValue(allOption);
    }

    @FXML
    public void handleSearch(KeyEvent event) {
        String text = txtSearch.getText().trim();
        productData.clear();
        if (text.isEmpty()) {
            productData.addAll(productDAO.getAllProducts());
        } else {
            productData.addAll(productDAO.searchProducts(text));
        }
    }

    @FXML
    public void handleCategoryFilter(ActionEvent event) {
        Category selected = comboCategoryFilter.getValue();
        if (selected == null || selected.getCategoryID() == 0) {
            loadTableData();
            return;
        }

        // Apply filter locally or via query. Locally filter list:
        ObservableList<Product> filtered = FXCollections.observableArrayList();
        for (Product p : productDAO.getAllProducts()) {
            if (p.getCategoryID() != null && p.getCategoryID() == selected.getCategoryID()) {
                filtered.add(p);
            }
        }
        tableProducts.setItems(filtered);
    }

    @FXML
    public void handleTableClick(MouseEvent event) {
        Product selected = tableProducts.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        txtProductId.setText(String.valueOf(selected.getProductID()));
        txtSku.setText(selected.getSku());
        txtProductName.setText(selected.getProductName());
        txtDescription.setText(selected.getDescription());
        
        // Match comboboxes
        setSelectedCategory(selected.getCategoryID());
        setSelectedBrand(selected.getBrandID());
        setSelectedSupplier(selected.getSupplierID());

        txtCostPrice.setText(String.valueOf(selected.getCostPrice()));
        txtRetailPrice.setText(String.valueOf(selected.getRetailPrice()));
        txtStockQty.setText(String.valueOf(selected.getStockQuantity()));
        
        checkPerishable.setSelected(selected.isPerishable());
        if (selected.isPerishable()) {
            pickerExpiryDate.setDisable(false);
            pickerExpiryDate.setValue(selected.getExpiryDate());
        } else {
            pickerExpiryDate.setDisable(true);
            pickerExpiryDate.setValue(null);
        }

        txtAisle.setText(selected.getAisleLocation());
        selectedImageBytes = selected.getProductImage();

        if (selectedImageBytes != null && selectedImageBytes.length > 0) {
            imgProduct.setImage(new Image(new ByteArrayInputStream(selectedImageBytes)));
        } else {
            imgProduct.setImage(null);
        }
    }

    private void setSelectedCategory(Integer catId) {
        if (catId == null) { comboCategory.setValue(null); return; }
        for (Category c : comboCategory.getItems()) {
            if (c.getCategoryID() == catId) {
                comboCategory.setValue(c);
                return;
            }
        }
    }

    private void setSelectedBrand(Integer brandId) {
        if (brandId == null) { comboBrand.setValue(null); return; }
        for (Brand b : comboBrand.getItems()) {
            if (b.getBrandID() == brandId) {
                comboBrand.setValue(b);
                return;
            }
        }
    }

    private void setSelectedSupplier(Integer supId) {
        if (supId == null) { comboSupplier.setValue(null); return; }
        for (Supplier s : comboSupplier.getItems()) {
            if (s.getSupplierID() == supId) {
                comboSupplier.setValue(s);
                return;
            }
        }
    }

    @FXML
    public void handlePerishableToggle(ActionEvent event) {
        boolean selected = checkPerishable.isSelected();
        pickerExpiryDate.setDisable(!selected);
        if (!selected) {
            pickerExpiryDate.setValue(null);
        }
    }

    @FXML
    public void handleImageUpload(ActionEvent event) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Upload Product Image");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Image Files", "*.png", "*.jpg", "*.jpeg")
        );
        File file = chooser.showOpenDialog(txtSku.getScene().getWindow());
        if (file != null) {
            try {
                selectedImageBytes = Files.readAllBytes(file.toPath());
                imgProduct.setImage(new Image(new ByteArrayInputStream(selectedImageBytes)));
            } catch (IOException e) {
                showError("Upload Error", "Failed to read image file.");
            }
        }
    }

    @FXML
    public void handleNewProduct(ActionEvent event) {
        clearForm();
    }

    @FXML
    public void handleSaveProduct(ActionEvent event) {
        // Validate Inputs
        String sku = txtSku.getText().trim();
        String name = txtProductName.getText().trim();
        Category cat = comboCategory.getValue();
        Supplier sup = comboSupplier.getValue();
        String rawCost = txtCostPrice.getText().trim();
        String rawRetail = txtRetailPrice.getText().trim();
        String rawStock = txtStockQty.getText().trim();

        if (sku.isEmpty() || name.isEmpty() || cat == null || sup == null || rawCost.isEmpty() || rawRetail.isEmpty() || rawStock.isEmpty()) {
            showError("Fields Required", "Please fill in all fields marked with an asterisk (*).");
            return;
        }

        if (!ValidationUtils.isValidSku(sku)) {
            showError("Invalid SKU Format", "SKU must be 3-50 alphanumeric characters (hyphens allowed).");
            return;
        }

        try {
            double cost = Double.parseDouble(rawCost);
            double retail = Double.parseDouble(rawRetail);
            int stock = Integer.parseInt(rawStock);
            int minLevel = txtProductId.getText().isEmpty() ? 10 : Integer.parseInt(txtStockQty.getText()); // Default threshold placeholder or text input fallback. Wait, we use 10 as default. Let's make sure it doesn't crash:
            int threshold = 10; 

            if (cost < 0 || retail < 0 || stock < 0) {
                showError("Range Exception", "Prices and stock levels must be positive numbers.");
                return;
            }

            if (retail < cost) {
                showError("Price Consistency Constraint", "Selling Retail Price cannot be less than purchase Cost Price.");
                return;
            }

            // Perishable validations
            LocalDate expiry = null;
            if (checkPerishable.isSelected()) {
                expiry = pickerExpiryDate.getValue();
                if (expiry == null) {
                    showError("Expiry Required", "Perishable items require an Expiry Date.");
                    return;
                }
            }

            Product p = new Product();
            p.setSku(sku.toUpperCase());
            p.setProductName(name);
            p.setDescription(txtDescription.getText().trim());
            p.setCategoryID(cat.getCategoryID());
            
            Brand b = comboBrand.getValue();
            p.setBrandID(b != null ? b.getBrandID() : null);
            p.setSupplierID(sup.getSupplierID());
            p.setCostPrice(cost);
            p.setRetailPrice(retail);
            p.setStockQuantity(stock);
            p.setMinimumStockLevel(threshold);
            p.setPerishable(checkPerishable.isSelected());
            p.setExpiryDate(expiry);
            p.setAisleLocation(txtAisle.getText().trim());
            p.setProductImage(selectedImageBytes);

            boolean success;
            if (txtProductId.getText().isEmpty()) {
                // INSERT
                success = productDAO.addProduct(p);
            } else {
                // UPDATE
                p.setProductID(Integer.parseInt(txtProductId.getText()));
                success = productDAO.updateProduct(p);
            }

            if (success) {
                loadTableData();
                clearForm();
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("Product Registry Saved");
                alert.setHeaderText(null);
                alert.setContentText("The product record was successfully registered.");
                alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
                alert.showAndWait();
            } else {
                showError("Database Error", "Failed to write product data. Check unique SKU constraints.");
            }
        } catch (NumberFormatException e) {
            showError("Input Parsing Exception", "Please check formatting on price and stock numeric fields.");
        }
    }

    @FXML
    public void handleDeleteProduct(ActionEvent event) {
        String rawId = txtProductId.getText();
        if (rawId.isEmpty()) return;

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Deletion");
        alert.setHeaderText("Delete product catalog record?");
        alert.setContentText("This will permanently remove the item from the stock register. Continue?");
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

        Optional<ButtonType> opt = alert.showAndWait();
        if (opt.isPresent() && opt.get() == ButtonType.OK) {
            boolean success = productDAO.deleteProduct(Integer.parseInt(rawId));
            if (success) {
                loadTableData();
                clearForm();
            } else {
                showError("Database Failure", "Failed to delete record. It may be referenced in historical invoices.");
            }
        }
    }

    private void clearForm() {
        txtProductId.clear();
        txtSku.clear();
        txtProductName.clear();
        txtDescription.clear();
        comboCategory.setValue(null);
        comboBrand.setValue(null);
        comboSupplier.setValue(null);
        txtCostPrice.clear();
        txtRetailPrice.clear();
        txtStockQty.clear();
        checkPerishable.setSelected(false);
        pickerExpiryDate.setValue(null);
        pickerExpiryDate.setDisable(true);
        txtAisle.clear();
        imgProduct.setImage(null);
        selectedImageBytes = null;
        tableProducts.getSelectionModel().clearSelection();
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Validation Warning");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        alert.showAndWait();
    }
}
