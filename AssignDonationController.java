package com.portion.controllers;

import com.portion.DonationDAO;
import com.portion.DBConnection;
import com.portion.network.Client;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

public class AssignDonationController {

    @FXML private AnchorPane assignedDonationList;
    @FXML private Button btnBack;

    private String volunteerEmail;
    private String volunteerName;
    private final DonationDAO dao = new DonationDAO();

    // ======================
    // 🔹 Network client
    // ======================
    private Client client;

    // ✅统一 method: setClient
    public void setClient(Client client) {
        this.client = client;
        if (client != null) {
            client.setOnMessageReceived(msg -> {
                if (msg.startsWith("UPDATE:")) {
                    loadAssignedDonations();
                }
            });
        }
    }

    // ======================
    // 🔹 Setters
    // ======================
    public void setVolunteerEmail(String email) { this.volunteerEmail = email; }
    public void setVolunteerName(String name) { this.volunteerName = name; }

    // ======================
    // 🔹 Load assigned donations
    // ======================
    public void loadAssignedDonations() {
        if (assignedDonationList == null) return;

        assignedDonationList.getChildren().clear();

        if (volunteerEmail == null || volunteerEmail.trim().isEmpty()) {
            Label emptyLabel = new Label("Volunteer email missing.");
            emptyLabel.setLayoutX(30);
            emptyLabel.setLayoutY(50);
            assignedDonationList.getChildren().add(emptyLabel);
            return;
        }

        List<DonationDAO.AssignedDonation> donations = dao.getAssignedDonationsForVolunteer(volunteerEmail);

        if (donations.isEmpty()) {
            Label emptyLabel = new Label("No donations assigned yet.");
            emptyLabel.setLayoutX(30);
            emptyLabel.setLayoutY(50);
            assignedDonationList.getChildren().add(emptyLabel);
            return;
        }

        double yOffset = 20;
        for (DonationDAO.AssignedDonation donation : donations) {

            Label infoLabel = new Label(
                    "Donation: " + donation.getItemName() +
                            " | Qty: " + donation.getQuantity() +
                            " | Status: " + donation.getStatus()
            );
            infoLabel.setLayoutX(20);
            infoLabel.setLayoutY(yOffset);
            infoLabel.setStyle("-fx-background-color: white; -fx-padding: 5 10; -fx-background-radius: 6; "
                    + "-fx-border-color: #ccc; -fx-border-radius: 6;");

            Button collectedBtn = new Button("Collected");
            collectedBtn.setLayoutX(400);
            collectedBtn.setLayoutY(yOffset);

            Button deliveredBtn = new Button("Delivered");
            deliveredBtn.setLayoutX(500);
            deliveredBtn.setLayoutY(yOffset);

            String status = donation.getStatus();
            if ("Collected".equals(status) || "Distributed".equals(status)) {
                collectedBtn.setVisible(false);
            }
            if ("Distributed".equals(status)) {
                deliveredBtn.setVisible(false);
            }

            collectedBtn.setOnAction(e -> {
                updateDonationStatus(donation, "Collected");
                infoLabel.setText(infoLabel.getText().replaceFirst("Status: .*", "Status: Collected"));
                collectedBtn.setVisible(false);

                if (client != null) {
                    client.sendMessage("UPDATE:" + donation.getDonationId() + ":Collected");
                }
            });

            deliveredBtn.setOnAction(e -> {
                updateDonationStatus(donation, "Distributed");
                infoLabel.setText(infoLabel.getText().replaceFirst("Status: .*", "Status: Delivered"));
                deliveredBtn.setVisible(false);

                if (client != null) {
                    client.sendMessage("UPDATE:" + donation.getDonationId() + ":Distributed");
                }
            });

            assignedDonationList.getChildren().addAll(infoLabel, collectedBtn, deliveredBtn);
            yOffset += 40;
        }
    }

    // ======================
    // 🔹 Update donation status in DB
    // ======================
    private void updateDonationStatus(DonationDAO.AssignedDonation donation, String newStatus) {
        String sql = "UPDATE donations SET status = ? WHERE donation_id = ? AND assigned_volunteer_email = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            String dbStatus = newStatus.equals("Delivered") ? "Distributed" : newStatus;
            ps.setString(1, dbStatus);
            ps.setInt(2, donation.getDonationId());
            ps.setString(3, volunteerEmail);

            int updated = ps.executeUpdate();
            if (updated > 0) {
                System.out.println("✅ Donation updated: " + donation.getDonationId() + " -> " + dbStatus);
            } else {
                System.out.println("❌ Failed to update donation: " + donation.getDonationId());
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ======================
    // 🔹 Back button
    // ======================
    @FXML
    private void handleBackClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_dashboard.fxml"));
            Parent root = loader.load();

            VolunteerDashboardController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);

            // Pass network client to dashboard
            if (client != null) {
                controller.setClient(client);
            }

            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
