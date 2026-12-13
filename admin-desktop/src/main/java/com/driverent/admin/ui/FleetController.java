package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Category;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class FleetController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private TableView<Vehicle> fleetTable;
    @FXML private TableColumn<Vehicle, String> colTitle;
    @FXML private TableColumn<Vehicle, String> colCategory;
    @FXML private TableColumn<Vehicle, String> colSpecs;
    @FXML private TableColumn<Vehicle, String> colRate;
    @FXML private TableColumn<Vehicle, String> colDeposit;
    @FXML private TableColumn<Vehicle, String> colLocation;
    @FXML private TableColumn<Vehicle, String> colStatus;
    @FXML private TableColumn<Vehicle, String> colActions;

    private final DriveRentService service = AppContext.get().getService();
    private List<Vehicle> allVehicles = new ArrayList<>();
    private List<Category> allCategories = new ArrayList<>();

    @FXML
    public void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList("All Statuses", "available", "rented", "maintenance", "archived"));
        statusFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        categoryFilter.valueProperty().addListener((o, a, b) -> applyFilters());
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilters());

        setupTable();
        loadData();
    }

    private void setupTable() {
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle() + " (" + c.getValue().getLicensePlate() + ")"));
        colCategory.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCategoryName()));
        colSpecs.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getTransmission() + " • " + c.getValue().getFuelType() + " • " + c.getValue().getSeats() + " seats"));
        colRate.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getDailyRate())));
        colDeposit.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getSecurityDeposit())));
        colLocation.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getLocation()));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);

        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button archBtn = new Button("Archive");
            private final Button delBtn = new Button("Delete");
            private final HBox box = new HBox(6, editBtn, archBtn, delBtn);
            {
                editBtn.getStyleClass().setAll("btn-soft-blue");
                archBtn.getStyleClass().setAll("btn-secondary");
                delBtn.getStyleClass().setAll("btn-danger");

                editBtn.setOnAction(e -> openVehicleDialog(getTableView().getItems().get(getIndex())));
                archBtn.setOnAction(e -> {
                    Vehicle v = getTableView().getItems().get(getIndex());
                    boolean archive = !v.isArchived();
                    service.archiveVehicle(v, archive).thenRun(() -> Platform.runLater(() -> {
                        UiHelper.toast(archive ? "Vehicle archived" : "Vehicle restored");
                        loadData();
                    })).exceptionally(ex -> { UiHelper.showError("Archive Failed", ex); return null; });
                });
                delBtn.setOnAction(e -> {
                    Vehicle v = getTableView().getItems().get(getIndex());
                    if (UiHelper.confirm("Delete Vehicle", "Permanently delete " + v.getTitle() + "?")) {
                        service.deleteVehicle(v.getId()).thenRun(() -> Platform.runLater(() -> {
                            UiHelper.toast("Vehicle deleted");
                            loadData();
                        })).exceptionally(ex -> { UiHelper.showError("Delete Failed", ex); return null; });
                    }
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Vehicle v = getTableView().getItems().get(getIndex());
                    archBtn.setText(v.isArchived() ? "Restore" : "Archive");
                    setGraphic(box);
                }
            }
        });
    }

    private void loadData() {
        service.listCategories().thenAccept(cats -> {
            allCategories = cats;
            List<String> catNames = new ArrayList<>();
            catNames.add("All Categories");
            cats.forEach(c -> catNames.add(c.getName()));
            Platform.runLater(() -> {
                categoryFilter.setItems(FXCollections.observableArrayList(catNames));
                if (categoryFilter.getValue() == null) categoryFilter.getSelectionModel().selectFirst();
            });
        });

        service.listVehicles().thenAccept(list -> {
            allVehicles = list;
            Platform.runLater(this::applyFilters);
        }).exceptionally(ex -> { UiHelper.showError("Load Fleet Error", ex); return null; });
    }

    private void applyFilters() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        String cat = categoryFilter.getValue();
        String status = statusFilter.getValue();

        List<Vehicle> filtered = allVehicles.stream().filter(v -> {
            boolean matchesQ = q.isEmpty()
                    || v.getTitle().toLowerCase().contains(q)
                    || v.getLicensePlate().toLowerCase().contains(q)
                    || v.getLocation().toLowerCase().contains(q);
            boolean matchesCat = cat == null || "All Categories".equals(cat) || cat.equalsIgnoreCase(v.getCategoryName());
            boolean matchesStatus = status == null || "All Statuses".equals(status) || status.equalsIgnoreCase(v.getStatus());
            return matchesQ && matchesCat && matchesStatus;
        }).toList();

        fleetTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText(filtered.size() + " vehicle" + (filtered.size() == 1 ? "" : "s"));
    }

    @FXML
    private void onAddVehicle() {
        openVehicleDialog(null);
    }

    private void openVehicleDialog(Vehicle existing) {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(getClass().getResource("/fxml/VehicleDialog.fxml")));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/styles/driverent.css")).toExternalForm());

            VehicleDialogController ctrl = loader.getController();
            ctrl.setData(existing, allCategories, () -> {
                UiHelper.toast(existing == null ? "Vehicle added" : "Vehicle updated");
                loadData();
            });

            Stage dialog = new Stage();
            dialog.initModality(Modality.APPLICATION_MODAL);
            dialog.setTitle(existing == null ? "Add New Vehicle" : "Edit " + existing.getTitle());
            dialog.setScene(scene);
            dialog.showAndWait();
        } catch (Exception e) {
            UiHelper.showError("Dialog Error", e);
        }
    }
}
