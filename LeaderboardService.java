package com.portion.services;

// import com.portion.DBConnection; // Using local DBConnection instead

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LeaderboardService {
    
    private static LeaderboardService instance;
    
    private LeaderboardService() {}
    
    public static LeaderboardService getInstance() {
        if (instance == null) {
            instance = new LeaderboardService();
        }
        return instance;
    }
    
    // ==============================
    // Volunteer Leaderboard Methods
    // ==============================
    
    public List<Map<String, Object>> getVolunteerLeaderboard(String period) {
        List<Map<String, Object>> leaderboard = new ArrayList<>();
        
        String sql = """
            SELECT 
                u.email,
                u.name,
                COUNT(d.donation_id) as delivery_count,
                SUM(CASE 
                    WHEN d.category = 'food' THEN 
                        CASE 
                            WHEN d.servings = 'Less than 5 Servings' THEN 25
                            WHEN d.servings = '5 - 10 Servings' THEN 50
                            WHEN d.servings = '11 - 25 Servings' THEN 100
                            WHEN d.servings = 'More than 25 Servings' THEN 200
                            ELSE 50
                        END
                    WHEN d.category = 'cloth' THEN 20
                    ELSE 10
                END) as total_value
            FROM users u
            LEFT JOIN donations d ON u.email = d.assigned_volunteer_email 
                AND d.status = 'Collected'
                AND d.created_at >= ?
            WHERE u.role = 'Volunteer'
            GROUP BY u.email, u.name
            HAVING delivery_count > 0
            ORDER BY delivery_count DESC, total_value DESC
            LIMIT 10
        """;
        
        LocalDate startDate = getStartDateForPeriod(period);
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setDate(1, Date.valueOf(startDate));
            
            ResultSet rs = pst.executeQuery();
            int rank = 1;
            
            while (rs.next()) {
                Map<String, Object> volunteer = new HashMap<>();
                volunteer.put("rank", rank++);
                volunteer.put("email", rs.getString("email"));
                volunteer.put("name", rs.getString("name"));
                volunteer.put("delivery_count", rs.getInt("delivery_count"));
                volunteer.put("total_value", rs.getDouble("total_value"));
                volunteer.put("period", period);
                
                leaderboard.add(volunteer);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching volunteer leaderboard: " + e.getMessage());
            e.printStackTrace();
        }
        
        return leaderboard;
    }
    
    // ==============================
    // Donor Leaderboard Methods
    // ==============================
    
    public List<Map<String, Object>> getDonorLeaderboard(String period) {
        List<Map<String, Object>> leaderboard = new ArrayList<>();
        
        String sql = """
            SELECT 
                u.email,
                u.name as donor_name,
                COUNT(d.donation_id) as donation_count,
                SUM(CASE 
                    WHEN d.category = 'food' THEN 
                        CASE 
                            WHEN d.servings = 'Less than 5 Servings' THEN 25
                            WHEN d.servings = '5 - 10 Servings' THEN 50
                            WHEN d.servings = '11 - 25 Servings' THEN 100
                            WHEN d.servings = 'More than 25 Servings' THEN 200
                            ELSE 50
                        END
                    WHEN d.category = 'cloth' THEN 20
                    ELSE 10
                END) as total_value,
                AVG(CASE 
                    WHEN d.category = 'food' THEN 
                        CASE 
                            WHEN d.servings = 'Less than 5 Servings' THEN 25
                            WHEN d.servings = '5 - 10 Servings' THEN 50
                            WHEN d.servings = '11 - 25 Servings' THEN 100
                            WHEN d.servings = 'More than 25 Servings' THEN 200
                            ELSE 50
                        END
                    WHEN d.category = 'cloth' THEN 20
                    ELSE 10
                END) as avg_donation_value
            FROM donations d
            JOIN users u ON d.user_id = u.user_id
            WHERE u.role = 'Donor' AND d.created_at >= ?
            GROUP BY u.email, u.name
            HAVING donation_count > 0
            ORDER BY donation_count DESC, total_value DESC
            LIMIT 10
        """;
        
        LocalDate startDate = getStartDateForPeriod(period);
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setDate(1, Date.valueOf(startDate));
            
            ResultSet rs = pst.executeQuery();
            int rank = 1;
            
            while (rs.next()) {
                Map<String, Object> donor = new HashMap<>();
                donor.put("rank", rank++);
                donor.put("email", rs.getString("email"));
                donor.put("name", rs.getString("donor_name"));
                donor.put("donation_count", rs.getInt("donation_count"));
                donor.put("total_value", rs.getDouble("total_value"));
                donor.put("avg_donation_value", rs.getDouble("avg_donation_value"));
                donor.put("period", period);
                
                leaderboard.add(donor);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching donor leaderboard: " + e.getMessage());
            e.printStackTrace();
        }
        
        return leaderboard;
    }
    
    // ==============================
    // Statistics Methods
    // ==============================
    
    public Map<String, Object> getOverallStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        String sql = """
            SELECT 
                COUNT(DISTINCT d.donation_id) as total_donations,
                COUNT(DISTINCT CASE WHEN d.status = 'Collected' THEN d.donation_id END) as completed_donations,
                COUNT(DISTINCT CASE WHEN u.role = 'Donor' THEN u.user_id END) as active_donors,
                COUNT(DISTINCT CASE WHEN u.role = 'Volunteer' THEN u.user_id END) as active_volunteers,
                SUM(CASE 
                    WHEN d.category = 'food' THEN 
                        CASE 
                            WHEN d.servings = 'Less than 5 Servings' THEN 25
                            WHEN d.servings = '5 - 10 Servings' THEN 50
                            WHEN d.servings = '11 - 25 Servings' THEN 100
                            WHEN d.servings = 'More than 25 Servings' THEN 200
                            ELSE 50
                        END
                    WHEN d.category = 'cloth' THEN 20
                    ELSE 10
                END) as total_value_generated
            FROM donations d
            LEFT JOIN users u ON d.user_id = u.user_id
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                stats.put("total_donations", rs.getInt("total_donations"));
                stats.put("completed_donations", rs.getInt("completed_donations"));
                stats.put("active_donors", rs.getInt("active_donors"));
                stats.put("active_volunteers", rs.getInt("active_volunteers"));
                stats.put("total_value_generated", rs.getDouble("total_value_generated"));
                
                // Calculate completion rate
                int total = rs.getInt("total_donations");
                int completed = rs.getInt("completed_donations");
                double completionRate = total > 0 ? (double) completed / total * 100 : 0;
                stats.put("completion_rate", completionRate);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching overall statistics: " + e.getMessage());
            e.printStackTrace();
        }
        
        return stats;
    }
    
    public Map<String, Object> getPeriodStatistics(String period) {
        Map<String, Object> stats = new HashMap<>();
        LocalDate startDate = getStartDateForPeriod(period);
        
        String sql = """
            SELECT 
                COUNT(DISTINCT d.donation_id) as period_donations,
                COUNT(DISTINCT CASE WHEN d.status = 'Collected' THEN d.donation_id END) as period_completed,
                COUNT(DISTINCT CASE WHEN u.role = 'Donor' THEN u.user_id END) as period_donors,
                COUNT(DISTINCT CASE WHEN u.role = 'Volunteer' THEN u.user_id END) as period_volunteers,
                SUM(CASE 
                    WHEN d.category = 'food' THEN 
                        CASE 
                            WHEN d.servings = 'Less than 5 Servings' THEN 25
                            WHEN d.servings = '5 - 10 Servings' THEN 50
                            WHEN d.servings = '11 - 25 Servings' THEN 100
                            WHEN d.servings = 'More than 25 Servings' THEN 200
                            ELSE 50
                        END
                    WHEN d.category = 'cloth' THEN 20
                    ELSE 10
                END) as period_value
            FROM donations d
            LEFT JOIN users u ON d.user_id = u.user_id
            WHERE d.created_at >= ?
        """;
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            
            pst.setDate(1, Date.valueOf(startDate));
            
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                stats.put("period", period);
                stats.put("donations", rs.getInt("period_donations"));
                stats.put("completed", rs.getInt("period_completed"));
                stats.put("donors", rs.getInt("period_donors"));
                stats.put("volunteers", rs.getInt("period_volunteers"));
                stats.put("value", rs.getDouble("period_value"));
                
                // Calculate completion rate for period
                int total = rs.getInt("period_donations");
                int completed = rs.getInt("period_completed");
                double completionRate = total > 0 ? (double) completed / total * 100 : 0;
                stats.put("completion_rate", completionRate);
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error fetching period statistics: " + e.getMessage());
            e.printStackTrace();
        }
        
        return stats;
    }
    
    // ==============================
    // Helper Methods
    // ==============================
    
    private LocalDate getStartDateForPeriod(String period) {
        LocalDate now = LocalDate.now();
        
        return switch (period) {
            case "This Week" -> now.minusWeeks(1);
            case "This Month" -> now.minusMonths(1);
            case "This Year" -> now.minusYears(1);
            default -> now.minusMonths(1); // Default to monthly
        };
    }
    
    public String getRankIcon(int rank) {
        return switch (rank) {
            case 1 -> "🥇";
            case 2 -> "🥈";
            case 3 -> "🥉";
            default -> "🏅";
        };
    }
    
    public String getRankColor(int rank) {
        return switch (rank) {
            case 1 -> "#FFD700"; // Gold
            case 2 -> "#C0C0C0"; // Silver
            case 3 -> "#CD7F32"; // Bronze
            default -> "#95A5A6"; // Gray
        };
    }
    
    // ==============================
    // Update Statistics (called when donations are completed)
    // ==============================
    
    public void updateLeaderboardStats(String volunteerEmail, String donorEmail, double donationValue) {
        // This method can be called when donations are completed to update real-time stats
        // For now, we'll calculate stats on-demand, but this could be optimized with caching
        
        System.out.println("📊 Leaderboard stats updated for volunteer: " + volunteerEmail + 
                         ", donor: " + donorEmail + ", value: " + donationValue);
    }
    
}
