package com.portion.controllers;

import com.portion.network.Client;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.Region;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.*;

public class ActiveChatsController {

    @FXML private Button backButton;
    @FXML private VBox chatList;

    private int userId;
    private String userName;
    private Client client;
    private AnchorPane hostMainPane; // optional: for in-place navigation

    private final String URL = "jdbc:mysql://localhost:3306/portiondb";
    private final String USER = "root";
    private final String PASS = "";

    public void setUserContext(int userId, String userName, AnchorPane hostMainPane) {
        this.userId = userId;
        this.userName = userName;
        this.hostMainPane = hostMainPane;
        loadActiveChats();
    }

    public void setNetworkClient(Client client) {
        this.client = client;
    }

    @FXML
    private void handleBackClick() {
        // If embedded in a pane, go back by reloading donor_dashboard.fxml
        if (hostMainPane != null) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
                Parent pane = loader.load();

                DonorDashboardController controller = loader.getController();
                controller.setUser(userId, userName);
                if (client != null) controller.setNetworkClient(client);

                hostMainPane.getChildren().setAll(pane);
                AnchorPane.setTopAnchor(pane, 0.0);
                AnchorPane.setBottomAnchor(pane, 0.0);
                AnchorPane.setLeftAnchor(pane, 0.0);
                AnchorPane.setRightAnchor(pane, 0.0);
            } catch (IOException ex) {
                ex.printStackTrace();
            }
            return;
        }

        // If opened in a separate stage, just close
        Stage stage = (Stage) backButton.getScene().getWindow();
        stage.close();
    }

    private void loadActiveChats() {
        chatList.getChildren().clear();

        String sql = "SELECT d.donation_id, d.category, COALESCE(d.item_name, d.food_type) AS item_name, d.assigned_volunteer_email, u.name as volunteer_name " +
                "FROM donations d " +
                "LEFT JOIN users u ON d.assigned_volunteer_email = u.email " +
                "WHERE d.user_id = ? AND d.status = 'Collected' AND d.assigned_volunteer_email IS NOT NULL";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();

            boolean any = false;
            while (rs.next()) {
                any = true;
                int donationId = rs.getInt("donation_id");
                String category = rs.getString("category");
                String itemName = rs.getString("item_name");
                String volunteerEmail = rs.getString("assigned_volunteer_email");
                String volunteerName = rs.getString("volunteer_name");

                HBox chatItem = new HBox();
                chatItem.setSpacing(15);
                chatItem.setStyle("-fx-background-color: #f0f0f0; -fx-padding: 15; -fx-background-radius: 5;");

                VBox donationInfo = new VBox();
                Text donationText = new Text("Donation #" + donationId + " - " + category + ": " + itemName);
                Text volunteerText = new Text("Volunteer: " + (volunteerName != null ? volunteerName : volunteerEmail));
                donationText.setStyle("-fx-font-weight: bold;");
                volunteerText.setStyle("-fx-fill: #666;");

                // Load last message snippet for this donation
                Text lastMessageText = new Text();
                lastMessageText.setStyle("-fx-fill: #888; -fx-font-size: 11;");
                String lastSql = "SELECT sender_name, message, timestamp FROM chats WHERE donation_id=? ORDER BY timestamp DESC LIMIT 1";
                try (PreparedStatement lastPst = conn.prepareStatement(lastSql)) {
                    lastPst.setInt(1, donationId);
                    ResultSet lastRs = lastPst.executeQuery();
                    if (lastRs.next()) {
                        String sender = lastRs.getString("sender_name");
                        String msg = lastRs.getString("message");
                        Timestamp ts = lastRs.getTimestamp("timestamp");
                        String preview = msg != null && msg.length() > 50 ? msg.substring(0, 50) + "…" : msg;
                        lastMessageText.setText((ts != null ? "[" + ts.toLocalDateTime().toString().replace('T',' ') + "] " : "") + sender + ": " + preview);
                    } else {
                        lastMessageText.setText("No messages yet");
                    }
                }

                donationInfo.getChildren().addAll(donationText, volunteerText, lastMessageText);

                Region spacer = new Region();
                HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);

                Button chatButton = new Button("\uD83D\uDCAC Chat");
                chatButton.setStyle("-fx-background-color: #4b3a6e; -fx-text-fill: white; -fx-background-radius: 5;");
                chatButton.setOnAction(e -> openChatWithVolunteer(donationId, volunteerName != null ? volunteerName : volunteerEmail));

                chatItem.getChildren().addAll(donationInfo, spacer, chatButton);
                chatList.getChildren().add(chatItem);
            }

            if (!any) {
                Text noChatsText = new Text("No active chats available. Your donations will appear here once a volunteer accepts them.");
                noChatsText.setStyle("-fx-fill: #666; -fx-font-style: italic;");
                chatList.getChildren().add(noChatsText);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void openChatWithVolunteer(int donationId, String volunteerName) {
        ChatController.openChatWindow(
                donationId,
                "Donor",
                userName,
                volunteerName,
                "Volunteer",
                client
        );
    }
}


