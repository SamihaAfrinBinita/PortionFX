-- Enhanced Database Schema for PortionFX
-- This script adds the missing tables to your existing portiondb database

USE portiondb;

-- ===========================================
-- Enhanced Notifications Table
-- ===========================================
CREATE TABLE IF NOT EXISTS enhanced_notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    type VARCHAR(50) NOT NULL, -- DONATION_CREATED, DONATION_ACCEPTED, DONATION_COMPLETED, etc.
    recipient_role VARCHAR(20) NOT NULL, -- DONOR, VOLUNTEER, ADMIN, ALL
    recipient_email VARCHAR(255), -- Specific user email, NULL for role-based
    sender_name VARCHAR(100) NOT NULL,
    sender_role VARCHAR(20) NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    priority VARCHAR(10) DEFAULT 'MEDIUM', -- HIGH, MEDIUM, LOW
    action_url VARCHAR(500), -- Optional URL for action
    related_donation_id INT, -- Optional related donation ID
    INDEX idx_recipient (recipient_email, recipient_role),
    INDEX idx_timestamp (timestamp),
    INDEX idx_type (type),
    INDEX idx_read_status (is_read)
);

-- ===========================================
-- Leaderboard Statistics Table
-- ===========================================
CREATE TABLE IF NOT EXISTS leaderboard_stats (
    stat_id INT AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(255) NOT NULL,
    user_role VARCHAR(20) NOT NULL, -- DONOR, VOLUNTEER
    stat_type VARCHAR(50) NOT NULL, -- DONATION_COUNT, DONATION_VALUE, DELIVERY_COUNT
    stat_value DECIMAL(10,2) DEFAULT 0,
    period_type VARCHAR(20) NOT NULL, -- WEEKLY, MONTHLY, YEARLY
    period_start DATE NOT NULL,
    period_end DATE NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_period (user_email, stat_type, period_type, period_start),
    INDEX idx_user_role (user_email, user_role),
    INDEX idx_period (period_type, period_start, period_end),
    INDEX idx_stat_type (stat_type)
);

-- ===========================================
-- Enhanced Chat History Table
-- ===========================================
CREATE TABLE IF NOT EXISTS chat_history (
    id INT AUTO_INCREMENT PRIMARY KEY,
    donation_id INT NOT NULL,
    sender_name VARCHAR(100) NOT NULL,
    sender_role VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    INDEX idx_donation (donation_id),
    INDEX idx_timestamp (timestamp),
    FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE
);

-- ===========================================
-- Update existing notifications table
-- ===========================================
-- Add new columns to existing notifications table
ALTER TABLE notifications 
ADD COLUMN IF NOT EXISTS title VARCHAR(255) DEFAULT NULL,
ADD COLUMN IF NOT EXISTS notification_type VARCHAR(50) DEFAULT NULL,
ADD COLUMN IF NOT EXISTS is_read BOOLEAN DEFAULT FALSE,
ADD COLUMN IF NOT EXISTS priority VARCHAR(10) DEFAULT 'MEDIUM';

-- ===========================================
-- Update existing chats table
-- ===========================================
-- Add new columns to existing chats table
ALTER TABLE chats 
ADD COLUMN IF NOT EXISTS donation_id INT DEFAULT NULL,
ADD COLUMN IF NOT EXISTS sender_name VARCHAR(100) DEFAULT NULL,
ADD COLUMN IF NOT EXISTS sender_role VARCHAR(20) DEFAULT NULL,
ADD COLUMN IF NOT EXISTS is_read BOOLEAN DEFAULT FALSE,
ADD INDEX IF NOT EXISTS idx_donation_id (donation_id);

-- ===========================================
-- Insert sample notifications
-- ===========================================
INSERT INTO enhanced_notifications (title, message, type, recipient_role, sender_name, sender_role, priority) VALUES
('Welcome to PortionFX!', 'Thank you for joining our community. Start by creating your first donation!', 'SYSTEM_ALERT', 'DONOR', 'System', 'SYSTEM', 'LOW'),
('Welcome Volunteer!', 'Welcome to PortionFX! You can now start accepting donation requests.', 'SYSTEM_ALERT', 'VOLUNTEER', 'System', 'SYSTEM', 'LOW'),
('System Maintenance', 'Scheduled maintenance will occur tonight from 2-4 AM. Some features may be temporarily unavailable.', 'SYSTEM_ALERT', 'ALL', 'System', 'SYSTEM', 'MEDIUM'),
('New Feature Available', 'Check out the enhanced leaderboard feature! See how you rank among other volunteers.', 'SYSTEM_ALERT', 'VOLUNTEER', 'System', 'SYSTEM', 'LOW'),
('Donation Impact', 'Your donations have helped feed 50+ families this month. Thank you for your contribution!', 'SYSTEM_ALERT', 'DONOR', 'System', 'SYSTEM', 'LOW');

-- ===========================================
-- Create sample leaderboard data
-- ===========================================
INSERT INTO leaderboard_stats (user_email, user_role, stat_type, stat_value, period_type, period_start, period_end) VALUES
('mahin@gmail.com', 'VOLUNTEER', 'DELIVERY_COUNT', 3, 'MONTHLY', '2025-10-01', '2025-10-31'),
('bb@gmail.com', 'VOLUNTEER', 'DELIVERY_COUNT', 2, 'MONTHLY', '2025-10-01', '2025-10-31'),
('taohid@gmail.com', 'DONOR', 'DONATION_COUNT', 5, 'MONTHLY', '2025-10-01', '2025-10-31'),
('tt@gmail.com', 'DONOR', 'DONATION_COUNT', 3, 'MONTHLY', '2025-10-01', '2025-10-31');

-- ===========================================
-- Show completion message
-- ===========================================
SELECT 'Enhanced database schema has been successfully added to portiondb!' as Status;
