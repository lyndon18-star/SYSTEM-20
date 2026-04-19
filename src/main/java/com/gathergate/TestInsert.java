package com.gathergate;

import com.gathergate.db.DatabaseConnection;
import com.gathergate.model.User;
import com.gathergate.dao.UserDAO;

public class TestInsert {
    public static void main(String[] args) {
        String testEmail = "phi26@gmail.com";
        String testUser = "phi26";
        
        System.out.println("Attempting to replicate user registration: " + testEmail);
        
        User user = new User(testEmail, "Lyndon", "Kiosk", User.UserRole.ATTENDEE);
        user.setUsername(testUser);
        
        try {
            boolean success = UserDAO.createUser(user, "password123");
            if (success) {
                System.out.println("SUCCESS: Test user created.");
            } else {
                System.out.println("FAILURE: UserDAO.createUser returned false.");
                System.out.println("Check the application logs for details.");
            }
        } catch (Exception e) {
            System.out.println("CRITICAL ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
