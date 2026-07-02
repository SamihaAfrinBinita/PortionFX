package com.portion.controllers;

import com.portion.network.Client;
import com.portion.services.NotificationService;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.IOException;
import java.sql.*;
import java.time.format.DateTimeFormatter;

public class DonorDashboardController {

    @FXML private Button btnHome, btnDonateFood, btnDonateClothes, btnDonationHistory, btnLeaderboard, btnActiveChats, btnProfile, btnLogout;
    @FXML private AnchorPane mainPane;
    @FXML private Text txtWelcome, txtSubWelcome;
    @FXML private Button btnNotification;

    @FXML private Text txtTotalDonations, txtPickedUp, txtPending, txtCancelled;
    @FXML private VBox recentActivityBox;

    private String userName;
    private int userId;
    private String userEmail; // fetched from DB for real-time notifications

    // ✅ Network client for real-time notifications
    private Client client;

    private final String URL = "jdbc:mysql://localhost:3306/portiondb";
    private final String USER = "root";
    private final String PASS = "";

    @FXML
    private void initialize() {
//        btnHome.setOnAction(e -> loadHomePane());
        btnDonateFood.setOnAction(e -> loadFoodDonation());
        btnDonateClothes.setOnAction(e -> loadClothesDonation());
        btnDonationHistory.setOnAction(e -> loadDonationHistory());
        btnLeaderboard.setOnAction(e -> handleLeaderboardClick());
        btnActiveChats.setOnAction(e -> loadActiveChats());
        btnNotification.setOnAction(e -> loadNotifications());
        btnProfile.setOnAction(e -> loadDonorProfile());
        btnLogout.setOnAction(e -> handleLogout());

        // Use the new notifications page; do not override the handler again
        // Initial recent activity load if user is already set
        loadRecentActivity();
    }

    // ==========================
    // Recent Activity Loader
    // ==========================
    private void loadRecentActivity() {
        if (recentActivityBox == null) return;
        recentActivityBox.getChildren().clear();

        // Load latest donations by this donor
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
            String sql = "SELECT donation_id, category, COALESCE(item_name, food_type) AS item_name, status, updated_at FROM donations WHERE user_id = ? ORDER BY COALESCE(updated_at, created_at) DESC LIMIT 7";
            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        int donationId = rs.getInt("donation_id");
                        String category = rs.getString("category");
                        String item = rs.getString("item_name");
                        String status = rs.getString("status");
                        Timestamp ts = rs.getTimestamp("updated_at");
                        String when = ts != null ? ts.toLocalDateTime().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) : "";
                        VBox card = buildActivityCard("Donation #" + donationId + " • " + capitalize(category) + ": " + item, status, when, "#dfe1ff");
                        recentActivityBox.getChildren().add(card);
                    }
                }
            }

            // Load latest notifications relevant to this donor
            if (userEmail != null && !userEmail.isEmpty()) {
                String ns = "SELECT title, message, type, timestamp FROM enhanced_notifications WHERE (recipient_email = ? OR (recipient_role = 'DONOR' AND recipient_email IS NULL) OR recipient_role = 'ALL') ORDER BY timestamp DESC LIMIT 5";
                try (PreparedStatement np = conn.prepareStatement(ns)) {
                    np.setString(1, userEmail);
                    try (ResultSet rn = np.executeQuery()) {
                        while (rn.next()) {
                            String title = rn.getString("title");
                            String message = rn.getString("message");
                            Timestamp nts = rn.getTimestamp("timestamp");
                            String when = nts != null ? nts.toLocalDateTime().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) : "";
                            VBox card = buildActivityCard(title, message, when, "#ba96c133");
                            recentActivityBox.getChildren().add(card);
                        }
                    }
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private VBox buildActivityCard(String header, String sub, String when, String bg) {
        VBox card = new VBox();
        card.setSpacing(2);
        card.setStyle("-fx-background-color: " + bg + "; -fx-background-radius: 10; -fx-padding: 8; -fx-border-color: rgba(75,58,110,0.15); -fx-border-radius: 10;");
        Text title = new Text(header);
        title.setStyle("-fx-font-weight: bold; -fx-fill: #2c3e50;");
        Text body = new Text(sub);
        body.setStyle("-fx-fill: #4b3a6e;");
        Text time = new Text(when);
        time.setStyle("-fx-fill: #7f8c8d; -fx-font-size: 10;");
        card.getChildren().addAll(title, body, time);
        return card;
    }

    private String capitalize(String s) { if (s == null || s.isEmpty()) return s; return s.substring(0,1).toUpperCase() + s.substring(1); }

    // ==========================
    // 🔹 Network Client Setter/Getter
    // ==========================
    public void setNetworkClient(Client client) { 
        this.client = client; 
        if (client != null) {
            // Register with notification service for real-time notifications
            String emailKey = (userEmail != null && !userEmail.isEmpty()) ? userEmail : null;
            if (emailKey != null) {
                NotificationService.getInstance().registerClient(emailKey, client);
            }
            // Also register by userName as a fallback identifier
            if (userName != null && !userName.isEmpty()) {
                NotificationService.getInstance().registerClient(userName, client);
            }
            
            // Listen for donation acceptance notifications
            client.addMessageListener(msg -> {
                if (msg.startsWith("DONATION:")) {
                    showDonationAcceptedPopup(msg);
                    loadRecentActivity();
                }
                if (msg.startsWith("[NOTIFICATION]") || msg.startsWith("[CHAT]")) {
                    loadRecentActivity();
                }
            });
        }
    }
    public Client getNetworkClient() { return client; }
    
    // ==========================
    // 🔹 Show Popup Notification
    // ==========================
    private void showDonationAcceptedPopup(String message) {
        // Extract volunteer name from message
        String volunteerName = "Volunteer";
        if (message.contains("accepted")) {
            // Parse message to extract volunteer name
            String[] parts = message.split(" ");
            for (int i = 0; i < parts.length; i++) {
                if (parts[i].equals("Volunteer") && i + 1 < parts.length) {
                    volunteerName = parts[i + 1];
                    break;
                }
            }
        }
        
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("🎉 Donation Accepted!");
        alert.setHeaderText("Great news!");
        alert.setContentText(volunteerName + " has accepted your donation request. You can now chat with them!");
        alert.initStyle(StageStyle.UTILITY);
        
        // Add custom buttons
        ButtonType chatButton = new ButtonType("Open Chat");
        ButtonType laterButton = new ButtonType("Later");
        alert.getButtonTypes().setAll(chatButton, laterButton);
        
        alert.showAndWait().ifPresent(buttonType -> {
            if (buttonType == chatButton) {
                // Open active chats
                loadActiveChats();
            }
        });
    }

    // ==========================
    // 🔹 Open Notification Panel
    // ==========================
    private void openNotificationPanel() { loadNotifications(); }

    // ==========================
    // 🔹 Load other panes with client support
    // ==========================
    private void loadDonationHistory() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donation_history.fxml"));
            Parent pane = loader.load();

            DonationHistoryController controller = loader.getController();
            controller.setUser(userId, userName);
            if (client != null) controller.setNetworkClient(client);

            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(false);
            txtSubWelcome.setVisible(false);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void loadClothesDonation() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/clothes_donation.fxml"));
            Parent pane = loader.load();

            ClothesDonationController controller = loader.getController();
            controller.setUser(userId, userName, mainPane);
            if (client != null) controller.setNetworkClient(client);

            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(false);
            txtSubWelcome.setVisible(false);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void loadFoodDonation() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/food_donation.fxml"));
            Parent pane = loader.load();

            FoodDonationController controller = loader.getController();
            controller.setUser(userId, userName);
            if (client != null) controller.setNetworkClient(client);

            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(false);
            txtSubWelcome.setVisible(false);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void loadHomePane() {
        try {
            AnchorPane pane = FXMLLoader.load(getClass().getResource("/donor_home.fxml"));
            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(true);
            txtSubWelcome.setVisible(true);
            loadStats();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void loadActiveChats() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/active_chats.fxml"));
            Parent pane = loader.load();

            ActiveChatsController controller = loader.getController();
            controller.setUserContext(userId, userName, mainPane);
            if (client != null) controller.setNetworkClient(client);

            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(false);
            txtSubWelcome.setVisible(false);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
    
    private void openChatWithVolunteer(int donationId, String volunteerName) {
        com.portion.controllers.ChatController.openChatWindow(
            donationId,
            "Donor",
            userName,
            volunteerName,
            "Volunteer",
            client
        );
    }

    private void loadDonorProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_profile.fxml"));
            Parent pane = loader.load();

            DonorProfileController controller = loader.getController();
            controller.setUserData(userId, mainPane);
            if (client != null) controller.setNetworkClient(client);

            mainPane.getChildren().setAll(pane);
            AnchorPane.setTopAnchor(pane, 0.0);
            AnchorPane.setBottomAnchor(pane, 0.0);
            AnchorPane.setLeftAnchor(pane, 0.0);
            AnchorPane.setRightAnchor(pane, 0.0);

            txtWelcome.setVisible(false);
            txtSubWelcome.setVisible(false);
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void handleLogout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/welcome_page.fxml"));
            Parent pane = loader.load();
            Stage newStage = new Stage();
            newStage.setScene(new Scene(pane));
            newStage.setTitle("Welcome to PortionFX");
            newStage.show();
            Stage currentStage = (Stage) btnLogout.getScene().getWindow();
            currentStage.close();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    public void setUser(int userId, String userName) {
        this.userId = userId;
        this.userName = userName;
        // Fetch donor email from DB for accurate real-time routing
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
            String q = "SELECT email FROM users WHERE user_id = ?";
            try (PreparedStatement pst = conn.prepareStatement(q)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        this.userEmail = rs.getString("email");
                    }
                }
            }
        } catch (SQLException ignored) {}
        txtWelcome.setText("Welcome back, 👋 " + userName);
        txtSubWelcome.setText("Thank you for making a difference in your community");
        txtWelcome.setVisible(true);
        txtSubWelcome.setVisible(true);
        loadStats();
        // Load recent activity after we know the userId/email
        loadRecentActivity();
    }

    private void loadStats() {
        try (Connection conn = DriverManager.getConnection(URL, USER, PASS)) {
            String totalQuery = "SELECT COUNT(*) FROM donations WHERE user_id=?";
            PreparedStatement pst = conn.prepareStatement(totalQuery);
            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) txtTotalDonations.setText(String.valueOf(rs.getInt(1)));

            String pickedQuery = "SELECT COUNT(*) FROM donations WHERE user_id=? AND status='Picked Up'";
            pst = conn.prepareStatement(pickedQuery);
            pst.setInt(1, userId);
            rs = pst.executeQuery();
            if (rs.next()) txtPickedUp.setText(String.valueOf(rs.getInt(1)));

            String pendingQuery = "SELECT COUNT(*) FROM donations WHERE user_id=? AND status='Pending'";
            pst = conn.prepareStatement(pendingQuery);
            pst.setInt(1, userId);
            rs = pst.executeQuery();
            if (rs.next()) txtPending.setText(String.valueOf(rs.getInt(1)));

            String cancelQuery = "SELECT COUNT(*) FROM donations WHERE user_id=? AND status='Cancelled'";
            pst = conn.prepareStatement(cancelQuery);
            pst.setInt(1, userId);
            rs = pst.executeQuery();
            if (rs.next()) txtCancelled.setText(String.valueOf(rs.getInt(1)));
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLeaderboardClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/enhanced_leaderboard.fxml"));
            Parent root = loader.load();
            
            // Set user role and data for enhanced leaderboard
            EnhancedLeaderboardController controller = loader.getController();
            controller.setUserRole("DONOR");
            controller.setUserData(userId, userName);
            
            Stage stage = (Stage) btnHome.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Enhanced Leaderboard - Donor View");
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void loadNotifications() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_notifications.fxml"));
            Parent root = loader.load();
            
            DonorNotificationController controller = loader.getController();
            String email = (userEmail != null && !userEmail.isEmpty()) ? userEmail : userName;
            controller.setDonorInfo(email, userName);
            if (client != null) {
                controller.setClient(client);
            }
            // Pass current scene context so Back restores this dashboard instead of loading a new one
            Stage stage = (Stage) btnNotification.getScene().getWindow();
            Parent previousRoot = stage.getScene() != null ? stage.getScene().getRoot() : null;
            String previousTitle = stage.getTitle();
            controller.setReturnContext(previousRoot, previousTitle);
            if (stage.getScene() != null) {
                controller.setReturnScene(stage.getScene());
            }
            
            stage.setScene(new Scene(root));
            stage.setTitle("My Notifications");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
