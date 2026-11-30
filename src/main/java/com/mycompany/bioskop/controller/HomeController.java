package com.mycompany.bioskop.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;

public class HomeController {
    @FXML private Button bukaDashboard;

    public void saatBuka(Runnable aksi) {
        bukaDashboard.setOnAction(event -> aksi.run());
    }
}
