package com.portion.network;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.util.*;

public class Server {

    private ServerSocket serverSocket;
    private final int PORT = 4444;
    public Connection conn; // Public for ClientHandler
    private final List<ClientHandler> clients = Collections.synchronizedList(new ArrayList<>());

    // donationId -> list of assigned clients (Donor + Volunteer)
    private final Map<Integer, List<ClientHandler>> donationMap = Collections.synchronizedMap(new HashMap<>());

    public Server() {
        connectDatabase();

        try {
            serverSocket = new ServerSocket(PORT);
            System.out.println("✅ Server started on port " + PORT);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("🔗 New client connected: " + clientSocket.getInetAddress());

                ClientHandler handler = new ClientHandler(clientSocket, this);
                clients.add(handler);
                new Thread(handler).start();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void connectDatabase() {
        try {
            String url = "jdbc:mysql://localhost:3306/portiondb";
            String user = "root";
            String pass = ""; // DB password
            conn = DriverManager.getConnection(url, user, pass);
            System.out.println("✅ Database connected!");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Getter for clients list
    public List<ClientHandler> getClients() {
        return clients;
    }

    // Assign donor & volunteer to donationId
    public void assignDonation(int donationId, ClientHandler client) {
        donationMap.putIfAbsent(donationId, new ArrayList<>());
        if (!donationMap.get(donationId).contains(client)) {
            donationMap.get(donationId).add(client);
        }
    }

    // Broadcast chat to clients assigned to donationId
    public void broadcastChat(int donationId, String message, ClientHandler sender) {
        saveChatToDB(donationId, sender.getClientName(), sender.getRole(), message);

        List<ClientHandler> receivers = donationMap.get(donationId);
        if (receivers != null) {
            for (ClientHandler client : receivers) {
                if (client != sender) {
                    client.sendMessage("[CHAT] " + sender.getClientName() + " (" + sender.getRole() + "): " + message);
                }
            }
        }
    }

    // Send notification (donation-specific or ALL)
    public void sendNotification(String target, String message, ClientHandler sender) {
        saveNotificationToDB(target, sender.getClientName(), message);

        boolean sent = false;
        if (target.equalsIgnoreCase("ALL")) {
            for (ClientHandler c : clients) {
                if (c != sender) c.sendMessage("[NOTIFICATION] " + message);
            }
            sent = true;
        } else {
            try {
                int donationId = Integer.parseInt(target);
                List<ClientHandler> receivers = donationMap.get(donationId);
                if (receivers != null) {
                    for (ClientHandler c : receivers) {
                        if (c != sender) {
                            c.sendMessage("[NOTIFICATION] " + message);
                            sent = true;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                sender.sendMessage("⚠ Invalid donationId for NOTIFY.");
                return;
            }
        }

        if (!sent) {
            sender.sendMessage("⚠ No active clients for target: " + target);
        }
    }

    // Save chat
    private void saveChatToDB(int donationId, String senderName, String role, String message) {
        try {
            String sqlPrimary = "INSERT INTO chats (donation_id, sender_name, sender_role, message, timestamp, is_read) VALUES (?, ?, ?, ?, NOW(), false)";
            String sqlFallback = "INSERT INTO chats (donation_id, sender_name, role, message, timestamp, is_read) VALUES (?, ?, ?, ?, NOW(), false)";

            PreparedStatement ps;
            try {
                ps = conn.prepareStatement(sqlPrimary);
            } catch (SQLException ex) {
                ps = conn.prepareStatement(sqlFallback);
            }

            ps.setInt(1, donationId);
            ps.setString(2, senderName);
            ps.setString(3, role);
            ps.setString(4, message);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // Save notification
    private void saveNotificationToDB(String target, String senderName, String message) {
        try {
            String sql = "INSERT INTO notifications (target, sender_name, message) VALUES (?, ?, ?)";
            PreparedStatement ps = conn.prepareStatement(sql);
            ps.setString(1, target);
            ps.setString(2, senderName);
            ps.setString(3, message);
            ps.executeUpdate();

            // Also persist to enhanced_notifications for UI panels
            try {
                String enh = "INSERT INTO enhanced_notifications (title, message, type, recipient_role, recipient_email, sender_name, sender_role, timestamp, is_read, priority, action_url, related_donation_id) " +
                             "VALUES (?, ?, ?, ?, ?, ?, ?, NOW(), false, ?, ?, ?)";
                PreparedStatement eps = conn.prepareStatement(enh);
                eps.setString(1, "Notification");
                eps.setString(2, message);
                eps.setString(3, "SYSTEM_ALERT");
                eps.setString(4, "ALL"); // generic broadcast; user queries will include ALL
                eps.setString(5, null);    // no specific email
                eps.setString(6, senderName);
                eps.setString(7, "SYSTEM");
                eps.setString(8, "LOW");
                eps.setString(9, null);
                // Try to parse donation id if target is numeric
                Integer relatedId = null;
                try { relatedId = Integer.parseInt(target); } catch (NumberFormatException ignored) {}
                if (relatedId == null) eps.setNull(10, java.sql.Types.INTEGER); else eps.setInt(10, relatedId);
                eps.executeUpdate();
            } catch (SQLException ignored) {
                // enhanced_notifications may not exist yet; NotificationService can create it
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void removeClient(ClientHandler client) {
        clients.remove(client);
        System.out.println("❌ Client disconnected: " + client.getClientName());

        for (List<ClientHandler> list : donationMap.values()) {
            list.remove(client);
        }
    }

    // Remove client from specific donation
    public void removeFromDonation(int donationId, ClientHandler client) {
        List<ClientHandler> clients = donationMap.get(donationId);
        if (clients != null) {
            clients.remove(client);
            System.out.println("❌ Client " + client.getClientName() + " left donation #" + donationId);
        }
    }

    public static void main(String[] args) {
        new Server();
    }
}
