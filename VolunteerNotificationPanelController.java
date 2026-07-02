package com.portion.controllers;

import com.portion.network.Client;
import com.portion.network.Notification; // Assume you have a Notification class
import com.portion.services.NotificationService;
import com.portion.services.EnhancedNotification;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class VolunteerNotificationPanelController {

    @FXML private Button btnBack;
    @FXML private VBox notificationList; // VBox from FXML

    private String volunteerEmail;
    private String volunteerName;
    private AnchorPane mainPane;
    private Client client;
    private NotificationService notificationService = NotificationService.getInstance();

    // ======================
    // Set volunteer data
    // ======================
    public void setUserData(String volunteerEmail, String volunteerName, AnchorPane mainPane) {
        this.volunteerEmail = volunteerEmail;
        this.volunteerName = volunteerName;
        this.mainPane = mainPane;
    }

    // ======================
    // Network client setter
    // ======================
    public void setClient(Client client) {
        this.client = client;
        // Realtime: refresh when server pushes notification messages
        if (this.client != null) {
            this.client.addMessageListener(msg -> {
                if (msg != null && (msg.startsWith("[NOTIFICATION]") || msg.startsWith("DONATION:"))) {
                    Platform.runLater(this::loadNotifications);
                }
            });
        }
        loadNotifications(); // initial load
    }

    public Client getClient() {
        return client;
    }

    @FXML
    private void initialize() {
        if (btnBack != null) {
            btnBack.setOnAction(e -> goBack());
        }
    }

    // ======================
    // Load notifications dynamically
    // ======================
    private void loadNotifications() {
        if (notificationList == null) return;

        // Clear previous notifications
        notificationList.getChildren().clear();

        // Fetch latest notifications for this volunteer from DB (DESC by timestamp)
        String email = (volunteerEmail != null) ? volunteerEmail : "";
        List<EnhancedNotification> enhanced = notificationService.getNotificationsForUser(email, "VOLUNTEER");

        // Convert to UI Notification model expected by item controller
        List<Notification> notifications = enhanced.stream().map(n ->
            new Notification(
                n.getTitle(),
                n.getMessage(),
                n.getSenderName() != null ? n.getSenderName() : "System",
                n.getType(), // using type as donationType placeholder
                n.isRead() ? "Read" : "Unread",
                n.getTimestamp()
            )
        ).collect(Collectors.toList());

        for (Notification n : notifications) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/notification_item.fxml"));
                Parent notificationItem = loader.load();

                NotificationItemController controller = loader.getController();
                controller.setData(n);

                notificationList.getChildren().add(notificationItem);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // ======================
    // Go back to dashboard
    // ======================
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_dashboard.fxml"));
            Parent dashboardPane = loader.load();

            VolunteerDashboardController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);

            if (client != null) {
                controller.setClient(client);
            }

            mainPane.getChildren().setAll(dashboardPane);
            AnchorPane.setTopAnchor(dashboardPane, 0.0);
            AnchorPane.setBottomAnchor(dashboardPane, 0.0);
            AnchorPane.setLeftAnchor(dashboardPane, 0.0);
            AnchorPane.setRightAnchor(dashboardPane, 0.0);

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
