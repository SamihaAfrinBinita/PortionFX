package com.portion.controllers;

import com.portion.services.EnhancedNotification;
import com.portion.services.NotificationService;
import com.portion.network.Client;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class AdminNotificationController implements Initializable {

    @FXML private ChoiceBox<String> choiceFilter;
    @FXML private Button btnRefresh;
    @FXML private Button btnMarkAllRead;
    @FXML private Button btnBack;
    @FXML private ScrollPane scrollPane;
    @FXML private VBox notificationsContainer;

    private NotificationService notificationService;
    private List<EnhancedNotification> allNotifications;
    private Client client; // optional, for realtime updates
    private Timeline refreshTimeline;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        notificationService = NotificationService.getInstance();
        
        // Setup filter choices
        choiceFilter.setItems(FXCollections.observableArrayList(
            "All Notifications", "Donation Created", "Donation Accepted", 
            "Donation Completed", "System Alerts", "Unread Only"
        ));
        choiceFilter.setValue("All Notifications");
        
        // Setup event handlers
        btnRefresh.setOnAction(e -> loadNotifications());
        btnMarkAllRead.setOnAction(e -> markAllAsRead());
        btnBack.setOnAction(e -> goBack());
        choiceFilter.setOnAction(e -> filterNotifications());
        
        // Load initial notifications
        loadNotifications();

        // Start periodic refresh (fallback real-time)
        refreshTimeline = new Timeline(new KeyFrame(Duration.seconds(4), e -> loadNotifications()));
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
    }

    private void loadNotifications() {
        try {
            allNotifications = notificationService.getAllNotificationsForAdmin();
            displayNotifications(allNotifications);
        } catch (Exception e) {
            System.err.println("❌ Error loading admin notifications: " + e.getMessage());
            e.printStackTrace();
            showAlert("Error", "Failed to load notifications. The system will create the required database table automatically. Please try again.");
        }
    }

    private void displayNotifications(List<EnhancedNotification> notifications) {
        notificationsContainer.getChildren().clear();
        
        if (notifications.isEmpty()) {
            Label noNotificationsLabel = new Label("No notifications found");
            noNotificationsLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");
            notificationsContainer.getChildren().add(noNotificationsLabel);
            return;
        }

        for (EnhancedNotification notification : notifications) {
            VBox notificationCard = createNotificationCard(notification);
            notificationsContainer.getChildren().add(notificationCard);
        }
    }

    private VBox createNotificationCard(EnhancedNotification notification) {
        VBox card = new VBox();
        card.setSpacing(8);
        card.setPadding(new Insets(15));
        
        // Card styling based on read status and priority
        String cardStyle = "-fx-background-color: " + (notification.isRead() ? "#f8f9fa" : "#ffffff") + "; " +
                          "-fx-background-radius: 12; " +
                          "-fx-border-color: " + notification.getPriorityColor() + "; " +
                          "-fx-border-width: 2; " +
                          "-fx-border-radius: 12; " +
                          "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 8, 0.2, 0, 2);";
        
        if (!notification.isRead()) {
            cardStyle += " -fx-border-width: 3;";
        }
        
        card.setStyle(cardStyle);

        // Header row with icon, title, and timestamp
        HBox headerRow = new HBox();
        headerRow.setSpacing(10);
        headerRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label iconLabel = new Label(notification.getTypeIcon());
        iconLabel.setFont(Font.font(20));

        Label titleLabel = new Label(notification.getTitle());
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        titleLabel.setStyle("-fx-text-fill: #2c3e50;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label timestampLabel = new Label(notification.getFormattedTimestamp());
        timestampLabel.setFont(Font.font(12));
        timestampLabel.setStyle("-fx-text-fill: #7f8c8d;");

        headerRow.getChildren().addAll(iconLabel, titleLabel, spacer, timestampLabel);

        // Message content
        Label messageLabel = new Label(notification.getMessage());
        messageLabel.setFont(Font.font(14));
        messageLabel.setStyle("-fx-text-fill: #34495e;");
        messageLabel.setWrapText(true);

        // Footer row with sender info and priority
        HBox footerRow = new HBox();
        footerRow.setSpacing(10);
        footerRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label senderLabel = new Label("From: " + notification.getSenderName() + " (" + notification.getSenderRole() + ")");
        senderLabel.setFont(Font.font(12));
        senderLabel.setStyle("-fx-text-fill: #7f8c8d;");

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);

        Label priorityLabel = new Label(notification.getPriority());
        priorityLabel.setFont(Font.font(12));
        priorityLabel.setStyle("-fx-text-fill: " + notification.getPriorityColor() + "; -fx-font-weight: bold;");

        // Mark as read button (only for unread notifications)
        if (!notification.isRead()) {
            Button markReadBtn = new Button("Mark Read");
            markReadBtn.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-size: 10px; -fx-background-radius: 6;");
            markReadBtn.setOnAction(e -> markNotificationAsRead(notification.getNotificationId()));
            footerRow.getChildren().add(markReadBtn);
        }

        footerRow.getChildren().addAll(senderLabel, footerSpacer, priorityLabel);

        // Add all components to card
        card.getChildren().addAll(headerRow, messageLabel, footerRow);

        // Add click handler to mark as read
        card.setOnMouseClicked(e -> {
            if (!notification.isRead()) {
                markNotificationAsRead(notification.getNotificationId());
            }
        });

        return card;
    }

    private void markNotificationAsRead(int notificationId) {
        try {
            notificationService.markNotificationAsRead(notificationId);
            loadNotifications(); // Refresh the display
        } catch (Exception e) {
            showAlert("Error", "Failed to mark notification as read: " + e.getMessage());
        }
    }

    private void markAllAsRead() {
        try {
            for (EnhancedNotification notification : allNotifications) {
                if (!notification.isRead()) {
                    notificationService.markNotificationAsRead(notification.getNotificationId());
                }
            }
            loadNotifications(); // Refresh the display
            showAlert("Success", "All notifications marked as read!");
        } catch (Exception e) {
            showAlert("Error", "Failed to mark all notifications as read: " + e.getMessage());
        }
    }

    private void filterNotifications() {
        String filter = choiceFilter.getValue();
        List<EnhancedNotification> filteredNotifications;

        switch (filter) {
            case "Donation Created":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "DONATION_CREATED".equals(n.getType()))
                    .toList();
                break;
            case "Donation Accepted":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "DONATION_ACCEPTED".equals(n.getType()))
                    .toList();
                break;
            case "Donation Completed":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "DONATION_COMPLETED".equals(n.getType()))
                    .toList();
                break;
            case "System Alerts":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "SYSTEM_ALERT".equals(n.getType()))
                    .toList();
                break;
            case "Unread Only":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> !n.isRead())
                    .toList();
                break;
            default:
                filteredNotifications = allNotifications;
                break;
        }

        displayNotifications(filteredNotifications);
    }

    private void goBack() {
        try {
            if (refreshTimeline != null) refreshTimeline.stop();
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            javafx.scene.Parent root = loader.load();
            
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new javafx.scene.Scene(root));
            stage.setTitle("Admin Dashboard");
            
        } catch (IOException e) {
            showAlert("Error", "Failed to return to admin dashboard: " + e.getMessage());
        }
    }

    // Optional: enable real-time updates if a Client is available
    public void setClient(Client client) {
        this.client = client;
        if (this.client != null) {
            this.client.addMessageListener(msg -> {
                if (msg != null && msg.startsWith("[NOTIFICATION]")) {
                    Platform.runLater(this::loadNotifications);
                }
            });
        }
    }

    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}
