package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Booking;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.List;

public class BookingsController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label countLabel;
    @FXML private TableView<Booking> bookingsTable;
    @FXML private TableColumn<Booking, String> colCode, colCustomer, colVehicle, colPeriod, colTotal, colStatus, colPayStatus;
    @FXML private Label detailTitleLabel, detailCustomerLabel, detailLocationLabel, detailPriceLabel, detailNotesLabel;
    @FXML private VBox actionsBox;
    @FXML private Button btnApprove, btnStart, btnComplete, btnReject, btnCancel;

    private final DriveRentService service = AppContext.get().getService();
    private List<Booking> allBookings = new ArrayList<>();
    private Booking selected;

    @FXML
    public void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList(
                "All Statuses", "pending", "confirmed", "active", "completed", "cancelled", "rejected"));
        statusFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilters());

        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookingCode()));
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCustomerName()));
        colVehicle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getVehicleTitle()));
        colPeriod.setCellValueFactory(c -> new SimpleStringProperty(
                UiHelper.formatDate(c.getValue().getPickupDate()) + " → " + UiHelper.formatDate(c.getValue().getReturnDate())));
        colTotal.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getTotalAmount())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        colPayStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPaymentStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);
        UiHelper.applyStatusPillCellFactory(colPayStatus);

        bookingsTable.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> showDetail(sel));
        load();
    }

    private void load() {
        service.listBookings().thenAccept(list -> {
            allBookings = list;
            Platform.runLater(this::applyFilters);
        }).exceptionally(ex -> { UiHelper.showError("Load Bookings Error", ex); return null; });
    }

    private void applyFilters() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        String st = statusFilter.getValue();

        List<Booking> filtered = allBookings.stream().filter(b -> {
            boolean mq = q.isEmpty() || b.getBookingCode().toLowerCase().contains(q)
                    || b.getCustomerName().toLowerCase().contains(q)
                    || b.getVehicleTitle().toLowerCase().contains(q);
            boolean ms = st == null || "All Statuses".equals(st) || st.equalsIgnoreCase(b.getStatus());
            return mq && ms;
        }).toList();

        bookingsTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText(filtered.size() + " booking" + (filtered.size() == 1 ? "" : "s"));
        if (!filtered.isEmpty() && selected == null) {
            bookingsTable.getSelectionModel().selectFirst();
        }
    }

    private void showDetail(Booking b) {
        selected = b;
        if (b == null) {
            actionsBox.setVisible(false);
            actionsBox.setManaged(false);
            detailTitleLabel.setText("Select a booking to inspect");
            detailCustomerLabel.setText("");
            detailLocationLabel.setText("");
            detailPriceLabel.setText("");
            detailNotesLabel.setText("");
            return;
        }
        detailTitleLabel.setText(b.getBookingCode() + " • " + b.getVehicleTitle());
        detailCustomerLabel.setText("Customer: " + b.getCustomerName() + " (" + b.getCustomerEmail() + ")\nPhone: " + b.getCustomerPhone());
        detailLocationLabel.setText("Pickup: " + b.getPickupLocation() + "\nReturn: " + b.getReturnLocation()
                + "\nDates: " + UiHelper.formatDateTime(b.getPickupDate()) + " → " + UiHelper.formatDateTime(b.getReturnDate()));
        detailPriceLabel.setText(String.format(
                "Subtotal (%d days @ %s): %s\nDiscount: -%s\nTax: %s\nSecurity Deposit: %s\nTotal: %s",
                b.getRentalDays(), UiHelper.formatCurrency(b.getDailyRate()),
                UiHelper.formatCurrency(b.getSubtotal()), UiHelper.formatCurrency(b.getDiscountAmount()),
                UiHelper.formatCurrency(b.getTaxAmount()), UiHelper.formatCurrency(b.getSecurityDeposit()),
                UiHelper.formatCurrency(b.getTotalAmount())));

        StringBuilder notes = new StringBuilder();
        if (b.getNotes() != null && !b.getNotes().isBlank()) notes.append("Customer notes: ").append(b.getNotes()).append("\n");
        if (b.getRejectionReason() != null && !b.getRejectionReason().isBlank()) notes.append("Rejection: ").append(b.getRejectionReason()).append("\n");
        if (b.getCancellationReason() != null && !b.getCancellationReason().isBlank()) notes.append("Cancellation: ").append(b.getCancellationReason());
        detailNotesLabel.setText(notes.toString());

        String st = b.getStatus() != null ? b.getStatus().toLowerCase() : "";
        actionsBox.setVisible(true);
        actionsBox.setManaged(true);
        toggleBtn(btnApprove, "pending".equals(st));
        toggleBtn(btnReject, "pending".equals(st));
        toggleBtn(btnStart, "confirmed".equals(st));
        toggleBtn(btnComplete, "active".equals(st));
        toggleBtn(btnCancel, "pending".equals(st) || "confirmed".equals(st));
    }

    private void toggleBtn(Button btn, boolean visible) {
        btn.setVisible(visible);
        btn.setManaged(visible);
    }

    @FXML private void onApprove() { updateStatus("confirmed", ""); }
    @FXML private void onStartRental() { updateStatus("active", ""); }
    @FXML private void onCompleteRental() { updateStatus("completed", ""); }

    @FXML
    private void onReject() {
        if (selected == null) return;
        UiHelper.promptText("Reject Booking", "Reject " + selected.getBookingCode(), "Mandatory Rejection Reason:", "")
                .ifPresent(reason -> {
                    if (reason.trim().length() < 3) {
                        UiHelper.showInfo("Validation", "Please provide a clear rejection reason.");
                        return;
                    }
                    updateStatus("rejected", reason.trim());
                });
    }

    @FXML
    private void onCancelBooking() {
        if (selected == null) return;
        UiHelper.promptText("Cancel Booking", "Cancel " + selected.getBookingCode(), "Cancellation Reason:", "Admin cancelled")
                .ifPresent(reason -> updateStatus("cancelled", reason));
    }

    private void updateStatus(String nextStatus, String reason) {
        if (selected == null) return;
        service.updateBookingStatus(selected.getId(), nextStatus, reason)
                .thenRun(() -> Platform.runLater(() -> {
                    UiHelper.toast("Booking " + selected.getBookingCode() + " updated to " + nextStatus);
                    selected = null;
                    load();
                }))
                .exceptionally(ex -> { UiHelper.showError("Booking Update Failed", ex); return null; });
    }
}
