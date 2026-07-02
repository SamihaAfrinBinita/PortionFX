package com.portion.controllers;

// import com.portion.models.ChatMessage; // Using local ChatMessage instead
import com.portion.network.Client;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.stage.Stage;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ChatController {

    @FXML private Text chatPartnerText;
    @FXML private Text donationInfoText;
    @FXML private Button backButton;
    @FXML private ScrollPane chatScrollPane;
    @FXML private VBox chatMessagesContainer;
    @FXML private TextArea messageTextArea;
    @FXML private Button sendButton;
    @FXML private Text statusText;
    @FXML private Text connectionStatusText;

    // Chat data
    private int donationId;
    private String currentUserRole;
    private String currentUserName;
    private String partnerName;
    private String partnerRole;
    private Client client;
    private List<ChatMessage> chatHistory;

    // Database connection - using DBConnection class like other controllers

    @FXML
    public void initialize() {
        chatHistory = new ArrayList<>();
        messageTextArea.setWrapText(true);
        
        // Set up Enter key to send message
        messageTextArea.setOnKeyPressed(event -> {
            if (event.getCode().toString().equals("ENTER") && !event.isShiftDown()) {
                event.consume();
                handleSendMessage(null);
            }
        });

        // Auto-scroll to bottom when new messages are added
        chatMessagesContainer.heightProperty().addListener((obs, oldVal, newVal) -> {
            Platform.runLater(() -> {
                chatScrollPane.setVvalue(1.0);
            });
        });

        // Smooth panning with mouse drag and touch
        chatScrollPane.setPannable(true);
    }


    public void initializeChat(int donationId, String currentUserRole, String currentUserName, 
                              String partnerName, String partnerRole, Client client) {
        this.donationId = donationId;
        this.currentUserRole = currentUserRole;
        this.currentUserName = currentUserName;
        this.partnerName = partnerName;
        this.partnerRole = partnerRole;
        this.client = client;

        // Update UI
        chatPartnerText.setText(" " + partnerName + " (" + partnerRole + ")");
        donationInfoText.setText("Donation #" + donationId);
        
        // Set up client message handler and ensure connection
        if (client != null) {
            client.addMessageListener(this::handleIncomingMessage);
            if (!client.isConnected()) {
                statusText.setText("Reconnecting...");
                client.reconnect();
            }
            updateConnectionStatus();
        } else {
            connectionStatusText.setText("🔴 Disconnected");
            statusText.setText("No client available");
        }

        // Load chat history
        loadChatHistory();
        
        // Join chat room explicitly via helper (and raw command as fallback)
        if (client != null) {
            try {
                client.joinChat(donationId);
            } catch (Throwable ignored) {
                client.sendMessage("JOIN_CHAT:" + donationId);
            }
        }
    }

    private void updateConnectionStatus() {
        if (client != null && client.isConnected()) {
            connectionStatusText.setText("🟢 Connected");
            statusText.setText("Ready to chat");
        } else {
            connectionStatusText.setText("🔴 Disconnected");
            statusText.setText("Connection lost - click Send to reconnect");
        }
    }
    
    @FXML
    private void handleSendMessage(javafx.event.ActionEvent event) {
        String message = messageTextArea.getText().trim();
        if (message.isEmpty()) {
            return;
        }

        // Check connection first
        if (client == null || !client.isConnected()) {
            statusText.setText("Reconnecting...");
            if (client != null) {
                client.reconnect();
                // Wait a moment for reconnection
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                updateConnectionStatus();
            }
            
            if (client == null || !client.isConnected()) {
                statusText.setText("Failed to connect - please restart the application");
                return;
            }
        }

        // Create chat message
        ChatMessage chatMessage = new ChatMessage(donationId, currentUserName, currentUserRole, message);
        
        // Add to UI immediately
        addMessageToUI(chatMessage, true);
        
        // Send via socket
        if (client != null) {
            client.sendMessage("CHAT:" + donationId + ":" + message);
        }
        
        // Save to database
        saveMessageToDatabase(chatMessage);
        
        // Clear input
        messageTextArea.clear();
        statusText.setText("Message sent at " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
    }

    @FXML
    private void handleBackClick(javafx.event.ActionEvent event) {
        // Leave chat room
        if (client != null) {
            client.sendMessage("LEAVE_CHAT:" + donationId);
        }
        
        // Close chat window and return to donor dashboard
        Stage stage = (Stage) backButton.getScene().getWindow();
        stage.close();
        
        // If this is a donor, we could optionally open the donor dashboard
        // but since the chat is opened as a separate window, closing it should be sufficient
        // The donor dashboard remains open in the background
    }

    private void handleIncomingMessage(String message) {
        Platform.runLater(() -> {
            if (message.startsWith("[CHAT]")) {
                // Parse incoming chat message
                String chatContent = message.substring(6).trim(); // Remove "[CHAT] " prefix
                
                // Format: "Name (Role): message"
                int colonIndex = chatContent.indexOf(":");
                if (colonIndex > 0) {
                    String senderInfo = chatContent.substring(0, colonIndex).trim();
                    String messageText = chatContent.substring(colonIndex + 1).trim();
                    statusText.setText("From " + senderInfo + ": " + (messageText.length() > 30 ? messageText.substring(0,30) + "…" : messageText));
                    System.out.println("[ChatController] Incoming: sender=" + senderInfo + ", text=" + messageText);
                    
                    // Parse sender info (format: "Name (Role)")
                    if (senderInfo.contains("(") && senderInfo.contains(")")) {
                        String senderName = senderInfo.split("\\(")[0].trim();
                        String senderRole = senderInfo.split("\\(")[1].replace(")", "").trim();
                        
                        // Don't show our own messages (they're already shown)
                        if (!senderName.equals(currentUserName)) {
                            ChatMessage incomingMessage = new ChatMessage(donationId, senderName, senderRole, messageText);
                            addMessageToUI(incomingMessage, false);
                            saveMessageToDatabase(incomingMessage);
                        }
                        chatScrollPane.setVvalue(1.0);
                    }
                }
            } else if (message.startsWith("[NOTIFICATION]")) {
                statusText.setText("Notification: " + message.substring(15));
            } else if (message.equals("[DISCONNECTED]")) {
                connectionStatusText.setText("🔴 Disconnected");
                statusText.setText("Connection lost - reconnecting...");
                if (client != null && !client.isConnected()) {
                    client.reconnect();
                    // brief delay then update status
                    new Thread(() -> {
                        try { Thread.sleep(800); } catch (InterruptedException ignored) {}
                        Platform.runLater(this::updateConnectionStatus);
                    }).start();
                }
            } else if (message.startsWith("✅")) {
                // Server confirmation messages
                statusText.setText(message);
                updateConnectionStatus();
            }
        });
    }

    private void addMessageToUI(ChatMessage message, boolean isOwnMessage) {
        // Determine role-based soft colors
        String senderRole = message.getSenderRole() != null ? message.getSenderRole().toUpperCase() : "";
        String bubbleBg = senderRole.contains("DONOR") ? "#dfe1ff" : "#e8fff3"; // donor vs volunteer
        String textColor = "#2c3e50";
        String timestampColor = "#7f8c8d";

        // Container for alignment
        HBox row = new HBox();
        row.setSpacing(10);
        row.setStyle("-fx-padding: 4 10;");

        // Bubble contents
        VBox bubble = new VBox();
        bubble.setSpacing(4);
        bubble.setMaxWidth(480);

        Text body = new Text(message.getMessage());
        body.setWrappingWidth(460);
        body.setStyle("-fx-fill: " + textColor + "; -fx-font-size: 13;");

        Text meta = new Text(message.getDisplayName() + " • " + message.getFormattedTimestamp());
        meta.setStyle("-fx-fill: " + timestampColor + "; -fx-font-size: 10;");

        bubble.getChildren().addAll(body, meta);

        // Bubble styling: rounded corners, subtle shadow
        String bubbleStyle = String.join(" ",
                "-fx-background-color: " + bubbleBg + ";",
                "-fx-background-radius: 16;",
                "-fx-padding: 10 12;",
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.10), 6, 0.2, 0, 2);",
                "-fx-border-color: rgba(75,58,110,0.10);",
                "-fx-border-radius: 16;"
        );
        bubble.setStyle(bubbleStyle);

        // Alternate sides based on sender (own -> right, other -> left)
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        if (isOwnMessage) {
            row.getChildren().addAll(spacer, bubble);
        } else {
            row.getChildren().addAll(bubble, spacer);
        }

        chatMessagesContainer.getChildren().add(row);

        // Auto-scroll to latest after adding
        Platform.runLater(() -> chatScrollPane.setVvalue(1.0));
    }

    private void loadChatHistory() {
        // Ensure tables exist before querying
        try { com.portion.DatabaseSetup.createChatTables(); } catch (Throwable ignored) {}
        String sqlUnified = "SELECT COALESCE(message_id, id) AS message_id, donation_id, sender_name, COALESCE(sender_role, role) AS role_col, message, timestamp, is_read FROM chats WHERE donation_id = ? ORDER BY timestamp ASC";

        try (Connection conn = com.portion.DBConnection.getConnection()) {
            // Reset UI/history to avoid duplicates
            chatMessagesContainer.getChildren().clear();
            chatHistory.clear();
            int loadedCount = 0;
            // Unified query supports both legacy and new schemas
            try (PreparedStatement pst = conn.prepareStatement(sqlUnified)) {
                pst.setInt(1, donationId);
                try (ResultSet rs = pst.executeQuery()) {
                    while (rs.next()) {
                        java.sql.Timestamp ts = rs.getTimestamp("timestamp");
                        java.time.LocalDateTime t = ts != null ? ts.toLocalDateTime() : java.time.LocalDateTime.now();
                        ChatMessage message = new ChatMessage(
                                rs.getInt("message_id"),
                                rs.getInt("donation_id"),
                                rs.getString("sender_name"),
                                rs.getString("role_col"),
                                rs.getString("message"),
                                t,
                                rs.getBoolean("is_read")
                        );

                        boolean isOwnMessage = message.getSenderName().equals(currentUserName);
                        addMessageToUI(message, isOwnMessage);
                        chatHistory.add(message);
                        loadedCount++;
                    }
                    statusText.setText(loadedCount > 0 ? ("Loaded " + loadedCount + " previous messages") : "No previous messages");
                    if (loadedCount > 0) return; // success
                }
            } catch (SQLException primaryEx) {
                System.err.println("Error loading chat history: " + primaryEx.getMessage());
                statusText.setText("Error loading chat history");
            }

            // If still nothing loaded, try participant-based fallback (in case older messages were saved with mismatched donation_id)
            String byParticipantsUnified = "SELECT COALESCE(message_id, id) AS message_id, donation_id, sender_name, COALESCE(sender_role, role) AS role_col, message, timestamp, is_read FROM chats WHERE sender_name IN (?, ?) ORDER BY timestamp ASC LIMIT 200";
            try (PreparedStatement pst = conn.prepareStatement(byParticipantsUnified)) {
                pst.setString(1, currentUserName);
                pst.setString(2, partnerName);
                try (ResultSet rs = pst.executeQuery()) {
                    int altCount = 0;
                    while (rs.next()) {
                        java.sql.Timestamp ts = rs.getTimestamp("timestamp");
                        java.time.LocalDateTime t = ts != null ? ts.toLocalDateTime() : java.time.LocalDateTime.now();
                        ChatMessage message = new ChatMessage(
                                rs.getInt("message_id"),
                                rs.getInt("donation_id"),
                                rs.getString("sender_name"),
                                rs.getString("role_col"),
                                rs.getString("message"),
                                t,
                                rs.getBoolean("is_read")
                        );
                        boolean isOwnMessage = message.getSenderName().equals(currentUserName);
                        addMessageToUI(message, isOwnMessage);
                        chatHistory.add(message);
                        altCount++;
                    }
                    if (altCount > 0) {
                        statusText.setText("Loaded " + altCount + " messages by participants (legacy)");
                        return;
                    }
                }
            } catch (SQLException e2) {
                System.err.println("Alternate participant-based history load failed: " + e2.getMessage());
            }

        } catch (SQLException e) {
            System.err.println("Error loading chat history: " + e.getMessage());
            statusText.setText("Error loading chat history");
        }
    }

    private void saveMessageToDatabase(ChatMessage message) {
        // Ensure tables exist before inserting
        try { com.portion.DatabaseSetup.createChatTables(); } catch (Throwable ignored) {}
        String sqlPrimary = "INSERT INTO chats (donation_id, sender_name, sender_role, message, timestamp, is_read) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlFallback = "INSERT INTO chats (donation_id, sender_name, role, message, timestamp, is_read) VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = com.portion.DBConnection.getConnection()) {
            // Try primary first
            try (PreparedStatement pst = conn.prepareStatement(sqlPrimary)) {
                pst.setInt(1, message.getDonationId());
                pst.setString(2, message.getSenderName());
                pst.setString(3, message.getSenderRole());
                pst.setString(4, message.getMessage());
                pst.setTimestamp(5, Timestamp.valueOf(message.getTimestamp()));
                pst.setBoolean(6, message.isRead());
                pst.executeUpdate();
                return; // success
            } catch (SQLException primaryEx) {
                // Fallback to legacy schema
                try (PreparedStatement pst = conn.prepareStatement(sqlFallback)) {
                    pst.setInt(1, message.getDonationId());
                    pst.setString(2, message.getSenderName());
                    pst.setString(3, message.getSenderRole());
                    pst.setString(4, message.getMessage());
                    pst.setTimestamp(5, Timestamp.valueOf(message.getTimestamp()));
                    pst.setBoolean(6, message.isRead());
                    pst.executeUpdate();
                    return; // success with fallback
                } catch (SQLException fallbackEx) {
                    System.err.println("Error saving message (fallback failed): " + fallbackEx.getMessage());
                    statusText.setText("Error saving message");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error saving message: " + e.getMessage());
            statusText.setText("Error saving message");
        }
    }

    // Static method to open chat window
    public static void openChatWindow(int donationId, String currentUserRole, String currentUserName, 
                                     String partnerName, String partnerRole, Client client) {
        try {
            FXMLLoader loader = new FXMLLoader(ChatController.class.getResource("/chat.fxml"));
            Parent root = loader.load();
            
            ChatController controller = loader.getController();
            controller.initializeChat(donationId, currentUserRole, currentUserName, 
                                    partnerName, partnerRole, client);
            
            Stage stage = new Stage();
            stage.setTitle("Chat - Donation #" + donationId);
            stage.setScene(new Scene(root));
            stage.setResizable(false);
            stage.show();
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
