package com.driverent.admin.ui;

import com.driverent.admin.DriveRentAdminApp;
import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.AdminUser;
import com.driverent.admin.service.DriveRentService;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.List;
import java.util.Objects;

public class MainLayoutController {
    @FXML private StackPane contentContainer;
    @FXML private Label pageTitleLabel;
    @FXML private Label modeBadgeLabel;
    @FXML private Label adminNameLabel;
    @FXML private Label adminRoleLabel;
    @FXML private Label toastLabel;

    @FXML private Button navDashboard;
    @FXML private Button navReports;
    @FXML private Button navFleet;
    @FXML private Button navCategories;
    @FXML private Button navBookings;
    @FXML private Button navMaintenance;
    @FXML private Button navCustomers;
    @FXML private Button navPayments;
    @FXML private Button navNotifications;
    @FXML private Button navAuditLogs;
    @FXML private Button navSettings;

    private final DriveRentService service = AppContext.get().getService();
    private String currentFxml = "/fxml/DashboardView.fxml";
    private Button currentNavButton;

    @FXML
    public void initialize() {
        UiHelper.registerToastConsumer(this::showToast);
        AdminUser admin = service.getCurrentAdmin();
        if (admin != null) {
            adminNameLabel.setText(admin.getDisplayName() != null && !admin.getDisplayName().isBlank()
                    ? admin.getDisplayName() : admin.getEmail());
            adminRoleLabel.setText(admin.getRole() != null ? admin.getRole() : "admin");
        }

        if (service.isDemoMode()) {
            modeBadgeLabel.setText("DEMO PREVIEW — Connect Firebase in Settings");
            modeBadgeLabel.getStyleClass().setAll("banner-demo");
        } else if (service.getConfig().isUseEmulator()) {
            modeBadgeLabel.setText("FIREBASE EMULATOR: " + service.getConfig().getProjectId());
            modeBadgeLabel.getStyleClass().setAll("banner-live");
        } else {
            modeBadgeLabel.setText("FIREBASE LIVE: " + service.getConfig().getProjectId());
            modeBadgeLabel.getStyleClass().setAll("banner-live");
        }

        openDashboard();
    }

    private void showToast(String msg) {
        toastLabel.setText(msg);
        toastLabel.setVisible(true);
        toastLabel.setManaged(true);
        PauseTransition pause = new PauseTransition(Duration.seconds(3.2));
        pause.setOnFinished(e -> {
            toastLabel.setVisible(false);
            toastLabel.setManaged(false);
        });
        pause.play();
    }

    private void navigateTo(String fxmlPath, String title, Button navBtn) {
        currentFxml = fxmlPath;
        currentNavButton = navBtn;
        pageTitleLabel.setText(title);

        List<Button> allButtons = List.of(
                navDashboard, navReports, navFleet, navCategories, navBookings,
                navMaintenance, navCustomers, navPayments, navNotifications, navAuditLogs, navSettings
        );
        for (Button b : allButtons) {
            b.getStyleClass().setAll(b == navBtn ? "nav-button-active" : "nav-button");
        }

        try {
            Node view = FXMLLoader.load(Objects.requireNonNull(getClass().getResource(fxmlPath)));
            contentContainer.getChildren().setAll(view);
        } catch (Exception e) {
            UiHelper.showError("Navigation Error", e);
        }
    }

    @FXML public void openDashboard() { navigateTo("/fxml/DashboardView.fxml", "Dashboard Overview", navDashboard); }
    @FXML public void openReports() { navigateTo("/fxml/ReportsView.fxml", "Reports & Exports", navReports); }
    @FXML public void openFleet() { navigateTo("/fxml/FleetView.fxml", "Fleet Management", navFleet); }
    @FXML public void openCategories() { navigateTo("/fxml/CategoriesView.fxml", "Vehicle Categories", navCategories); }
    @FXML public void openBookings() { navigateTo("/fxml/BookingsView.fxml", "Bookings & Approvals", navBookings); }
    @FXML public void openMaintenance() { navigateTo("/fxml/MaintenanceView.fxml", "Maintenance Records", navMaintenance); }
    @FXML public void openCustomers() { navigateTo("/fxml/CustomersView.fxml", "Customer Directory", navCustomers); }
    @FXML public void openPayments() { navigateTo("/fxml/PaymentsView.fxml", "Payments & Refunds", navPayments); }
    @FXML public void openNotifications() { navigateTo("/fxml/NotificationsView.fxml", "Notifications Center", navNotifications); }
    @FXML public void openAuditLogs() { navigateTo("/fxml/AuditLogsView.fxml", "Audit Logs", navAuditLogs); }
    @FXML public void openSettings() { navigateTo("/fxml/SettingsView.fxml", "Settings & Profile", navSettings); }

    @FXML
    private void onRefreshCurrent() {
        navigateTo(currentFxml, pageTitleLabel.getText(), currentNavButton);
        UiHelper.toast("Data refreshed");
    }

    @FXML
    private void onSignOut() {
        service.signOut();
        try {
            DriveRentAdminApp.showLogin();
        } catch (Exception e) {
            UiHelper.showError("Sign Out Error", e);
        }
    }
}
