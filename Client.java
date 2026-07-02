package com.portion.network;

import javafx.application.Platform;
import java.io.*;
import java.net.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class Client {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String role;
    private String name;
    private boolean connected = false;

    // ✅ UI message callbacks (support multiple listeners concurrently)
    private Consumer<String> onMessageReceived; // legacy single listener
    private final List<Consumer<String>> messageListeners = new ArrayList<>();

    public Client(String role, String name) {
        this.role = role;
        this.name = name;
        connectToServer();
    }
    
    private void connectToServer() {
        try {
            socket = new Socket("127.0.0.1", 4444);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
            connected = true;

            // Send role:name immediately
            writer.println(role + ":" + name);
            System.out.println("✅ Connected to server as " + role + ": " + name);

            // Thread to read messages from server
            new Thread(this::listenServer).start();

        } catch (IOException e) {
        
            connected = false;
            System.err.println("❌ Failed to connect to server: " + e.getMessage());
            System.err.println("💡 Make sure the server is running on port 55555");
        }
    }

    // ==============================
    // Send message to server
    // ==============================
    public void sendMessage(String message) {
        if (writer != null && connected) {
            writer.println(message);
            writer.flush();
        } else {
            System.err.println("❌ Cannot send message - not connected to server");
        }
    }
    
    // ==============================
    // Check connection status
    // ==============================
    public boolean isConnected() {
        return connected && socket != null && !socket.isClosed();
    }
    
    // ==============================
    // Reconnect to server
    // ==============================
    public void reconnect() {
        System.out.println("🔄 Attempting to reconnect to server...");
        close();
        connectToServer();
    }

    // ==============================
    // Listen for messages from server
    // ==============================
    private void listenServer() {
        try {
            String msg;
            while ((msg = reader.readLine()) != null) {
                System.out.println("📩 Server: " + msg);

                // ✅ Fix for "effectively final" error
                final String messageCopy = msg;
                if (onMessageReceived != null) {
                    Platform.runLater(() -> onMessageReceived.accept(messageCopy));
                }
                if (!messageListeners.isEmpty()) {
                    Platform.runLater(() -> {
                        for (Consumer<String> listener : messageListeners) {
                            try {
                                listener.accept(messageCopy);
                            } catch (Exception ignored) {}
                        }
                    });
                }
            }
        } catch (IOException e) {
            connected = false;
            System.out.println("⚠ Connection closed.");
            if (onMessageReceived != null) {
                Platform.runLater(() -> onMessageReceived.accept("[DISCONNECTED]"));
            }
            if (!messageListeners.isEmpty()) {
                Platform.runLater(() -> {
                    for (Consumer<String> listener : messageListeners) {
                        try {
                            listener.accept("[DISCONNECTED]");
                        } catch (Exception ignored) {}
                    }
                });
            }
        }
    }

    // ==============================
    // Chat-specific methods
    // ==============================
    public void joinChat(int donationId) {
        sendMessage("JOIN_CHAT:" + donationId);
    }

    public void leaveChat(int donationId) {
        sendMessage("LEAVE_CHAT:" + donationId);
    }

    public void sendChatMessage(int donationId, String message) {
        sendMessage("CHAT:" + donationId + ":" + message);
    }

    // ==============================
    // Set UI callback for notifications
    // ==============================
    public void setOnMessageReceived(Consumer<String> callback) {
        this.onMessageReceived = callback;
    }

    // ✅ Allow multiple listeners (e.g., dashboard + chat window)
    public void addMessageListener(Consumer<String> callback) {
        if (callback != null) {
            this.messageListeners.add(callback);
        }
    }

    // ==============================
    // Get connection status
    // ==============================
    public String getConnectionStatus() {
        return connected ? "Connected" : "Disconnected";
    }

    // ==============================
    // Dummy Volunteer Notifications
    // ==============================
    public List<Notification> getVolunteerNotifications(String volunteerEmail) {
        List<Notification> list = new ArrayList<>();

        // 🔹 Sample dummy notifications
        list.add(new Notification(
                "Food Donation Accepted",
                "Donor Ali has accepted your food donation request",
                "Donor Ali",
                "Food",
                "Accepted",
                java.time.LocalDateTime.now()
        ));

        list.add(new Notification(
                "Clothes Donation Declined",
                "Donor Sara has declined your clothes donation request",
                "Donor Sara",
                "Clothes",
                "Declined",
                java.time.LocalDateTime.now()
        ));

        return list;
    }

    // ==============================
    // Optional: Close connection
    // ==============================
    public void close() {
        try {
            if (writer != null) writer.close();
            if (reader != null) reader.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
