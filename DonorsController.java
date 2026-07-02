package com.portion.controllers;

// import com.portion.models.Donor; // Using local Donor instead
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

public class DonorsController {

    @FXML
    private TableView<Donor> donorsTable;

    @FXML
    private TableColumn<Donor, String> colName;

    @FXML
    private TableColumn<Donor, String> colEmail;

    @FXML
    private TableColumn<Donor, String> colPhone;

    @FXML
    private TableColumn<Donor, Double> colDonation;

    private ObservableList<Donor> donorsList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        // Set up columns
        colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colDonation.setCellValueFactory(new PropertyValueFactory<>("donationAmount"));

        // Load sample data (you can replace this with database results later)
        donorsList.add(new Donor("Tahmid", "tahmid@example.com", "01712345678", 500.0));
        donorsList.add(new Donor("Nabila", "nabila@example.com", "01898765432", 1000.0));
        donorsList.add(new Donor("Rafi", "rafi@example.com", "01911223344", 750.0));

        // Set data into the table
        donorsTable.setItems(donorsList);
    }
}
