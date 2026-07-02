package com.portion.controllers;

import com.portion.network.Notification;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.text.Text;

public class NotificationItemController {

    @FXML private Text txtDonationType;
    @FXML private Text txtStatus;
    @FXML private Text txtTitle;
    @FXML private Text txtMessage;
    @FXML private Text txtDonorName;
    @FXML private Text txtTimestamp;

    @FXML private Button btnAccept;
    @FXML private Button btnDecline;
    @FXML private Button btnMessage;

    public void setData(Notification notification) {
        txtDonationType.setText(notification.getDonationType());
        txtStatus.setText(notification.getStatus());
        txtTitle.setText(notification.getTitle());
        txtMessage.setText(notification.getMessage());
        txtDonorName.setText(notification.getDonorName());
        txtTimestamp.setText(notification.getTimestamp().toString());

        // Optional: handle button clicks here
        btnAccept.setOnAction(e -> System.out.println("Accepted: " + notification.getTitle()));
        btnDecline.setOnAction(e -> System.out.println("Declined: " + notification.getTitle()));
        btnMessage.setOnAction(e -> System.out.println("Message: " + notification.getTitle()));
    }
}
