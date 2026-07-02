-- Create settings table for admin configuration
CREATE TABLE IF NOT EXISTS settings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    setting_key VARCHAR(100) NOT NULL UNIQUE,
    setting_value TEXT,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Insert default settings
INSERT INTO settings (setting_key, setting_value, description) VALUES
('theme', 'Light', 'Application theme (Light/Dark/Custom)'),
('language', 'English', 'Application language (English/Bangla)'),
('monthly_goal', '100', 'Monthly donation target'),
('analytics_timeframe', 'Monthly', 'Analytics display timeframe (Weekly/Monthly/Yearly)'),
('leaderboard_update_frequency', 'Daily', 'Leaderboard update frequency (Real-time/Hourly/Daily)')
ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value);
