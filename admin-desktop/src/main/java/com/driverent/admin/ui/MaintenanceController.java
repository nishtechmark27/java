package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.MaintenanceRecord;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class MaintenanceController {
    @FXML private ComboBox<String> statusFilter, serviceTypeBox, statusBox;
    @FXML private ComboBox<Vehicle> vehicleBox;
    @FXML private TableView<MaintenanceRecord> maintenanceTable;
    @FXML private TableColumn<MaintenanceRecord, String> colVehicle, colService, colVendor, colCost, colDate, colStatus;
    @FXML private Label formTitleLabel;
    @FXML private TextField vendorField, costField;
    @FXML private TextArea descArea;

    private final DriveRentService service = AppContext.get().getService();
    private List<MaintenanceRecord> allRecords = new ArrayList<>();
    private MaintenanceRecord editing;

    @FXML
    public void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList("All", "scheduled", "in_progress", "completed", "cancelled"));
        statusFilter.getSelectionModel().selectFirst();
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilter());

        serviceTypeBox.setItems(FXCollections.observableArrayList(
                "Routine Service", "Tire Replacement", "Brake Inspection", "Body Repair", "Detailing", "Other"));
        serviceTypeBox.getSelectionModel().selectFirst();

        statusBox.setItems(FXCollections.observableArrayList("scheduled", "in_progress", "completed", "cancelled"));
        statusBox.getSelectionModel().selectFirst();

        colVehicle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVehicleTitle()));
        colService.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getServiceType()));
        colVendor.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVendor()));
        colCost.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getCost())));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatDate(c.getValue().getScheduledDate())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);

        maintenanceTable.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) populate(sel);
        });
        load();
    }

    private void load() {
        service.listVehicles().thenAccept(vehicles -> Platform.runLater(() -> {
            vehicleBox.setItems(FXCollections.observableArrayList(vehicles));
            if (!vehicles.isEmpty() && vehicleBox.getValue() == null) vehicleBox.getSelectionModel().selectFirst();
        }));
        service.listMaintenance().thenAccept(list -> {
            allRecords = list;
            Platform.runLater(this::applyFilter);
        }).exceptionally(ex -> { UiHelper.showError("Load Maintenance Error", ex); return null; });
    }

    private void applyFilter() {
        String st = statusFilter.getValue();
        List<MaintenanceRecord> filtered = allRecords.stream()
                .filter(r -> st == null || "All".equals(st) || st.equalsIgnoreCase(r.getStatus()))
                .toList();
        maintenanceTable.setItems(FXCollections.observableArrayList(filtered));
    }

    private void populate(MaintenanceRecord r) {
        editing = r;
        formTitleLabel.setText("Edit Maintenance Record");
        vehicleBox.getItems().stream().filter(v -> v.getId().equals(r.getVehicleId())).findFirst()
                .ifPresent(v -> vehicleBox.setValue(v));
        serviceTypeBox.setValue(r.getServiceType());
        vendorField.setText(r.getVendor());
        costField.setText(String.valueOf(r.getCost()));
        statusBox.setValue(r.getStatus());
        descArea.setText(r.getDescription());
    }

    @FXML
    private void onReset() {
        editing = null;
        formTitleLabel.setText("Schedule Maintenance");
        vendorField.clear();
        costField.clear();
        descArea.clear();
        statusBox.setValue("scheduled");
        maintenanceTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void onSave() {
        try {
            Vehicle v = vehicleBox.getValue();
            if (v == null) throw new IllegalArgumentException("Select a vehicle.");
            double cost = Double.parseDouble(costField.getText().trim());
            if (cost < 0) throw new IllegalArgumentException("Cost cannot be negative.");
            String desc = descArea.getText() != null ? descArea.getText().trim() : "";
            if (desc.isEmpty()) throw new IllegalArgumentException("Description is required.");

            boolean isCreate = (editing == null);
            MaintenanceRecord m = isCreate ? new MaintenanceRecord() : editing;
            m.setVehicleId(v.getId());
            m.setVehicleTitle(v.getTitle());
            m.setServiceType(serviceTypeBox.getValue());
            m.setVendor(vendorField.getText() != null ? vendorField.getText().trim() : "");
            m.setCost(cost);
            m.setStatus(statusBox.getValue());
            m.setDescription(desc);
            if (m.getScheduledDate() == null) m.setScheduledDate(Instant.now());
            if ("completed".equals(m.getStatus())) m.setCompletedDate(Instant.now());

            service.saveMaintenance(m, isCreate).thenRun(() -> Platform.runLater(() -> {
                UiHelper.toast("Maintenance record saved");
                onReset();
                load();
            })).exceptionally(ex -> { UiHelper.showError("Save Failed", ex); return null; });
        } catch (Exception e) {
            UiHelper.showError("Validation Error", e);
        }
    }
}
