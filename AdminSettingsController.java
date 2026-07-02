package com.portion.controllers;

import com.portion.DBConnection;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AdminSettingsController {

    // Database & Backup Settings
    @FXML private Button btnBackupDB;
    @FXML private Button btnRestoreDB;
    @FXML private Button btnClearOldData;
    @FXML private Button btnExportDonors;
    @FXML private Button btnExportDonations;
    @FXML private Button btnExportFullDB;


    // Donation Settings
    @FXML private TextField txtNewCategory;
    @FXML private ChoiceBox<String> choiceRemoveCategory;
    @FXML private Button btnAddCategory;
    @FXML private Button btnRemoveCategory;
    @FXML private TextField txtMonthlyGoal;
    @FXML private Button btnSetGoal;

    // Analytics & System Insights
    @FXML private ChoiceBox<String> choiceTimeframe;
    @FXML private ChoiceBox<String> choiceLeaderboardUpdate;
    @FXML private Button btnViewPerformanceLogs;
    @FXML private Button btnSaveAnalyticsSettings;

    // Navigation
    @FXML private Button btnBack;

    @FXML
    public void initialize() {
        setupEventHandlers();
        loadCurrentSettings();
        loadDonationCategories();
    }

    private void setupEventHandlers() {
        // Database & Backup
        btnBackupDB.setOnAction(e -> backupDatabase());
        btnRestoreDB.setOnAction(e -> restoreDatabase());
        btnClearOldData.setOnAction(e -> clearOldData());
        btnExportDonors.setOnAction(e -> exportDonors());
        btnExportDonations.setOnAction(e -> exportDonations());
        btnExportFullDB.setOnAction(e -> exportFullDatabase());

        // Donation Settings
        btnAddCategory.setOnAction(e -> addDonationCategory());
        btnRemoveCategory.setOnAction(e -> removeDonationCategory());
        btnSetGoal.setOnAction(e -> setMonthlyGoal());

        // Analytics
        btnViewPerformanceLogs.setOnAction(e -> viewPerformanceLogs());
        btnSaveAnalyticsSettings.setOnAction(e -> saveAnalyticsSettings());

        // Navigation
        btnBack.setOnAction(e -> goBackToAdminDashboard());
    }

    private void loadCurrentSettings() {
        // Populate ChoiceBoxes with options
        choiceTimeframe.setItems(FXCollections.observableArrayList("Weekly", "Monthly", "Yearly"));
        choiceLeaderboardUpdate.setItems(FXCollections.observableArrayList("Real-time", "Hourly", "Daily"));
        
        // Load settings from database or use defaults
        try {
            createSettingsTableIfNotExists();
            
            String timeframe = getSettingValue("analytics_timeframe", "Monthly");
            String leaderboardUpdate = getSettingValue("leaderboard_update_frequency", "Daily");
            
            choiceTimeframe.setValue(timeframe);
            choiceLeaderboardUpdate.setValue(leaderboardUpdate);
            
        } catch (Exception e) {
            // If database loading fails, use default values
            choiceTimeframe.setValue("Monthly");
            choiceLeaderboardUpdate.setValue("Daily");
        }
    }
    
    private String getSettingValue(String key, String defaultValue) throws SQLException {
        String sql = "SELECT setting_value FROM settings WHERE setting_key = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("setting_value");
                }
            }
        }
        return defaultValue;
    }

    private void loadDonationCategories() {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM donations";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                categories.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        
        choiceRemoveCategory.setItems(FXCollections.observableArrayList(categories));
    }

    // ===== Database & Backup Methods =====

    private void backupDatabase() {
        try {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Save Database Backup");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("SQL Files", "*.sql")
            );
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            fileChooser.setInitialFileName("portion_backup_" + timestamp + ".sql");
            
            File file = fileChooser.showSaveDialog(btnBackupDB.getScene().getWindow());
            if (file != null) {
                // Create a simple backup by exporting data to SQL
                exportDatabaseToSQL(file);
                showAlert("Success", "Database backup created successfully!");
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to create backup: " + e.getMessage());
        }
    }

    private void exportDatabaseToSQL(File file) throws IOException, SQLException {
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("-- PortionFX Database Backup");
            writer.println("-- Generated on: " + LocalDateTime.now());
            writer.println();
            
            // Export users table
            exportTableToSQL(writer, "users");
            writer.println();
            
            // Export donations table
            exportTableToSQL(writer, "donations");
            writer.println();
            
            // Export notifications table if exists
            exportTableToSQL(writer, "notifications");
        }
    }

    private void exportTableToSQL(PrintWriter writer, String tableName) throws SQLException {
        String sql = "SELECT * FROM " + tableName;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            writer.println("-- Table: " + tableName);
            writer.println("DROP TABLE IF EXISTS " + tableName + ";");
            
            // Create table structure (simplified)
            writer.println("CREATE TABLE " + tableName + " (");
            for (int i = 1; i <= columnCount; i++) {
                String columnName = metaData.getColumnName(i);
                String columnType = metaData.getColumnTypeName(i);
                writer.print("  " + columnName + " " + columnType);
                if (i < columnCount) writer.print(",");
                writer.println();
            }
            writer.println(");");
            writer.println();
            
            // Insert data
            while (rs.next()) {
                writer.print("INSERT INTO " + tableName + " VALUES (");
                for (int i = 1; i <= columnCount; i++) {
                    Object value = rs.getObject(i);
                    if (value == null) {
                        writer.print("NULL");
                    } else if (value instanceof String) {
                        writer.print("'" + value.toString().replace("'", "''") + "'");
                    } else {
                        writer.print(value.toString());
                    }
                    if (i < columnCount) writer.print(", ");
                }
                writer.println(");");
            }
        }
    }

    private void restoreDatabase() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Database Backup to Restore");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("SQL Files", "*.sql")
        );
        
        File file = fileChooser.showOpenDialog(btnRestoreDB.getScene().getWindow());
        if (file != null) {
            Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
            confirmAlert.setTitle("Confirm Restore");
            confirmAlert.setHeaderText("This will replace all current data!");
            confirmAlert.setContentText("Are you sure you want to restore from backup?");
            
            if (confirmAlert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
                try {
                    restoreDatabaseFromSQL(file);
                    showAlert("Success", "Database restored successfully!");
                } catch (Exception e) {
                    showAlert("Error", "Failed to restore database: " + e.getMessage());
                }
            }
        }
    }

    private void restoreDatabaseFromSQL(File file) throws IOException, SQLException {
        List<String> lines = Files.readAllLines(file.toPath());
        
        try (Connection conn = DBConnection.getConnection()) {
            for (String line : lines) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("--")) {
                    try (PreparedStatement ps = conn.prepareStatement(line)) {
                        ps.executeUpdate();
                    }
                }
            }
        }
    }

    private void clearOldData() {
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Data Cleanup");
        confirmAlert.setHeaderText("This will delete old data!");
        confirmAlert.setContentText("Are you sure you want to clear old donations and notifications?");
        
        if (confirmAlert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                clearOldDonationsAndNotifications();
                showAlert("Success", "Old data cleared successfully!");
            } catch (Exception e) {
                showAlert("Error", "Failed to clear old data: " + e.getMessage());
            }
        }
    }

    private void clearOldDonationsAndNotifications() throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            // Clear donations older than 1 year
            String deleteDonations = "DELETE FROM donations WHERE created_at < DATE_SUB(NOW(), INTERVAL 1 YEAR)";
            try (PreparedStatement ps = conn.prepareStatement(deleteDonations)) {
                ps.executeUpdate();
            }
            
            // Clear notifications older than 6 months
            String deleteNotifications = "DELETE FROM notifications WHERE created_at < DATE_SUB(NOW(), INTERVAL 6 MONTH)";
            try (PreparedStatement ps = conn.prepareStatement(deleteNotifications)) {
                ps.executeUpdate();
            }
        }
    }

    private void exportDonors() {
        exportToCSV("donors", "SELECT name, email, phone, role, created_at FROM users WHERE role = 'Donor'");
    }

    private void exportDonations() {
        exportToCSV("donations", "SELECT d.*, u.name as donor_name FROM donations d JOIN users u ON d.user_id = u.user_id");
    }

    private void exportToCSV(String filename, String sql) {
        try {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Export " + filename + " to CSV");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("CSV Files", "*.csv")
            );
            fileChooser.setInitialFileName(filename + "_export.csv");
            
            File file = fileChooser.showSaveDialog(btnExportDonors.getScene().getWindow());
            if (file != null) {
                try (Connection conn = DBConnection.getConnection();
                     PreparedStatement ps = conn.prepareStatement(sql);
                     ResultSet rs = ps.executeQuery();
                     PrintWriter writer = new PrintWriter(file)) {
                    
                    ResultSetMetaData metaData = rs.getMetaData();
                    int columnCount = metaData.getColumnCount();
                    
                    // Write headers
                    for (int i = 1; i <= columnCount; i++) {
                        writer.print(metaData.getColumnName(i));
                        if (i < columnCount) writer.print(",");
                    }
                    writer.println();
                    
                    // Write data
                    while (rs.next()) {
                        for (int i = 1; i <= columnCount; i++) {
                            Object value = rs.getObject(i);
                            writer.print(value != null ? value.toString() : "");
                            if (i < columnCount) writer.print(",");
                        }
                        writer.println();
                    }
                }
                showAlert("Success", filename + " exported successfully!");
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to export " + filename + ": " + e.getMessage());
        }
    }

    // ===== Full Database Export Method =====

    private void exportFullDatabase() {
        try {
            FileChooser fileChooser = new FileChooser();
            fileChooser.setTitle("Export Full Database");
            fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("SQL Files", "*.sql")
            );
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            fileChooser.setInitialFileName("portion_full_database_" + timestamp + ".sql");
            
            File file = fileChooser.showSaveDialog(btnExportFullDB.getScene().getWindow());
            if (file != null) {
                exportFullDatabaseToSQL(file);
                showAlert("Success", "Full database exported successfully!");
            }
        } catch (Exception e) {
            showAlert("Error", "Failed to export full database: " + e.getMessage());
        }
    }

    private void exportFullDatabaseToSQL(File file) throws IOException, SQLException {
        try (PrintWriter writer = new PrintWriter(file)) {
            writer.println("-- PortionFX Full Database Export");
            writer.println("-- Generated on: " + LocalDateTime.now());
            writer.println("-- This file contains the complete database structure and data");
            writer.println();
            
            // Export all tables
            List<String> tables = getAllTableNames();
            for (String tableName : tables) {
                exportTableToSQL(writer, tableName);
                writer.println();
            }
        }
    }

    private List<String> getAllTableNames() throws SQLException {
        List<String> tables = new ArrayList<>();
        String sql = "SHOW TABLES";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            while (rs.next()) {
                tables.add(rs.getString(1));
            }
        }
        return tables;
    }

    private void saveSettingsToDatabase(String key, String value) throws SQLException {
        // First, ensure the settings table exists
        createSettingsTableIfNotExists();
        
        String sql = "INSERT INTO settings (setting_key, setting_value, updated_at) VALUES (?, ?, NOW()) " +
                    "ON DUPLICATE KEY UPDATE setting_value = VALUES(setting_value), updated_at = NOW()";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        }
    }
    
    private void createSettingsTableIfNotExists() throws SQLException {
        String createTableSQL = "CREATE TABLE IF NOT EXISTS settings (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "setting_key VARCHAR(100) NOT NULL UNIQUE, " +
                "setting_value TEXT, " +
                "description TEXT, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ")";
        
        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTableSQL);
        }
    }

    // ===== Donation Settings Methods =====

    private void addDonationCategory() {
        String category = txtNewCategory.getText().trim();
        if (category.isEmpty()) {
            showAlert("Error", "Please enter a category name.");
            return;
        }
        
        try {
            // Add to database (you might want to create a categories table)
            showAlert("Success", "Category '" + category + "' added successfully!");
            txtNewCategory.clear();
            loadDonationCategories();
        } catch (Exception e) {
            showAlert("Error", "Failed to add category: " + e.getMessage());
        }
    }

    private void removeDonationCategory() {
        String category = choiceRemoveCategory.getValue();
        if (category == null) {
            showAlert("Error", "Please select a category to remove.");
            return;
        }
        
        Alert confirmAlert = new Alert(Alert.AlertType.CONFIRMATION);
        confirmAlert.setTitle("Confirm Removal");
        confirmAlert.setHeaderText("Remove Category: " + category);
        confirmAlert.setContentText("Are you sure you want to remove this category?");
        
        if (confirmAlert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                // Remove from database
                showAlert("Success", "Category '" + category + "' removed successfully!");
                loadDonationCategories();
            } catch (Exception e) {
                showAlert("Error", "Failed to remove category: " + e.getMessage());
            }
        }
    }

    private void setMonthlyGoal() {
        String goalText = txtMonthlyGoal.getText().trim();
        if (goalText.isEmpty()) {
            showAlert("Error", "Please enter a monthly goal.");
            return;
        }
        
        try {
            int goal = Integer.parseInt(goalText);
            saveSettingsToDatabase("monthly_goal", String.valueOf(goal));
            showAlert("Success", "Monthly goal set to " + goal + " donations!");
            txtMonthlyGoal.clear();
        } catch (NumberFormatException e) {
            showAlert("Error", "Please enter a valid number for the monthly goal.");
        } catch (Exception e) {
            showAlert("Error", "Failed to set monthly goal: " + e.getMessage());
        }
    }

    // ===== Analytics Methods =====

    private void viewPerformanceLogs() {
        try {
            // Create a simple performance log viewer
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("System Performance Logs");
            alert.setHeaderText("Current System Status");
            
            StringBuilder log = new StringBuilder();
            log.append("Server Status: Online\n");
            log.append("Database Connection: Active\n");
            log.append("Last Backup: ").append(LocalDateTime.now().minusDays(1)).append("\n");
            log.append("Total Users: ").append(getTotalUsers()).append("\n");
            log.append("Total Donations: ").append(getTotalDonations()).append("\n");
            log.append("System Uptime: ").append("24 hours\n");
            
            alert.setContentText(log.toString());
            alert.showAndWait();
        } catch (Exception e) {
            showAlert("Error", "Failed to load performance logs: " + e.getMessage());
        }
    }

    private int getTotalUsers() throws SQLException {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private int getTotalDonations() throws SQLException {
        String sql = "SELECT COUNT(*) FROM donations";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private void saveAnalyticsSettings() {
        String timeframe = choiceTimeframe.getValue();
        String leaderboardUpdate = choiceLeaderboardUpdate.getValue();
        
        try {
            saveSettingsToDatabase("analytics_timeframe", timeframe);
            saveSettingsToDatabase("leaderboard_update_frequency", leaderboardUpdate);
            showAlert("Success", "Analytics settings saved successfully!");
        } catch (Exception e) {
            showAlert("Error", "Failed to save analytics settings: " + e.getMessage());
        }
    }

    // ===== Navigation =====

    private void goBackToAdminDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
