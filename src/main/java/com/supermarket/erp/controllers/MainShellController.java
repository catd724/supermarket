package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.UserDAO;
import com.supermarket.erp.dao.UserDAOImpl;
import com.supermarket.erp.models.User;
import com.supermarket.erp.models.ShiftSession;
import com.supermarket.erp.utils.SessionContext;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;

public class MainShellController {

    @FXML private Label lblTerminal;
    @FXML private Label lblUserContext;
    @FXML private Label lblShiftStatus;
    @FXML private Button btnShiftAction;
    @FXML private HBox shiftContainer;

    @FXML private Button btnDashboard;
    @FXML private Button btnPOS;
    @FXML private Button btnInventory;
    @FXML private Button btnSuppliers;
    @FXML private Button btnReports;

    @FXML private StackPane contentArea;

    private final UserDAO userDAO = new UserDAOImpl();

    @FXML
    public void initialize() {
        User user = SessionContext.getInstance().getCurrentUser();
        if (user == null) return;

        lblUserContext.setText(user.getFullName() + " (" + user.getRole() + ")");
        lblTerminal.setText("Terminal: T-01");

        // Role-Based Button Visibility
        configureAccessControl(user);

        // Shift Session State UI
        updateShiftUI();

        // Load Default View based on primary role
        if (user.getRole().equalsIgnoreCase("CASHIER")) {
            showPOS();
        } else if (user.getRole().equalsIgnoreCase("INVENTORY")) {
            showInventory();
        } else {
            showDashboard();
        }
    }

    private void configureAccessControl(User user) {
        String role = user.getRole().toUpperCase();
        switch (role) {
            case "CASHIER":
                btnDashboard.setVisible(false);
                btnDashboard.setManaged(false);
                btnInventory.setVisible(false);
                btnInventory.setManaged(false);
                btnSuppliers.setVisible(false);
                btnSuppliers.setManaged(false);
                break;
            case "INVENTORY":
                btnDashboard.setVisible(true);
                btnPOS.setVisible(false);
                btnPOS.setManaged(false);
                btnReports.setVisible(false);
                btnReports.setManaged(false);
                break;
            case "ADMIN":
            default:
                // Full Access
                break;
        }
    }

    private void updateShiftUI() {
        ShiftSession shift = SessionContext.getInstance().getCurrentShift();
        if (shift != null && shift.getStatus().equals("OPEN")) {
            lblShiftStatus.setText("Shift: OPEN");
            lblShiftStatus.setStyle("-fx-text-fill: #21bf73;");
            btnShiftAction.setText("End Shift");
            btnShiftAction.getStyleClass().remove("button-primary");
            btnShiftAction.getStyleClass().add("button-secondary");
        } else {
            lblShiftStatus.setText("Shift: CLOSED");
            lblShiftStatus.setStyle("-fx-text-fill: #ff2e63;");
            btnShiftAction.setText("Start Shift");
            btnShiftAction.getStyleClass().remove("button-secondary");
            btnShiftAction.getStyleClass().add("button-primary");
        }
    }

    @FXML
    public void handleShiftAction(ActionEvent event) {
        SessionContext context = SessionContext.getInstance();
        User user = context.getCurrentUser();
        ShiftSession activeShift = context.getCurrentShift();

        if (activeShift != null && activeShift.getStatus().equals("OPEN")) {
            // Ending current active shift
            TextInputDialog dialog = new TextInputDialog("100.00");
            dialog.setTitle("Shift Closure");
            dialog.setHeaderText("Session End Reconciliation");
            dialog.setContentText("Enter Closing Drawer Cash ($):");
            dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                try {
                    double closing = Double.parseDouble(result.get());
                    if (closing < 0) throw new NumberFormatException();

                    boolean success = userDAO.closeShift(activeShift.getShiftID(), closing);
                    if (success) {
                        context.setCurrentShift(null);
                        updateShiftUI();
                        
                        // Force view update
                        if (user.getRole().equalsIgnoreCase("CASHIER")) {
                            showPOS(); // Will reload in "Shift Closed" warning state
                        }
                    }
                } catch (NumberFormatException e) {
                    showError("Invalid Amount", "Please enter a valid positive decimal number.");
                }
            }
        } else {
            // Opening a new shift
            TextInputDialog dialog = new TextInputDialog("100.00");
            dialog.setTitle("Shift Initialization");
            dialog.setHeaderText("Cash Drawer Initialization");
            dialog.setContentText("Enter Opening Drawer Cash ($):");
            dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());

            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                try {
                    double opening = Double.parseDouble(result.get());
                    if (opening < 0) throw new NumberFormatException();

                    ShiftSession session = userDAO.startShift(user.getUserID(), "Terminal-01", opening);
                    if (session != null) {
                        context.setCurrentShift(session);
                        updateShiftUI();
                        if (user.getRole().equalsIgnoreCase("CASHIER")) {
                            showPOS(); // Reload POS
                        }
                    }
                } catch (NumberFormatException e) {
                    showError("Invalid Amount", "Please enter a valid positive decimal number.");
                }
            }
        }
    }

    private void loadView(String fxmlPath) {
        try {
            contentArea.getChildren().clear();
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            contentArea.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
            showError("UI Error", "Failed to load view: " + fxmlPath);
        }
    }

    @FXML public void showDashboard() { loadView("/views/dashboard.fxml"); }
    @FXML public void showPOS() { loadView("/views/pos.fxml"); }
    @FXML public void showInventory() { loadView("/views/inventory.fxml"); }
    @FXML public void showSuppliers() { loadView("/views/suppliers.fxml"); }
    @FXML public void showReports() { loadView("/views/reports.fxml"); }

    @FXML
    public void handleLogout(ActionEvent event) {
        // Confirm shift is closed if role is cashier
        ShiftSession activeShift = SessionContext.getInstance().getCurrentShift();
        if (activeShift != null) {
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
            alert.setTitle("Active Session Warning");
            alert.setHeaderText("Your sales shift session is currently OPEN.");
            alert.setContentText("Logout anyway? (Drawer reconciliations can still be completed next shift)");
            alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
            
            Optional<ButtonType> opt = alert.showAndWait();
            if (opt.isEmpty() || opt.get() != ButtonType.OK) {
                return;
            }
        }

        SessionContext.getInstance().clear();
        try {
            Stage stage = (Stage) btnPOS.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/login.fxml"));
            Parent root = loader.load();
            
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Login - ESMS");
            stage.setResizable(false);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showError(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(title);
        alert.setContentText(content);
        alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        alert.showAndWait();
    }
}
