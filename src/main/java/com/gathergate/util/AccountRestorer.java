package com.gathergate.util;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.mindrot.jbcrypt.BCrypt;

public class AccountRestorer {
    public static void main(String[] args) {
        System.out.println("--- GATHERGATE ACCOUNT RESTORATION UTILITY ---");
        
        try {
            // 1. Reset Lyndon2@gmail.com
            resetPassword("Lyndon2@gmail.com", "Pass123!");
            
            // 2. Create admin@gathergate.com if not exists
            createAdminAccount();
            
            System.out.println("---------------------------------------------");
            System.out.println("Restoration Complete!");
            System.out.println("Credentials available:");
            System.out.println("- Email: admin@gathergate.com | Pass: Admin123!");
            System.out.println("- Email: Lyndon2@gmail.com   | Pass: Pass123!");
            System.out.println("---------------------------------------------");
            
        } catch (Exception e) {
            System.err.println("CRITICAL ERROR DURING RESTORATION: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void resetPassword(String email, String newPassword) {
        if (!UserDAO.emailExists(email)) {
             System.out.println("User " + email + " not found, skipping reset.");
             return;
        }
        
        if (UserDAO.updatePasswordByEmail(email, newPassword)) {
            System.out.println("SUCCESS: Password reset for " + email);
        } else {
            System.out.println("FAILED: Could not reset password for " + email);
        }
    }

    private static void createAdminAccount() {
        String email = "admin@gathergate.com";
        if (UserDAO.emailExists(email)) {
            System.out.println("Admin account " + email + " already exists.");
            return;
        }

        User adminUser = new User(email, "Master", "Administrator", User.UserRole.ADMIN);
        adminUser.setUsername("MasterAdmin");
        
        if (UserDAO.createUser(adminUser, "Admin123!")) {
            System.out.println("SUCCESS: Admin account created: " + email);
        } else {
            System.out.println("FAILED: Could not create admin account: " + email);
        }
    }
}
