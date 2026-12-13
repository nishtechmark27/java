package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Booking;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.AnalyticsCalculator;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class DashboardController {
    @FXML private Label kpiRevenueLabel;
    @FXML private Label kpiActiveRentalsLabel;
    @FXML private Label kpiUtilizationLabel;
    @FXML private Label kpiFleetSubLabel;
    @FXML private Label kpiPendingLabel;
    @FXML private Label loadingStatusLabel;
    @FXML private BarChart<String, Number> revenueBarChart;
    @FXML private PieChart fleetPieChart;
    @FXML private TableView<Booking> recentBookingsTable;
    @FXML private TableColumn<Booking, String> colCode;
    @FXML private TableColumn<Booking, String> colCustomer;
    @FXML private TableColumn<Booking, String> colVehicle;
    @FXML private TableColumn<Booking, String> colDates;
    @FXML private TableColumn<Booking, String> colTotal;
    @FXML private TableColumn<Booking, String> colStatus;
    @FXML private TableColumn<Booking, String> colActions;

    private final DriveRentService service = AppContext.get().getService();

    @FXML
    public void initialize() {
        setupTable();
        loadData();
    }

    private void setupTable() {
        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookingCode()));
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCustomerName()));
        colVehicle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVehicleTitle()));
        colDates.setCellValueFactory(c -> new SimpleStringProperty(
                UiHelper.formatDate(c.getValue().getPickupDate()) + " → " + UiHelper.formatDate(c.getValue().getReturnDate())));
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getTotalAmount())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);

        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button approveBtn = new Button("Approve");
            private final Button rejectBtn = new Button("Reject");
            private final HBox box = new HBox(6, approveBtn, rejectBtn);
            {
                approveBtn.getStyleClass().setAll("btn-success");
                rejectBtn.getStyleClass().setAll("btn-danger");
                approveBtn.setOnAction(e -> {
                    Booking b = getTableView().getItems().get(getIndex());
                    handleQuickStatus(b, "confirmed", "");
                });
                rejectBtn.setOnAction(e -> {
                    Booking b = getTableView().getItems().get(getIndex());
                    UiHelper.promptText("Reject Booking", "Reject " + b.getBookingCode(), "Reason:", "Vehicle unavailable")
                            .ifPresent(r -> handleQuickStatus(b, "rejected", r));
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Booking b = getTableView().getItems().get(getIndex());
                    boolean isPending = "pending".equalsIgnoreCase(b.getStatus());
                    setGraphic(isPending ? box : new Label("—"));
                }
            }
        });
    }

    private void handleQuickStatus(Booking b, String nextStatus, String reason) {
        loadingStatusLabel.setText("Updating " + b.getBookingCode() + "...");
        service.updateBookingStatus(b.getId(), nextStatus, reason)
                .thenRun(() -> Platform.runLater(() -> {
                    UiHelper.toast("Booking " + b.getBookingCode() + " marked " + nextStatus);
                    loadData();
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        loadingStatusLabel.setText("");
                        UiHelper.showError("Booking Update Failed", ex);
                    });
                    return null;
                });
    }

    private void loadData() {
        loadingStatusLabel.setText("Loading live metrics...");
        CompletableFuture<List<Vehicle>> vf = service.listVehicles();
        CompletableFuture<List<Booking>> bf = service.listBookings();
        CompletableFuture<List<PaymentRecord>> pf = service.listPayments();

        CompletableFuture.allOf(vf, bf, pf)
                .thenRun(() -> {
                    List<Vehicle> vehicles = vf.join();
                    List<Booking> bookings = bf.join();
                    List<PaymentRecord> payments = pf.join();

                    AnalyticsCalculator.DashboardKpis kpis = AnalyticsCalculator.computeKpis(vehicles, bookings, payments);
                    Map<String, Double> catRev = AnalyticsCalculator.revenueByCategory(vehicles, bookings);
                    Map<String, Integer> statusCounts = AnalyticsCalculator.fleetStatusCounts(vehicles);

                    Platform.runLater(() -> {
                        loadingStatusLabel.setText("");
                        kpiRevenueLabel.setText(UiHelper.formatCurrency(kpis.totalRevenue()));
                        kpiActiveRentalsLabel.setText(String.valueOf(kpis.activeRentals()));
                        kpiUtilizationLabel.setText(kpis.fleetUtilizationPercent() + "%");
                        kpiFleetSubLabel.setText(kpis.totalActiveVehicles() + " active vehicles");
                        kpiPendingLabel.setText(String.valueOf(kpis.pendingApprovals()));

                        revenueBarChart.getData().clear();
                        XYChart.Series<String, Number> series = new XYChart.Series<>();
                        catRev.forEach((cat, rev) -> series.getData().add(new XYChart.Data<>(cat, rev)));
                        revenueBarChart.getData().add(series);

                        fleetPieChart.getData().clear();
                        statusCounts.forEach((status, count) -> {
                            if (count > 0) {
                                fleetPieChart.getData().add(new PieChart.Data(status + " (" + count + ")", count));
                            }
                        });

                        recentBookingsTable.setItems(FXCollections.observableArrayList(
                                bookings.stream().limit(10).toList()));
                    });
                })
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        loadingStatusLabel.setText("Load error");
                        UiHelper.showError("Dashboard Error", ex);
                    });
                    return null;
                });
    }
}
