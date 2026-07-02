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

public class DonorsPageController {

    @FXML private TableView<Donor> donorsTable;
    @FXML private TableColumn<Donor, String> colName;
    @FXML private TableColumn<Donor, String> colEmail;
    @FXML private TableColumn<Donor, String> colPhone;
    @FXML private TableColumn<Donor, Double> colDonation;
    @FXML private Button btnBack;

    private ObservableList<Donor> donorList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // === Set up table columns ===
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colDonation.setCellValueFactory(new PropertyValueFactory<>("donation"));

        // === Load donor data from DB ===
        loadDonorsFromDatabase();

        // === Set Back Button Action ===
        btnBack.setOnAction(e -> goBackToAdminDashboard());
    }

    private void loadDonorsFromDatabase() {
        donorList.clear(); // Clear previous data
        String sql = """
            SELECT u.user_id, u.name, u.email, u.phone,
                   IFNULL(COUNT(d.donation_id), 0) AS totalDonation
            FROM users u
            LEFT JOIN donations d ON u.user_id = d.user_id AND d.status = 'Collected'
            WHERE u.role = 'Donor'
            GROUP BY u.user_id, u.name, u.email, u.phone
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                donorList.add(new Donor(
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        (double) rs.getInt("totalDonation")
                ));
            }

            donorsTable.setItems(donorList);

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

    // === INNER MODEL CLASS FOR DONOR ===
    public static class Donor {
        private String name;
        private String email;
        private String phone;
        private Double donation;

        public Donor(String name, String email, String phone, Double donation) {
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.donation = donation;
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public Double getDonation() { return donation; }
    }
}
