import java.sql.*;
public class DBTest {
    public static void main(String[] args) throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/gathergate", "root", "");
        String sql = "INSERT INTO users (email, username, password_hash, first_name, last_name, role, phone, company, is_active) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        PreparedStatement stmt = conn.prepareStatement(sql);
        stmt.setString(1, "lyar2@gmail.com");
        stmt.setString(2, "lyndon" + System.currentTimeMillis());
        stmt.setString(3, "testpass");
        stmt.setString(4, "Lyndon");
        stmt.setString(5, "P");
        stmt.setString(6, "ATTENDEE");
        stmt.setString(7, null);
        stmt.setString(8, null);
        stmt.setBoolean(9, true);
        stmt.executeUpdate();
        System.out.println("Insert successful");
    }
}
