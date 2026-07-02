package com.portion.controllers;

import com.portion.services.LeaderboardService;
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
import javafx.scene.shape.Circle;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

public class EnhancedLeaderboardController implements Initializable {

    @FXML private ChoiceBox<String> choicePeriod;
    @FXML private ChoiceBox<String> choiceLeaderboardType;
    @FXML private Button btnBack;
    @FXML private VBox topThreeBox;
    @FXML private VBox remainingBox;
    @FXML private Label lblTitle;
    @FXML private Label typeLabel;
    @FXML private Label lblStats;
    @FXML private ScrollPane scrollPane;

    private LeaderboardService leaderboardService;
    private String currentUserRole = "VOLUNTEER"; // Default, can be set by calling controller
    private int currentUserId = 0;
    private String currentUserName = null;
    private String volunteerEmail = null;
    private String volunteerName = null;
    private Client client = null;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        leaderboardService = LeaderboardService.getInstance();
        
        // Setup period choices
        choicePeriod.setItems(FXCollections.observableArrayList(
            "This Week", "This Month", "This Year"
        ));
        choicePeriod.setValue("This Month");
        
        // Setup leaderboard type choices
        choiceLeaderboardType.setItems(FXCollections.observableArrayList(
            "Volunteer Leaderboard", "Donor Leaderboard"
        ));
        choiceLeaderboardType.setValue("Volunteer Leaderboard");
        
        // Setup event handlers
        choicePeriod.setOnAction(e -> loadLeaderboard());
        choiceLeaderboardType.setOnAction(e -> loadLeaderboard());
        btnBack.setOnAction(e -> goBack());

        // Default visibility for non-admin contexts until setUserRole() is called
        if (!"ADMIN".equals(currentUserRole)) {
            choiceLeaderboardType.setVisible(false);
            if (typeLabel != null) typeLabel.setVisible(false);
            if (lblTitle != null) lblTitle.setVisible(false);
        }

        // Load initial leaderboard
        loadLeaderboard();
    }

    public void setUserRole(String role) {
        this.currentUserRole = role;
        
        // Update UI based on role
        if ("ADMIN".equals(role)) {
            choiceLeaderboardType.setVisible(true);
            if (typeLabel != null) typeLabel.setVisible(true);
            if (lblTitle != null) {
                lblTitle.setVisible(true);
                lblTitle.setText("🏆 Admin Leaderboard");
            }
        } else if ("DONOR".equals(role)) {
            choiceLeaderboardType.setVisible(false);
            if (typeLabel != null) typeLabel.setVisible(false);
            if (lblTitle != null) {
                lblTitle.setVisible(true);
                lblTitle.setText("🏆 Top Donors");
            }
        } else {
            choiceLeaderboardType.setVisible(false);
            if (typeLabel != null) typeLabel.setVisible(false);
            if (lblTitle != null) {
                lblTitle.setVisible(true);
                lblTitle.setText("🏆 Top Volunteers");
            }
        }
        
        loadLeaderboard();
    }
    
    public void setUserData(int userId, String userName) {
        this.currentUserId = userId;
        this.currentUserName = userName;
    }

    // Context setter for volunteer view so we can restore dashboard state when navigating back
    public void setVolunteerContext(String email, String name, Client client) {
        this.volunteerEmail = email;
        this.volunteerName = name;
        this.client = client;
    }

    private void loadLeaderboard() {
        String period = choicePeriod.getValue();
        String leaderboardType = choiceLeaderboardType.getValue();
        
        Platform.runLater(() -> {
            try {
                if ("Donor Leaderboard".equals(leaderboardType) || "DONOR".equals(currentUserRole)) {
                    loadDonorLeaderboard(period);
                } else {
                    loadVolunteerLeaderboard(period);
                }
                
                // Load and display statistics
                loadStatistics(period);
                
            } catch (Exception e) {
                showAlert("Error", "Failed to load leaderboard: " + e.getMessage());
            }
        });
    }

    private void loadVolunteerLeaderboard(String period) {
        List<Map<String, Object>> leaderboard = leaderboardService.getVolunteerLeaderboard(period);
        
        // Clear existing content
        topThreeBox.getChildren().clear();
        remainingBox.getChildren().clear();
        
        if (leaderboard.isEmpty()) {
            Label noDataLabel = new Label("No volunteer data available for " + period);
            noDataLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");
            topThreeBox.getChildren().add(noDataLabel);
            return;
        }
        
        // Display top 3 with special styling
        for (int i = 0; i < Math.min(3, leaderboard.size()); i++) {
            Map<String, Object> volunteer = leaderboard.get(i);
            HBox volunteerCard = createVolunteerCard(volunteer, true);
            topThreeBox.getChildren().add(volunteerCard);
        }
        
        // Display remaining volunteers
        for (int i = 3; i < leaderboard.size(); i++) {
            Map<String, Object> volunteer = leaderboard.get(i);
            HBox volunteerCard = createVolunteerCard(volunteer, false);
            remainingBox.getChildren().add(volunteerCard);
        }
    }

    private void loadDonorLeaderboard(String period) {
        List<Map<String, Object>> leaderboard = leaderboardService.getDonorLeaderboard(period);
        
        // Clear existing content
        topThreeBox.getChildren().clear();
        remainingBox.getChildren().clear();
        
        if (leaderboard.isEmpty()) {
            Label noDataLabel = new Label("No donor data available for " + period);
            noDataLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: #7f8c8d; -fx-font-style: italic;");
            topThreeBox.getChildren().add(noDataLabel);
            return;
        }
        
        // Display top 3 with special styling
        for (int i = 0; i < Math.min(3, leaderboard.size()); i++) {
            Map<String, Object> donor = leaderboard.get(i);
            HBox donorCard = createDonorCard(donor, true);
            topThreeBox.getChildren().add(donorCard);
        }
        
        // Display remaining donors
        for (int i = 3; i < leaderboard.size(); i++) {
            Map<String, Object> donor = leaderboard.get(i);
            HBox donorCard = createDonorCard(donor, false);
            remainingBox.getChildren().add(donorCard);
        }
    }

    private HBox createVolunteerCard(Map<String, Object> volunteer, boolean isTopThree) {
        HBox card = new HBox();
        card.setSpacing(20);
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.setPadding(new Insets(12));
        
        int rank = (Integer) volunteer.get("rank");
        String name = (String) volunteer.get("name");
        int deliveryCount = (Integer) volunteer.get("delivery_count");
        
        // Card styling
        String cardStyle = "-fx-background-color: " + (isTopThree ? leaderboardService.getRankColor(rank) : "rgba(255,255,255,0.92)") + "; " +
                          "-fx-background-radius: 14; " +
                          "-fx-padding: 14; " +
                          "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 10, 0.25, 0, 2);";
        
        if (!isTopThree) {
            cardStyle = "-fx-background-color: rgba(255,255,255,0.92); " +
                       "-fx-background-radius: 14; " +
                       "-fx-padding: 14; " +
                       "-fx-border-color: rgba(75,58,110,0.15); " +
                       "-fx-border-width: 1; " +
                       "-fx-border-radius: 14;";
        }
        
        card.setStyle(cardStyle);
        applyHoverEffects(card);
        
        // Avatar with initials
        StackPane avatar = createAvatar(name, isTopThree ? Color.web("#2c3e50") : Color.web("#4b3a6e"));
        
        // Rank and name (stack: name line + stat)
        VBox infoBox = new VBox(4);
        Label nameLabel = new Label(leaderboardService.getRankIcon(rank) + "  " + rank + ".  " + name);
        nameLabel.setFont(Font.font("Arial", FontWeight.BOLD, isTopThree ? 18 : 16));
        nameLabel.setStyle("-fx-text-fill: " + (isTopThree ? "#2c3e50" : "#2c3e50") + ";");
        
        // Delivery count (the only value shown for volunteers)
        Label deliveryLabel = new Label(deliveryCount + " Deliveries");
        deliveryLabel.setFont(Font.font(isTopThree ? 16 : 14));
        deliveryLabel.setStyle("-fx-text-fill: #566573;");
        infoBox.getChildren().addAll(nameLabel, deliveryLabel);
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        card.getChildren().addAll(avatar, infoBox, spacer);
        
        return card;
    }

    private HBox createDonorCard(Map<String, Object> donor, boolean isTopThree) {
        HBox card = new HBox();
        card.setSpacing(20);
        card.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        card.setPadding(new Insets(12));
        
        int rank = (Integer) donor.get("rank");
        String name = (String) donor.get("name");
        int donationCount = (Integer) donor.get("donation_count");
        
        // Card styling
        String cardStyle = "-fx-background-color: " + (isTopThree ? leaderboardService.getRankColor(rank) : "rgba(255,255,255,0.92)") + "; " +
                          "-fx-background-radius: 14; " +
                          "-fx-padding: 14; " +
                          "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.15), 10, 0.25, 0, 2);";
        
        if (!isTopThree) {
            cardStyle = "-fx-background-color: rgba(255,255,255,0.92); " +
                       "-fx-background-radius: 14; " +
                       "-fx-padding: 14; " +
                       "-fx-border-color: rgba(75,58,110,0.15); " +
                       "-fx-border-width: 1; " +
                       "-fx-border-radius: 14;";
        }
        
        card.setStyle(cardStyle);
        applyHoverEffects(card);
        
        // Avatar with initials
        StackPane avatar = createAvatar(name, isTopThree ? Color.web("#2c3e50") : Color.web("#4b3a6e"));
        
        // Text block
        VBox infoBox = new VBox(4);
        Label nameLabel = new Label(leaderboardService.getRankIcon(rank) + "  " + rank + ".  " + name);
        nameLabel.setFont(Font.font("Arial", FontWeight.BOLD, isTopThree ? 18 : 16));
        nameLabel.setStyle("-fx-text-fill: " + (isTopThree ? "#2c3e50" : "#2c3e50") + ";");
        
        // Donation count only
        Label donationLabel = new Label(donationCount + " Donations");
        donationLabel.setFont(Font.font(isTopThree ? 16 : 14));
        donationLabel.setStyle("-fx-text-fill: #566573;");
        infoBox.getChildren().addAll(nameLabel, donationLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        card.getChildren().addAll(avatar, infoBox, spacer);
        
        return card;
    }

    private StackPane createAvatar(String name, Color borderColor) {
        String initials = "?";
        if (name != null && !name.isEmpty()) {
            String[] parts = name.trim().split("\\s+");
            if (parts.length == 1) {
                initials = parts[0].substring(0, 1).toUpperCase();
            } else {
                initials = (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
            }
        }
        Circle circle = new Circle(22);
        circle.setFill(Color.web("#eef1ff"));
        circle.setStroke(borderColor);
        circle.setStrokeWidth(2);
        Label text = new Label(initials);
        text.setFont(Font.font("Arial", FontWeight.BOLD, 14));
        text.setTextFill(borderColor);
        StackPane avatar = new StackPane(circle, text);
        avatar.setPadding(new Insets(2));
        return avatar;
    }

    private void applyHoverEffects(HBox card) {
        card.setOnMouseEntered(e -> card.setStyle(card.getStyle() + "; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.25), 14, 0.3, 0, 3); transform: scale(1.01);"));
        card.setOnMouseExited(e -> {
            // remove only the stronger shadow by resetting to a lighter one
            String s = card.getStyle();
            s = s.replace("dropshadow(gaussian, rgba(0,0,0,0.25), 14, 0.3, 0, 3)", "dropshadow(gaussian, rgba(0,0,0,0.15), 10, 0.25, 0, 2)");
            card.setStyle(s);
        });
    }

    private void loadStatistics(String period) {
        Map<String, Object> stats = leaderboardService.getPeriodStatistics(period);
        
        StringBuilder statsText = new StringBuilder();
        statsText.append("📊 ").append(period).append(" Statistics:\n");
        statsText.append("• ").append(stats.get("donations")).append(" Total Donations\n");
        statsText.append("• ").append(stats.get("completed")).append(" Completed\n");
        statsText.append("• ").append(stats.get("donors")).append(" Active Donors\n");
        statsText.append("• ").append(stats.get("volunteers")).append(" Active Volunteers\n");
        statsText.append("• ").append(String.format("%.1f", (Double) stats.get("completion_rate"))).append("% Completion Rate");
        
        lblStats.setText(statsText.toString());
        lblStats.setStyle("-fx-font-size: 14px; -fx-text-fill: #2c3e50; -fx-font-weight: bold;");
    }

    private void goBack() {
        try {
            String fxmlFile;
            if ("ADMIN".equals(currentUserRole)) {
                fxmlFile = "/admin_dashboard.fxml";
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
                javafx.scene.Parent root = loader.load();
                
                Stage stage = (Stage) btnBack.getScene().getWindow();
                stage.setScene(new javafx.scene.Scene(root));
                stage.setTitle(currentUserRole + " Dashboard");
            } else if ("DONOR".equals(currentUserRole)) {
                // For donors, we need to preserve the user data
                fxmlFile = "/donor_dashboard.fxml";
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
                javafx.scene.Parent root = loader.load();
                
                // Get the controller and restore user data
                DonorDashboardController controller = loader.getController();
                if (currentUserId > 0 && currentUserName != null) {
                    controller.setUser(currentUserId, currentUserName);
                }
                
                Stage stage = (Stage) btnBack.getScene().getWindow();
                stage.setScene(new javafx.scene.Scene(root));
                stage.setTitle("Donor Dashboard");
            } else {
                fxmlFile = "/volunteer_dashboard.fxml";
                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
                javafx.scene.Parent root = loader.load();
                // Restore volunteer dashboard context so top volunteers render
                VolunteerDashboardController controller = loader.getController();
                if (volunteerEmail != null && volunteerName != null) {
                    controller.setVolunteerInfo(volunteerEmail, volunteerName);
                    if (client != null) controller.setClient(client);
                }

                Stage stage = (Stage) btnBack.getScene().getWindow();
                stage.setScene(new javafx.scene.Scene(root));
                stage.setTitle(currentUserRole + " Dashboard");
            }
            
        } catch (IOException e) {
            showAlert("Error", "Failed to return to dashboard: " + e.getMessage());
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
