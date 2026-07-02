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
import javafx.scene.Parent;
import javafx.scene.Scene;

import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ResourceBundle;

public class VolunteerNotificationController implements Initializable {

    @FXML private ChoiceBox<String> choiceFilter;
    @FXML private Button btnRefresh;
    @FXML private Button btnMarkAllRead;
    @FXML private Button btnBack;
    @FXML private ScrollPane scrollPane;
    @FXML private VBox notificationsContainer;

    private NotificationService notificationService;
    private List<EnhancedNotification> allNotifications;
    private String volunteerEmail;
    private String volunteerName;

    // Previous scene context
    private Parent previousRoot;
    private String previousTitle;
    private Scene previousScene;

    private Client client; // optional, for realtime updates

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        notificationService = NotificationService.getInstance();
        
        // Setup filter choices
        choiceFilter.setItems(FXCollections.observableArrayList(
            "All Notifications", "New Requests", "Donation Updates", 
            "Donor Messages", "System Alerts", "Unread Only"
        ));
        choiceFilter.setValue("All Notifications");
        
        // Setup event handlers
        btnRefresh.setOnAction(e -> {
            btnRefresh.setDisable(true);
            String oldText = btnRefresh.getText();
            btnRefresh.setText("Refreshing…");
            loadNotifications();
            btnRefresh.setDisable(false);
            btnRefresh.setText(oldText);
        });
        btnMarkAllRead.setOnAction(e -> markAllAsRead());
        btnBack.setOnAction(e -> goBack());
        choiceFilter.setOnAction(e -> filterNotifications());
        
        // Load initial notifications
        loadNotifications();
    }

    public void setVolunteerInfo(String email, String name) {
        this.volunteerEmail = email;
        this.volunteerName = name;
        loadNotifications();
    }

    // Set context to restore existing dashboard scene
    public void setReturnContext(Parent previousRoot, String previousTitle) {
        this.previousRoot = previousRoot;
        this.previousTitle = previousTitle;
    }

    public void setReturnScene(Scene scene) {
        this.previousScene = scene;
        if (scene != null && scene.getRoot() != null) this.previousRoot = scene.getRoot();
    }

    // Optional: enable real-time updates if a Client is available
    public void setClient(Client client) {
        this.client = client;
        if (this.client != null) {
            this.client.addMessageListener(msg -> {
                if (msg != null && (msg.startsWith("[NOTIFICATION]") || msg.startsWith("DONATION:"))) {
                    Platform.runLater(this::loadNotifications);
                }
            });
        }
    }

    private void loadNotifications() {
        try {
            String email = (volunteerEmail != null) ? volunteerEmail : ""; // fallback to role-wide + ALL
            allNotifications = notificationService.getNotificationsForUser(email, "VOLUNTEER");
            displayNotifications(allNotifications);
        } catch (Exception e) {
            showAlert("Error", "Failed to load notifications: " + e.getMessage());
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
                          "-fx-border-color: " + getPriorityColor(notification.getPriority()) + "; " +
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

        Label iconLabel = new Label(getTypeIcon(notification.getType()));
        iconLabel.setFont(Font.font(20));

        Label titleLabel = new Label(notification.getTitle());
        titleLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        titleLabel.setStyle("-fx-text-fill: #2c3e50;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label timestampLabel = new Label(notification.getTimestamp().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")));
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
        priorityLabel.setStyle("-fx-text-fill: " + getPriorityColor(notification.getPriority()) + "; -fx-font-weight: bold;");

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

    private String getTypeIcon(String type) {
        switch (type) {
            case "NEW_REQUEST": return "🆕";
            case "DONATION_CREATED": return "📝";
            case "DONATION_ACCEPTED": return "✅";
            case "DONATION_COMPLETED": return "🎉";
            case "DONOR_MESSAGE": return "💬";
            case "SYSTEM_ALERT": return "⚠️";
            default: return "📢";
        }
    }

    private String getPriorityColor(String priority) {
        switch (priority) {
            case "HIGH": return "#e74c3c";
            case "MEDIUM": return "#f39c12";
            case "LOW": return "#27ae60";
            default: return "#95a5a6";
        }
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
            case "New Requests":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "NEW_REQUEST".equals(n.getType()))
                    .toList();
                break;
            case "Donation Updates":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> n.getType().contains("DONATION"))
                    .toList();
                break;
            case "Donor Messages":
                filteredNotifications = allNotifications.stream()
                    .filter(n -> "DONOR_MESSAGE".equals(n.getType()))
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
            Stage stage = (Stage) btnBack.getScene().getWindow();
            if (previousScene != null) {
                stage.setScene(previousScene);
                if (previousTitle != null) stage.setTitle(previousTitle);
            } else if (previousRoot != null) {
                stage.setScene(new Scene(previousRoot));
                if (previousTitle != null) stage.setTitle(previousTitle);
            } else {
                stage.close();
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to return to volunteer dashboard: " + e.getMessage());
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
