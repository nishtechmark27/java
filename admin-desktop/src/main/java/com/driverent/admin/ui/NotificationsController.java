package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.AppNotification;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class NotificationsController {
    @FXML private TableView<AppNotification> notificationsTable;
    @FXML private TableColumn<AppNotification, String> colTarget, colType, colTitle, colBody, colDate;
    @FXML private TextField userIdField, titleField;
    @FXML private ComboBox<String> typeBox;
    @FXML private TextArea bodyArea;

    private final DriveRentService service = AppContext.get().getService();

    @FXML
    public void initialize() {
        typeBox.setItems(FXCollections.observableArrayList("system", "promo", "booking_update", "payment_update"));
        typeBox.getSelectionModel().selectFirst();

        colTarget.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getUserId()));
        colType.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getType()));
        colTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colBody.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBody()));
        colDate.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatDateTime(c.getValue().getCreatedAt())));
        load();
    }

    private void load() {
        service.listNotifications().thenAccept(list -> Platform.runLater(() ->
                notificationsTable.setItems(FXCollections.observableArrayList(list))))
                .exceptionally(ex -> { UiHelper.showError("Load Notifications Error", ex); return null; });
    }

    @FXML
    private void onSend() {
        String target = userIdField.getText() != null ? userIdField.getText().trim() : "ALL";
        String title = titleField.getText() != null ? titleField.getText().trim() : "";
        String body = bodyArea.getText() != null ? bodyArea.getText().trim() : "";
        if (title.isEmpty() || body.isEmpty()) {
            UiHelper.showInfo("Validation", "Title and message are required.");
            return;
        }
        service.sendNotification(target.isEmpty() ? "ALL" : target, title, body, typeBox.getValue())
                .thenRun(() -> Platform.runLater(() -> {
                    UiHelper.toast("Notification sent");
                    titleField.clear();
                    bodyArea.clear();
                    load();
                }))
                .exceptionally(ex -> { UiHelper.showError("Send Failed", ex); return null; });
    }
}
