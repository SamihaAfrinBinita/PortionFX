package com.portion.controllers;

import com.portion.DBConnection;
import com.portion.network.Client;
import com.portion.services.NotificationService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.*;

public class NewRequestController {

    @FXML private Button btnBack;
    @FXML private Button acceptBtn;
    @FXML private Button rejectBtn;

    @FXML private AnchorPane requestInfoPane;
    @FXML private AnchorPane donorInfoPane;
    @FXML private AnchorPane deliveryPane;

    @FXML private Text requestText;
    @FXML private Text donorText;
    @FXML private Text deliveryText;

    private String volunteerEmail;
    private String volunteerName;
    private int selectedDonationId = -1;
    private AnchorPane mainPane;
    private Client client;
    private final NotificationService notificationService = NotificationService.getInstance();

    // ================================
    // Initialize FXML
    // ================================
    @FXML
    public void initialize() {
        // Button actions are linked in FXML via onAction
    }

    // ================================
    // Volunteer info setters (dashboard integration)
    // ================================
    public void setUserData(String email, String name, AnchorPane mainPane) {
        this.volunteerEmail = email;
        this.volunteerName = name;
        this.mainPane = mainPane;

        loadLatestDonationRequest();
    }

    public void setClient(Client client) {
        this.client = client;
    }

    // ================================
    // Back button
    // ================================
    @FXML
    private void handleBackClick(javafx.event.ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_dashboard.fxml"));
            Parent root = loader.load();

            VolunteerDashboardController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);

            if (client != null) controller.setClient(client);

            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root, stage.getScene().getWidth(), stage.getScene().getHeight()));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ================================
    // Load latest pending donation request
    // ================================
    private void loadLatestDonationRequest() {
        // First, ensure the volunteer_rejections table exists
        createVolunteerRejectionsTableIfNotExists();
        
        String sql = "SELECT d.*, u.name AS donor_name, u.phone AS donor_phone, u.email AS donor_email " +
                "FROM donations d JOIN users u ON d.user_id = u.user_id " +
                "WHERE d.status='Pending' AND (d.assigned_volunteer_email IS NULL OR d.assigned_volunteer_email=?) " +
                "AND d.donation_id NOT IN (SELECT donation_id FROM volunteer_rejections WHERE volunteer_email = ?) " +
                "ORDER BY d.donation_id DESC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, volunteerEmail);
            pst.setString(2, volunteerEmail);

            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                selectedDonationId = rs.getInt("donation_id");

                String item = rs.getString("item_name");
                if (item == null || item.isEmpty()) item = rs.getString("food_type");
                String qty = rs.getString("quantity");
                if (qty == null || qty.isEmpty()) qty = rs.getString("servings");

                requestText.setText(
                        "Category: " + rs.getString("category") +
                                "\nItem: " + (item != null ? item : "-") +
                                "\nQuantity: " + (qty != null ? qty : "-") +
                                "\nDescription: " + rs.getString("description") +
                                "\nPickup Date: " + rs.getString("prep_date")
                );

                donorText.setText(
                        "Name: " + rs.getString("donor_name") +
                                "\nEmail: " + rs.getString("donor_email") +
                                "\nPhone: " + rs.getString("donor_phone")
                );

                deliveryText.setText(
                        "Address: " + rs.getString("address") +
                                "\nStatus: " + rs.getString("status") +
                                (rs.getString("assigned_volunteer_email") != null ?
                                        "\nVolunteer: " + rs.getString("assigned_volunteer_email") : "")
                );

                acceptBtn.setDisable(false);
                rejectBtn.setDisable(false);
            } else {
                selectedDonationId = -1;
                requestText.setText("No pending requests.");
                donorText.setText("-");
                deliveryText.setText("-");
                acceptBtn.setDisable(true);
            rejectBtn.setDisable(true);
        }

        } catch (SQLException e) {
            // If the query fails due to missing table, try fallback query
            System.err.println("❌ Error with volunteer rejections query, trying fallback: " + e.getMessage());
            loadLatestDonationRequestFallback();
        }
    }

    // ================================
    // Fallback method without volunteer rejections table
    // ================================
    private void loadLatestDonationRequestFallback() {
        String sql = "SELECT d.*, u.name AS donor_name, u.phone AS donor_phone, u.email AS donor_email " +
                "FROM donations d JOIN users u ON d.user_id = u.user_id " +
                "WHERE d.status='Pending' AND (d.assigned_volunteer_email IS NULL OR d.assigned_volunteer_email=?) " +
                "ORDER BY d.donation_id DESC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {

            pst.setString(1, volunteerEmail);

            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                selectedDonationId = rs.getInt("donation_id");

                String item = rs.getString("item_name");
                if (item == null || item.isEmpty()) item = rs.getString("food_type");
                String qty = rs.getString("quantity");
                if (qty == null || qty.isEmpty()) qty = rs.getString("servings");

                requestText.setText(
                        "Category: " + rs.getString("category") +
                                "\nItem: " + (item != null ? item : "-") +
                                "\nQuantity: " + (qty != null ? qty : "-") +
                                "\nDescription: " + rs.getString("description") +
                                "\nPickup Date: " + rs.getString("prep_date")
                );

                donorText.setText(
                        "Name: " + rs.getString("donor_name") +
                                "\nEmail: " + rs.getString("donor_email") +
                                "\nPhone: " + rs.getString("donor_phone")
                );

                deliveryText.setText(
                        "Address: " + rs.getString("address") +
                                "\nStatus: " + rs.getString("status") +
                                (rs.getString("assigned_volunteer_email") != null ?
                                        "\nVolunteer: " + rs.getString("assigned_volunteer_email") : "")
                );

                acceptBtn.setDisable(false);
                rejectBtn.setDisable(false);
            } else {
                selectedDonationId = -1;
                requestText.setText("No pending requests.");
                donorText.setText("-");
                deliveryText.setText("-");
                acceptBtn.setDisable(true);
                rejectBtn.setDisable(true);
            }

        } catch (SQLException e) {
            System.err.println("❌ Fallback query also failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ================================
    // Accept/Reject buttons
    // ================================
    @FXML
    private void handleAccept(javafx.event.ActionEvent event) {
        if (selectedDonationId != -1) {
            updateDonationStatus(selectedDonationId, "Collected", volunteerEmail);
            
            // Generate notification for donation acceptance
            generateDonationAcceptedNotification(selectedDonationId);
            
            // Open chat with donor
            openChatWithDonor(selectedDonationId);
            
            loadLatestDonationRequest();
        }
    }

    @FXML
    private void handleReject(javafx.event.ActionEvent event) {
        if (selectedDonationId != -1) {
            // Record the rejection for this volunteer
            recordVolunteerRejection(selectedDonationId, volunteerEmail);
            
            // Load the next available request
            loadLatestDonationRequest();
        }
    }

    // ================================
    // Create volunteer_rejections table if it doesn't exist
    // ================================
    private void createVolunteerRejectionsTableIfNotExists() {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS volunteer_rejections (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "donation_id INT NOT NULL, " +
                "volunteer_email VARCHAR(255) NOT NULL, " +
                "rejected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE, " +
                "UNIQUE KEY unique_rejection (donation_id, volunteer_email)" +
                ")";
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            stmt.execute(createTableSQL);
            
            // Create indexes for better performance
            try {
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_volunteer_rejections_donation ON volunteer_rejections(donation_id)");
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_volunteer_rejections_volunteer ON volunteer_rejections(volunteer_email)");
            } catch (SQLException e) {
                // Indexes might already exist, ignore error
                System.out.println("Indexes may already exist, continuing...");
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error creating volunteer_rejections table: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ================================
    // Record volunteer rejection
    // ================================
    private void recordVolunteerRejection(int donationId, String volunteerEmail) {
        // Ensure table exists before trying to insert
        createVolunteerRejectionsTableIfNotExists();
        
        String sql = "INSERT INTO volunteer_rejections (donation_id, volunteer_email) VALUES (?, ?) " +
                    "ON DUPLICATE KEY UPDATE rejected_at = CURRENT_TIMESTAMP";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setInt(1, donationId);
            pst.setString(2, volunteerEmail);
            pst.executeUpdate();
            
            System.out.println("✅ Volunteer rejection recorded: " + volunteerEmail + " rejected donation " + donationId);
            
        } catch (SQLException e) {
            System.err.println("❌ Error recording volunteer rejection: " + e.getMessage());
            System.out.println("⚠️ Rejection not recorded, but request will still be hidden from this session");
            e.printStackTrace();
        }
    }

    // ================================
    // Clear old rejections (optional cleanup)
    // ================================
    public static void clearOldRejections() {
        String sql = "DELETE FROM volunteer_rejections WHERE rejected_at < DATE_SUB(NOW(), INTERVAL 30 DAY)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            int deletedRows = pst.executeUpdate();
            System.out.println("✅ Cleared " + deletedRows + " old volunteer rejections (older than 30 days)");
            
        } catch (SQLException e) {
            System.err.println("❌ Error clearing old rejections: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // ================================
    // Generate notification for donation acceptance
    // ================================
    private void generateDonationAcceptedNotification(int donationId) {
        try {
            // Get donor information for the notification
            String sql = "SELECT u.email AS donor_email, u.name AS donor_name FROM donations d " +
                        "JOIN users u ON d.user_id = u.user_id WHERE d.donation_id = ?";
            
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement pst = conn.prepareStatement(sql)) {
                
                pst.setInt(1, donationId);
                ResultSet rs = pst.executeQuery();
                
                if (rs.next()) {
                    String donorEmail = rs.getString("donor_email");
                    String donorName = rs.getString("donor_name");
                    
                    // Create notification
                    notificationService.createDonationAcceptedNotification(
                        donationId,
                        volunteerName,
                        volunteerEmail,
                        donorName,
                        donorEmail
                    );
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Error generating donation accepted notification: " + e.getMessage());
        }
    }

    // ================================
    // Update status & volunteer_email in DB
    // ================================
    private void updateDonationStatus(int donationId, String newStatus, String volunteerEmail) {
        String query = "UPDATE donations SET status = ?, assigned_volunteer_email = ? WHERE donation_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {

            ps.setString(1, newStatus);
            ps.setString(2, volunteerEmail);
            ps.setInt(3, donationId);
            ps.executeUpdate();

            System.out.println("✅ Donation updated: " + newStatus +
                    (volunteerEmail != null ? " by " + volunteerEmail : ""));

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ================================
    // Open chat with donor
    // ================================
    private void openChatWithDonor(int donationId) {
        // Get donor information from database
        String sql = "SELECT u.name, u.email FROM donations d JOIN users u ON d.user_id = u.user_id WHERE d.donation_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setInt(1, donationId);
            ResultSet rs = pst.executeQuery();
            
            if (rs.next()) {
                String donorName = rs.getString("name");
                
                // Open chat window
                com.portion.controllers.ChatController.openChatWindow(
                    donationId,
                    "Volunteer",
                    volunteerName,
                    donorName,
                    "Donor",
                    client
                );
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
