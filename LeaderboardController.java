package com.portion.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import java.io.IOException;

public class LeaderboardController {

    @FXML private ChoiceBox<String> choicePeriod;
    @FXML private VBox topThreeBox;
    @FXML private VBox remainingBox;
    @FXML private Button btnBack;

    @FXML
    public void initialize() {
        // Default choice
        choicePeriod.setValue("This Month");

        // Event handler when choice changes
        choicePeriod.setOnAction(e -> {
            String selected = choicePeriod.getValue();
            System.out.println("Leaderboard period changed to: " + selected);
            // TODO: Later, update leaderboard data dynamically from DB
        });

        // Back button -> Go to Admin Dashboard
        btnBack.setOnAction(e -> goBackToAdminDashboard());
    }

    private void goBackToAdminDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
