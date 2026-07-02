package com.portion.controllers;

import com.portion.DonationDAO;
import com.portion.services.LeaderboardService;
import com.portion.network.Client;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.Node;

public class VolunteerDashboardController {

    @FXML private Button btnHome;
    @FXML private Button btnAssignDonations;
    @FXML private Button btnNewRequests;
    @FXML private Button btnLeaderboard;
    @FXML private Button btnHistory;
    @FXML private Button btnProfile;
    @FXML private Button btnLogout;
    @FXML private Button btnNotification;

    @FXML private AnchorPane mainPane;
    @FXML private Text txtWelcome;
    @FXML private Text txtSubWelcome;

    @FXML private Text txtPendingCount;
    @FXML private Text txtCollectedCount;
    @FXML private Text txtDistributedCount;
    @FXML private Text txtTotalDeliveries;

    private String volunteerEmail;
    private String volunteerName;

    private final DonationDAO donationDAO = new DonationDAO();
    private final LeaderboardService leaderboardService = LeaderboardService.getInstance();

    @FXML private VBox topVolunteersBox;
    @FXML private VBox volRecentActivityBox;

    // ==========================
    // Network Client for real-time updates
    // ==========================
    private Client client;

    public void setClient(Client client) {
        this.client = client;
        if (this.client != null) {
            this.client.addMessageListener(msg -> {
                if (msg != null && (msg.startsWith("[NOTIFICATION]") || msg.startsWith("DONATION:") || msg.startsWith("[CHAT]"))) {
                    loadDashboardStats();
                    loadVolunteerRecentActivity();
                }
            });
        }
    }

    public Client getClient() {
        return client;
    }

    @FXML
    public void initialize() {
        System.out.println("Volunteer Dashboard Loaded.");
        if (btnNotification != null) {
            btnNotification.setOnAction(e -> openNotificationPanel());
        }
        // Note: btnLeaderboard is handled by FXML onAction="#handleLeaderboardClick"
        loadVolunteerRecentActivity();
    }

    // Snapshot of original home content to restore without creating a new instance
    private List<Node> homeContentSnapshot;
    private void ensureHomeSnapshot() {
        if (homeContentSnapshot == null && mainPane != null) {
            homeContentSnapshot = new ArrayList<>(mainPane.getChildren());
        }
    }

    public void setVolunteerInfo(String email, String name) {
        this.volunteerEmail = email;
        this.volunteerName = name;

        if (txtWelcome != null) txtWelcome.setText("Welcome back, 👋 " + name);
        if (txtSubWelcome != null) txtSubWelcome.setText("Thank you for supporting your community");

        loadDashboardStats();
        loadTopVolunteers();
        loadVolunteerRecentActivity();
    }

    private void openNotificationPanel() {
        loadNotifications();
    }

    private void loadNotifications() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_notifications.fxml"));
            Parent root = loader.load();
            
            VolunteerNotificationController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);
            if (client != null) {
                controller.setClient(client);
            }
            // Pass current scene so Back returns to this dashboard instance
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

    private void loadDashboardStats() {
        if (volunteerEmail == null || volunteerEmail.isEmpty()) return;

        int[] stats = donationDAO.getVolunteerDonationStats(volunteerEmail);
        if (txtPendingCount != null) txtPendingCount.setText(String.valueOf(stats[0]));
        if (txtCollectedCount != null) txtCollectedCount.setText(String.valueOf(stats[1]));
        if (txtDistributedCount != null) txtDistributedCount.setText(String.valueOf(stats[2]));
        int total = stats[1] + stats[2];
        if (txtTotalDeliveries != null) txtTotalDeliveries.setText(String.valueOf(total));
    }

    private void loadTopVolunteers() {
        if (topVolunteersBox == null) return;

        topVolunteersBox.getChildren().clear();

        var leaderboard = leaderboardService.getVolunteerLeaderboard("This Month");
        if (leaderboard.isEmpty()) {
            var empty = new javafx.scene.control.Label("No volunteer stats yet.");
            topVolunteersBox.getChildren().add(empty);
            return;
        }

        for (int i = 0; i < Math.min(3, leaderboard.size()); i++) {
            var v = leaderboard.get(i);
            int rank = (int) v.getOrDefault("rank", i + 1);
            String name = String.valueOf(v.getOrDefault("name", "Volunteer"));
            int deliveries = ((Number) v.getOrDefault("delivery_count", 0)).intValue();

            var row = new javafx.scene.layout.HBox();
            row.setSpacing(12);
            row.setStyle("-fx-background-color: #f8f9ff; -fx-background-radius: 10; -fx-padding: 10 12; -fx-border-color: #e6e8ff; -fx-border-radius: 10;");

            var rankLabel = new javafx.scene.control.Label(leaderboardService.getRankIcon(rank) + "  " + rank);
            rankLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #4b3a6e;");

            var nameLabel = new javafx.scene.control.Label(name);
            nameLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
            var spacer = new javafx.scene.layout.Region();
            javafx.scene.layout.HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

            var statLabel = new javafx.scene.control.Label(deliveries + " deliveries");
            statLabel.setStyle("-fx-text-fill: #6b7280;");

            row.getChildren().addAll(rankLabel, nameLabel, spacer, statLabel);
            topVolunteersBox.getChildren().add(row);
        }
    }

    @FXML
    private void handleHomeClick() {
        // Restore existing dashboard content and refresh data instead of creating a new instance
        ensureHomeSnapshot();
        if (mainPane != null && homeContentSnapshot != null && !homeContentSnapshot.isEmpty()) {
            mainPane.getChildren().setAll(homeContentSnapshot);
        }
        if (txtWelcome != null) txtWelcome.setVisible(true);
        if (txtSubWelcome != null) txtSubWelcome.setVisible(true);
        loadDashboardStats();
        loadTopVolunteers();
        loadVolunteerRecentActivity();
    }

    @FXML
    private void handleAssignedDonationsClick() {
        loadPageWithController("/assigned_donations.fxml", AssignDonationController.class);
    }

    @FXML
    private void handleHistoryClick() {
        loadPageWithController("/volunteer_dashboard_history.fxml", VolunteerDashboardHistoryController.class);
    }

    @FXML
    private void handleProfileClick() {
        loadPageWithController("/volunteer_profile.fxml", VolunteerProfileController.class);
    }

    @FXML
    private void handleNewRequestsClick() {
        loadPageWithController("/new_request.fxml", NewRequestController.class);
    }

    @FXML
     private void handleLogoutClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/welcome_page.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnLogout.getScene().getWindow();
            stage.setScene(new Scene(root, stage.getScene().getWidth(), stage.getScene().getHeight()));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    // ======================
    // Generic page loader with controller data injection
    // ======================
    private <T> void loadPageWithController(String fxmlPath, Class<T> controllerClass) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent root = loader.load();

            Object controller = loader.getController();
            if (controllerClass.isInstance(controller)) {
                if (controller instanceof AssignDonationController c) {
                    c.setVolunteerEmail(volunteerEmail);
                    c.setVolunteerName(volunteerName);
                    c.loadAssignedDonations();
                    if (client != null) c.setClient(client);

                } else if (controller instanceof NewRequestController c) {
                    c.setUserData(volunteerEmail, volunteerName, mainPane);
                    if (client != null) c.setClient(client);

                } else if (controller instanceof VolunteerDashboardHistoryController c) {
                    c.setVolunteerEmail(volunteerEmail);
                    c.setVolunteerName(volunteerName);
                    c.loadVolunteerHistoryTable();
                    if (client != null) c.setClient(client);

                } else if (controller instanceof VolunteerProfileController c) {
                    c.setVolunteerEmail(volunteerEmail);
                    c.setVolunteerName(volunteerName);
                    if (client != null) c.setClient(client);
                }
            }

            Stage stage = (Stage) btnHome.getScene().getWindow();
            stage.setScene(new Scene(root, stage.getScene().getWidth(), stage.getScene().getHeight()));
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleLeaderboardClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/enhanced_leaderboard.fxml"));
            Parent root = loader.load();
            
            // Set user role to VOLUNTEER for enhanced leaderboard
            EnhancedLeaderboardController controller = loader.getController();
            controller.setUserRole("VOLUNTEER");
            // Pass volunteer context so Back can restore dashboard with data
            controller.setVolunteerContext(volunteerEmail, volunteerName, client);
            
            Stage stage = (Stage) btnHome.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Enhanced Leaderboard - Volunteer View");
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    // ==========================
    // 🔹 Recent Activity (DB + Realtime)
    // ==========================
    private void loadVolunteerRecentActivity() {
        if (volRecentActivityBox == null || volunteerEmail == null || volunteerEmail.isEmpty()) return;
        volRecentActivityBox.getChildren().clear();

        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/portiondb", "root", "")) {
            // Recent assigned donations for this volunteer
            String ds = "SELECT donation_id, category, COALESCE(item_name, food_type) AS item_name, status, updated_at, created_at FROM donations " +
                        "WHERE assigned_volunteer_email = ? " +
                        "ORDER BY COALESCE(updated_at, created_at) DESC LIMIT 7";
            try (PreparedStatement pst = conn.prepareStatement(ds)) {
                pst.setString(1, volunteerEmail);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        int donationId = rs.getInt("donation_id");
                        String category = rs.getString("category");
                        String item = rs.getString("item_name");
                        String status = rs.getString("status");
                        Timestamp ts = rs.getTimestamp("updated_at");
                        if (ts == null) ts = rs.getTimestamp("created_at");
                        String when = ts != null ? ts.toLocalDateTime().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) : "";
                        VBox card = buildVolActivityCard("Donation #" + donationId + " • " + capitalize(category) + ": " + item, status, when, "#dfe1ff");
                        volRecentActivityBox.getChildren().add(card);
                    }
                }
            }

            // Recent notifications for volunteer (direct, role-wide, or broadcasts)
            String ns = "SELECT title, message, timestamp FROM enhanced_notifications " +
                        "WHERE (recipient_email = ? OR (recipient_role = 'VOLUNTEER' AND recipient_email IS NULL) OR recipient_role = 'ALL') " +
                        "ORDER BY timestamp DESC LIMIT 5";
            try (PreparedStatement np = conn.prepareStatement(ns)) {
                np.setString(1, volunteerEmail);
                try (ResultSet rn = np.executeQuery()) {
                    while (rn.next()) {
                        String title = rn.getString("title");
                        String message = rn.getString("message");
                        Timestamp nts = rn.getTimestamp("timestamp");
                        String when = nts != null ? nts.toLocalDateTime().format(DateTimeFormatter.ofPattern("MMM dd, HH:mm")) : "";
                        VBox card = buildVolActivityCard(title, message, when, "#ba96c133");
                        volRecentActivityBox.getChildren().add(card);
                    }
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private VBox buildVolActivityCard(String header, String sub, String when, String bg) {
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

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return s.substring(0,1).toUpperCase() + s.substring(1);
    }
}
