package com.portion.controllers;

import com.portion.UserDAO;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class ForgotPasswordController {

    @FXML private TextField txtEmail;
    @FXML private PasswordField txtNewPassword;
    @FXML private Button btnSubmit;

    @FXML
    private void initialize() {
        btnSubmit.setOnAction(e -> handleReset());
    }

    private void handleReset() {
        String emailOrPhone = txtEmail.getText();
        String newPassword = txtNewPassword.getText();

        if(emailOrPhone.isEmpty() || newPassword.isEmpty()) {
            showAlert("Error", "Please fill all fields!");
            return;
        }

        UserDAO dao = new UserDAO();
        if(!dao.isUserExist(emailOrPhone)) {
            showAlert("Error", "User not found!");
            return;
        }

        boolean success = dao.updatePassword(emailOrPhone, newPassword);
        if(success) {
            showAlert("Success", "Password reset successfully!");
            txtEmail.clear();
            txtNewPassword.clear();
        } else {
            showAlert("Error", "Failed to reset password.");
        }
    }

    private void showAlert(String header, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Information");
        alert.setHeaderText(header);
        alert.setContentText(content);
        alert.show();
    }
}
