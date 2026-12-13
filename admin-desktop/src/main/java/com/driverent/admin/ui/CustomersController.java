package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.CustomerProfile;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;

public class CustomersController {
    @FXML private TextField searchField;
    @FXML private Label countLabel;
    @FXML private TableView<CustomerProfile> customersTable;
    @FXML private TableColumn<CustomerProfile, String> colName, colEmail, colPhone, colLicense, colVerified, colBookings, colSpent, colStatus, colActions;

    private final DriveRentService service = AppContext.get().getService();
    private List<CustomerProfile> allCustomers = new ArrayList<>();

    @FXML
    public void initialize() {
        searchField.textProperty().addListener((o, a, b) -> applyFilters());

        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colLicense.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDriverLicenseNumber()));
        colVerified.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isLicenseVerified() ? "confirmed" : "pending"));
        UiHelper.applyStatusPillCellFactory(colVerified);
        colBookings.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getTotalBookings())));
        colSpent.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getTotalSpent())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAccountStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);

        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button verifyBtn = new Button("Verify DL");
            private final Button suspendBtn = new Button("Suspend");
            private final HBox box = new HBox(6, verifyBtn, suspendBtn);
            {
                verifyBtn.getStyleClass().setAll("btn-soft-blue");
                suspendBtn.getStyleClass().setAll("btn-danger");

                verifyBtn.setOnAction(e -> {
                    CustomerProfile cp = getTableView().getItems().get(getIndex());
                    boolean nextVerified = !cp.isLicenseVerified();
                    service.updateCustomerAccess(cp.getUid(), nextVerified, cp.getAccountStatus())
                            .thenRun(() -> Platform.runLater(() -> {
                                UiHelper.toast(nextVerified ? "License verified" : "Verification revoked");
                                load();
                            }))
                            .exceptionally(ex -> { UiHelper.showError("Update Failed", ex); return null; });
                });
                suspendBtn.setOnAction(e -> {
                    CustomerProfile cp = getTableView().getItems().get(getIndex());
                    String nextStatus = "suspended".equalsIgnoreCase(cp.getAccountStatus()) ? "active" : "suspended";
                    service.updateCustomerAccess(cp.getUid(), cp.isLicenseVerified(), nextStatus)
                            .thenRun(() -> Platform.runLater(() -> {
                                UiHelper.toast("Account marked " + nextStatus);
                                load();
                            }))
                            .exceptionally(ex -> { UiHelper.showError("Update Failed", ex); return null; });
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setGraphic(null);
                else {
                    CustomerProfile cp = getTableView().getItems().get(getIndex());
                    verifyBtn.setText(cp.isLicenseVerified() ? "Unverify" : "Verify DL");
                    suspendBtn.setText("suspended".equalsIgnoreCase(cp.getAccountStatus()) ? "Activate" : "Suspend");
                    setGraphic(box);
                }
            }
        });
        load();
    }

    private void load() {
        service.listCustomers().thenAccept(list -> {
            allCustomers = list;
            Platform.runLater(this::applyFilters);
        }).exceptionally(ex -> { UiHelper.showError("Load Customers Error", ex); return null; });
    }

    private void applyFilters() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        List<CustomerProfile> filtered = allCustomers.stream().filter(c ->
                q.isEmpty() || c.getFullName().toLowerCase().contains(q)
                        || c.getEmail().toLowerCase().contains(q)
                        || c.getDriverLicenseNumber().toLowerCase().contains(q)).toList();
        customersTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText(filtered.size() + " customer" + (filtered.size() == 1 ? "" : "s"));
    }
}
