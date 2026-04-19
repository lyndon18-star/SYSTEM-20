package com.gathergate;

import com.gathergate.db.DatabaseConnection;
import java.sql.*;

public class ListUsers {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT email, username FROM users")) {
            System.out.println("Email | Username");
            System.out.println("-----------------");
            while (rs.next()) {
                System.out.println(rs.getString("email") + " | " + rs.getString("username"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
