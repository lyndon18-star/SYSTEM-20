import java.sql.*;

public class CreateTable {
    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/gathergate?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC", "root", "YourNewPassword");
        
        String sql = "CREATE TABLE IF NOT EXISTS messages (" +
                     "    message_id INT PRIMARY KEY AUTO_INCREMENT," +
                     "    sender_id INT NOT NULL," +
                     "    receiver_id INT NOT NULL," +
                     "    content TEXT," +
                     "    file_attachment_path VARCHAR(500)," +
                     "    file_name VARCHAR(255)," +
                     "    sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                     "    FOREIGN KEY (sender_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                     "    FOREIGN KEY (receiver_id) REFERENCES users(user_id) ON DELETE CASCADE," +
                     "    INDEX idx_conversation (sender_id, receiver_id)" +
                     ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;";
                     
        Statement stmt = conn.createStatement();
        stmt.execute(sql);
        System.out.println("messages table created successfully.");
        conn.close();
    }
}
