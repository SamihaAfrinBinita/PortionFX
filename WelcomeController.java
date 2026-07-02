package com.portion.controllers;

import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class WelcomeController {

    @FXML
    private Button donorButton;
    @FXML
    private Button volunteerButton;
    @FXML
    private Button adminButton;


    @FXML
    private void openDonorLogin() {
        openLogin("Donor", donorButton);
    }

    @FXML
    private void openVolunteerLogin() {
        openLogin("Volunteer", volunteerButton);
    }

    @FXML
    private void openAdminLogin() {
        openLogin("Admin", adminButton);
    }


    private void openLogin(String role, Button sourceButton) {
        try {

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/login_page.fxml"));
            Parent root = loader.load();

            LoginController controller = loader.getController();
            controller.setRole(role);

            Stage stage = new Stage();
            stage.setTitle(role + " Login");
            stage.setScene(new Scene(root));
            stage.show();
            FadeTransition fade = new FadeTransition(Duration.seconds(.9), root);
            fade.setFromValue(0);
            fade.setToValue(1);
            fade.play();



//            TranslateTransition slide = new TranslateTransition();
//            slide.setDuration(Duration.seconds(.3));
//            slide.setNode(root);
//            slide.setFromX(600);
//            slide.setToX(0);
//            slide.play();



            Stage currentStage = (Stage) sourceButton.getScene().getWindow();
            currentStage.close();

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
