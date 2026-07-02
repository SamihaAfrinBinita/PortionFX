package com.portion.controllers;

import com.portion.DBConnection; // তোমার DB connection class
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class VolunteersController {

    @FXML private TableView<Volunteer> volunteersTable;
    @FXML private TableColumn<Volunteer, String> colName;
    @FXML private TableColumn<Volunteer, String> colEmail;
    @FXML private TableColumn<Volunteer, String> colPhone;
    @FXML private TableColumn<Volunteer, String> colRole;

    private ObservableList<Volunteer> volunteersList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Set up TableView columns
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));

        // Load data from database
        loadVolunteers();
    }

    private void loadVolunteers() {
        volunteersList.clear();

        String query = "SELECT name, email, phone, role FROM volunteers"; // তোমার volunteers table

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Volunteer v = new Volunteer(
                        rs.getString("name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getString("role")
                );
                volunteersList.add(v);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        volunteersTable.setItems(volunteersList);
    }

    // Volunteer model class
    public static class Volunteer {
        private String name;
        private String email;
        private String phone;
        private String role;

        public Volunteer(String name, String email, String phone, String role) {
            this.name = name;
            this.email = email;
            this.phone = phone;
            this.role = role;
        }

        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getPhone() { return phone; }
        public String getRole() { return role; }
    }
}
