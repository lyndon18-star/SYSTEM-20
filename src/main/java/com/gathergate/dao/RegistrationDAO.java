package com.gathergate.dao;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.Registration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Registration entity
 */
public class RegistrationDAO {
    private static final Logger logger = LoggerFactory.getLogger(RegistrationDAO.class);

    /**
     * Create a new registration
     */
    public static int createRegistration(Registration registration) {
        String sql = "INSERT INTO registrations (event_id, user_id, ticket_type, ticket_price, status, paid) " +
                     "VALUES (?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, registration.getEventId());
            stmt.setInt(2, registration.getUserId());
            stmt.setString(3, registration.getTicketType());
            stmt.setBigDecimal(4, registration.getTicketPrice());
            stmt.setString(5, registration.getStatus().toString());
            stmt.setBoolean(6, registration.isPaid());
            
            int rowsInserted = stmt.executeUpdate();
            if (rowsInserted > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    int registrationId = rs.getInt(1);
                    logger.info("Registration created: {}", registrationId);
                    return registrationId;
                }
            }
        } catch (SQLException e) {
            logger.error("Error creating registration", e);
        }
        return -1;
    }

    /**
     * Get registration by ID
     */
    public static Registration getRegistrationById(int registrationId) {
        String sql = "SELECT * FROM registrations WHERE registration_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, registrationId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToRegistration(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting registration by ID", e);
        }
        return null;
    }

    /**
     * Get registrations for an event
     */
    public static List<Registration> getRegistrationsByEvent(int eventId) {
        List<Registration> registrations = new ArrayList<>();
        String sql = "SELECT * FROM registrations WHERE event_id = ? ORDER BY registration_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                registrations.add(mapResultSetToRegistration(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting registrations by event", e);
        }
        return registrations;
    }

    /**
     * Get registrations for a user
     */
    public static List<Registration> getRegistrationsByUser(int userId) {
        List<Registration> registrations = new ArrayList<>();
        String sql = "SELECT * FROM registrations WHERE user_id = ? ORDER BY registration_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                registrations.add(mapResultSetToRegistration(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting registrations by user", e);
        }
        return registrations;
    }

    /**
     * Check if user is registered for event
     */
    public static boolean isUserRegistered(int eventId, int userId) {
        String sql = "SELECT registration_id FROM registrations WHERE event_id = ? AND user_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            logger.error("Error checking if user is registered", e);
        }
        return false;
    }

    /**
     * Update registration status
     */
    public static boolean updateRegistrationStatus(int registrationId, Registration.RegistrationStatus status) {
        String sql = "UPDATE registrations SET status = ? WHERE registration_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.toString());
            stmt.setInt(2, registrationId);
            
            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            logger.error("Error updating registration status", e);
        }
        return false;
    }

    /**
     * Mark registration as paid
     */
    public static boolean markAsPaid(int registrationId) {
        String sql = "UPDATE registrations SET paid = TRUE, payment_date = NOW() WHERE registration_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, registrationId);
            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            logger.error("Error marking registration as paid", e);
        }
        return false;
    }

    /**
     * Get confirmed registrations count for event
     */
    public static int getConfirmedRegistrationsCount(int eventId) {
        String sql = "SELECT COUNT(*) as count FROM registrations WHERE event_id = ? AND status = 'CONFIRMED'";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("count");
            }
        } catch (SQLException e) {
            logger.error("Error getting confirmed registrations count", e);
        }
        return 0;
    }

    /**
     * Get actual attendance (check-in) count for event
     */
    public static int getAttendanceCount(int eventId) {
        String sql = "SELECT COUNT(*) as count FROM check_ins ci " +
                     "JOIN registrations r ON ci.registration_id = r.registration_id " +
                     "WHERE r.event_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return rs.getInt("count");
            }
        } catch (SQLException e) {
            logger.error("Error getting attendance count", e);
        }
        return 0;
    }

    /**
     * Cancel registration
     */
    public static boolean cancelRegistration(int registrationId) {
        return updateRegistrationStatus(registrationId, Registration.RegistrationStatus.CANCELLED);
    }

    /**
     * Map ResultSet to Registration object
     */
    private static Registration mapResultSetToRegistration(ResultSet rs) throws SQLException {
        Registration registration = new Registration();
        registration.setRegistrationId(rs.getInt("registration_id"));
        registration.setEventId(rs.getInt("event_id"));
        registration.setUserId(rs.getInt("user_id"));
        registration.setTicketType(rs.getString("ticket_type"));
        registration.setTicketPrice(rs.getBigDecimal("ticket_price"));
        registration.setStatus(Registration.RegistrationStatus.valueOf(rs.getString("status")));
        registration.setPaid(rs.getBoolean("paid"));
        
        Timestamp regDate = rs.getTimestamp("registration_date");
        if (regDate != null) {
            registration.setRegistrationDate(regDate.toLocalDateTime());
        }
        
        Timestamp payDate = rs.getTimestamp("payment_date");
        if (payDate != null) {
            registration.setPaymentDate(payDate.toLocalDateTime());
        }
        
        return registration;
    }
    /**
     * Get recent registrations for events owned by an organizer
     */
    public static List<Registration> getRecentRegistrationsForOrganizer(int organizerId) {
        List<Registration> registrations = new ArrayList<>();
        String sql = "SELECT r.* FROM registrations r " +
                     "JOIN events e ON r.event_id = e.event_id " +
                     "WHERE e.organizer_id = ? " +
                     "ORDER BY r.registration_date DESC LIMIT 10";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, organizerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                registrations.add(mapResultSetToRegistration(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting recent registrations for organizer", e);
        }
        return registrations;
    }

    /**
     * Get detailed attendee information for an event (Name, Email, Registration Date, Status)
     */
    public static List<com.gathergate.model.AttendeeDetail> getAttendeesByEvent(int eventId) {
        List<com.gathergate.model.AttendeeDetail> attendees = new ArrayList<>();
        String sql = "SELECT u.first_name, u.last_name, u.email, r.registration_date, r.status, r.paid " +
                     "FROM registrations r " +
                     "JOIN users u ON r.user_id = u.user_id " +
                     "WHERE r.event_id = ? " +
                     "ORDER BY r.registration_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
                String email = rs.getString("email");
                Timestamp regDate = rs.getTimestamp("registration_date");
                LocalDateTime registrationDate = regDate != null ? regDate.toLocalDateTime() : null;
                com.gathergate.model.Registration.RegistrationStatus status = 
                    com.gathergate.model.Registration.RegistrationStatus.valueOf(rs.getString("status"));
                boolean paid = rs.getBoolean("paid");
                
                attendees.add(new com.gathergate.model.AttendeeDetail(fullName, email, registrationDate, status, paid));
            }
        } catch (SQLException e) {
            logger.error("Error getting attendees by event", e);
        }
        return attendees;
    }
}
