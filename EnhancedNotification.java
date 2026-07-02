package com.portion.services;

import java.time.LocalDateTime;

public class EnhancedNotification {
    private int notificationId;
    private String title;
    private String message;
    private String type; // DONATION_CREATED, DONATION_ACCEPTED, DONATION_COMPLETED, SYSTEM_ALERT, etc.
    private String recipientRole; // DONOR, VOLUNTEER, ADMIN, ALL
    private String recipientEmail; // Specific user email, or null for role-based
    private String senderName;
    private String senderRole;
    private LocalDateTime timestamp;
    private boolean isRead;
    private String priority; // HIGH, MEDIUM, LOW
    private String actionUrl; // Optional URL for action (e.g., donation details)
    private int relatedDonationId; // Optional related donation ID

    public EnhancedNotification() {
        this.timestamp = LocalDateTime.now();
        this.isRead = false;
        this.priority = "MEDIUM";
    }

    public EnhancedNotification(String title, String message, String type, String recipientRole, 
                              String senderName, String senderRole) {
        this();
        this.title = title;
        this.message = message;
        this.type = type;
        this.recipientRole = recipientRole;
        this.senderName = senderName;
        this.senderRole = senderRole;
    }

    // Constructor for donation-related notifications
    public EnhancedNotification(String title, String message, String type, String recipientRole,
                              String recipientEmail, String senderName, String senderRole, 
                              int relatedDonationId) {
        this(title, message, type, recipientRole, senderName, senderRole);
        this.recipientEmail = recipientEmail;
        this.relatedDonationId = relatedDonationId;
    }

    // Getters and Setters
    public int getNotificationId() { return notificationId; }
    public void setNotificationId(int notificationId) { this.notificationId = notificationId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getRecipientRole() { return recipientRole; }
    public void setRecipientRole(String recipientRole) { this.recipientRole = recipientRole; }

    public String getRecipientEmail() { return recipientEmail; }
    public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderRole() { return senderRole; }
    public void setSenderRole(String senderRole) { this.senderRole = senderRole; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public boolean isRead() { return isRead; }
    public void setRead(boolean read) { isRead = read; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getActionUrl() { return actionUrl; }
    public void setActionUrl(String actionUrl) { this.actionUrl = actionUrl; }

    public int getRelatedDonationId() { return relatedDonationId; }
    public void setRelatedDonationId(int relatedDonationId) { this.relatedDonationId = relatedDonationId; }

    // Helper methods
    public String getFormattedTimestamp() {
        return timestamp.toString().replace("T", " ").substring(0, 16);
    }

    public String getTypeIcon() {
        return switch (type) {
            case "DONATION_CREATED" -> "📦";
            case "DONATION_ACCEPTED" -> "✅";
            case "DONATION_COMPLETED" -> "🎉";
            case "DONATION_CANCELLED" -> "❌";
            case "SYSTEM_ALERT" -> "⚠️";
            case "CHAT_MESSAGE" -> "💬";
            case "LEADERBOARD_UPDATE" -> "🏆";
            default -> "📢";
        };
    }

    public String getPriorityColor() {
        return switch (priority) {
            case "HIGH" -> "#E74C3C"; // Red
            case "MEDIUM" -> "#F39C12"; // Orange
            case "LOW" -> "#27AE60"; // Green
            default -> "#3498DB"; // Blue
        };
    }

    @Override
    public String toString() {
        return String.format("[%s] %s: %s", getTypeIcon(), title, message);
    }
}
