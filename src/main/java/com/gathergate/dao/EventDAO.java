package com.gathergate.dao;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.Event;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object for Event entity
 */
public class EventDAO {
    private static final Logger logger = LoggerFactory.getLogger(EventDAO.class);

    /**
     * Create a new event
     */
    public static int createEvent(Event event) {
        String sql = "INSERT INTO events (organizer_id, title, description, location, is_virtual, virtual_link, " +
                     "start_date, end_date, event_cover_url, max_capacity, status, is_private, join_code) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, event.getOrganizerId());
            stmt.setString(2, event.getTitle());
            stmt.setString(3, event.getDescription());
            stmt.setString(4, event.getLocation());
            stmt.setBoolean(5, event.isVirtual());
            stmt.setString(6, event.getVirtualLink());
            stmt.setTimestamp(7, Timestamp.valueOf(event.getStartDate()));
            stmt.setTimestamp(8, Timestamp.valueOf(event.getEndDate()));
            stmt.setString(9, event.getEventCoverUrl());
            stmt.setInt(10, event.getMaxCapacity());
            stmt.setString(11, event.getStatus().toString());
            stmt.setBoolean(12, event.isPrivate());
            stmt.setString(13, event.getJoinCode());
            
            int rowsInserted = stmt.executeUpdate();
            if (rowsInserted > 0) {
                ResultSet rs = stmt.getGeneratedKeys();
                if (rs.next()) {
                    int eventId = rs.getInt(1);
                    logger.info("Event created successfully with ID: {}", eventId);
                    return eventId;
                }
            }
        } catch (SQLException e) {
            logger.error("Error creating event", e);
        }
        return -1;
    }

    /**
     * Get event by ID
     */
    public static Event getEventById(int eventId) {
        String sql = "SELECT * FROM events WHERE event_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToEvent(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting event by ID", e);
        }
        return null;
    }

    /**
     * Get all events
     */
    public static List<Event> getAllEvents() {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events ORDER BY start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting all events", e);
        }
        return events;
    }

    /**
     * Get events by organizer
     */
    public static List<Event> getEventsByOrganizer(int organizerId) {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events WHERE organizer_id = ? ORDER BY start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, organizerId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting events by organizer", e);
        }
        return events;
    }

    /**
     * Get events by status
     */
    public static List<Event> getEventsByStatus(Event.EventStatus status) {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events WHERE status = ? ORDER BY start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, status.toString());
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting events by status", e);
        }
        return events;
    }

    /**
     * Get relevant events for a user (both created and registered)
     */
    public static List<Event> getRelevantEventsForUser(int userId) {
        List<Event> events = new ArrayList<>();
        // Unified query: Events owned by user OR events user is registered for
        String sql = "SELECT * FROM events WHERE organizer_id = ? " +
                     "UNION " +
                     "SELECT e.* FROM events e " +
                     "JOIN registrations r ON e.event_id = r.event_id " +
                     "WHERE r.user_id = ? " +
                     "ORDER BY start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            stmt.setInt(2, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting relevant events for user", e);
        }
        return events;
    }

    /**
     * Get events a user is registered for
     */
    public static List<Event> getEventsRegisteredByUser(int userId) {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT e.* FROM events e " +
                     "JOIN registrations r ON e.event_id = r.event_id " +
                     "WHERE r.user_id = ? " +
                     "ORDER BY e.start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting registered events for user", e);
        }
        return events;
    }

    /**
     * Update event
     */
    public static boolean updateEvent(Event event) {
        String sql = "UPDATE events SET title = ?, description = ?, location = ?, is_virtual = ?, " +
                     "virtual_link = ?, start_date = ?, end_date = ?, event_cover_url = ?, " +
                     "max_capacity = ?, status = ?, is_private = ?, join_code = ? WHERE event_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, event.getTitle());
            stmt.setString(2, event.getDescription());
            stmt.setString(3, event.getLocation());
            stmt.setBoolean(4, event.isVirtual());
            stmt.setString(5, event.getVirtualLink());
            stmt.setTimestamp(6, Timestamp.valueOf(event.getStartDate()));
            stmt.setTimestamp(7, Timestamp.valueOf(event.getEndDate()));
            stmt.setString(8, event.getEventCoverUrl());
            stmt.setInt(9, event.getMaxCapacity());
            stmt.setString(10, event.getStatus().toString());
            stmt.setBoolean(11, event.isPrivate());
            stmt.setString(12, event.getJoinCode());
            stmt.setInt(13, event.getEventId());
            
            int rowsUpdated = stmt.executeUpdate();
            if (rowsUpdated > 0) {
                logger.info("Event updated successfully: {}", event.getEventId());
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error updating event", e);
        }
        return false;
    }

    /**
     * Update event registration count
     */
    public static boolean updateRegistrationCount(int eventId, int count) {
        String sql = "UPDATE events SET current_registrations = ? WHERE event_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, count);
            stmt.setInt(2, eventId);
            
            int rowsUpdated = stmt.executeUpdate();
            return rowsUpdated > 0;
        } catch (SQLException e) {
            logger.error("Error updating registration count", e);
        }
        return false;
    }

    /**
     * Delete event
     */
    public static boolean deleteEvent(int eventId) {
        String sql = "DELETE FROM events WHERE event_id = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, eventId);
            int rowsDeleted = stmt.executeUpdate();
            if (rowsDeleted > 0) {
                logger.info("Event deleted: {}", eventId);
                return true;
            }
        } catch (SQLException e) {
            logger.error("Error deleting event", e);
        }
        return false;
    }

    /**
     * Get published events
     */
    public static List<Event> getPublishedEvents() {
        List<Event> events = new ArrayList<>();
        String sql = "SELECT * FROM events WHERE status IN ('PUBLISHED', 'ONGOING') AND is_private = false ORDER BY start_date DESC";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                events.add(mapResultSetToEvent(rs));
            }
        } catch (SQLException e) {
            logger.error("Error getting published events", e);
        }
        return events;
    }

    /**
     * Get event by join code
     */
    public static Event getEventByJoinCode(String joinCode) {
        String sql = "SELECT * FROM events WHERE join_code = ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, joinCode);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                return mapResultSetToEvent(rs);
            }
        } catch (SQLException e) {
            logger.error("Error getting event by join code", e);
        }
        return null;
    }

    /**
     * Map ResultSet to Event object
     */
    private static Event mapResultSetToEvent(ResultSet rs) throws SQLException {
        Event event = new Event();
        event.setEventId(rs.getInt("event_id"));
        event.setOrganizerId(rs.getInt("organizer_id"));
        event.setTitle(rs.getString("title"));
        event.setDescription(rs.getString("description"));
        event.setLocation(rs.getString("location"));
        event.setVirtual(rs.getBoolean("is_virtual"));
        event.setVirtualLink(rs.getString("virtual_link"));
        
        Timestamp startDate = rs.getTimestamp("start_date");
        if (startDate != null) {
            event.setStartDate(startDate.toLocalDateTime());
        }
        
        Timestamp endDate = rs.getTimestamp("end_date");
        if (endDate != null) {
            event.setEndDate(endDate.toLocalDateTime());
        }
        
        event.setEventCoverUrl(rs.getString("event_cover_url"));
        event.setMaxCapacity(rs.getInt("max_capacity"));
        event.setCurrentRegistrations(rs.getInt("current_registrations"));
        event.setStatus(Event.EventStatus.valueOf(rs.getString("status")));
        event.setPrivate(rs.getBoolean("is_private"));
        event.setJoinCode(rs.getString("join_code"));
        
        Timestamp createdAt = rs.getTimestamp("created_at");
        if (createdAt != null) {
            event.setCreatedAt(createdAt.toLocalDateTime());
        }
        
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        if (updatedAt != null) {
            event.setUpdatedAt(updatedAt.toLocalDateTime());
        }
        
        return event;
    }
}
