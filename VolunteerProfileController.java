package com.portion.controllers;

import com.portion.DBConnection;
import com.portion.network.Client;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.text.Text;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.stage.Stage;
import javafx.scene.Scene;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VolunteerProfileController {

    // 🔹 Profile Info
    @FXML private Text txtName;
    @FXML private Text txtNumber;
    @FXML private Text txtEmail;

    @FXML private Button btnGoToDashboard;
    @FXML private Button btnEditProfile;

    // 🔹 Volunteering History
    @FXML private Text txtEvent;
    @FXML private Text txtDate;
    @FXML private Text txtTask;

    // 🔹 Impact Summary
    @FXML private Text txtImpact1;
    @FXML private Text txtImpact2;
    @FXML private Text txtImpact3;
    @FXML private Text txtImpact4;

    // 🔹 Volunteer info
    private String volunteerEmail;
    private String volunteerName;

    // 🔹 Network client for real-time updates
    private Client client;

    // 🔹 Setters for passing volunteer info from dashboard
    public void setVolunteerEmail(String email) { 
        this.volunteerEmail = email; 
        updateProfileUI();
        loadAdditionalInfoFromDB();
    }
    public void setVolunteerName(String name) { 
        this.volunteerName = name; 
        updateProfileUI();
    }

    // 🔹 Setter for Client (standardized)
    public void setClient(Client client) { this.client = client; }

    @FXML
    private void initialize() {
        // Initialize profile info with placeholders
        if (txtName != null) txtName.setText("Name");
        if (txtEmail != null) txtEmail.setText("Email");
        if (txtNumber != null) txtNumber.setText("Number");

        // Initialize volunteering history placeholders
        if (txtEvent != null) txtEvent.setText("Event");
        if (txtDate != null) txtDate.setText("Date");
        if (txtTask != null) txtTask.setText("Task");

        // Initialize impact summary placeholders
        if (txtImpact1 != null) txtImpact1.setText("Impact 1");
        if (txtImpact2 != null) txtImpact2.setText("Impact 2");
        if (txtImpact3 != null) txtImpact3.setText("Impact 3");
        if (txtImpact4 != null) txtImpact4.setText("Impact 4");

        // Dashboard button click
        if (btnGoToDashboard != null) {
            btnGoToDashboard.setOnAction(e -> goToDashboard());
        }
        if (btnEditProfile != null) {
            btnEditProfile.setOnAction(e -> handleEditProfileClick());
        }
        // If context was set before initialize completes, reflect it now
        updateProfileUI();
        loadAdditionalInfoFromDB();
    }

    // 🔹 Open Volunteer Dashboard
    private void goToDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_dashboard.fxml"));
            Parent root = loader.load();

            // Pass volunteer info to dashboard
            VolunteerDashboardController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);

            // ✅ Pass Client instance if available
            if (client != null) {
                controller.setClient(client); // ✅ standardized method
            }

            Stage stage = (Stage) btnGoToDashboard.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();

        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    private void updateProfileUI() {
        if (volunteerName != null && txtName != null) {
            txtName.setText(volunteerName);
        }
        if (volunteerEmail != null && txtEmail != null) {
            txtEmail.setText(volunteerEmail);
        }
    }

    private void loadAdditionalInfoFromDB() {
        if (volunteerEmail == null || volunteerEmail.isEmpty()) return;

        // Load phone number and simple impact metrics
        try (Connection conn = DBConnection.getConnection()) {
            // Phone number from users table
            try (PreparedStatement pst = conn.prepareStatement("SELECT phone FROM users WHERE email = ?")) {
                pst.setString(1, volunteerEmail);
                try (ResultSet rs = pst.executeQuery()) {
                    if (rs.next() && txtNumber != null) {
                        txtNumber.setText(rs.getString("phone"));
                    }
                }
            }

            // Basic impact: collected deliveries count and latest task/date if available
            try (PreparedStatement pst2 = conn.prepareStatement(
                    "SELECT COUNT(*) AS cnt FROM donations WHERE assigned_volunteer_email = ? AND status = 'Collected'")) {
                pst2.setString(1, volunteerEmail);
                try (ResultSet rs2 = pst2.executeQuery()) {
                    if (rs2.next()) {
                        int collected = rs2.getInt("cnt");
                        if (txtImpact1 != null) txtImpact1.setText("Completed deliveries: " + collected);
                    }
                }
            }

        } catch (SQLException ex) {
            // Fallback silently; keep placeholders if DB fails
            ex.printStackTrace();
        }
    }

    // 🔹 Edit Profile handler: prompts for new name and phone and updates DB
    @FXML
    private void handleEditProfileClick() {
        if (volunteerEmail == null || volunteerEmail.isEmpty()) return;

        String currentName = volunteerName != null ? volunteerName : (txtName != null ? txtName.getText() : "");
        String currentPhone = txtNumber != null ? txtNumber.getText() : "";

        javafx.scene.control.TextInputDialog nameDialog = new javafx.scene.control.TextInputDialog(currentName);
        nameDialog.setTitle("Edit Profile");
        nameDialog.setHeaderText("Update Name");
        nameDialog.setContentText("Name:");
        var nameResult = nameDialog.showAndWait();
        if (nameResult.isEmpty()) return;

        javafx.scene.control.TextInputDialog phoneDialog = new javafx.scene.control.TextInputDialog(currentPhone);
        phoneDialog.setTitle("Edit Profile");
        phoneDialog.setHeaderText("Update Phone");
        phoneDialog.setContentText("Phone:");
        var phoneResult = phoneDialog.showAndWait();
        if (phoneResult.isEmpty()) return;

        String newName = nameResult.get();
        String newPhone = phoneResult.get();

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement("UPDATE users SET name=?, phone=? WHERE email=?")) {
            pst.setString(1, newName);
            pst.setString(2, newPhone);
            pst.setString(3, volunteerEmail);
            int updated = pst.executeUpdate();
            if (updated > 0) {
                volunteerName = newName;
                if (txtName != null) txtName.setText(newName);
                if (txtNumber != null) txtNumber.setText(newPhone);
                javafx.scene.control.Alert ok = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.INFORMATION, "Profile updated successfully.");
                ok.showAndWait();
            } else {
                javafx.scene.control.Alert err = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR, "Failed to update profile.");
                err.showAndWait();
            }
        } catch (SQLException ex) {
            javafx.scene.control.Alert err = new javafx.scene.control.Alert(javafx.scene.control.Alert.AlertType.ERROR, "Error: " + ex.getMessage());
            err.showAndWait();
        }
    }
}
