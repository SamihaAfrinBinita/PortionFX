package com.portion.controllers;

import com.portion.DBConnection;
import com.portion.UserDAO;
import com.portion.network.Client;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.shape.Circle;
import javafx.scene.text.Text;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;
import java.sql.*;

public class DonorProfileController {

    @FXML private AnchorPane rootPane;
    @FXML private Circle profileCircle;
    @FXML private Text nameText, emailText, numberText;
    @FXML private Text donation1Text, donation2Text, donation3Text;
    @FXML private Text impact1Text, impact2Text, impact3Text, impact4Text;
    @FXML private Button viewAllDonationButton, newDonationButton, btnBack, btnEditProfile;

    private int userId;
    private String userName, userEmail, userNumber;
    private AnchorPane mainPane; // DonorDashboard থেকে আসবে

    private Client client; // 🔹 Network client

    private final UserDAO userDAO = new UserDAO();

    // ===== Database থেকে user data load =====
    public void setUserData(int userId, AnchorPane mainPane) {
        this.userId = userId;
        this.mainPane = mainPane;

        try (Connection conn = DBConnection.getConnection()) {

            // User info
            String sql = "SELECT * FROM users WHERE user_id=?";
            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next()) {
                        userName = rs.getString("name");
                        userEmail = rs.getString("email");
                        userNumber = rs.getString("phone");

                        if (nameText != null) nameText.setText(userName);
                        if (emailText != null) emailText.setText(userEmail);
                        if (numberText != null) numberText.setText(userNumber);
                    }
                }
            }

            // Recent donations (up to 3)
            sql = "SELECT category, COUNT(*) AS total FROM donations WHERE user_id=? GROUP BY category";
            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setInt(1, userId);
                try (ResultSet rs = pst.executeQuery()) {
                    int index = 1;
                    while (rs.next() && index <= 3) {
                        String category = rs.getString("category");
                        int total = rs.getInt("total");
                        switch (index) {
                            case 1 -> { if (donation1Text != null) donation1Text.setText(category + " Donation - " + total); }
                            case 2 -> { if (donation2Text != null) donation2Text.setText(category + " Donation - " + total); }
                            case 3 -> { if (donation3Text != null) donation3Text.setText(category + " Donation - " + total); }
                        }
                        index++;
                    }
                }
            }

            // Impact stats (can be dynamic later)
            if (impact1Text != null) impact1Text.setText("100+ Meals");
            if (impact2Text != null) impact2Text.setText("25 Families");
            if (impact3Text != null) impact3Text.setText("30 Kids");
            if (impact4Text != null) impact4Text.setText("15 Projects");

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // =====================
    // Network client setter
    // =====================
    public void setNetworkClient(Client client) {
        this.client = client;
    }

    public Client getNetworkClient() {
        return client;
    }

    @FXML
    private void initialize() {
        if (viewAllDonationButton != null) {
            viewAllDonationButton.setOnAction(e -> handleViewAllDonations());
        }
        if (newDonationButton != null) {
            newDonationButton.setOnAction(e -> handleNewDonation());
        }
        if (btnBack != null) {
            btnBack.setOnAction(e -> goBack());
        }
        if (btnEditProfile != null) {
            btnEditProfile.setOnAction(e -> handleEditProfile());
        }
    }

    private void handleViewAllDonations() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donation_history.fxml"));
            Parent historyPane = loader.load();
            
            DonationHistoryController controller = loader.getController();
            controller.setUser(userId, userName);
            
            // Pass network client
            if (client != null) {
                controller.setNetworkClient(client);
            }
            
            if (mainPane != null) {
                mainPane.getChildren().setAll(historyPane);
            } else if (rootPane != null) {
                rootPane.getChildren().setAll(historyPane);
            }
            
            AnchorPane.setTopAnchor(historyPane, 0.0);
            AnchorPane.setBottomAnchor(historyPane, 0.0);
            AnchorPane.setLeftAnchor(historyPane, 0.0);
            AnchorPane.setRightAnchor(historyPane, 0.0);
            
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void handleNewDonation() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/food_donation.fxml"));
            Parent donationPane = loader.load();
            
            FoodDonationController controller = loader.getController();
            controller.setUser(userId, userName);
            
            // Pass network client
            if (client != null) {
                controller.setNetworkClient(client);
            }
            
            if (mainPane != null) {
                mainPane.getChildren().setAll(donationPane);
            } else if (rootPane != null) {
                rootPane.getChildren().setAll(donationPane);
            }
            
            AnchorPane.setTopAnchor(donationPane, 0.0);
            AnchorPane.setBottomAnchor(donationPane, 0.0);
            AnchorPane.setLeftAnchor(donationPane, 0.0);
            AnchorPane.setRightAnchor(donationPane, 0.0);
            
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void handleEditProfile() {
        showEditProfileDialog();
    }

    private void showEditProfileDialog() {
        // Create a dialog for editing profile
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Profile");
        dialog.setHeaderText("Update your profile information (Email cannot be changed)");

        // Create form fields
        TextField nameField = new TextField(userName);
        TextField emailField = new TextField(userEmail);
        emailField.setEditable(false); // Make email read-only
        emailField.setStyle("-fx-background-color: #f0f0f0; -fx-text-fill: #666666;");
        TextField phoneField = new TextField(userNumber);

        // Create form layout
        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        grid.add(new javafx.scene.control.Label("Name:"), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new javafx.scene.control.Label("Email:"), 0, 1);
        grid.add(emailField, 1, 1);
        grid.add(new javafx.scene.control.Label("Phone:"), 0, 2);
        grid.add(phoneField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        // Add buttons
        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        // Show dialog and handle result
        dialog.showAndWait().ifPresent(result -> {
            if (result == saveButtonType) {
                updateProfile(nameField.getText(), emailField.getText(), phoneField.getText());
            }
        });
    }

    private void updateProfile(String newName, String newEmail, String newPhone) {
        try (Connection conn = DBConnection.getConnection()) {
            // Only update name and phone - email remains unchanged
            String sql = "UPDATE users SET name = ?, phone = ? WHERE user_id = ?";
            try (PreparedStatement pst = conn.prepareStatement(sql)) {
                pst.setString(1, newName);
                pst.setString(2, newPhone);
                pst.setInt(3, userId);

                int rowsAffected = pst.executeUpdate();
                if (rowsAffected > 0) {
                    // Update local variables (email stays the same)
                    userName = newName;
                    userNumber = newPhone;
                    // userEmail remains unchanged

                    // Update UI
                    if (nameText != null) nameText.setText(userName);
                    if (emailText != null) emailText.setText(userEmail); // Keep original email
                    if (numberText != null) numberText.setText(userNumber);

                    showAlert("Success", "Profile updated successfully! (Email cannot be changed)");
                } else {
                    showAlert("Error", "Failed to update profile!");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            showAlert("Error", "Database error: " + e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
            Parent dashboardPane = loader.load();

            DonorDashboardController controller = loader.getController();
            controller.setUser(userId, userName); // ✅ userName pass করা হচ্ছে

            // 🔹 Pass network client back to dashboard
            if (client != null) {
                controller.setNetworkClient(client);
            }

            if (mainPane != null) {
                mainPane.getChildren().setAll(dashboardPane);
            } else if (rootPane != null) {
                rootPane.getChildren().setAll(dashboardPane);
            }

            AnchorPane.setTopAnchor(dashboardPane, 0.0);
            AnchorPane.setBottomAnchor(dashboardPane, 0.0);
            AnchorPane.setLeftAnchor(dashboardPane, 0.0);
            AnchorPane.setRightAnchor(dashboardPane, 0.0);

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
