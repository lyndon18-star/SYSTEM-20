package com.gathergate.dao;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.Message;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MessageDAO {
    private static final Logger logger = LoggerFactory.getLogger(MessageDAO.class);

    public static List<Message> getMessagesBetween(int user1Id, int user2Id) {
        List<Message> messages = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE (sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?) ORDER BY sent_at ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, user1Id);
            stmt.setInt(2, user2Id);
            stmt.setInt(3, user2Id);
            stmt.setInt(4, user1Id);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Message msg = new Message();
                    msg.setMessageId(rs.getInt("message_id"));
                    msg.setSenderId(rs.getInt("sender_id"));
                    msg.setReceiverId(rs.getInt("receiver_id"));
                    msg.setContent(rs.getString("content"));
                    msg.setFileAttachmentPath(rs.getString("file_attachment_path"));
                    msg.setFileName(rs.getString("file_name"));
                    Timestamp ts = rs.getTimestamp("sent_at");
                    if (ts != null) {
                        msg.setSentAt(ts.toLocalDateTime());
                    }
                    messages.add(msg);
                }
            }
        } catch (SQLException e) {
            logger.error("Error retrieving messages between {} and {}", user1Id, user2Id, e);
        }
        return messages;
    }

    public static boolean sendMessage(Message message) {
        String sql = "INSERT INTO messages (sender_id, receiver_id, content, file_attachment_path, file_name) VALUES (?, ?, ?, ?, ?)";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            
            stmt.setInt(1, message.getSenderId());
            stmt.setInt(2, message.getReceiverId());
            stmt.setString(3, message.getContent());
            stmt.setString(4, message.getFileAttachmentPath());
            stmt.setString(5, message.getFileName());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                return false;
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    message.setMessageId(generatedKeys.getInt(1));
                    return true;
                }
            }
        } catch (SQLException e) {
            logger.error("Error sending message", e);
        }
        return false;
    }
    public static List<Message> getRecentMessagesForUser(int userId) {
        List<Message> messages = new ArrayList<>();
        String sql = "SELECT * FROM messages WHERE receiver_id = ? ORDER BY sent_at DESC LIMIT 10";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setInt(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Message msg = new Message();
                    msg.setMessageId(rs.getInt("message_id"));
                    msg.setSenderId(rs.getInt("sender_id"));
                    msg.setReceiverId(rs.getInt("receiver_id"));
                    msg.setContent(rs.getString("content"));
                    msg.setFileAttachmentPath(rs.getString("file_attachment_path"));
                    msg.setFileName(rs.getString("file_name"));
                    Timestamp ts = rs.getTimestamp("sent_at");
                    if (ts != null) {
                        msg.setSentAt(ts.toLocalDateTime());
                    }
                    messages.add(msg);
                }
            }
        } catch (SQLException e) {
            logger.error("Error retrieving recent messages for user {}", userId, e);
        }
        return messages;
    }
}
