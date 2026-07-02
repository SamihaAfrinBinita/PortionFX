-- Create table to track volunteer rejections
CREATE TABLE IF NOT EXISTS volunteer_rejections (
    id INT AUTO_INCREMENT PRIMARY KEY,
    donation_id INT NOT NULL,
    volunteer_email VARCHAR(255) NOT NULL,
    rejected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (donation_id) REFERENCES donations(donation_id) ON DELETE CASCADE,
    UNIQUE KEY unique_rejection (donation_id, volunteer_email)
);

-- Add index for better performance
CREATE INDEX idx_volunteer_rejections_donation ON volunteer_rejections(donation_id);
CREATE INDEX idx_volunteer_rejections_volunteer ON volunteer_rejections(volunteer_email);
