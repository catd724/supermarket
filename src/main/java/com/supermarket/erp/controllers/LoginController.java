package com.supermarket.erp.controllers;

import com.supermarket.erp.dao.UserDAO;
import com.supermarket.erp.dao.UserDAOImpl;
import com.supermarket.erp.models.User;
import com.supermarket.erp.models.ShiftSession;
import com.supermarket.erp.utils.SessionContext;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.Optional;

public class LoginController {

    @FXML private TextField txtUsername;
    @FXML private PasswordField txtPassword;
    @FXML private Label lblError;
    @FXML private Button btnLogin;

    private final UserDAO userDAO = new UserDAOImpl();

    private static final java.util.concurrent.ExecutorService executorService = java.util.concurrent.Executors.newCachedThreadPool();

    @FXML
    public void handleLogin(ActionEvent event) {
        String username = txtUsername.getText().trim();
        String password = txtPassword.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            lblError.setText("Please enter both username and password.");
            return;
        }

        lblError.setText("");
        btnLogin.setDisable(true);

        // Run authentication in background thread to keep UI highly responsive
        executorService.submit(() -> {
            User user = userDAO.authenticate(username, password);
            Platform.runLater(() -> {
                btnLogin.setDisable(false);
                if (user != null) {
                    processSuccessfulLogin(user);
                } else {
                    lblError.setText("Invalid credentials or deactivated account.");
                }
            });
        });
    }

    private void processSuccessfulLogin(User user) {
        SessionContext context = SessionContext.getInstance();
        context.setCurrentUser(user);

        // Check for active shift sessions (critical for Cashiers)
        ShiftSession activeShift = userDAO.getActiveShift(user.getUserID());
        if (activeShift != null) {
            context.setCurrentShift(activeShift);
            navigateToMainShell();
        } else {
            // Prompt to open a shift session
            if (user.getRole().equalsIgnoreCase("CASHIER") || user.getRole().equalsIgnoreCase("ADMIN")) {
                promptToOpenShift(user);
            } else {
                navigateToMainShell();
            }
        }
    }

    private void promptToOpenShift(User user) {
        TextInputDialog dialog = new TextInputDialog("100.00");
        dialog.setTitle("Shift Setup");
        dialog.setHeaderText("Welcome, " + user.getFullName() + "!\nAn active shift session is required to perform register sales.");
        dialog.setContentText("Enter Opening Drawer Cash ($):");
        
        // Dark theme styling for dialog
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
        dialog.getDialogPane().getStyleClass().add("dialog-pane");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                double openingCash = Double.parseDouble(result.get());
                if (openingCash < 0) {
                    throw new NumberFormatException();
                }
                
                ShiftSession session = userDAO.startShift(user.getUserID(), "Terminal-01", openingCash);
                if (session != null) {
                    SessionContext.getInstance().setCurrentShift(session);
                    navigateToMainShell();
                } else {
                    lblError.setText("Database failed to start shift session.");
                }
            } catch (NumberFormatException e) {
                Alert alert = new Alert(Alert.AlertType.ERROR);
                alert.setTitle("Error");
                alert.setHeaderText("Invalid Cash Amount");
                alert.setContentText("Please enter a valid positive decimal number.");
                alert.getDialogPane().getStylesheets().add(getClass().getResource("/css/dark_theme.css").toExternalForm());
                alert.showAndWait();
                promptToOpenShift(user);
            }
        }
    }

    private void navigateToMainShell() {
        try {
            Stage stage = (Stage) btnLogin.getScene().getWindow();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/main_shell.fxml"));
            Parent root = loader.load();
            
            Scene scene = new Scene(root);
            stage.setScene(scene);
            stage.setTitle("Enterprise Supermarket Management System (ESMS)");
            stage.setResizable(true);
            stage.centerOnScreen();
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
            lblError.setText("Fatal UI Error: Failed to load workspace shell.");
        }
    }
}
