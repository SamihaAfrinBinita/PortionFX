package com.portion.network;

import java.io.*;
import java.net.*;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final Server server;
    private BufferedReader reader;
    private PrintWriter writer;
    private String clientName = "Unknown";
    private String role = "Unknown";
    private boolean initialized = false;

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
            writer.println("Enter your role and name (Role:Name)");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            String msg;
            while ((msg = reader.readLine()) != null) {
                if (!initialized) {
                    if (msg.contains(":")) {
                        String[] parts = msg.split(":");
                        if (parts.length >= 2) {
                            role = parts[0].trim();
                            clientName = parts[1].trim();
                            initialized = true;
                            writer.println("✅ Welcome " + clientName + " (" + role + ")");
                            System.out.println(clientName + " joined as " + role);
                        } else {
                            writer.println("⚠ Invalid format. Use Role:Name");
                        }
                    } else {
                        writer.println("⚠ Invalid format. Use Role:Name");
                    }
                    continue;
                }

                // Donor creates donation
                if (role.equalsIgnoreCase("Donor") && msg.startsWith("DONATE:")) {
                    // Format: DONATE:donationId:donationType:productInfo
                    String[] parts = msg.split(":", 4);
                    if (parts.length < 4) {
                        writer.println("⚠ Invalid DONATE format. Use DONATE:id:type:info");
                        continue;
                    }
                    int donationId = Integer.parseInt(parts[1]);
                    String type = parts[2];
                    String info = parts[3];

                    // Assign donor to donationId
                    server.assignDonation(donationId, this);

                    // Notify all volunteers about new donation
                    for (ClientHandler c : server.getClients()) {
                        if (c.getRole().equalsIgnoreCase("Volunteer")) {
                            c.sendMessage("[NOTIFICATION] 📢 New donation request #" + donationId + " from " + clientName + " [" + type + ": " + info + "]");
                            server.assignDonation(donationId, c); // assign volunteer
                        }
                    }

                    writer.println("✅ Donation request sent: #" + donationId);

                }
                // Volunteer updates donation
                else if (role.equalsIgnoreCase("Volunteer") && msg.startsWith("UPDATE:")) {
                    // Format: UPDATE:donationId:status:message
                    String[] parts = msg.split(":", 4);
                    if (parts.length < 4) {
                        writer.println("⚠ Invalid UPDATE format. Use UPDATE:id:status:message");
                        continue;
                    }
                    int donationId = Integer.parseInt(parts[1]);
                    String status = parts[2];
                    String message = parts[3];

                    server.assignDonation(donationId, this); // ensure volunteer assigned

                    // Notify donor
                    server.sendNotification(String.valueOf(donationId), "Donation #" + donationId + " " + status + ": " + message, this);
                    writer.println("✅ Updated donation #" + donationId);

                }
                // Chat between donor & volunteer
                else if (msg.startsWith("CHAT:")) {
                    // Format: CHAT:donationId:message
                    String[] parts = msg.split(":", 3);
                    if (parts.length < 3) {
                        writer.println("⚠ Invalid CHAT format. Use CHAT:donationId:message");
                        continue;
                    }
                    int donationId = Integer.parseInt(parts[1]);
                    String chatMsg = parts[2];
                    // Ensure the sender is assigned to the room (in case JOIN_CHAT was missed)
                    server.assignDonation(donationId, this);
                    server.broadcastChat(donationId, chatMsg, this);
                }
                // Join chat room
                else if (msg.startsWith("JOIN_CHAT:")) {
                    // Format: JOIN_CHAT:donationId
                    String[] parts = msg.split(":", 2);
                    if (parts.length < 2) {
                        writer.println("⚠ Invalid JOIN_CHAT format. Use JOIN_CHAT:donationId");
                        continue;
                    }
                    int donationId = Integer.parseInt(parts[1]);
                    server.assignDonation(donationId, this);
                    writer.println("✅ Joined chat for donation #" + donationId);
                }
                // Leave chat room
                else if (msg.startsWith("LEAVE_CHAT:")) {
                    // Format: LEAVE_CHAT:donationId
                    String[] parts = msg.split(":", 2);
                    if (parts.length < 2) {
                        writer.println("⚠ Invalid LEAVE_CHAT format. Use LEAVE_CHAT:donationId");
                        continue;
                    }
                    int donationId = Integer.parseInt(parts[1]);
                    // Remove from donation map
                    server.removeFromDonation(donationId, this);
                    writer.println("✅ Left chat for donation #" + donationId);
                }
                // Notifications (admin or others)
                else if (msg.startsWith("NOTIFY:")) {
                    // Format: NOTIFY:donationId/ALL:message
                    String[] parts = msg.split(":", 3);
                    if (parts.length < 3) {
                        writer.println("⚠ Invalid NOTIFY format. Use NOTIFY:donationId/ALL:message");
                        continue;
                    }
                    server.sendNotification(parts[1], parts[2], this);
                }
                else {
                    writer.println("⚠ Unknown command.");
                }
            }
        } catch (IOException e) {
            System.out.println("⚠ Connection lost with " + clientName);
        } finally {
            closeConnection();
        }
    }

    public void sendMessage(String message) {
        writer.println(message);
    }

    private void closeConnection() {
        try {
            server.removeClient(this);
            if (socket != null) socket.close();
            if (reader != null) reader.close();
            if (writer != null) writer.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String getClientName() {
        return clientName;
    }

    public String getRole() {
        return role;
    }
}
