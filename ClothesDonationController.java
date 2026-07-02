package com.portion.controllers;

import com.portion.DonationDAO;
import com.portion.network.Client; // network client
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;

public class ClothesDonationController {

    @FXML private AnchorPane rootPane;
    @FXML private MenuButton menuClothesType;
    @FXML private MenuButton menuQuantity;
    @FXML private MenuButton menuCondition;
    @FXML private MenuButton menuPickupTime;
    @FXML private TextArea txtDescription;
    @FXML private TextArea txtAddress;
    @FXML private Button btnConfirm;
    @FXML private Button btnClear;
    @FXML private Button btnBack;

    private int userId;
    private String userName;
    private AnchorPane mainPane; // Dashboard pane reference

    private final DonationDAO dao = new DonationDAO();

    // ========================
    // Network Client (for notifications)
    // ========================
    private Client client;

    @FXML
    private void initialize() {
        setupMenuButtons();
        btnConfirm.setOnAction(e -> submitDonation());
        btnClear.setOnAction(e -> clearFields());
        btnBack.setOnAction(e -> goBackToDashboard());
    }

    public void setUser(int userId, String userName, AnchorPane mainPane) {
        this.userId = userId;
        this.userName = userName;
        this.mainPane = mainPane;
    }

    // Set network client from login
    public void setNetworkClient(Client client) {
        this.client = client;
    }

    private void setupMenuButtons() {
        for (MenuItem item : menuClothesType.getItems())
            item.setOnAction(e -> menuClothesType.setText(item.getText()));
        for (MenuItem item : menuQuantity.getItems())
            item.setOnAction(e -> menuQuantity.setText(item.getText()));
        for (MenuItem item : menuCondition.getItems())
            item.setOnAction(e -> menuCondition.setText(item.getText()));
        for (MenuItem item : menuPickupTime.getItems())
            item.setOnAction(e -> menuPickupTime.setText(item.getText()));
    }

    private void submitDonation() {
        String type = menuClothesType.getText();
        String quantity = menuQuantity.getText();
        String condition = menuCondition.getText();
        String description = txtDescription.getText().trim();
        String address = txtAddress.getText().trim();
        String pickupTime = menuPickupTime.getText();

        if (type.equals("Select Clothing Type") || quantity.equals("Quantity") ||
                condition.equals("Cloth Condition") || pickupTime.equals("Select Time") ||
                address.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Please fill all required fields!");
            return;
        }

        boolean success = dao.addClothesDonation(userId, type, quantity, condition, description, address, pickupTime);

        if (success) {
            showAlert(Alert.AlertType.INFORMATION, "Clothes donation submitted successfully by " + userName + "!");

            // ===== Real-time notification to volunteers =====
            if (client != null) {
                int donationId = dao.getLastInsertedDonationId(userId); // ✅ get last inserted donation
                String message = type + " - " + description;
                client.sendMessage("DONATE:" + donationId + ":" + type + ":" + description);
            }

            clearFields();
        } else {
            showAlert(Alert.AlertType.ERROR, "Failed to submit donation.");
        }
    }

    private void clearFields() {
        menuClothesType.setText("Select Clothing Type");
        menuQuantity.setText("Quantity");
        menuCondition.setText("Cloth Condition");
        menuPickupTime.setText("Select Time");
        txtDescription.clear();
        txtAddress.clear();
    }

    private void goBackToDashboard() {
        if (mainPane != null) {
            try {
                FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
                Parent dashboardPane = loader.load();

                DonorDashboardController controller = loader.getController();
                controller.setUser(userId, userName);

                // ✅ Pass client to next controller to keep network alive
                if (client != null) {
                    controller.setNetworkClient(client);
                }

                mainPane.getChildren().setAll(dashboardPane);
                AnchorPane.setTopAnchor(dashboardPane, 0.0);
                AnchorPane.setBottomAnchor(dashboardPane, 0.0);
                AnchorPane.setLeftAnchor(dashboardPane, 0.0);
                AnchorPane.setRightAnchor(dashboardPane, 0.0);

            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
}
