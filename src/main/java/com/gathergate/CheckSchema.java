package com.gathergate;

import com.gathergate.db.DatabaseConnection;
import java.sql.*;

public class CheckSchema {
    public static void main(String[] args) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            ResultSet rs = meta.getColumns(null, null, "users", null);
            System.out.println("Column Name | Type | Size | Nullable");
            System.out.println("------------------------------------");
            while (rs.next()) {
                System.out.println(rs.getString("COLUMN_NAME") + " | " + 
                                   rs.getString("TYPE_NAME") + " | " + 
                                   rs.getString("COLUMN_SIZE") + " | " + 
                                   rs.getString("IS_NULLABLE"));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
