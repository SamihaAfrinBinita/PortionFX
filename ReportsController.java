package com.portion.controllers;

import com.portion.DBConnection;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Button;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.animation.FadeTransition;
import javafx.animation.TranslateTransition;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReportsController {

    @FXML private BarChart<String, Number> donationChart;
    @FXML private PieChart activeUsersPie;
    @FXML private PieChart completionPie;
    @FXML private PieChart hourlyPie;
    @FXML private PieChart authPie;
    @FXML private MenuButton reportMenu;
    @FXML private MenuItem miMonthlyOverview;
    @FXML private MenuItem miActiveUsers;
    @FXML private MenuItem miGrowthMetrics;
    @FXML private MenuItem miPeakHours;
    @FXML private MenuItem miAuthStats;
    @FXML private Button btnBack;

    @FXML
    public void initialize() {
        loadDonationDataFromDatabase();
        // Default view: Monthly Donation Overview
        showOnly(donationChart);
        // Menu actions
        if (miMonthlyOverview != null) miMonthlyOverview.setOnAction(e -> { showOnly(donationChart); });
        if (miActiveUsers != null) miActiveUsers.setOnAction(e -> { showOnly(activeUsersPie); loadActiveUsers(); });
        if (miGrowthMetrics != null) miGrowthMetrics.setOnAction(e -> { showOnly(completionPie); loadGrowthMetrics(); });
        if (miPeakHours != null) miPeakHours.setOnAction(e -> { showOnly(hourlyPie); loadPeakDonationHours(); });
        if (miAuthStats != null) miAuthStats.setOnAction(e -> { showOnly(authPie); loadAuthStats(); });

        // Back button
        btnBack.setOnAction(e -> goBackToAdminDashboard());
    }

    private void showOnly(javafx.scene.Node nodeToShow) {
        if (activeUsersPie != null) { activeUsersPie.setVisible(false); activeUsersPie.setManaged(false); }
        if (completionPie != null) { completionPie.setVisible(false); completionPie.setManaged(false); }
        if (hourlyPie != null) { hourlyPie.setVisible(false); hourlyPie.setManaged(false); }
        if (authPie != null) { authPie.setVisible(false); authPie.setManaged(false); }
        if (donationChart != null) { donationChart.setVisible(false); donationChart.setManaged(false); }
        if (nodeToShow != null) { nodeToShow.setVisible(true); nodeToShow.setManaged(true); }
    }

    private void loadDonationDataFromDatabase() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("2025 Donations");

        // SQL: Group donations by month
        String sql = """
            SELECT MONTH(created_at) AS month, SUM(quantity) AS total
            FROM donations
            GROUP BY MONTH(created_at)
            ORDER BY month
            """;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            // Initialize all months to 0
            int[] monthlyTotals = new int[12];
            while (rs.next()) {
                int month = rs.getInt("month"); // 1 = Jan
                int total = rs.getInt("total");
                monthlyTotals[month - 1] = total;
            }

            String[] monthNames = {"Jan","Feb","Mar","Apr","May","Jun","Jul","Aug","Sep","Oct","Nov","Dec"};
            for (int i = 0; i < 12; i++) {
                series.getData().add(new XYChart.Data<>(monthNames[i], monthlyTotals[i]));
            }

            donationChart.getData().add(series);

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadActiveUsers() {
        String sql = """
            SELECT role, COUNT(*) AS cnt
            FROM users
            GROUP BY role
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int donors = 0, volunteers = 0, admins = 0;
            while (rs.next()) {
                String role = rs.getString("role");
                int cnt = rs.getInt("cnt");
                if ("Donor".equalsIgnoreCase(role)) donors = cnt;
                else if ("Volunteer".equalsIgnoreCase(role)) volunteers = cnt;
                else if ("Admin".equalsIgnoreCase(role)) admins = cnt;
            }
            if (activeUsersPie != null) {
                activeUsersPie.getData().clear();
                activeUsersPie.getData().add(new PieChart.Data("Donors", donors));
                activeUsersPie.getData().add(new PieChart.Data("Volunteers", volunteers));
                activeUsersPie.getData().add(new PieChart.Data("Admins", admins));
                configurePie(activeUsersPie);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadGrowthMetrics() {
        String sql = """
            SELECT 
              COUNT(DISTINCT d.donation_id) AS total,
              COUNT(DISTINCT CASE WHEN d.status='Collected' THEN d.donation_id END) AS completed
            FROM donations d
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                int total = rs.getInt("total");
                int completed = rs.getInt("completed");
                double rate = total > 0 ? (completed * 100.0 / total) : 0.0;
                if (completionPie != null) {
                    completionPie.getData().clear();
                    completionPie.getData().add(new PieChart.Data("Completed", completed));
                    completionPie.getData().add(new PieChart.Data("Pending", Math.max(0, total - completed)));
                    configurePie(completionPie);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadPeakDonationHours() {
        if (hourlyPie == null) return;
        String sql = """
            SELECT HOUR(created_at) AS h, COUNT(*) AS cnt
            FROM donations
            GROUP BY HOUR(created_at)
            ORDER BY h
            """;
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int[] hours = new int[24];
            while (rs.next()) {
                int h = rs.getInt("h");
                int cnt = rs.getInt("cnt");
                if (h >= 0 && h < 24) hours[h] = cnt;
            }
            hourlyPie.getData().clear();
            // Aggregate into 4 buckets for readability
            int m0 = hours[0] + hours[1] + hours[2] + hours[3] + hours[4] + hours[5];
            int m6 = hours[6] + hours[7] + hours[8] + hours[9] + hours[10] + hours[11];
            int m12 = hours[12] + hours[13] + hours[14] + hours[15] + hours[16] + hours[17];
            int m18 = hours[18] + hours[19] + hours[20] + hours[21] + hours[22] + hours[23];
            hourlyPie.getData().add(new PieChart.Data("00-05", m0));
            hourlyPie.getData().add(new PieChart.Data("06-11", m6));
            hourlyPie.getData().add(new PieChart.Data("12-17", m12));
            hourlyPie.getData().add(new PieChart.Data("18-23", m18));
            configurePie(hourlyPie);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void loadAuthStats() {
        if (authPie == null) return;
        
        // Get real login/signup data from database
        String loginSql = """
            SELECT role, COUNT(*) as login_count
            FROM users
            WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)
            GROUP BY role
            """;
            
        String signupSql = """
            SELECT role, COUNT(*) as signup_count
            FROM users
            WHERE created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)
            GROUP BY role
            """;
            
        try (Connection conn = DBConnection.getConnection()) {
            // Get login data (using user creation as proxy for login activity)
            int donorLogins = 0, volunteerLogins = 0, adminLogins = 0;
            try (PreparedStatement ps = conn.prepareStatement(loginSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String role = rs.getString("role");
                    int count = rs.getInt("login_count");
                    if ("Donor".equalsIgnoreCase(role)) donorLogins = count;
                    else if ("Volunteer".equalsIgnoreCase(role)) volunteerLogins = count;
                    else if ("Admin".equalsIgnoreCase(role)) adminLogins = count;
                }
            }
            
            // Get signup data
            int donorSignups = 0, volunteerSignups = 0, adminSignups = 0;
            try (PreparedStatement ps = conn.prepareStatement(signupSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String role = rs.getString("role");
                    int count = rs.getInt("signup_count");
                    if ("Donor".equalsIgnoreCase(role)) donorSignups = count;
                    else if ("Volunteer".equalsIgnoreCase(role)) volunteerSignups = count;
                    else if ("Admin".equalsIgnoreCase(role)) adminSignups = count;
                }
            }
            
            // Display real data in pie chart
            authPie.getData().clear();
            authPie.getData().add(new PieChart.Data("Donor Activity: " + donorLogins, donorLogins + donorSignups));
            authPie.getData().add(new PieChart.Data("Volunteer Activity: " + volunteerLogins, volunteerLogins + volunteerSignups));
            authPie.getData().add(new PieChart.Data("Admin Activity: " + adminLogins, adminLogins + adminSignups));
            configurePie(authPie);
            
        } catch (SQLException e) {
            e.printStackTrace();
            // Fallback to placeholder if DB fails
            authPie.getData().clear();
            authPie.getData().add(new PieChart.Data("Database Error", 1));
            configurePie(authPie);
        }
    }

    private void configurePie(PieChart pie) {
        try {
            pie.setLabelsVisible(true);
            pie.setLegendVisible(true);
            pie.setClockwise(true);
            pie.setStartAngle(90);
            pie.setStyle("-fx-pie-label-visible: true; -fx-font-size: 12px;");
        } catch (Exception ignored) {}
    }

    private void animateIn(javafx.scene.Node node) {
        if (node == null) return;
        node.setOpacity(0);
        node.setTranslateY(16);
        FadeTransition fade = new FadeTransition(Duration.millis(220), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        TranslateTransition slide = new TranslateTransition(Duration.millis(220), node);
        slide.setFromY(16);
        slide.setToY(0);
        fade.play();
        slide.play();
    }

    private void goBackToAdminDashboard() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/admin_dashboard.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) btnBack.getScene().getWindow();
            stage.setScene(new Scene(root));
            stage.show();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }
}
