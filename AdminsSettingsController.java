package com.portion.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.Scene;

public class AdminsSettingsController {

    @FXML private TextField txtUsername;
    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnSaveSettings;

    // Initialize method
    @FXML
    public void initialize() {
        // Example: Load current user info (replace with actual DB or session data)
        txtUsername.setText("current_username");
        txtEmail.setText("user@example.com");
        txtPassword.setText(""); // leave blank for security

        // Save button action
        btnSaveSettings.setOnAction(e -> saveSettings());
    }

    // Switch to Light Theme
    @FXML
    private void switchToLightTheme() {
        Scene scene = txtUsername.getScene();
        scene.getRoot().setStyle("-fx-background-color: #FFFFFF; -fx-text-fill: #2C3E50;");
    }

    // Switch to Dark Theme
    @FXML
    private void switchToDarkTheme() {
        Scene scene = txtUsername.getScene();
        scene.getRoot().setStyle("-fx-background-color: #2C3E50; -fx-text-fill: #ECF0F1;");
    }

    // Save user settings (example, replace with DB code)
    private void saveSettings() {
        String username = txtUsername.getText();
        String email = txtEmail.getText();
        String password = txtPassword.getText();

        // Example: print to console
        System.out.println("Saved Settings:");
        System.out.println("Username: " + username);
        System.out.println("Email: " + email);
        System.out.println("Password: " + (password.isEmpty() ? "(unchanged)" : "*****"));

        // TODO: Replace with actual DB update or preferences save
    }
}
