package com.portion;

import com.portion.controllers.ChatController;
import com.portion.controllers.ChatMessage;
import com.portion.network.Client;

/**
 * Simple test class to verify chat system components
 * This is for testing purposes only - not part of the main application
 */
public class ChatSystemTest {
    
    public static void main(String[] args) {
        System.out.println("🧪 Testing Chat System Components...");
        
        // Test ChatMessage model
        testChatMessage();
        
        // Test database setup
        testDatabaseSetup();
        
        System.out.println("✅ Chat system components test completed!");
    }
    
    private static void testChatMessage() {
        System.out.println("📝 Testing ChatMessage model...");
        
        ChatMessage message = new ChatMessage(123, "John Doe", "Donor", "Hello, is the donation ready?");
        
        assert message.getDonationId() == 123;
        assert "John Doe".equals(message.getSenderName());
        assert "Donor".equals(message.getSenderRole());
        assert "Hello, is the donation ready?".equals(message.getMessage());
        assert message.getTimestamp() != null;
        
        System.out.println("✅ ChatMessage model test passed");
        System.out.println("   Message: " + message.toString());
        System.out.println("   Display name: " + message.getDisplayName());
        System.out.println("   Formatted timestamp: " + message.getFormattedTimestamp());
    }
    
    private static void testDatabaseSetup() {
        System.out.println("🗄️ Testing database setup...");
        
        try {
            DatabaseSetup.createChatTables();
            System.out.println("✅ Database setup test passed");
        } catch (Exception e) {
            System.err.println("❌ Database setup test failed: " + e.getMessage());
        }
    }
}
