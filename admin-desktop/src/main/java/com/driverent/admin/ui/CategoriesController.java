package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Category;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class CategoriesController {
    @FXML private TableView<Category> categoriesTable;
    @FXML private TableColumn<Category, String> colOrder, colName, colMultiplier, colActive, colDesc;
    @FXML private Label formTitleLabel;
    @FXML private TextField nameField, orderField, multiplierField;
    @FXML private TextArea descArea;
    @FXML private CheckBox activeCheck;

    private final DriveRentService service = AppContext.get().getService();
    private Category editing;

    @FXML
    public void initialize() {
        colOrder.setCellValueFactory(c -> new SimpleStringProperty(String.valueOf(c.getValue().getSortOrder())));
        colName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getName()));
        colMultiplier.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDepositMultiplier() + "x"));
        colActive.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().isActive() ? "active" : "archived"));
        UiHelper.applyStatusPillCellFactory(colActive);
        colDesc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDescription()));

        categoriesTable.getSelectionModel().selectedItemProperty().addListener((o, a, sel) -> {
            if (sel != null) populate(sel);
        });
        onReset();
        load();
    }

    private void load() {
        service.listCategories().thenAccept(list -> Platform.runLater(() ->
                categoriesTable.setItems(FXCollections.observableArrayList(list))))
                .exceptionally(ex -> { UiHelper.showError("Load Categories Error", ex); return null; });
    }

    private void populate(Category c) {
        editing = c;
        formTitleLabel.setText("Edit: " + c.getName());
        nameField.setText(c.getName());
        descArea.setText(c.getDescription());
        orderField.setText(String.valueOf(c.getSortOrder()));
        multiplierField.setText(String.valueOf(c.getDepositMultiplier()));
        activeCheck.setSelected(c.isActive());
    }

    @FXML
    private void onReset() {
        editing = null;
        formTitleLabel.setText("Add New Category");
        nameField.clear();
        descArea.clear();
        orderField.setText("1");
        multiplierField.setText("1.0");
        activeCheck.setSelected(true);
        categoriesTable.getSelectionModel().clearSelection();
    }

    @FXML
    private void onSave() {
        try {
            String name = nameField.getText() != null ? nameField.getText().trim() : "";
            if (name.isEmpty()) throw new IllegalArgumentException("Category name is required.");
            int order = Integer.parseInt(orderField.getText().trim());
            double mult = Double.parseDouble(multiplierField.getText().trim());
            if (mult < 0.5 || mult > 5.0) throw new IllegalArgumentException("Deposit multiplier must be between 0.5 and 5.0.");

            boolean isCreate = (editing == null);
            Category c = isCreate ? new Category() : editing;
            c.setName(name);
            c.setDescription(descArea.getText() != null ? descArea.getText().trim() : "");
            c.setSortOrder(order);
            c.setDepositMultiplier(mult);
            c.setActive(activeCheck.isSelected());

            service.saveCategory(c, isCreate).thenRun(() -> Platform.runLater(() -> {
                UiHelper.toast("Category saved");
                onReset();
                load();
            })).exceptionally(ex -> { UiHelper.showError("Save Failed", ex); return null; });
        } catch (Exception e) {
            UiHelper.showError("Validation Error", e);
        }
    }
}
