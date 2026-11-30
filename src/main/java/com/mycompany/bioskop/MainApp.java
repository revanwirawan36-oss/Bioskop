package com.mycompany.bioskop;

import com.mycompany.bioskop.controller.DashboardController;
import com.mycompany.bioskop.controller.HomeController;
import com.mycompany.bioskop.model.SmartCinema;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;

public class MainApp extends Application {
    private static final String VIEW = "/com/mycompany/bioskop/view/";

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        try {
            SmartCinema cinema = new SmartCinema("Smart Cinema");
            boolean dataContoh = !cinema.muatData();
            if (dataContoh) {
                cinema.isiDataContoh();
            }

            FXMLLoader homeLoader = new FXMLLoader(getClass().getResource(VIEW + "HomeView.fxml"));
            Scene home = buatScene(homeLoader.load());
            HomeController homeController = homeLoader.getController();

            FXMLLoader dashboardLoader = new FXMLLoader(
                    getClass().getResource(VIEW + "DashboardView.fxml"));
            Scene dashboard = buatScene(dashboardLoader.load());
            DashboardController dashboardController = dashboardLoader.getController();

            homeController.saatBuka(() -> tampilkan(stage, dashboard, "Smart Cinema | Katalog Film"));
            dashboardController.pasangData(cinema, dataContoh,
                    () -> tampilkan(stage, home, "Smart Cinema | Halaman Awal"), stage::close);

            stage.setMinWidth(1040);
            stage.setMinHeight(700);
            stage.setOnCloseRequest(event -> {
                if (!dashboardController.siapDitutup()) {
                    event.consume();
                    tampilkan(stage, dashboard, "Smart Cinema | Katalog Film");
                }
            });

            tampilkan(stage, home, "Smart Cinema | Halaman Awal");
            stage.show();
            stage.centerOnScreen();
        } catch (Exception e) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setHeaderText("Smart Cinema gagal dibuka");
            alert.setContentText(e.getMessage());
            alert.showAndWait();
            Platform.exit();
        }
    }

    private Scene buatScene(Parent root) {
        Scene scene = new Scene(root, 1160, 760);
        scene.getStylesheets().add(getClass().getResource(VIEW + "bioskop.css").toExternalForm());
        return scene;
    }

    private void tampilkan(Stage stage, Scene scene, String judul) {
        stage.setTitle(judul);
        stage.setScene(scene);
    }
}
