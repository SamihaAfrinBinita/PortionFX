package com.portion.controllers;

import com.portion.services.NotificationService;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class AdminSendNotificationController {

    @FXML private TextField titleField;
    @FXML private TextArea messageArea;
    @FXML private ChoiceBox<String> priorityChoice;
    @FXML private ChoiceBox<String> roleChoice;
    @FXML private TextField emailsField;
    @FXML private CheckBox cbTargetSpecific;
    @FXML private Button btnSend;
    @FXML private Button btnBack;
    @FXML private Label statusLabel;

    private final NotificationService notificationService = NotificationService.getInstance();

    @FXML
    private void initialize() {
        if (priorityChoice != null) {
            priorityChoice.setItems(FXCollections.observableArrayList("LOW", "MEDIUM", "HIGH"));
            priorityChoice.setValue("MEDIUM");
        }
        if (roleChoice != null) {
            roleChoice.setItems(FXCollections.observableArrayList("All Users", "DONOR", "VOLUNTEER"));
            roleChoice.setValue("All Users");
        }

        // Setup target-specific toggle behavior
        if (cbTargetSpecific != null && emailsField != null) {
            emailsField.setDisable(true);
            cbTargetSpecific.selectedProperty().addListener((obs, oldVal, selected) -> {
                emailsField.setDisable(!selected);
                if (!selected) {
                    emailsField.clear();
                }
            });
        }
    }

    @FXML
    private void handleSend() {
        String title = titleField.getText() != null ? titleField.getText().trim() : "";
        String message = messageArea.getText() != null ? messageArea.getText().trim() : "";
        String priority = priorityChoice.getValue();
        String role = roleChoice.getValue();
        boolean targetSpecific = cbTargetSpecific != null && cbTargetSpecific.isSelected();
        String emails = targetSpecific && emailsField.getText() != null ? emailsField.getText().trim() : "";

        if (title.isEmpty() || message.isEmpty()) {
            setStatus("Title and message are required", true);
            return;
        }

        // If targeting specific recipients, require selecting ADMIN or VOLUNTEER explicitly and at least one email
        if (targetSpecific) {
            if (emails.isEmpty()) {
                setStatus("Enter at least one email when targeting specific users", true);
                return;
            }
            if (role == null || role.equals("All Users")) {
                setStatus("Select role 'DONOR' or 'VOLUNTEER' when targeting specific emails", true);
                return;
            }
        }

        List<String> recipientEmails = new ArrayList<>();
        if (targetSpecific && !emails.isEmpty()) {
            recipientEmails = Arrays.stream(emails.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
        }

        String target = (role != null && role.equals("All Users")) ? "ALL" : role;

        try {
            notificationService.sendAdminNotification(title, message, target, recipientEmails, priority, "Admin");
            setStatus("Notification sent successfully", false);
            // Optional: clear inputs
            messageArea.clear();
            if (emailsField != null) emailsField.clear();
        } catch (Exception ex) {
            setStatus("Failed to send: " + ex.getMessage(), true);
        }
    }

    @FXML
    private void handleBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.setTitle("Admin Dashboard");
        } catch (IOException e) {
            setStatus("Failed to go back: " + e.getMessage(), true);
        }
    }

    private void setStatus(String text, boolean isError) {
        if (statusLabel != null) {
            statusLabel.setText(text);
            statusLabel.setStyle(isError ? "-fx-text-fill: #E74C3C;" : "-fx-text-fill: #2ECC71;");
        }
    }
}
