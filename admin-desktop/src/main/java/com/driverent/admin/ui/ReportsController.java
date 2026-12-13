package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Booking;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.AnalyticsCalculator;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

public class ReportsController {
    @FXML private BarChart<String, Number> categoryRevenueChart;
    @FXML private Label summaryTextLabel;

    private final DriveRentService service = AppContext.get().getService();
    private List<Vehicle> vehicles = List.of();
    private List<Booking> bookings = List.of();
    private List<PaymentRecord> payments = List.of();

    @FXML
    public void initialize() {
        CompletableFuture<List<Vehicle>> vf = service.listVehicles();
        CompletableFuture<List<Booking>> bf = service.listBookings();
        CompletableFuture<List<PaymentRecord>> pf = service.listPayments();

        CompletableFuture.allOf(vf, bf, pf).thenRun(() -> {
            vehicles = vf.join();
            bookings = bf.join();
            payments = pf.join();

            AnalyticsCalculator.DashboardKpis kpis = AnalyticsCalculator.computeKpis(vehicles, bookings, payments);
            Map<String, Double> catRev = AnalyticsCalculator.revenueByCategory(vehicles, bookings);

            long completed = bookings.stream().filter(b -> "completed".equalsIgnoreCase(b.getStatus())).count();
            long cancelled = bookings.stream().filter(b -> "cancelled".equalsIgnoreCase(b.getStatus()) || "rejected".equalsIgnoreCase(b.getStatus())).count();
            double totalRefunds = payments.stream().mapToDouble(PaymentRecord::getRefundedAmount).sum();

            Platform.runLater(() -> {
                categoryRevenueChart.getData().clear();
                XYChart.Series<String, Number> series = new XYChart.Series<>();
                catRev.forEach((k, v) -> series.getData().add(new XYChart.Data<>(k, v)));
                categoryRevenueChart.getData().add(series);

                summaryTextLabel.setText(String.format(
                        "Total Fleet Vehicles: %d\nFleet Utilization: %.1f%%\nTotal Bookings: %d\n" +
                        "Active Rentals: %d\nCompleted Rentals: %d\nCancelled / Rejected: %d\n\n" +
                        "Net Collected Revenue: %s\nTotal Refunded: %s",
                        vehicles.size(), kpis.fleetUtilizationPercent(), bookings.size(),
                        kpis.activeRentals(), completed, cancelled,
                        UiHelper.formatCurrency(kpis.totalRevenue()),
                        UiHelper.formatCurrency(totalRefunds)
                ));
            });
        }).exceptionally(ex -> { UiHelper.showError("Reports Error", ex); return null; });
    }

    @FXML
    private void onExportBookings() {
        exportCsv("driverent-bookings.csv", AnalyticsCalculator.bookingsToCsv(bookings));
    }

    @FXML
    private void onExportPayments() {
        exportCsv("driverent-payments.csv", AnalyticsCalculator.paymentsToCsv(payments));
    }

    private void exportCsv(String defaultName, String csvContent) {
        FileChooser chooser = new FileChooser();
        chooser.setInitialFileName(defaultName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        File file = chooser.showSaveDialog(summaryTextLabel.getScene().getWindow());
        if (file == null) return;
        try {
            Files.writeString(file.toPath(), csvContent, StandardCharsets.UTF_8);
            UiHelper.toast("Exported " + file.getName());
        } catch (Exception e) {
            UiHelper.showError("Export Failed", e);
        }
    }
}
