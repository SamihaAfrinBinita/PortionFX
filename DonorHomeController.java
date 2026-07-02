package com.portion.controllers;

import javafx.fxml.FXML;
import javafx.scene.text.Text;
import javafx.scene.layout.VBox;
import javafx.scene.layout.AnchorPane;
import javafx.scene.control.Label;

import java.util.List;

public class DonorHomeController {

    @FXML private Text txtWelcomeHome;
    @FXML private Text txtSubWelcomeHome;

    @FXML private Text totalDonationsText;
    @FXML private Text pickedUpText;
    @FXML private Text pendingText;
    @FXML private Text cancelledText;

    @FXML private AnchorPane recentActivityPane;


    @FXML
    private void initialize() {

        totalDonationsText.setText("5");
        pickedUpText.setText("3");
        pendingText.setText("1");
        cancelledText.setText("1");

        // Recent activity
        loadRecentActivity(List.of(
                "Food donation picked up on 20-Sep-2025",
                "Clothes donation pending pickup",
                "Food donation cancelled"
        ));
    }


    public void setUserName(String name) {
        txtWelcomeHome.setText("Welcome back, 👋 " + name);
    }


    private void loadRecentActivity(List<String> activities) {
        recentActivityPane.getChildren().clear();

        VBox vbox = new VBox(5);
        vbox.setLayoutX(20);
        vbox.setLayoutY(220);

        for (String activity : activities) {
            Label lbl = new Label(activity);
            lbl.setStyle("-fx-font-family: Cambria; -fx-font-size: 12; -fx-text-fill: #333;");
            vbox.getChildren().add(lbl);
        }

        recentActivityPane.getChildren().add(vbox);
    }
}
