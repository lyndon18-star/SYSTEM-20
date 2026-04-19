package com.gathergate.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.User;

/**
 * Data Access Object for User entity
 */
public class UserDAO {
    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);

    /**
     * Create a new user
     */
    public static boolean createUser(User user, String password) {
        String sql = "INSERT INTO users (email, username, password_hash, first_name, last_name, role, phone, company, is_active) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, user.getEmail());
            stmt.setString(2, user.getUsername());
            stmt.setString(3, BCrypt.hashpw(password, BCrypt.gensalt(12)));
            stmt.setString(4, user.getFirstName());
            stmt.setString(5, user.getLastName());
            stmt.setString(6, user.getRole().toString());
            stmt.setString(7, user.getPhone());
            stmt.setString(8, user.getCompany());
            stmt.setBoolean(9, user.isActive());
            
            int rowsInserted = stmt.executeUpdate();
            if (rowsInserted > 0) {
                logger.info("User created successfully: {}", user.getEmail());
                return true;
            }
        } catch (SQLException e) {
            logger.error("Critical error in createUser for email {}: {} (SQLState: {})", 
                         user.getEmail(), e.getMessage(), e.getSQLState(), e);
        }
        return false;
    }

    /**
     * Get user by email and password
     */
    public static User getUserByEmailAndPassword(String email, String password) {
        String sql = "SELECT * FROM users WHERE email = ? AND is_active = TRUE";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                String passwordHash = rs.getString("password_hash");
                if (BCrypt.checkpw(password, passwordHash)) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            logger.error("Error authenticating user", e);
        }
        return null;
    }

    /**
     * Get user by ID
     */
    public static User getUserById(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting user by ID", e);
        }
        return null;
    }

    /**
     * Get user by email
     */
    public static User getUserByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToUser(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting user by email", e);
        }
        return null;
    }

    /**
     * Update user
     */
    public static boolean updateUser(User user) {
        String sql = "UPDATE users SET email = ?, first_name = ?, last_name = ?, phone = ?, company = ?, " +
                     "age = ?, gender = ?, bio = ?, profile_picture_path = ? WHERE user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, user.getEmail());
            stmt.setString(2, user.getFirstName());
            stmt.setString(3, user.getLastName());
            stmt.setString(4, user.getPhone());
            stmt.setString(5, user.getCompany());
            stmt.setInt(6, user.getAge());
            stmt.setString(7, user.getGender());
            stmt.setString(8, user.getBio());
            stmt.setString(9, user.getProfilePicturePath());
            stmt.setInt(10, user.getUserId());
            
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.info("User updated successfully: {}", user.getUserId());
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error updating user", e);
        }
        return false;
    }

    /**
     * Get all users
     */
    public static List<User> getAllUsers() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE is_active = TRUE";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                users.add(mapResultSetToUser(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting all users", e);
        }
        return users;
    }

    /**
     * Get all other active users (for messenger contacts)
     */
    public static List<User> getAllOtherUsers(int currentUserId) {
        List<User> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE is_active = TRUE AND user_id != ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, currentUserId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Error getting all other users", e);
        }
        return users;
    }

    /**
     * Get users the current user has exchanged messages with
     */
    public static List<User> getChattedUsers(int currentUserId) {
        List<User> users = new ArrayList<>();
        // Get latest messages per user to order by recent
        String sql = "SELECT u.* FROM users u " +
                     "JOIN messages m ON (u.user_id = m.sender_id OR u.user_id = m.receiver_id) " +
                     "WHERE (m.sender_id = ? OR m.receiver_id = ?) AND u.user_id != ? AND u.is_active = TRUE " +
                     "GROUP BY u.user_id " +
                     "ORDER BY MAX(m.sent_at) DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, currentUserId);
            stmt.setInt(2, currentUserId);
            stmt.setInt(3, currentUserId);
            
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            logger.error("Error getting chatted users", e);
        }
        return users;
    }

    public static boolean verifyPassword(int userId, String currentPassword) {
        String sql = "SELECT password_hash FROM users WHERE user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("password_hash");
                    return BCrypt.checkpw(currentPassword, hash);
                }
            }
        } catch (SQLException e) {
            logger.error("Error verifying password", e);
        }
        return false;
    }

    public static boolean updatePassword(int userId, String newPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt(12)));
            stmt.setInt(2, userId);
            
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.info("Password updated successfully for user ID: {}", userId);
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error updating password", e);
        }
        return false;
    }

    /**
     * Update password by email (for Forgot Password flow)
     */
    public static boolean updatePasswordByEmail(String email, String newPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE email = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, BCrypt.hashpw(newPassword, BCrypt.gensalt(12)));
            stmt.setString(2, email);
            
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.info("Password updated successfully for email: {}", email);
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error updating password by email", e);
        }
        return false;
    }

    /**
     * Delete user (soft delete)
     */
    public static boolean deleteUser(int userId) {
        String sql = "UPDATE users SET is_active = FALSE WHERE user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.info("User deleted (soft): {}", userId);
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error deleting user", e);
        }
        return false;
    }

    /**
     * Check if email exists
     */
    public static boolean emailExists(String email) {
        String sql = "SELECT user_id FROM users WHERE LOWER(email) = LOWER(?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, email.trim());
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            logger.error("Error checking if email exists: " + e.getMessage(), e);
        }
        return false;
    }

    /**
     * Check if username exists
     */
    public static boolean usernameExists(String username) {
        String sql = "SELECT user_id FROM users WHERE LOWER(username) = LOWER(?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, username.trim());
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            logger.error("Error checking if username exists: " + e.getMessage(), e);
        }
        return false;
    }

    /**
     * Map ResultSet to User object
     */
    private static User mapResultSetToUser(ResultSet rs) throws SQLException {
        User user = new User();
        user.setUserId(rs.getInt("user_id"));
        user.setEmail(rs.getString("email"));
        user.setUsername(rs.getString("username"));
        user.setFirstName(rs.getString("first_name"));
        user.setLastName(rs.getString("last_name"));
        user.setRole(User.UserRole.valueOf(rs.getString("role")));
        user.setPhone(rs.getString("phone"));
        user.setCompany(rs.getString("company"));
        user.setAge(rs.getInt("age"));
        user.setGender(rs.getString("gender"));
        user.setBio(rs.getString("bio"));
        user.setProfilePicturePath(rs.getString("profile_picture_path"));
        user.setActive(rs.getBoolean("is_active"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            user.setUpdatedAt(updatedAt.toLocalDateTime());
        }
        
        return user;
    }
}
