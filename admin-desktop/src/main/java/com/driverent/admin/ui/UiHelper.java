package com.driverent.admin.ui;

import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextInputDialog;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.function.Consumer;

public final class UiHelper {
    public static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
            .withZone(IST_ZONE);
    private static final DateTimeFormatter DATE_ONLY_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy")
            .withZone(IST_ZONE);

    private static Consumer<String> toastConsumer;

    private UiHelper() {}

    public static void registerToastConsumer(Consumer<String> consumer) {
        toastConsumer = consumer;
    }

    public static void toast(String message) {
        Platform.runLater(() -> {
            if (toastConsumer != null) {
                toastConsumer.accept(message);
            }
        });
    }

    /**
     * Formats monetary values using Indian numbering (₹1,000, ₹10,000, ₹1,00,000).
     */
    public static String formatCurrency(double amount) {
        boolean negative = amount < 0;
        double abs = Math.abs(amount);
        long whole = Math.round(abs * 100.0) / 100;
        long paise = Math.round((abs - whole) * 100.0);
        if (paise == 100) {
            whole += 1;
            paise = 0;
        }
        String grouped = formatIndianGrouping(whole);
        String formatted = paise > 0
                ? String.format("₹%s.%02d", grouped, paise)
                : String.format("₹%s", grouped);
        return negative ? "-" + formatted : formatted;
    }

    private static String formatIndianGrouping(long value) {
        String s = Long.toString(value);
        if (s.length() <= 3) return s;
        String lastThree = s.substring(s.length() - 3);
        String rest = s.substring(0, s.length() - 3);
        StringBuilder sb = new StringBuilder();
        while (rest.length() > 2) {
            sb.insert(0, "," + rest.substring(rest.length() - 2));
            rest = rest.substring(0, rest.length() - 2);
        }
        sb.insert(0, rest);
        return sb.append(",").append(lastThree).toString();
    }

    public static String formatDateTime(Instant instant) {
        return instant != null ? DT_FMT.format(instant) + " IST" : "—";
    }

    public static String formatDate(Instant instant) {
        return instant != null ? DATE_ONLY_FMT.format(instant) : "—";
    }

    public static void showError(String title, Throwable error) {
        String msg = error != null ? error.getMessage() : "Unexpected error";
        if (error != null && error.getCause() != null) {
            msg = error.getCause().getMessage();
        }
        String finalMsg = msg;
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle(title);
            alert.setHeaderText(title);
            alert.setContentText(finalMsg);
            alert.showAndWait();
        });
    }

    public static void showInfo(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }

    public static boolean confirm(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(title);
        alert.setContentText(message);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == ButtonType.OK;
    }

    public static Optional<String> promptText(String title, String header, String label, String defaultValue) {
        TextInputDialog dialog = new TextInputDialog(defaultValue);
        dialog.setTitle(title);
        dialog.setHeaderText(header);
        dialog.setContentText(label);
        return dialog.showAndWait();
    }

    public static <T> void applyStatusPillCellFactory(TableColumn<T, String> col) {
        col.setCellFactory(tc -> new TableCell<>() {
            private final Label pill = new Label();
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null || status.isBlank()) {
                    setGraphic(null);
                    setText(null);
                } else {
                    pill.setText(status.replace('_', ' ').toUpperCase());
                    pill.getStyleClass().setAll("pill", resolvePillClass(status));
                    setGraphic(pill);
                    setText(null);
                }
            }
        });
    }

    public static String resolvePillClass(String status) {
        if (status == null) return "pill-slate";
        return switch (status.toLowerCase()) {
            case "available", "confirmed", "paid", "completed", "active", "released" -> "pill-green";
            case "pending", "authorized", "scheduled", "in_progress", "partially_refunded" -> "pill-amber";
            case "rented", "held" -> "pill-blue";
            case "cancelled", "rejected", "failed", "suspended", "forfeited", "refunded" -> "pill-red";
            default -> "pill-slate";
        };
    }
}
