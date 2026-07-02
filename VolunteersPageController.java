package com.portion.controllers;

import com.portion.DBConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VolunteersPageController {

    @FXML private TableView<Volunteer> volunteersTable;
    @FXML private TableColumn<Volunteer, String> colName;
    @FXML private TableColumn<Volunteer, String> colEmail;
    @FXML private TableColumn<Volunteer, String> colPhone;
    @FXML private TableColumn<Volunteer, Integer> colRole;
    @FXML private Button btnBack;

    private ObservableList<Volunteer> volunteerList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // === Table Setup ===
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("totalDelivery"));

        // === Load Data from DB ===
        loadVolunteersFromDatabase();

        // === Back Button ===
        btnBack.setOnAction(e -> goBackToAdminDashboard());
    }

    private void loadVolunteersFromDatabase() {
        volunteerList.clear();

        String sql = """
            SELECT u.user_id, u.name, u.email, u.phone,
                   IFNULL(COUNT(d.donation_id), 0) AS totalDelivery
            FROM users u
            LEFT JOIN donations d ON u.email = d.assigned_volunteer_email AND d.status = 'Collected'
            WHERE u.role = 'Volunteer'
            GROUP BY u.user_id, u.name, u.email, u.phone
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                volunteerList.add(new Volunteer(
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getInt("totalDelivery")
                ));
            }

            volunteersTable.setItems(volunteerList);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void goBackToAdminDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    // === INNER MODEL CLASS FOR VOLUNTEER ===
    public static class Volunteer {
        private String name;
        private String email;
        private String phone;
        private int totalDelivery;

        public Volunteer(String name, String email, String phone, int totalDelivery) {
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.totalDelivery = totalDelivery;
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public int getTotalDelivery() { return totalDelivery; }
    }
}
