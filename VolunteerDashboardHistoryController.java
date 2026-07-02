package com.portion.controllers;

import com.portion.DBConnection;
import com.portion.network.Client;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VolunteerDashboardHistoryController {

    @FXML private TableView<HistoryEntry> historyTable;
    @FXML private TableColumn<HistoryEntry, String> colDate;
    @FXML private TableColumn<HistoryEntry, String> colCategory;
    @FXML private TableColumn<HistoryEntry, String> colLocation;
    @FXML private TableColumn<HistoryEntry, String> colStatus;
    @FXML private TableColumn<HistoryEntry, String> colQuantity;

    @FXML private Button btnBack;

    private String volunteerEmail;
    private String volunteerName;

    private ObservableList<HistoryEntry> historyList = FXCollections.observableArrayList();

    // ============================
    // New: Client for real-time updates
    // ============================
    private Client client;

    public void setClient(Client client) {
        this.client = client;

        // UI callback for incoming messages
        client.setOnMessageReceived(msg -> {
            // Optional: Reload table on server notification
            if (msg.startsWith("UPDATE:")) {
                loadVolunteerHistoryTable();
            }
        });
    }

    // 🔹 Setter methods
    public void setVolunteerEmail(String email) { this.volunteerEmail = email; }
    public void setVolunteerName(String name) { this.volunteerName = name; }

    @FXML
    private void initialize() {
        // Table columns binding
        colDate.setCellValueFactory(new PropertyValueFactory<>("date"));
        colCategory.setCellValueFactory(new PropertyValueFactory<>("category"));
        colLocation.setCellValueFactory(new PropertyValueFactory<>("location"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colQuantity.setCellValueFactory(new PropertyValueFactory<>("quantity"));
    }

    // 🔹 Load volunteer history from DB
    public void loadVolunteerHistoryTable() {
        if (volunteerEmail == null || volunteerEmail.trim().isEmpty()) {
            System.out.println("Volunteer email missing. Cannot load history.");
            return;
        }

        historyList.clear();

        String sql = "SELECT d.donation_id, d.item_name, d.quantity, d.status, d.category, d.address, d.updated_at " +
                "FROM donations d " +
                "WHERE d.assigned_volunteer_email = ? " +
                "ORDER BY d.updated_at DESC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, volunteerEmail);

            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                String date = rs.getString("updated_at");
                String category = rs.getString("category");
                String location = rs.getString("address");
                String status = rs.getString("status");
                String quantity = rs.getString("quantity");

                historyList.add(new HistoryEntry(date, category, location, status, quantity));
            }

            historyTable.setItems(historyList);

            System.out.println("Loaded " + historyList.size() + " history records for " + volunteerEmail);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // 🔹 Back button
    @FXML
    private void handleBackClick() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/volunteer_dashboard.fxml"));
            Parent root = loader.load();

            VolunteerDashboardController controller = loader.getController();
            controller.setVolunteerInfo(volunteerEmail, volunteerName);

            // ✅ Pass client instance to main dashboard
            if (client != null) {
                controller.setClient(client);
            }

            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root, stage.getScene().getWidth(), stage.getScene().getHeight()));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // 🔹 Inner class for TableView rows
    public static class HistoryEntry {
        private final String date;
        private final String category;
        private final String location;
        private final String status;
        private final String quantity;

        public HistoryEntry(String date, String category, String location, String status, String quantity) {
            this.date = date;
            this.category = category;
            this.location = location;
            this.status = status;
            this.quantity = quantity;
        }

        public String getDate() { return date; }
        public String getCategory() { return category; }
        public String getLocation() { return location; }
        public String getStatus() { return status; }
        public String getQuantity() { return quantity; }
    }
}
