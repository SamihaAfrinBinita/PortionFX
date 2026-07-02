package com.portion.network;

import java.time.LocalDateTime;

public class Notification {
    private String title;
    private String message;
    private String donorName;
    private String donationType;
    private String status;
    private LocalDateTime timestamp;

    public Notification(String title, String message, String donorName, String donationType, String status, LocalDateTime timestamp) {
        this.title = title;
        this.message = message;
        this.donorName = donorName;
        this.donationType = donationType;
        this.status = status;
        this.timestamp = timestamp;
    }

    // ===== Getters =====
    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public String getDonorName() { return donorName; }
    public String getDonationType() { return donationType; }
    public String getStatus() { return status; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
