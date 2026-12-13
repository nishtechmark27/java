package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.model.Category;
import com.driverent.admin.model.Vehicle;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

public class VehicleDialogController {
    @FXML private Label headerLabel;
    @FXML private TextField makeField, modelField, yearField, rateField, depositField;
    @FXML private ComboBox<Category> categoryBox;
    @FXML private ComboBox<String> transmissionBox, fuelBox, statusBox;
    @FXML private TextField seatsField, doorsField, mileageField, plateField, locationField, colorField, featuresField, imageUrlInput;
    @FXML private TextArea descriptionArea;
    @FXML private ListView<String> imagesListView;
    @FXML private ImageView previewImageView;
    @FXML private ProgressIndicator uploadSpinner;
    @FXML private Label errorLabel;
    @FXML private Button saveButton;

    private final DriveRentService service = AppContext.get().getService();
    private Vehicle vehicle;
    private boolean isCreate;
    private Runnable onSaved;

    @FXML
    public void initialize() {
        transmissionBox.setItems(FXCollections.observableArrayList("Automatic", "Manual"));
        fuelBox.setItems(FXCollections.observableArrayList("Electric", "Hybrid", "Petrol", "Diesel"));
        statusBox.setItems(FXCollections.observableArrayList("available", "rented", "maintenance", "archived"));
        imagesListView.getSelectionModel().selectedItemProperty().addListener((o, a, url) -> {
            if (url != null && !url.isBlank()) {
                try {
                    previewImageView.setImage(new Image(url, true));
                } catch (Exception ignored) {}
            }
        });
    }

    public void setData(Vehicle existing, List<Category> categories, Runnable onSaved) {
        this.onSaved = onSaved;
        this.isCreate = (existing == null);
        this.vehicle = existing != null ? existing : new Vehicle();
        if (this.isCreate) {
            this.vehicle.setId("veh-" + UUID.randomUUID().toString().substring(0, 8));
        }

        headerLabel.setText(isCreate ? "Add New Vehicle" : "Edit " + vehicle.getTitle());
        categoryBox.setItems(FXCollections.observableArrayList(categories));

        makeField.setText(vehicle.getMake());
        modelField.setText(vehicle.getModel());
        yearField.setText(vehicle.getYear() > 0 ? String.valueOf(vehicle.getYear()) : "2025");
        rateField.setText(vehicle.getDailyRate() > 0 ? String.valueOf(vehicle.getDailyRate()) : "");
        depositField.setText(vehicle.getSecurityDeposit() > 0 ? String.valueOf(vehicle.getSecurityDeposit()) : "300");
        transmissionBox.setValue(vehicle.getTransmission() != null ? vehicle.getTransmission() : "Automatic");
        fuelBox.setValue(vehicle.getFuelType() != null ? vehicle.getFuelType() : "Petrol");
        statusBox.setValue(vehicle.getStatus() != null ? vehicle.getStatus() : "available");
        seatsField.setText(String.valueOf(vehicle.getSeats() > 0 ? vehicle.getSeats() : 5));
        doorsField.setText(String.valueOf(vehicle.getDoors() > 0 ? vehicle.getDoors() : 4));
        mileageField.setText(String.valueOf((int) vehicle.getMileageKm()));
        plateField.setText(vehicle.getLicensePlate());
        locationField.setText(vehicle.getLocation());
        colorField.setText(vehicle.getColor());
        featuresField.setText(String.join(", ", vehicle.getFeatures()));
        descriptionArea.setText(vehicle.getDescription());

        if (vehicle.getCategoryId() != null) {
            categories.stream().filter(c -> c.getId().equals(vehicle.getCategoryId())).findFirst()
                    .ifPresent(c -> categoryBox.setValue(c));
        } else if (!categories.isEmpty()) {
            categoryBox.getSelectionModel().selectFirst();
        }

        imagesListView.setItems(FXCollections.observableArrayList(vehicle.getImageUrls()));
        if (!vehicle.getImageUrls().isEmpty()) {
            imagesListView.getSelectionModel().selectFirst();
        }
    }

    @FXML
    private void onUploadImage() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select Vehicle Image");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.webp"));
        File file = chooser.showOpenDialog(saveButton.getScene().getWindow());
        if (file == null) return;

        uploadSpinner.setVisible(true);
        uploadSpinner.setManaged(true);
        service.uploadVehicleImage(file, vehicle.getId())
                .thenAccept(url -> Platform.runLater(() -> {
                    uploadSpinner.setVisible(false);
                    uploadSpinner.setManaged(false);
                    imagesListView.getItems().add(url);
                    imagesListView.getSelectionModel().select(url);
                    UiHelper.toast("Image uploaded");
                }))
                .exceptionally(ex -> {
                    Platform.runLater(() -> {
                        uploadSpinner.setVisible(false);
                        uploadSpinner.setManaged(false);
                        errorLabel.setText(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                    });
                    return null;
                });
    }

    @FXML
    private void onAddImageUrl() {
        String url = imageUrlInput.getText() != null ? imageUrlInput.getText().trim() : "";
        if (!url.startsWith("http")) {
            errorLabel.setText("Enter a valid http/https image URL.");
            return;
        }
        imagesListView.getItems().add(url);
        imagesListView.getSelectionModel().select(url);
        imageUrlInput.clear();
        errorLabel.setText("");
    }

    @FXML
    private void onRemoveImage() {
        int idx = imagesListView.getSelectionModel().getSelectedIndex();
        if (idx >= 0) {
            imagesListView.getItems().remove(idx);
            previewImageView.setImage(null);
        }
    }

    @FXML
    private void onSave() {
        try {
            String make = requireText(makeField, "Make");
            String model = requireText(modelField, "Model");
            int year = Integer.parseInt(requireText(yearField, "Year"));
            double rate = Double.parseDouble(requireText(rateField, "Daily Rate"));
            double deposit = Double.parseDouble(requireText(depositField, "Security Deposit"));
            Category cat = categoryBox.getValue();
            if (cat == null) throw new IllegalArgumentException("Select a category.");
            if (rate <= 0) throw new IllegalArgumentException("Daily rate must be > 0.");

            vehicle.setMake(make);
            vehicle.setModel(model);
            vehicle.setYear(year);
            vehicle.setTitle(year + " " + make + " " + model);
            vehicle.setCategoryId(cat.getId());
            vehicle.setCategoryName(cat.getName());
            vehicle.setDailyRate(rate);
            vehicle.setSecurityDeposit(deposit);
            vehicle.setTransmission(transmissionBox.getValue());
            vehicle.setFuelType(fuelBox.getValue());
            vehicle.setSeats(Integer.parseInt(seatsField.getText().trim()));
            vehicle.setDoors(Integer.parseInt(doorsField.getText().trim()));
            vehicle.setMileageKm(Double.parseDouble(mileageField.getText().trim()));
            vehicle.setLicensePlate(requireText(plateField, "License Plate"));
            vehicle.setLocation(requireText(locationField, "Pickup Location"));
            vehicle.setColor(colorField.getText() != null ? colorField.getText().trim() : "");
            vehicle.setStatus(statusBox.getValue());
            vehicle.setArchived("archived".equals(statusBox.getValue()));
            vehicle.setDescription(descriptionArea.getText() != null ? descriptionArea.getText().trim() : "");

            List<String> features = Arrays.stream((featuresField.getText() != null ? featuresField.getText() : "").split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).toList();
            vehicle.setFeatures(new ArrayList<>(features));
            vehicle.setImageUrls(new ArrayList<>(imagesListView.getItems()));

            saveButton.setDisable(true);
            service.saveVehicle(vehicle, isCreate)
                    .thenRun(() -> Platform.runLater(() -> {
                        if (onSaved != null) onSaved.run();
                        close();
                    }))
                    .exceptionally(ex -> {
                        Platform.runLater(() -> {
                            saveButton.setDisable(false);
                            errorLabel.setText(ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage());
                        });
                        return null;
                    });
        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
        }
    }

    private String requireText(TextField tf, String label) {
        String v = tf.getText() != null ? tf.getText().trim() : "";
        if (v.isEmpty()) throw new IllegalArgumentException(label + " is required.");
        return v;
    }

    @FXML
    private void onCancel() { close(); }

    private void close() {
        ((Stage) saveButton.getScene().getWindow()).close();
    }
}
