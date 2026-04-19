package com.gathergate.util;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;
import java.util.List;

public class UserListDebugger {
    public static void main(String[] args) {
        try {
            System.out.println("--- GATHERGATE USER LIST ---");
            List<User> users = UserDAO.getAllUsers();
            if (users.isEmpty()) {
                System.out.println("No active users found in the database.");
            } else {
                for (User u : users) {
                    System.out.printf("ID: %d | Email: %s | Username: %s | Role: %s%n",
                        u.getUserId(), u.getEmail(), u.getUsername(), u.getRole());
                }
            }
            System.out.println("----------------------------");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
