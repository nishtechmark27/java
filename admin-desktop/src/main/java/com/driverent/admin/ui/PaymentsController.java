package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.PaymentRecord;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;

public class PaymentsController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private Label summaryLabel;
    @FXML private TableView<PaymentRecord> paymentsTable;
    @FXML private TableColumn<PaymentRecord, String> colCode, colCustomer, colAmount, colDeposit, colRefunded, colStatus, colDepositStatus, colActions;

    private final DriveRentService service = AppContext.get().getService();
    private List<PaymentRecord> allPayments = new ArrayList<>();

    @FXML
    public void initialize() {
        statusFilter.setItems(FXCollections.observableArrayList(
                "All", "pending", "authorized", "paid", "partially_refunded", "refunded", "failed"));
        statusFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        statusFilter.valueProperty().addListener((o, a, b) -> applyFilters());

        colCode.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBookingCode()));
        colCustomer.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCustomerName()));
        colAmount.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getAmount())));
        colDeposit.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getDepositAmount())));
        colRefunded.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatCurrency(c.getValue().getRefundedAmount())));
        colStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus()));
        colDepositStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDepositStatus()));
        UiHelper.applyStatusPillCellFactory(colStatus);
        UiHelper.applyStatusPillCellFactory(colDepositStatus);

        colActions.setCellFactory(tc -> new TableCell<>() {
            private final Button paidBtn = new Button("Mark Paid");
            private final Button refundBtn = new Button("Refund");
            private final Button depositBtn = new Button("Release Dep.");
            private final HBox box = new HBox(6, paidBtn, refundBtn, depositBtn);
            {
                paidBtn.getStyleClass().setAll("btn-success");
                refundBtn.getStyleClass().setAll("btn-danger");
                depositBtn.getStyleClass().setAll("btn-soft-blue");

                paidBtn.setOnAction(e -> {
                    PaymentRecord p = getTableView().getItems().get(getIndex());
                    execAction(p.getId(), "mark_paid", 0, "", p.getTransactionRef());
                });
                refundBtn.setOnAction(e -> {
                    PaymentRecord p = getTableView().getItems().get(getIndex());
                    double remaining = Math.max(0, p.getAmount() - p.getRefundedAmount());
                    UiHelper.promptText("Issue Refund", "Refund for " + p.getBookingCode(),
                                    "Refund amount (max " + UiHelper.formatCurrency(remaining) + "):",
                                    String.format("%.2f", remaining))
                            .ifPresent(amtStr -> {
                                try {
                                    double amt = Double.parseDouble(amtStr.trim());
                                    execAction(p.getId(), "refund", amt, "Admin refund", "");
                                } catch (NumberFormatException ex) {
                                    UiHelper.showInfo("Invalid Amount", "Enter a valid numeric refund amount.");
                                }
                            });
                });
                depositBtn.setOnAction(e -> {
                    PaymentRecord p = getTableView().getItems().get(getIndex());
                    execAction(p.getId(), "release_deposit", 0, "", "");
                });
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) setGraphic(null);
                else {
                    PaymentRecord p = getTableView().getItems().get(getIndex());
                    paidBtn.setDisable("paid".equalsIgnoreCase(p.getStatus()) || "refunded".equalsIgnoreCase(p.getStatus()));
                    refundBtn.setDisable("refunded".equalsIgnoreCase(p.getStatus()) || p.getAmount() <= p.getRefundedAmount());
                    depositBtn.setDisable("released".equalsIgnoreCase(p.getDepositStatus()));
                    setGraphic(box);
                }
            }
        });
        load();
    }

    private void execAction(String paymentId, String action, double refundAmount, String reason, String txRef) {
        service.processPaymentAction(paymentId, action, refundAmount, reason, txRef)
                .thenRun(() -> Platform.runLater(() -> {
                    UiHelper.toast("Payment updated (" + action.replace('_', ' ') + ")");
                    load();
                }))
                .exceptionally(ex -> { UiHelper.showError("Payment Action Failed", ex); return null; });
    }

    private void load() {
        service.listPayments().thenAccept(list -> {
            allPayments = list;
            Platform.runLater(this::applyFilters);
        }).exceptionally(ex -> { UiHelper.showError("Load Payments Error", ex); return null; });
    }

    private void applyFilters() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        String st = statusFilter.getValue();
        List<PaymentRecord> filtered = allPayments.stream().filter(p -> {
            boolean mq = q.isEmpty() || p.getBookingCode().toLowerCase().contains(q)
                    || p.getCustomerName().toLowerCase().contains(q)
                    || p.getTransactionRef().toLowerCase().contains(q);
            boolean ms = st == null || "All".equals(st) || st.equalsIgnoreCase(p.getStatus());
            return mq && ms;
        }).toList();
        paymentsTable.setItems(FXCollections.observableArrayList(filtered));
        double totalPaid = filtered.stream().filter(p -> "paid".equalsIgnoreCase(p.getStatus()) || "partially_refunded".equalsIgnoreCase(p.getStatus()))
                .mapToDouble(p -> p.getAmount() - p.getRefundedAmount()).sum();
        summaryLabel.setText(filtered.size() + " records • Net Collected: " + UiHelper.formatCurrency(totalPaid));
    }
}
