-- Create chats table for storing chat messages between donors and volunteers
CREATE TABLE IF NOT EXISTS chats (
    message_id INT AUTO_INCREMENT PRIMARY KEY,
    donation_id INT NOT NULL,
    sender_name VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE,
    INDEX idx_donation_id (donation_id),
    INDEX idx_timestamp (timestamp)
);

-- Create notifications table if it doesn't exist
CREATE TABLE IF NOT EXISTS notifications (
    notification_id INT AUTO_INCREMENT PRIMARY KEY,
    target VARCHAR(50) NOT NULL,
    sender_name VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    INDEX idx_target (target),
    INDEX idx_timestamp (timestamp)
);
