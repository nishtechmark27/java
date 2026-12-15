package com.driverent.admin.ui;

import com.driverent.admin.DriveRentAdminApp;
import com.driverent.admin.config.AppContext;
import com.driverent.admin.config.SupabaseConfig;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

public class LoginController {
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Label connectionStatusLabel;
    @FXML private Button signInButton;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private VBox supabaseConfigBox;
    @FXML private TextField supabaseUrlField;
    @FXML private TextField publishableKeyField;
    @FXML private TextField bucketField;

    private final DriveRentService service = AppContext.get().getService();
    private final SupabaseConfig config = AppContext.get().getSupabaseConfig();

    @FXML
    public void initialize() {
        supabaseUrlField.setText(config.getSupabaseUrl());
        publishableKeyField.setText(config.getPublishableKey());
        bucketField.setText(config.getVehicleBucket());
        updateConnectionBadge();
    }

    private void updateConnectionBadge() {
        if (config.isConfigured()) {
            connectionStatusLabel.setText("Supabase Ready: " + config.getSupabaseUrl());
            connectionStatusLabel.getStyleClass().setAll("pill", "pill-green");
        } else {
            connectionStatusLabel.setText("Supabase Not Configured — Configure or Use Demo Preview");
            connectionStatusLabel.getStyleClass().setAll("pill", "pill-amber");
        }
    }

    @FXML
    private void onSignIn() {
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        String password = passwordField.getText() != null ? passwordField.getText() : "";

        if (email.isBlank() || password.isBlank()) {
            showError("Please enter both admin email and password.");
            return;
        }
        if (!config.isConfigured()) {
            showError("Supabase URL and Publishable Key are not configured yet.");
            return;
        }

        setLoading(true);
        hideError();
        service.signIn(email, password)
                .thenAccept(admin -> Platform.runLater(() -> {
                    setLoading(false);
                    try {
                        DriveRentAdminApp.showMainLayout();
                    } catch (Exception e) {
                        showError("Failed to open main workspace: " + e.getMessage());
                    }
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        setLoading(false);
                        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                        showError(cause.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    private void onForgotPassword() {
        String email = emailField.getText() != null ? emailField.getText().trim() : "";
        if (email.isBlank()) {
            showError("Enter your admin email above first, then click Forgot password.");
            return;
        }
        setLoading(true);
        service.sendPasswordReset(email)
                .thenRun(() -> Platform.runLater(() -> {
                    setLoading(false);
                    UiHelper.showInfo("Password Reset Sent", "Check " + email + " for the Supabase reset link.");
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        setLoading(false);
                        showError(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    private void onToggleSupabaseConfig() {
        boolean next = !supabaseConfigBox.isVisible();
        supabaseConfigBox.setVisible(next);
        supabaseConfigBox.setManaged(next);
    }

    @FXML
    private void onSaveSupabaseConfig() {
        config.setSupabaseUrl(supabaseUrlField.getText());
        config.setPublishableKey(publishableKeyField.getText());
        config.setVehicleBucket(bucketField.getText());
        try {
            config.save();
            updateConnectionBadge();
            onToggleSupabaseConfig();
            hideError();
        } catch (Exception e) {
            showError("Failed to save config: " + e.getMessage());
        }
    }

    @FXML
    private void onDemoPreview() {
        service.enterDemoPreview();
        try {
            DriveRentAdminApp.showMainLayout();
        } catch (Exception e) {
            showError("Unable to open Demo Preview: " + e.getMessage());
        }
    }

    private void setLoading(boolean loading) {
        signInButton.setDisable(loading);
        loadingIndicator.setVisible(loading);
        loadingIndicator.setManaged(loading);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
