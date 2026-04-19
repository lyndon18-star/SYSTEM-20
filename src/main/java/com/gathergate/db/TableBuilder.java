package com.gathergate.db;

import java.sql.Connection;
import java.sql.Statement;

public class TableBuilder {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            String sql = "CREATE TABLE IF NOT EXISTS messages (" +
                    "  message_id INT PRIMARY KEY AUTO_INCREMENT," +
                    "  sender_id INT NOT NULL," +
                    "  receiver_id INT NOT NULL," +
                    "  content TEXT," +
                    "  file_attachment_path VARCHAR(500)," +
                    "  file_name VARCHAR(255)," +
                    "  sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "  FOREIGN KEY (sender_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                    "  FOREIGN KEY (receiver_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                    "  INDEX idx_messages_conversation (sender_id, receiver_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;";

            stmt.execute(sql);
            System.out.println("Messages table successfully created.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
