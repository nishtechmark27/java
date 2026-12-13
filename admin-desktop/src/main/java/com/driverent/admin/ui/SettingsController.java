package com.driverent.admin.ui;

import com.driverent.admin.config.AppContext;
import com.driverent.admin.config.FirebaseConfig;
import com.driverent.admin.model.AdminUser;
import com.driverent.admin.model.SystemSettings;
import com.driverent.admin.service.DriveRentService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

import java.util.Arrays;

public class SettingsController {
    @FXML private TextField taxRateField, weeklyDiscountField, freeCancelHoursField, lateCancelFeeField;
    @FXML private CheckBox autoConfirmCheck, requireLicenseCheck;
    @FXML private TextField companyNameField, supportEmailField, supportPhoneField;
    @FXML private TextField defaultCityField, defaultDistrictField, defaultStateField, defaultPinField, currencyField, timezoneField;
    @FXML private TextArea locationsArea;
    @FXML private TextField fbProjectIdField, fbWebApiKeyField, fbBucketField;
    @FXML private CheckBox fbEmulatorCheck;
    @FXML private Label profileInfoLabel;

    private final DriveRentService service = AppContext.get().getService();
    private final FirebaseConfig fbConfig = AppContext.get().getFirebaseConfig();
    private SystemSettings currentSettings = new SystemSettings();

    @FXML
    public void initialize() {
        fbProjectIdField.setText(fbConfig.getProjectId());
        fbWebApiKeyField.setText(fbConfig.getWebApiKey());
        fbBucketField.setText(fbConfig.getStorageBucket());
        fbEmulatorCheck.setSelected(fbConfig.isUseEmulator());

        AdminUser admin = service.getCurrentAdmin();
        if (admin != null) {
            profileInfoLabel.setText("Name: " + admin.getDisplayName()
                    + "\nEmail: " + admin.getEmail()
                    + "\nRole: " + admin.getRole()
                    + "\nUID: " + admin.getUid());
        }

        service.loadSettings().thenAccept(s -> Platform.runLater(() -> {
            currentSettings = s;
            taxRateField.setText(String.valueOf(s.getTaxRate()));
            weeklyDiscountField.setText(String.valueOf(s.getWeeklyDiscountPercent()));
            freeCancelHoursField.setText(String.valueOf(s.getFreeCancellationHours()));
            lateCancelFeeField.setText(String.valueOf(s.getLateCancellationFeePercent()));
            autoConfirmCheck.setSelected(s.isAutoConfirmBookings());
            requireLicenseCheck.setSelected(s.isRequireLicenseVerification());
            companyNameField.setText(s.getCompanyName());
            supportEmailField.setText(s.getSupportEmail());
            supportPhoneField.setText(s.getSupportPhone());
            defaultCityField.setText(s.getDefaultCity());
            defaultDistrictField.setText(s.getDefaultDistrict());
            defaultStateField.setText(s.getDefaultState());
            defaultPinField.setText(s.getDefaultPinCode());
            currencyField.setText(s.getCurrency());
            timezoneField.setText(s.getTimezone());
            locationsArea.setText(String.join(", ", s.getPickupLocations()));
        })).exceptionally(ex -> { UiHelper.showError("Load Settings Error", ex); return null; });
    }

    @FXML
    private void onSaveSystemSettings() {
        try {
            currentSettings.setTaxRate(Double.parseDouble(taxRateField.getText().trim()));
            currentSettings.setWeeklyDiscountPercent(Double.parseDouble(weeklyDiscountField.getText().trim()));
            currentSettings.setFreeCancellationHours(Integer.parseInt(freeCancelHoursField.getText().trim()));
            currentSettings.setLateCancellationFeePercent(Double.parseDouble(lateCancelFeeField.getText().trim()));
            currentSettings.setAutoConfirmBookings(autoConfirmCheck.isSelected());
            currentSettings.setRequireLicenseVerification(requireLicenseCheck.isSelected());
            currentSettings.setCompanyName(companyNameField.getText().trim());
            currentSettings.setSupportEmail(supportEmailField.getText().trim());
            currentSettings.setSupportPhone(supportPhoneField.getText().trim());
            currentSettings.setDefaultCity(defaultCityField.getText().trim());
            currentSettings.setDefaultDistrict(defaultDistrictField.getText().trim());
            currentSettings.setDefaultState(defaultStateField.getText().trim());
            currentSettings.setDefaultPinCode(defaultPinField.getText().trim());
            currentSettings.setCurrency(currencyField.getText().trim().isEmpty() ? "INR" : currencyField.getText().trim());
            currentSettings.setTimezone(timezoneField.getText().trim().isEmpty() ? "Asia/Kolkata" : timezoneField.getText().trim());
            currentSettings.setPickupLocations(Arrays.stream(locationsArea.getText().split(","))
                    .map(String::trim).filter(x -> !x.isEmpty()).toList());

            service.saveSettings(currentSettings).thenRun(() -> Platform.runLater(() ->
                    UiHelper.toast("System settings saved")))
                    .exceptionally(ex -> { UiHelper.showError("Save Settings Failed", ex); return null; });
        } catch (Exception e) {
            UiHelper.showError("Validation Error", e);
        }
    }

    @FXML
    private void onSaveFirebaseConfig() {
        fbConfig.setProjectId(fbProjectIdField.getText());
        fbConfig.setWebApiKey(fbWebApiKeyField.getText());
        fbConfig.setStorageBucket(fbBucketField.getText());
        fbConfig.setUseEmulator(fbEmulatorCheck.isSelected());
        try {
            fbConfig.save();
            UiHelper.showInfo("Firebase Config Saved",
                    "Saved to " + FirebaseConfig.getDefaultConfigPath() + ".\nSign out and sign back in to connect.");
        } catch (Exception e) {
            UiHelper.showError("Save Failed", e);
        }
    }

    @FXML
    private void onResetPassword() {
        AdminUser admin = service.getCurrentAdmin();
        if (admin == null || admin.isDemoMode()) {
            UiHelper.showInfo("Demo Mode", "Password reset requires a live Firebase Auth session.");
            return;
        }
        service.sendPasswordReset(admin.getEmail()).thenRun(() -> Platform.runLater(() ->
                UiHelper.showInfo("Email Sent", "Password reset instructions sent to " + admin.getEmail())))
                .exceptionally(ex -> { UiHelper.showError("Reset Failed", ex); return null; });
    }
}
