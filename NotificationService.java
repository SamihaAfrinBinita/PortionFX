package com.portion.services;

// import com.portion.models.EnhancedNotification; // Using local EnhancedNotification instead
// import com.portion.DBConnection; // Using local DBConnection instead

import com.portion.network.Client;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NotificationService {
    
    private static NotificationService instance;
    private Map<String, Client> connectedClients = new HashMap<>();
    
    private NotificationService() {}
    
    public static NotificationService getInstance() {
        if (instance == null) {
            instance = new NotificationService();
        }
        return instance;
    }
    
    // Register client for real-time notifications
    public void registerClient(String userEmail, Client client) {
        connectedClients.put(userEmail, client);
    }
    
    // Unregister client
    public void unregisterClient(String userEmail) {
        connectedClients.remove(userEmail);
    }
    
    // Send real-time notification to specific user
    private void sendRealTimeNotification(String userEmail, String message) {
        Client client = connectedClients.get(userEmail);
        if (client != null && client.isConnected()) {
            client.sendMessage("[NOTIFICATION] " + message);
        }
    }

    private void broadcastRealTimeToAll(String message) {
        for (Map.Entry<String, Client> e : connectedClients.entrySet()) {
            Client c = e.getValue();
            if (c != null && c.isConnected()) {
                c.sendMessage("[NOTIFICATION] " + message);
            }
        }
    }

    private List<String> getEmailsByRole(String role) {
        List<String> emails = new ArrayList<>();
        String sql = "SELECT email FROM users WHERE role = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, role);
            ResultSet rs = pst.executeQuery();
            while (rs.next()) emails.add(rs.getString("email"));
        } catch (SQLException ignored) {}
        return emails;
    }

    public void sendAdminNotification(String title, String message, String targetRoleOrAll, List<String> recipientEmails, String priority, String senderName) {
        createEnhancedNotificationsTableIfNotExists();

        String role = targetRoleOrAll;
        if (role == null || role.isBlank()) role = "ALL";

        if (recipientEmails != null && !recipientEmails.isEmpty()) {
            for (String email : recipientEmails) {
                if (email == null || email.isBlank()) continue;
                EnhancedNotification n = new EnhancedNotification(
                        title,
                        message,
                        "SYSTEM_ALERT",
                        role.equalsIgnoreCase("ALL") ? "ALL" : role.toUpperCase(),
                        email.trim(),
                        senderName != null ? senderName : "Admin",
                        "ADMIN",
                        0
                );
                n.setPriority(priority != null ? priority.toUpperCase() : "MEDIUM");
                saveNotification(n);
                sendRealTimeNotification(email.trim(), title + ": " + message);
            }
            return;
        }

        if (role.equalsIgnoreCase("ALL")) {
            EnhancedNotification n = new EnhancedNotification(
                    title,
                    message,
                    "SYSTEM_ALERT",
                    "ALL",
                    senderName != null ? senderName : "Admin",
                    "ADMIN"
            );
            n.setPriority(priority != null ? priority.toUpperCase() : "MEDIUM");
            saveNotification(n);
            broadcastRealTimeToAll(title + ": " + message);
            return;
        }

        List<String> targets = getEmailsByRole(role.toUpperCase());
        if (targets.isEmpty()) {
            EnhancedNotification n = new EnhancedNotification(
                    title,
                    message,
                    "SYSTEM_ALERT",
                    role.toUpperCase(),
                    senderName != null ? senderName : "Admin",
                    "ADMIN"
            );
            n.setPriority(priority != null ? priority.toUpperCase() : "MEDIUM");
            saveNotification(n);
        } else {
            for (String email : targets) {
                EnhancedNotification n = new EnhancedNotification(
                        title,
                        message,
                        "SYSTEM_ALERT",
                        role.toUpperCase(),
                        email,
                        senderName != null ? senderName : "Admin",
                        "ADMIN",
                        0
                );
                n.setPriority(priority != null ? priority.toUpperCase() : "MEDIUM");
                saveNotification(n);
                sendRealTimeNotification(email, title + ": " + message);
            }
        }
    }
    
    // ==============================
    // Create Enhanced Notifications
    // ==============================
    
    public void createDonationCreatedNotification(int donationId, String donorName, String donorEmail, 
                                                 String donationType, String quantity) {
        EnhancedNotification notification = new EnhancedNotification(
            "New Donation Available",
            String.format("%s has created a new %s donation (%s). Check it out!", 
                         donorName, donationType, quantity),
            "DONATION_CREATED",
            "VOLUNTEER",
            donorName,
            "DONOR"
        );
        notification.setRelatedDonationId(donationId);
        notification.setPriority("HIGH");
        saveNotification(notification);
        
        // Also notify admin
        EnhancedNotification adminNotification = new EnhancedNotification(
            "New Donation Created",
            String.format("Donor %s created a %s donation (%s)", donorName, donationType, quantity),
            "DONATION_CREATED",
            "ADMIN",
            donorName,
            "DONOR"
        );
        adminNotification.setRelatedDonationId(donationId);
        adminNotification.setPriority("MEDIUM");
        saveNotification(adminNotification);
    }
    
    public void createDonationAcceptedNotification(int donationId, String volunteerName, String volunteerEmail,
                                                   String donorName, String donorEmail) {
        // Notify donor
        EnhancedNotification donorNotification = new EnhancedNotification(
            "Donation Accepted!",
            String.format("Volunteer %s has accepted your donation request. You can now chat with them!", 
                         volunteerName),
            "DONATION_ACCEPTED",
            "DONOR",
            donorEmail,
            volunteerName,
            "VOLUNTEER",
            donationId
        );
        donorNotification.setPriority("HIGH");
        saveNotification(donorNotification);
        
        // Send real-time notification to donor
        String realTimeMessage = String.format("Volunteer %s has accepted your donation request!", volunteerName);
        sendRealTimeNotification(donorEmail, realTimeMessage);
        
        // Notify admin
        EnhancedNotification adminNotification = new EnhancedNotification(
            "Donation Accepted",
            String.format("Volunteer %s accepted donation #%d from %s", volunteerName, donationId, donorName),
            "DONATION_ACCEPTED",
            "ADMIN",
            null, // recipientEmail - null for role-based notifications
            volunteerName,
            "VOLUNTEER",
            donationId
        );
        adminNotification.setPriority("MEDIUM");
        saveNotification(adminNotification);
    }
    
    public void createDonationCompletedNotification(int donationId, String volunteerName, String donorName) {
        // Notify donor
        EnhancedNotification donorNotification = new EnhancedNotification(
            "Donation Completed!",
            String.format("Your donation has been successfully delivered by %s. Thank you for your contribution!", 
                         volunteerName),
            "DONATION_COMPLETED",
            "DONOR",
            null, // recipientEmail - will be set by the calling method
            donorName,
            "VOLUNTEER",
            donationId
        );
        donorNotification.setPriority("HIGH");
        saveNotification(donorNotification);
        
        // Notify volunteer
        EnhancedNotification volunteerNotification = new EnhancedNotification(
            "Delivery Completed!",
            String.format("You have successfully completed the delivery for %s's donation. Great work!", 
                         donorName),
            "DONATION_COMPLETED",
            "VOLUNTEER",
            null, // recipientEmail - will be set by the calling method
            volunteerName,
            "VOLUNTEER",
            donationId
        );
        volunteerNotification.setPriority("MEDIUM");
        saveNotification(volunteerNotification);
        
        // Notify admin
        EnhancedNotification adminNotification = new EnhancedNotification(
            "Donation Completed",
            String.format("Donation #%d from %s has been completed by volunteer %s", 
                         donationId, donorName, volunteerName),
            "DONATION_COMPLETED",
            "ADMIN",
            null, // recipientEmail - null for role-based notifications
            volunteerName,
            "VOLUNTEER",
            donationId
        );
        adminNotification.setPriority("MEDIUM");
        saveNotification(adminNotification);
    }
    
    public void createLeaderboardUpdateNotification(String period, String topDonor, String topVolunteer) {
        // Notify admin
        EnhancedNotification adminNotification = new EnhancedNotification(
            "Leaderboard Updated",
            String.format("%s Leaderboard: Top Donor - %s, Top Volunteer - %s", 
                         period, topDonor, topVolunteer),
            "LEADERBOARD_UPDATE",
            "ADMIN",
            "System",
            "SYSTEM"
        );
        adminNotification.setPriority("LOW");
        saveNotification(adminNotification);
    }
    
    public void createSystemAlertNotification(String title, String message, String recipientRole) {
        EnhancedNotification notification = new EnhancedNotification(
            title,
            message,
            "SYSTEM_ALERT",
            recipientRole,
            "System",
            "SYSTEM"
        );
        notification.setPriority("HIGH");
        saveNotification(notification);
    }

    // Create a simple user-targeted notification (used to persist real-time [NOTIFICATION] messages)
    public void createUserNotification(String title, String message, String recipientRole, String recipientEmail) {
        EnhancedNotification notification = new EnhancedNotification(
            title,
            message,
            "SYSTEM_ALERT",
            recipientRole,
            recipientEmail,
            "System",
            "SYSTEM",
            0
        );
        notification.setPriority("LOW");
        saveNotification(notification);
    }
    
    // ==============================
    // Database Operations
    // ==============================
    
    private void saveNotification(EnhancedNotification notification) {
        // Ensure table exists before saving
        createEnhancedNotificationsTableIfNotExists();
        
        String sql = """
            INSERT INTO enhanced_notifications 
            (title, message, type, recipient_role, recipient_email, sender_name, sender_role, 
             timestamp, is_read, priority, action_url, related_donation_id) 
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, notification.getTitle());
            pst.setString(2, notification.getMessage());
            pst.setString(3, notification.getType());
            pst.setString(4, notification.getRecipientRole());
            pst.setString(5, notification.getRecipientEmail());
            pst.setString(6, notification.getSenderName());
            pst.setString(7, notification.getSenderRole());
            pst.setTimestamp(8, Timestamp.valueOf(notification.getTimestamp()));
            pst.setBoolean(9, notification.isRead());
            pst.setString(10, notification.getPriority());
            pst.setString(11, notification.getActionUrl());
            pst.setInt(12, notification.getRelatedDonationId());
            
            pst.executeUpdate();
            System.out.println("✅ Notification saved: " + notification.getTitle());
            
        } catch (SQLException e) {
            System.err.println("❌ Error saving notification: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public List<EnhancedNotification> getNotificationsForUser(String userEmail, String userRole) {
        // Ensure table exists before querying
        createEnhancedNotificationsTableIfNotExists();
        
        List<EnhancedNotification> notifications = new ArrayList<>();
        
        String sql = """
            SELECT * FROM enhanced_notifications 
            WHERE (
                recipient_email = ? 
                OR (recipient_role = ? AND recipient_email IS NULL)
                OR recipient_role = 'ALL'
            ) 
            ORDER BY timestamp DESC 
            LIMIT 50
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, userEmail);
            pst.setString(2, userRole);
            
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                EnhancedNotification notification = new EnhancedNotification();
                notification.setNotificationId(rs.getInt("notification_id"));
                notification.setTitle(rs.getString("title"));
                notification.setMessage(rs.getString("message"));
                notification.setType(rs.getString("type"));
                notification.setRecipientRole(rs.getString("recipient_role"));
                notification.setRecipientEmail(rs.getString("recipient_email"));
                notification.setSenderName(rs.getString("sender_name"));
                notification.setSenderRole(rs.getString("sender_role"));
                notification.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
                notification.setRead(rs.getBoolean("is_read"));
                notification.setPriority(rs.getString("priority"));
                notification.setActionUrl(rs.getString("action_url"));
                notification.setRelatedDonationId(rs.getInt("related_donation_id"));
                
                notifications.add(notification);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching notifications: " + e.getMessage());
            e.printStackTrace();
        }
        
        return notifications;
    }
    
    public List<EnhancedNotification> getAllNotificationsForAdmin() {
        // Ensure table exists before querying
        createEnhancedNotificationsTableIfNotExists();
        
        List<EnhancedNotification> notifications = new ArrayList<>();
        
        String sql = """
            SELECT * FROM enhanced_notifications 
            WHERE recipient_role = 'ADMIN' OR recipient_role = 'ALL'
            ORDER BY timestamp DESC 
            LIMIT 100
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            ResultSet rs = pst.executeQuery();
            while (rs.next()) {
                EnhancedNotification notification = new EnhancedNotification();
                notification.setNotificationId(rs.getInt("notification_id"));
                notification.setTitle(rs.getString("title"));
                notification.setMessage(rs.getString("message"));
                notification.setType(rs.getString("type"));
                notification.setRecipientRole(rs.getString("recipient_role"));
                notification.setRecipientEmail(rs.getString("recipient_email"));
                notification.setSenderName(rs.getString("sender_name"));
                notification.setSenderRole(rs.getString("sender_role"));
                notification.setTimestamp(rs.getTimestamp("timestamp").toLocalDateTime());
                notification.setRead(rs.getBoolean("is_read"));
                notification.setPriority(rs.getString("priority"));
                notification.setActionUrl(rs.getString("action_url"));
                notification.setRelatedDonationId(rs.getInt("related_donation_id"));
                
                notifications.add(notification);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching admin notifications: " + e.getMessage());
            e.printStackTrace();
        }
        
        return notifications;
    }
    
    // ================================
    // Create enhanced_notifications table if it doesn't exist
    // ================================
    private void createEnhancedNotificationsTableIfNotExists() {
        String createTableSQL = """
            CREATE TABLE IF NOT EXISTS enhanced_notifications (
                notification_id INT AUTO_INCREMENT PRIMARY KEY,
                title VARCHAR(255) NOT NULL,
                message TEXT NOT NULL,
                type VARCHAR(50) NOT NULL,
                recipient_role VARCHAR(20) NOT NULL,
                recipient_email VARCHAR(255),
                sender_name VARCHAR(100) NOT NULL,
                sender_role VARCHAR(20) NOT NULL,
                timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                is_read BOOLEAN DEFAULT FALSE,
                priority VARCHAR(10) DEFAULT 'MEDIUM',
                action_url VARCHAR(500),
                related_donation_id INT,
                INDEX idx_recipient (recipient_email, recipient_role),
                INDEX idx_timestamp (timestamp),
                INDEX idx_type (type),
                INDEX idx_read_status (is_read)
            )
        """;
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            stmt.execute(createTableSQL);
            
            // Create indexes for better performance
            try {
                stmt.execute("CREATE INDEX IF NOT EXISTS idx_volunteer_rejections_donation ON enhanced_notifications(related_donation_id)");
            } catch (SQLException e) {
                // Indexes might already exist, ignore error
                System.out.println("Indexes may already exist, continuing...");
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error creating enhanced_notifications table: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public void markNotificationAsRead(int notificationId) {
        String sql = "UPDATE enhanced_notifications SET is_read = true WHERE notification_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setInt(1, notificationId);
            pst.executeUpdate();
            
        } catch (SQLException e) {
            System.err.println("❌ Error marking notification as read: " + e.getMessage());
        }
    }
    
    public int getUnreadNotificationCount(String userEmail, String userRole) {
        String sql = """
            SELECT COUNT(*) FROM enhanced_notifications 
            WHERE (recipient_email = ? OR (recipient_role = ? AND recipient_email IS NULL)) 
            AND is_read = false
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setString(1, userEmail);
            pst.setString(2, userRole);
            
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error counting unread notifications: " + e.getMessage());
        }
        
        return 0;
    }
}
