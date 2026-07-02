package com.portion.controllers;

import com.portion.UserDAO;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;

public class CreateAccountController {

    @FXML private TextField txtName;
    @FXML private TextField txtEmail;
    @FXML private TextField txtPhone;
    @FXML private PasswordField txtPassword;
    @FXML private ChoiceBox<String> choiceRole;
    @FXML private Button btnCreate;

    @FXML
    private void initialize() {

        choiceRole.getItems().addAll("Donor", "Volunteer");
        choiceRole.setValue("Donor"); // default


        btnCreate.setOnMouseEntered(e -> btnCreate.setStyle(
                "-fx-background-color: #ffffff; -fx-text-fill: #6a11cb; -fx-font-size: 16; -fx-background-radius: 20; -fx-padding: 10 30;"));
        btnCreate.setOnMouseExited(e -> btnCreate.setStyle(
                "-fx-background-color: #ffffff; -fx-text-fill: #2575fc; -fx-font-size: 16; -fx-background-radius: 20; -fx-padding: 10 30;"));


        btnCreate.setOnAction(this::handleCreateAccount);
    }

    private void handleCreateAccount(ActionEvent event) {
        String name = txtName.getText();
        String email = txtEmail.getText();
        String phone = txtPhone.getText();
        String password = txtPassword.getText();
        String role = choiceRole.getValue();

        if(name.isEmpty() || email.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Error", "Please fill all fields");
            return;
        }

        UserDAO dao = new UserDAO();
        boolean success = dao.createUser(name, email, phone, password, role);

        if(success) {
            showAlert(Alert.AlertType.INFORMATION, "Success", "Account Created Successfully!");
            clearFields();
        } else {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to create account. Check email/phone uniqueness.");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message){
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setTitle(title);
        alert.setContentText(message);
        alert.show();
    }

    private void clearFields() {
        txtName.clear();
        txtEmail.clear();
        txtPhone.clear();
        txtPassword.clear();
        choiceRole.setValue("Donor");
    }
}
