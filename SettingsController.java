package com.portion.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import java.io.IOException;

public class SettingsController {

    @FXML private AnchorPane rootPane;
    @FXML private Button btnBack, btnLightTheme, btnDarkTheme, btnSave;
    @FXML private TextField txtUsername, txtEmail;
    @FXML private PasswordField txtPassword;

    @FXML
    public void initialize() {
        // Theme Switch Buttons
        btnLightTheme.setOnAction(e -> applyLightTheme());
        btnDarkTheme.setOnAction(e -> applyDarkTheme());

        // Save Changes Button
        btnSave.setOnAction(e -> saveSettings());

        // Back Button
        btnBack.setOnAction(e -> goBackToDashboard());
    }

    private void applyLightTheme() {
        rootPane.setStyle("-fx-background-color: linear-gradient(to bottom right, #dfe6e9, #b2bec3);");
    }

    private void applyDarkTheme() {
        rootPane.setStyle("-fx-background-color: linear-gradient(to bottom right, #2c3e50, #4b6584);");
    }

    private void saveSettings() {
        String username = txtUsername.getText();
        String email = txtEmail.getText();
        String password = txtPassword.getText();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Missing Fields", "Please fill all fields before saving.");
            return;
        }

        // 🔹 Later: Add Database Save Logic Here
        showAlert(Alert.AlertType.INFORMATION, "Saved Successfully", "Settings have been updated.");
    }

    private void goBackToDashboard() {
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

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
