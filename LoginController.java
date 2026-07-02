package com.portion.controllers;

import com.portion.UserDAO;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;

public class LoginController {

    @FXML private Label lblRole;
    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnLogin;
    @FXML private Button btnCreate;
    @FXML private Button btnForgot;
    @FXML private Button btnBack;

    private String userRole;
    private Stage welcomeStage;

    public void setRole(String role) {
        this.userRole = role;
        lblRole.setText(role + " Login");

        btnCreate.setVisible(role.equals("Donor") || role.equals("Volunteer"));
        btnForgot.setVisible(role.equals("Donor") || role.equals("Volunteer"));
    }

    public void setWelcomeStage(Stage stage) {
        this.welcomeStage = stage;
    }

    @FXML
    private void initialize() {
        btnLogin.setOnAction(e -> handleLogin());
        btnCreate.setOnAction(e -> openCreateAccount());
        btnForgot.setOnAction(e -> openForgotPasswordForm());
        btnBack.setOnAction(e -> goBack());
    }

    private void handleLogin() {
        String email = txtEmail.getText().trim();
        String password = txtPassword.getText().trim();

        if (email.isEmpty() || password.isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Please enter email/phone and password.");
            return;
        }

        UserDAO dao = new UserDAO();
        String userName = dao.getUserName(email, password);
        int userId = dao.getUserId(email, password);
        String dbRole = dao.getUserRole(email, password);

        if (userName != null && userId != -1) {
            // Enforce role-based login: the selected role must match DB role
            if (dbRole == null || !dbRole.equalsIgnoreCase(userRole)) {
                showAlert(Alert.AlertType.ERROR, "You are not authorized to log in as " + userRole + ".");
                return;
            }
            try {
                String fxmlFile = switch (userRole) {
                    case "Donor" -> "/donor_dashboard.fxml";
                    case "Volunteer" -> "/volunteer_dashboard.fxml";
                    case "Admin" -> "/admin_dashboard.fxml";
                    default -> "/dashboard.fxml";
                };

                FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
                Parent root = loader.load();

                // 🔹 Create network client for real-time communication
                com.portion.network.Client networkClient = new com.portion.network.Client(userRole, userName);

                // 🔹 Pass data to controllers
                if (userRole.equals("Donor")) {
                    DonorDashboardController controller = loader.getController();
                    controller.setUser(userId, userName);
                    controller.setNetworkClient(networkClient); // ✅ Pass network client
                } else if (userRole.equals("Volunteer")) {
                    VolunteerDashboardController controller = loader.getController();
                    controller.setVolunteerInfo(email, userName);
                    controller.setClient(networkClient); // ✅ Pass network client
                } else if (userRole.equals("Admin")) {
                    AdminDashboardController controller = loader.getController();
                    // Admin data pass if needed
                }

                Stage stage = new Stage();
                stage.setTitle(userRole + " Dashboard");
                stage.setScene(new Scene(root));
                stage.show();

                // Close login stage
                Stage currentStage = (Stage) btnLogin.getScene().getWindow();
                currentStage.close();

            } catch (IOException ex) {
                ex.printStackTrace();
                showAlert(Alert.AlertType.ERROR, "Failed to open " + userRole + " Dashboard window.");
            }
        }
        else {
            showAlert(Alert.AlertType.ERROR, "Invalid email or password.");
        }
    }

    private void openCreateAccount() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/create_account.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle("Create Account");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Failed to open Create Account window.");
        }
    }

    private void openForgotPasswordForm() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/forgot_password.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.setTitle("Forgot Password");
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Failed to open Forgot Password window.");
        }
    }

    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/welcome_page.fxml"));
            Parent root = loader.load();

            Stage stage = new Stage();
            stage.setScene(new Scene(root));
            stage.setTitle("Welcome Page");
            stage.show();

            Stage currentStage = (Stage) btnBack.getScene().getWindow();
            currentStage.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.show();
    }
}
