package com.supermarket.erp.dao;

import com.supermarket.erp.models.User;
import com.supermarket.erp.models.ShiftSession;
import com.supermarket.erp.models.AuditLog;
import java.util.List;

public interface UserDAO {
    User authenticate(String username, String password);
    boolean createUser(User user, String password);
    boolean updateUser(User user);
    User getUserById(int userId);
    List<User> getAllUsers();
    
    // Shift sessions
    ShiftSession startShift(int userId, String terminalId, double openingCash);
    boolean closeShift(int shiftId, double closingCash);
    ShiftSession getActiveShift(int userId);
    List<ShiftSession> getShiftHistory();
    
    // Auditing
    List<AuditLog> getAuditLogs();
}
