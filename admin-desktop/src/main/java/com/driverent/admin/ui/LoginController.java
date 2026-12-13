package com.driverent.admin.ui;

import com.driverent.admin.DriveRentAdminApp;
import com.driverent.admin.config.AppContext;
import com.driverent.admin.config.FirebaseConfig;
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
    @FXML private VBox firebaseConfigBox;
    @FXML private TextField projectIdField;
    @FXML private TextField webApiKeyField;
    @FXML private TextField storageBucketField;
    @FXML private CheckBox emulatorCheckBox;

    private final DriveRentService service = AppContext.get().getService();
    private final FirebaseConfig config = AppContext.get().getFirebaseConfig();

    @FXML
    public void initialize() {
        projectIdField.setText(config.getProjectId());
        webApiKeyField.setText(config.getWebApiKey());
        storageBucketField.setText(config.getStorageBucket());
        emulatorCheckBox.setSelected(config.isUseEmulator());
        updateConnectionBadge();
    }

    private void updateConnectionBadge() {
        if (config.isUseEmulator() && config.isConfigured()) {
            connectionStatusLabel.setText("Emulator Mode: " + config.getProjectId());
            connectionStatusLabel.getStyleClass().setAll("pill", "pill-blue");
        } else if (config.isConfigured()) {
            connectionStatusLabel.setText("Firebase Connected: " + config.getProjectId());
            connectionStatusLabel.getStyleClass().setAll("pill", "pill-green");
        } else {
            connectionStatusLabel.setText("Firebase Not Configured — Configure or Use Demo Preview");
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
            showError("Firebase is not configured yet. Click 'Configure Firebase' or use Demo Preview mode.");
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
        if (!config.isConfigured()) {
            showError("Configure Firebase Project ID and Web API Key before requesting password reset.");
            return;
        }
        setLoading(true);
        service.sendPasswordReset(email)
                .thenRun(() -> Platform.runLater(() -> {
                    setLoading(false);
                    UiHelper.showInfo("Password Reset Sent", "Check " + email + " for the Firebase reset link.");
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
    private void onToggleFirebaseConfig() {
        boolean next = !firebaseConfigBox.isVisible();
        firebaseConfigBox.setVisible(next);
        firebaseConfigBox.setManaged(next);
    }

    @FXML
    private void onSaveFirebaseConfig() {
        config.setProjectId(projectIdField.getText());
        config.setWebApiKey(webApiKeyField.getText());
        config.setStorageBucket(storageBucketField.getText());
        config.setUseEmulator(emulatorCheckBox.isSelected());
        try {
            config.save();
            updateConnectionBadge();
            onToggleFirebaseConfig();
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
