package com.supermarket.erp.utils;

import com.supermarket.erp.models.User;
import com.supermarket.erp.models.ShiftSession;

public class SessionContext {
    private static SessionContext instance;

    private User currentUser;
    private ShiftSession currentShift;

    private SessionContext() {}

    public static synchronized SessionContext getInstance() {
        if (instance == null) {
            instance = new SessionContext();
        }
        return instance;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public ShiftSession getCurrentShift() {
        return currentShift;
    }

    public void setCurrentShift(ShiftSession currentShift) {
        this.currentShift = currentShift;
    }

    public boolean hasRole(String roleName) {
        return currentUser != null && currentUser.getRole().equalsIgnoreCase(roleName);
    }

    public void clear() {
        currentUser = null;
        currentShift = null;
    }
}
