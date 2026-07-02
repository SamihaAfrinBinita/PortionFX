package com.portion.controllers;

import com.portion.DonationHistory;
import com.portion.network.Client;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;
import java.sql.*;

public class DonationHistoryController {

    @FXML private AnchorPane rootPane;
    @FXML private Button btnBack;
    @FXML private TabPane tabPane;

    // ===== FOOD DONATION TABLE =====
    @FXML private TableView<DonationHistory> foodTable;
    @FXML private TableColumn<DonationHistory, String> foodDescriptionCol;
    @FXML private TableColumn<DonationHistory, String> foodQuantityCol;
    @FXML private TableColumn<DonationHistory, String> foodVolunteerCol;
    @FXML private TableColumn<DonationHistory, String> foodLocationCol;
    @FXML private TableColumn<DonationHistory, String> foodStatusCol;
    @FXML private TableColumn<DonationHistory, String> foodCreatedCol;
    @FXML private TableColumn<DonationHistory, String> foodCompletedCol;

    // ===== CLOTH DONATION TABLE =====
    @FXML private TableView<DonationHistory> clothTable;
    @FXML private TableColumn<DonationHistory, String> clothDescriptionCol;
    @FXML private TableColumn<DonationHistory, String> clothQuantityCol;
    @FXML private TableColumn<DonationHistory, String> clothVolunteerCol;
    @FXML private TableColumn<DonationHistory, String> clothLocationCol;
    @FXML private TableColumn<DonationHistory, String> clothStatusCol;
    @FXML private TableColumn<DonationHistory, String> clothCreatedCol;
    @FXML private TableColumn<DonationHistory, String> clothCompletedCol;

    private int userId;
    private String userName;

    // Network client
    private Client client;

    // Database credentials
    private final String URL = "jdbc:mysql://localhost:3306/portiondb";
    private final String USER = "root";
    private final String PASS = "";

    @FXML
    private void initialize() {
        setupFoodTable();
        setupClothTable();
        
        // Setup back button event handler
        if (btnBack != null) {
            btnBack.setOnAction(e -> goBack());
        }
    }

    public void setUser(int userId, String userName) {
        this.userId = userId;
        this.userName = userName;
        loadFoodDonations();
        loadClothDonations();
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

    // ===== Setup Table Columns =====
    private void setupFoodTable() {
        foodDescriptionCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getDescription()));
        foodQuantityCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getQuantity()));
        foodVolunteerCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getVolunteerName()));
        foodLocationCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getAddress()));
        foodStatusCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getStatus()));
        foodCreatedCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getPrepDate()));
        foodCompletedCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getPickupTime()));
    }

    private void setupClothTable() {
        clothDescriptionCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getDescription()));
        clothQuantityCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getQuantity()));
        clothVolunteerCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getVolunteerName()));
        clothLocationCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getAddress()));
        clothStatusCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getStatus()));
        clothCreatedCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getPrepDate()));
        clothCompletedCol.setCellValueFactory(cellData -> new javafx.beans.property.SimpleStringProperty(cellData.getValue().getPickupTime()));
    }

    // ===== Load Data from Database =====
    private void loadFoodDonations() {
        ObservableList<DonationHistory> list = FXCollections.observableArrayList();
        String query = "SELECT d.donation_id, d.category, " +
                "COALESCE(d.item_name, d.food_type) AS item_name, " +
                "COALESCE(d.quantity, d.servings) AS quantity, " +
                "d.description, d.address, d.pickup_time, COALESCE(d.prep_date, d.created_at) AS prep_date, d.status, " +
                "COALESCE(u_id.name, u_email.name) AS volunteer_name, " +
                "COALESCE(u_id.user_id, u_email.user_id) AS volunteer_id " +
                "FROM donations d " +
                "LEFT JOIN users u_id ON u_id.user_id = d.volunteer_id " +
                "LEFT JOIN users u_email ON u_email.email = d.assigned_volunteer_email " +
                "WHERE d.user_id=? AND d.category='food'";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
             PreparedStatement pst = conn.prepareStatement(query)) {

            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                list.add(new DonationHistory(
                        rs.getInt("donation_id"),
                        rs.getString("category"),
                        rs.getString("item_name"),
                        rs.getString("quantity"),
                        rs.getString("description"),
                        rs.getString("address"),
                        rs.getString("pickup_time"),
                        rs.getString("prep_date"),
                        rs.getString("status"),
                        rs.getString("volunteer_name"),
                        rs.getInt("volunteer_id")
                ));
            }

            foodTable.setItems(list);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadClothDonations() {
        ObservableList<DonationHistory> list = FXCollections.observableArrayList();
        String query = "SELECT d.donation_id, d.category, " +
                "COALESCE(d.item_name, d.food_type) AS item_name, " +
                "COALESCE(d.quantity, d.servings) AS quantity, " +
                "d.description, d.address, d.pickup_time, COALESCE(d.prep_date, d.created_at) AS prep_date, d.status, " +
                "COALESCE(u_id.name, u_email.name) AS volunteer_name, " +
                "COALESCE(u_id.user_id, u_email.user_id) AS volunteer_id " +
                "FROM donations d " +
                "LEFT JOIN users u_id ON u_id.user_id = d.volunteer_id " +
                "LEFT JOIN users u_email ON u_email.email = d.assigned_volunteer_email " +
                "WHERE d.user_id=? AND d.category='cloth'";

        try (Connection conn = DriverManager.getConnection(URL, USER, PASS);
             PreparedStatement pst = conn.prepareStatement(query)) {

            pst.setInt(1, userId);
            ResultSet rs = pst.executeQuery();

            while (rs.next()) {
                list.add(new DonationHistory(
                        rs.getInt("donation_id"),
                        rs.getString("category"),
                        rs.getString("item_name"),
                        rs.getString("quantity"),
                        rs.getString("description"),
                        rs.getString("address"),
                        rs.getString("pickup_time"),
                        rs.getString("prep_date"),
                        rs.getString("status"),
                        rs.getString("volunteer_name"),
                        rs.getInt("volunteer_id")
                ));
            }

            clothTable.setItems(list);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ===== Back Button =====
    @FXML
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
            Parent dashboardPane = loader.load();

            DonorDashboardController controller = loader.getController();
            controller.setUser(userId, userName);

            // 🔹 Pass network client back to dashboard
            if (client != null) {
                controller.setNetworkClient(client);
            }

            rootPane.getChildren().setAll(dashboardPane);
            AnchorPane.setTopAnchor(dashboardPane, 0.0);
            AnchorPane.setBottomAnchor(dashboardPane, 0.0);
            AnchorPane.setLeftAnchor(dashboardPane, 0.0);
            AnchorPane.setRightAnchor(dashboardPane, 0.0);

        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

}
