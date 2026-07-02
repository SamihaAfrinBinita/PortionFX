package com.portion.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import java.io.IOException;

public class AdminDashboardController {

    @FXML private Button btnDashboard;
    @FXML private Button btnDonors;
    @FXML private Button btnVolunteers;
    @FXML private Button btnLeaderboard;
    @FXML private Button btnNotifications;
    @FXML private Button btnSendNotification;
    @FXML private Button btnEnhancedLeaderboard;
    @FXML private Button btnReports;
    @FXML private Button btnSettings;
    @FXML private Button btnLogout;

    @FXML
    public void initialize() {
        if (btnDonors != null) {
            btnDonors.setOnAction(e -> openPage("/donors_page.fxml"));
        }
        if (btnVolunteers != null) {
            btnVolunteers.setOnAction(e -> openPage("/volunteers_page.fxml"));
        }
        if (btnLeaderboard != null) {
            btnLeaderboard.setOnAction(e -> openPage("/leaderboard.fxml"));
        }
        if (btnNotifications != null) {
            btnNotifications.setOnAction(e -> openPage("/admin_notifications.fxml"));
        }
        if (btnSendNotification != null) {
            btnSendNotification.setOnAction(e -> openPage("/admin_send_notification.fxml"));
        }
        if (btnEnhancedLeaderboard != null) {
            btnEnhancedLeaderboard.setOnAction(e -> openEnhancedLeaderboard());
        }
        if (btnReports != null) {
            btnReports.setOnAction(e -> openPage("/reportpage.fxml"));
        }
        if (btnSettings != null) {
            btnSettings.setOnAction(e -> openPage("/admin_settings.fxml"));
        }
        if (btnLogout != null) {
            btnLogout.setOnAction(e -> openPage("/welcome_page.fxml"));
        }
    }

    private void openPage(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();
            Stage stage = (Stage) btnDashboard.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void openEnhancedLeaderboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/enhanced_leaderboard.fxml"));
            Parent root = loader.load();
            
            // Set user role to ADMIN for enhanced leaderboard
            EnhancedLeaderboardController controller = loader.getController();
            controller.setUserRole("ADMIN");
            
            Stage stage = (Stage) btnDashboard.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Enhanced Leaderboard - Admin View");
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
