package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.AuditLog;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.ArrayList;
import java.util.List;

public class AuditLogsController {
    @FXML private TextField searchField;
    @FXML private ComboBox<String> entityFilter;
    @FXML private Label countLabel;
    @FXML private TableView<AuditLog> auditTable;
    @FXML private TableColumn<AuditLog, String> colTime, colActor, colAction, colEntity, colSummary;

    private final DriveRentService service = AppContext.get().getService();
    private List<AuditLog> allLogs = new ArrayList<>();

    @FXML
    public void initialize() {
        entityFilter.setItems(FXCollections.observableArrayList(
                "All Entities", "booking", "vehicle", "payment", "user", "maintenance", "category", "settings", "notification"));
        entityFilter.getSelectionModel().selectFirst();

        searchField.textProperty().addListener((o, a, b) -> applyFilters());
        entityFilter.valueProperty().addListener((o, a, b) -> applyFilters());

        colTime.setCellValueFactory(c -> new SimpleStringProperty(UiHelper.formatDateTime(c.getValue().getCreatedAt())));
        colActor.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getActorEmail() != null && !c.getValue().getActorEmail().isBlank()
                        ? c.getValue().getActorEmail() : c.getValue().getActorUid()));
        colAction.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAction()));
        colEntity.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEntityType() + ":" + c.getValue().getEntityId()));
        colSummary.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getSummary()));

        service.listAuditLogs().thenAccept(list -> {
            allLogs = list;
            Platform.runLater(this::applyFilters);
        }).exceptionally(ex -> { UiHelper.showError("Load Audit Logs Error", ex); return null; });
    }

    private void applyFilters() {
        String q = searchField.getText() != null ? searchField.getText().trim().toLowerCase() : "";
        String ent = entityFilter.getValue();
        List<AuditLog> filtered = allLogs.stream().filter(l -> {
            boolean mq = q.isEmpty() || l.getAction().toLowerCase().contains(q)
                    || l.getSummary().toLowerCase().contains(q)
                    || l.getActorEmail().toLowerCase().contains(q);
            boolean me = ent == null || "All Entities".equals(ent) || ent.equalsIgnoreCase(l.getEntityType());
            return mq && me;
        }).toList();
        auditTable.setItems(FXCollections.observableArrayList(filtered));
        countLabel.setText(filtered.size() + " log entries");
    }
}
