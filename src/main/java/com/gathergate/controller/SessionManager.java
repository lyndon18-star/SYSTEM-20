package com.gathergate.controller;

import com.gathergate.model.User;

/**
 * Session manager for handling current user session
 */
public class SessionManager {
    private static User currentUser;
    private static int preselectedRecipientId = -1;
    private static final SessionManager instance = new SessionManager();

    private SessionManager() {}

    public static void setCurrentUser(User user) {
        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static int getCurrentUserId() {
        return currentUser != null ? currentUser.getUserId() : -1;
    }

    public static User.UserRole getCurrentUserRole() {
        return currentUser != null ? currentUser.getRole() : null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void logout() {
        currentUser = null;
    }

    public static String getCurrentUserName() {
        return currentUser != null ? currentUser.getFullName() : "Guest";
    }

    public static int getPreselectedRecipientId() {
        return preselectedRecipientId;
    }

    public static void setPreselectedRecipientId(int recipientId) {
        preselectedRecipientId = recipientId;
    }

    public static void clearPreselection() {
        preselectedRecipientId = -1;
    }
}
