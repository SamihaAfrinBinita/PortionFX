package com.portion.models;

import java.time.LocalDateTime;

public class ChatMessage {
    private int messageId;
    private int donationId;
    private String senderName;
    private String senderRole;
    private String message;
    private LocalDateTime timestamp;
    private boolean isRead;

    public ChatMessage() {
        this.timestamp = LocalDateTime.now();
        this.isRead = false;
    }

    public ChatMessage(int donationId, String senderName, String senderRole, String message) {
        this();
        this.donationId = donationId;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.message = message;
    }

    public ChatMessage(int messageId, int donationId, String senderName, String senderRole, 
                      String message, LocalDateTime timestamp, boolean isRead) {
        this.messageId = messageId;
        this.donationId = donationId;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.message = message;
        this.timestamp = timestamp;
        this.isRead = isRead;
    }

    // Getters and Setters
    public int getMessageId() {
        return messageId;
    }

    public void setMessageId(int messageId) {
        this.messageId = messageId;
    }

    public int getDonationId() {
        return donationId;
    }

    public void setDonationId(int donationId) {
        this.donationId = donationId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(String senderRole) {
        this.senderRole = senderRole;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s): %s", 
                timestamp.toString(), senderName, senderRole, message);
    }

    // Helper method to format timestamp for display
    public String getFormattedTimestamp() {
        return timestamp.toString().replace("T", " ").substring(0, 16);
    }

    // Helper method to get display name with role
    public String getDisplayName() {
        return senderName + " (" + senderRole + ")";
    }
}
