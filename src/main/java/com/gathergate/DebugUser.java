package com.gathergate;

import com.gathergate.db.DatabaseConnection;
import java.sql.*;

public class DebugUser {
    public static void main(String[] args) {
        String email = "phi26@gmail.com";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT * FROM users WHERE email = ?")) {
            stmt.setString(1, email);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                System.out.println("User found: " + rs.getString("username"));
                System.out.println("Role: " + rs.getString("role"));
                System.out.println("Password Hash: " + rs.getString("password_hash"));
            } else {
                System.out.println("User NOT found.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
