package com.gathergate;

import com.gathergate.dao.UserDAO;
import com.gathergate.model.User;

public class TestAuth {
    public static void main(String[] args) {
        test("admin@gathergate.com", "Admin123!");
        test("phi26@gmail.com", "password123");
    }

    private static void test(String email, String password) {
        User user = UserDAO.getUserByEmailAndPassword(email, password);
        if (user == null) {
            System.out.println(email + ": FAIL");
            return;
        }
        System.out.println(email + ": OK (" + user.getRole() + ")");
    }
}

