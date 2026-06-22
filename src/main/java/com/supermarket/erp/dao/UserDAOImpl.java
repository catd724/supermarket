package com.supermarket.erp.dao;

import com.supermarket.erp.database.ConnectionManager;
import com.supermarket.erp.models.User;
import com.supermarket.erp.models.ShiftSession;
import com.supermarket.erp.models.AuditLog;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class UserDAOImpl implements UserDAO {

    @Override
    public User authenticate(String username, String password) {
        String query = "SELECT u.UserID, u.Username, u.PasswordHash, u.FullName, u.Email, u.IsActive, r.RoleName " +
                       "FROM dbo.Users u " +
                       "INNER JOIN dbo.UserRoles ur ON u.UserID = ur.UserID " +
                       "INNER JOIN dbo.Roles r ON ur.RoleID = r.RoleID " +
                       "WHERE u.Username = ? AND u.IsActive = 1";
                       
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
             
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("PasswordHash");
                    if (BCrypt.checkpw(password, hash)) {
                        return new User(
                            rs.getInt("UserID"),
                            rs.getString("Username"),
                            rs.getString("FullName"),
                            rs.getString("Email"),
                            rs.getBoolean("IsActive"),
                            rs.getString("RoleName")
                        );
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean createUser(User user, String password) {
        String userSql = "INSERT INTO dbo.Users (Username, PasswordHash, FullName, Email, IsActive) VALUES (?, ?, ?, ?, ?)";
        String roleSql = "INSERT INTO dbo.UserRoles (UserID, RoleID) VALUES (?, (SELECT RoleID FROM dbo.Roles WHERE RoleName = ?))";
        
        Connection conn = null;
        try {
            conn = ConnectionManager.getConnection();
            conn.setAutoCommit(false); // Wrap in Transaction
            
            int userId = -1;
            try (PreparedStatement ps = conn.prepareStatement(userSql, Statement.RETURN_GENERATED_KEYS)) {
                String hash = BCrypt.hashpw(password, BCrypt.gensalt(10));
                ps.setString(1, user.getUsername());
                ps.setString(2, hash);
                ps.setString(3, user.getFullName());
                ps.setString(4, user.getEmail());
                ps.setBoolean(5, user.isActive());
                ps.executeUpdate();
                
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        userId = rs.getInt(1);
                    }
                }
            }
            
            if (userId != -1) {
                try (PreparedStatement ps = conn.prepareStatement(roleSql)) {
                    ps.setInt(1, userId);
                    ps.setString(2, user.getRole());
                    ps.executeUpdate();
                }
                conn.commit();
                return true;
            } else {
                conn.rollback();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return false;
    }

    @Override
    public boolean updateUser(User user) {
        String sql = "UPDATE dbo.Users SET FullName = ?, Email = ?, IsActive = ?, UpdatedAt = GETDATE() WHERE UserID = ?";
        String updateRole = "UPDATE dbo.UserRoles SET RoleID = (SELECT RoleID FROM dbo.Roles WHERE RoleName = ?) WHERE UserID = ?";
        
        Connection conn = null;
        try {
            conn = ConnectionManager.getConnection();
            conn.setAutoCommit(false);
            
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, user.getFullName());
                ps.setString(2, user.getEmail());
                ps.setBoolean(3, user.isActive());
                ps.setInt(4, user.getUserID());
                ps.executeUpdate();
            }
            
            try (PreparedStatement ps = conn.prepareStatement(updateRole)) {
                ps.setString(1, user.getRole());
                ps.setInt(2, user.getUserID());
                ps.executeUpdate();
            }
            
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            }
        } finally {
            if (conn != null) {
                try { conn.close(); } catch (SQLException e) { e.printStackTrace(); }
            }
        }
        return false;
    }

    @Override
    public User getUserById(int userId) {
        String query = "SELECT u.UserID, u.Username, u.FullName, u.Email, u.IsActive, r.RoleName " +
                       "FROM dbo.Users u " +
                       "INNER JOIN dbo.UserRoles ur ON u.UserID = ur.UserID " +
                       "INNER JOIN dbo.Roles r ON ur.RoleID = r.RoleID " +
                       "WHERE u.UserID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new User(
                        rs.getInt("UserID"),
                        rs.getString("Username"),
                        rs.getString("FullName"),
                        rs.getString("Email"),
                        rs.getBoolean("IsActive"),
                        rs.getString("RoleName")
                    );
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        String query = "SELECT u.UserID, u.Username, u.FullName, u.Email, u.IsActive, r.RoleName " +
                       "FROM dbo.Users u " +
                       "INNER JOIN dbo.UserRoles ur ON u.UserID = ur.UserID " +
                       "INNER JOIN dbo.Roles r ON ur.RoleID = r.RoleID";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new User(
                    rs.getInt("UserID"),
                    rs.getString("Username"),
                    rs.getString("FullName"),
                    rs.getString("Email"),
                    rs.getBoolean("IsActive"),
                    rs.getString("RoleName")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public ShiftSession startShift(int userId, String terminalId, double openingCash) {
        String sql = "INSERT INTO dbo.ShiftSessions (UserID, TerminalID, StartTime, OpeningCash, Status) VALUES (?, ?, GETDATE(), ?, 'OPEN')";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, terminalId);
            ps.setDouble(3, openingCash);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    ShiftSession session = new ShiftSession();
                    session.setShiftID(rs.getInt(1));
                    session.setUserID(userId);
                    session.setTerminalID(terminalId);
                    session.setOpeningCash(openingCash);
                    session.setStartTime(LocalDateTime.now());
                    session.setStatus("OPEN");
                    return session;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public boolean closeShift(int shiftId, double closingCash) {
        String sql = "UPDATE dbo.ShiftSessions SET EndTime = GETDATE(), ClosingCash = ?, Status = 'CLOSED' WHERE ShiftID = ?";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, closingCash);
            ps.setInt(2, shiftId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    @Override
    public ShiftSession getActiveShift(int userId) {
        String sql = "SELECT s.ShiftID, s.UserID, s.TerminalID, s.StartTime, s.OpeningCash, s.Status, u.FullName " +
                     "FROM dbo.ShiftSessions s " +
                     "INNER JOIN dbo.Users u ON s.UserID = u.UserID " +
                     "WHERE s.UserID = ? AND s.Status = 'OPEN'";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ShiftSession session = new ShiftSession();
                    session.setShiftID(rs.getInt("ShiftID"));
                    session.setUserID(rs.getInt("UserID"));
                    session.setTerminalID(rs.getString("TerminalID"));
                    session.setOpeningCash(rs.getDouble("OpeningCash"));
                    session.setStartTime(rs.getTimestamp("StartTime").toLocalDateTime());
                    session.setStatus(rs.getString("Status"));
                    session.setCashierName(rs.getString("FullName"));
                    return session;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public List<ShiftSession> getShiftHistory() {
        List<ShiftSession> list = new ArrayList<>();
        String sql = "SELECT s.ShiftID, s.UserID, s.TerminalID, s.StartTime, s.EndTime, s.OpeningCash, s.ClosingCash, s.Status, u.FullName " +
                     "FROM dbo.ShiftSessions s " +
                     "INNER JOIN dbo.Users u ON s.UserID = u.UserID " +
                     "ORDER BY s.StartTime DESC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ShiftSession session = new ShiftSession();
                session.setShiftID(rs.getInt("ShiftID"));
                session.setUserID(rs.getInt("UserID"));
                session.setTerminalID(rs.getString("TerminalID"));
                session.setOpeningCash(rs.getDouble("OpeningCash"));
                
                Timestamp endTs = rs.getTimestamp("EndTime");
                if (endTs != null) {
                    session.setEndTime(endTs.toLocalDateTime());
                }
                
                double closing = rs.getDouble("ClosingCash");
                if (!rs.wasNull()) {
                    session.setClosingCash(closing);
                }
                
                session.setStartTime(rs.getTimestamp("StartTime").toLocalDateTime());
                session.setStatus(rs.getString("Status"));
                session.setCashierName(rs.getString("FullName"));
                list.add(session);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    @Override
    public List<AuditLog> getAuditLogs() {
        List<AuditLog> list = new ArrayList<>();
        String sql = "SELECT LogID, ActionType, TargetTable, RecordID, ExecutedBy, OldValue, NewValue, Timestamp " +
                     "FROM dbo.AuditLogs ORDER BY Timestamp DESC";
        try (Connection conn = ConnectionManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AuditLog log = new AuditLog();
                log.setLogID(rs.getInt("LogID"));
                log.setActionType(rs.getString("ActionType"));
                log.setTargetTable(rs.getString("TargetTable"));
                log.setRecordID(rs.getInt("RecordID"));
                log.setExecutedBy(rs.getString("ExecutedBy"));
                log.setOldValue(rs.getString("OldValue"));
                log.setNewValue(rs.getString("NewValue"));
                log.setTimestamp(rs.getTimestamp("Timestamp").toLocalDateTime());
                list.add(log);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
