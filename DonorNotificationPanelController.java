package com.portion.controllers;

import com.portion.network.Client;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.io.IOException;

public class DonorNotificationPanelController {

    @FXML private Button btnBack;
    @FXML private VBox notificationList; // 🔹 Dynamic notifications container

    private int userId;
    private String userName;
    private AnchorPane mainPane;

    // 🔹 Network client for real-time updates
    private Client client;

    // ==========================
    // Set user data
    // ==========================
    public void setUserData(int userId, String userName, AnchorPane mainPane) {
        this.userId = userId;
        this.userName = userName;
        this.mainPane = mainPane;
    }

    // ==========================
    // Set network client
    // ==========================
    public void setNetworkClient(Client client) {
        this.client = client;

        if (client != null) {
            client.setOnMessageReceived(msg -> {
                if (msg.startsWith("DONATION:")) {
                    Platform.runLater(() -> addNotification(msg));
                }
            });
        }
    }

    public Client getNetworkClient() {
        return client;
    }

    @FXML
    private void initialize() {
        // Back button action
        if (btnBack != null) {
            btnBack.setOnAction(e -> goBackToDashboard());
        }

        // Safety: if notificationList is null in Scene Builder
        if (notificationList == null) {
            System.out.println("⚠ VBox notificationList not injected!");
        }
    }

    // ==========================
    // Add notification dynamically
    // ==========================
    private void addNotification(String message) {
        if (notificationList == null) return;

        Label lbl = new Label(message);
        lbl.setStyle("-fx-background-color: #e3f2fd; -fx-padding: 10; -fx-background-radius: 6; -fx-border-radius: 6; -fx-border-color: #4b3f6e;");
        notificationList.getChildren().add(0, lbl); // newest on top
    }

    // ==========================
    // Go back to dashboard
    // ==========================
    private void goBackToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
            Parent root = loader.load();

            DonorDashboardController controller = loader.getController();
            controller.setUser(userId, userName);

            if (client != null) {
                controller.setNetworkClient(client);
            }

            mainPane.getChildren().setAll(root);
            AnchorPane.setTopAnchor(root, 0.0);
            AnchorPane.setBottomAnchor(root, 0.0);
            AnchorPane.setLeftAnchor(root, 0.0);
            AnchorPane.setRightAnchor(root, 0.0);

            TranslateTransition slide = new TranslateTransition();
            slide.setDuration(Duration.seconds(.3));
            slide.setNode(root);
            slide.setFromX(600);
            slide.setToX(0);
            slide.play();

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
