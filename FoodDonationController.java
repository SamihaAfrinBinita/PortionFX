package com.portion.controllers;

import com.portion.DonationDAO;
import com.portion.network.Client; // network client
import com.portion.services.NotificationService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;

import java.io.IOException;

public class FoodDonationController {

    @FXML private AnchorPane rootPane;

    @FXML private TextArea txtDescription;
    @FXML private TextArea txtAddress;

    @FXML private MenuButton menuFoodType;
    @FXML private MenuButton menuFoodCondition;
    @FXML private MenuButton menuServings;
    @FXML private MenuButton menuPickupTime;

    @FXML private DatePicker datePreparation;
    @FXML private DatePicker dateExpiry;

    @FXML private Button btnAdd;
    @FXML private Button btnConfirm;
    @FXML private Button btnClear;
    @FXML private Button btnBack;

    private int userId;
    private String userName;

    private final DonationDAO dao = new DonationDAO();
    private final ObservableList<FoodItem> foodItems = FXCollections.observableArrayList();
    private final NotificationService notificationService = NotificationService.getInstance();

    // ========================
    // Network Client
    // ========================
    private Client client;
    private String donorEmail; // Store donor email for notifications

    @FXML
    private void initialize() {
        setupMenuButtons();

        btnAdd.setOnAction(e -> addFoodItem());
        btnConfirm.setOnAction(e -> submitAllDonations());
        btnClear.setOnAction(e -> clearFields());
        btnBack.setOnAction(e -> goBack());
    }

    public void setUser(int userId, String userName) {
        this.userId = userId;
        this.userName = userName;
        // Get donor email for notifications (you may need to implement this in DAO)
        this.donorEmail = dao.getUserEmailById(userId);
    }

    // Set network client from login
    public void setNetworkClient(Client client) {
        this.client = client;
    }

    private void setupMenuButtons() {
        for (MenuItem item : menuFoodType.getItems())
            item.setOnAction(e -> menuFoodType.setText(item.getText()));
        for (MenuItem item : menuFoodCondition.getItems())
            item.setOnAction(e -> menuFoodCondition.setText(item.getText()));
        for (MenuItem item : menuServings.getItems())
            item.setOnAction(e -> menuServings.setText(item.getText()));
        for (MenuItem item : menuPickupTime.getItems())
            item.setOnAction(e -> menuPickupTime.setText(item.getText()));
    }

    private void addFoodItem() {
        String description = txtDescription.getText().trim();
        String foodType = menuFoodType.getText();
        String condition = menuFoodCondition.getText();
        String servings = menuServings.getText();
        String prepDate = (datePreparation.getValue() != null) ? datePreparation.getValue().toString() : "";
        String expiryDate = (dateExpiry.getValue() != null) ? dateExpiry.getValue().toString() : "";

        if (description.isEmpty() || foodType.equals("Select Food Type") || condition.equals("Food Condition")
                || servings.equals("Number of Servings") || prepDate.isEmpty() || expiryDate.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Please fill all fields before adding an item!");
            return;
        }

        FoodItem item = new FoodItem(description, foodType, condition, servings, prepDate, expiryDate);
        foodItems.add(item);

        showAlert(Alert.AlertType.INFORMATION, "✅ Food item added! Total items: " + foodItems.size());
        clearFoodItemFields();
    }

    private void submitAllDonations() {
        String address = txtAddress.getText().trim();
        String pickupTime = menuPickupTime.getText();

        if (address.isEmpty() || pickupTime.equals("Select Time")) {
            showAlert(Alert.AlertType.ERROR, "Please fill pickup address and time!");
            return;
        }

        if (foodItems.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "No food items to submit!");
            return;
        }

        boolean allSuccess = true;

        for (FoodItem item : foodItems) {
            boolean success = dao.addFoodDonation(
                    userId,
                    item.description,
                    address,
                    item.foodType,
                    item.condition,
                    item.servings,
                    item.prepDate,
                    item.expiryDate,
                    pickupTime
            );

            if (!success) allSuccess = false;
            else {
                // ===== Real-time notification to volunteers =====
                int donationId = dao.getLastInsertedDonationId(userId); // ✅ must implement in DAO
                String message = item.foodType + " - " + item.description;
                
                if (client != null) {
                    client.sendMessage("DONATE:" + donationId + ":" + item.foodType + ":" + item.description);
                }
                
                // ===== Enhanced notification system =====
                notificationService.createDonationCreatedNotification(
                    donationId, 
                    userName, 
                    donorEmail, 
                    item.foodType, 
                    item.servings + " servings"
                );
            }
        }

        if (allSuccess) {
            showAlert(Alert.AlertType.INFORMATION, "🎉 All donations submitted successfully!");
            foodItems.clear();
            clearFields();
        } else {
            showAlert(Alert.AlertType.ERROR, "⚠️ Some donations failed to submit. Please try again.");
        }
    }

    private void clearFoodItemFields() {
        txtDescription.clear();
        menuFoodType.setText("Select Food Type");
        menuFoodCondition.setText("Food Condition");
        menuServings.setText("Number of Servings");
        datePreparation.setValue(null);
        dateExpiry.setValue(null);
    }

    private void clearFields() {
        clearFoodItemFields();
        txtAddress.clear();
        menuPickupTime.setText("Select Time");
    }

    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/donor_dashboard.fxml"));
            Parent dashboardPane = loader.load();

            DonorDashboardController controller = loader.getController();
            controller.setUser(userId, userName);

            // ✅ Pass client to next controller so network persists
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

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }

    private static class FoodItem {
        String description, foodType, condition, servings, prepDate, expiryDate;

        FoodItem(String description, String foodType, String condition,
                 String servings, String prepDate, String expiryDate) {
            this.description = description;
            this.foodType = foodType;
            this.condition = condition;
            this.servings = servings;
            this.prepDate = prepDate;
            this.expiryDate = expiryDate;
        }
    }
}
