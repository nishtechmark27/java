package com.driverent.admin;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Objects;

public class DriveRentAdminApp extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        stage.setTitle("DriveRent Admin Console");
        stage.setMinWidth(1120);
        stage.setMinHeight(720);
        showLogin();
        stage.show();
    }

    public static void showLogin() throws Exception {
        Parent root = FXMLLoader.load(Objects.requireNonNull(
                DriveRentAdminApp.class.getResource("/fxml/LoginView.fxml")));
        Scene scene = new Scene(root, 1180, 760);
        scene.getStylesheets().add(Objects.requireNonNull(
                DriveRentAdminApp.class.getResource("/styles/driverent.css")).toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static void showMainLayout() throws Exception {
        Parent root = FXMLLoader.load(Objects.requireNonNull(
                DriveRentAdminApp.class.getResource("/fxml/MainLayout.fxml")));
        Scene scene = new Scene(root, 1340, 840);
        scene.getStylesheets().add(Objects.requireNonNull(
                DriveRentAdminApp.class.getResource("/styles/driverent.css")).toExternalForm());
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
    }

    public static Stage getPrimaryStage() {
        return primaryStage;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
