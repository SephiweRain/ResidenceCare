package com.residencecare.dao;

import com.residencecare.model.User;
import com.residencecare.util.Db;
import com.residencecare.util.PasswordUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UserDao {
    private static final String SELECT_USER =
            "SELECT U.USER_ID, U.FULL_NAME, U.EMAIL, U.ROLE_ID, R.ROLE_NAME, U.ROOM_ID, " +
            "RS.RESIDENCE_NAME || ' - Room ' || RM.ROOM_NUMBER AS ROOM_LABEL, U.ACTIVE, U.PASSWORD_HASH, U.SALT " +
            "FROM USERS U JOIN ROLES R ON U.ROLE_ID = R.ROLE_ID " +
            "LEFT JOIN ROOMS RM ON U.ROOM_ID = RM.ROOM_ID " +
            "LEFT JOIN RESIDENCES RS ON RM.RESIDENCE_ID = RS.RESIDENCE_ID ";

    /** Returns the user if the email exists and the password matches; otherwise empty. */
    public Optional<User> authenticate(String email, String password) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(SELECT_USER + "WHERE U.EMAIL = ?")) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                if (!PasswordUtil.verify(password, rs.getString("SALT"), rs.getString("PASSWORD_HASH"))) {
                    return Optional.empty();
                }
                return Optional.of(map(rs));
            }
        }
    }

    public List<User> listAll() throws SQLException {
        return query(SELECT_USER + "ORDER BY U.FULL_NAME", null);
    }

    public List<User> activeByRole(int roleId) throws SQLException {
        return query(SELECT_USER + "WHERE U.ROLE_ID = ? AND U.ACTIVE = TRUE ORDER BY U.FULL_NAME", roleId);
    }

    public void create(String fullName, String email, String password, int roleId, Integer roomId) throws SQLException {
        String salt = PasswordUtil.newSalt();
        String sql = "INSERT INTO USERS (ROLE_ID, ROOM_ID, FULL_NAME, EMAIL, PASSWORD_HASH, SALT) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, roleId);
            if (roomId == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, roomId);
            }
            ps.setString(3, fullName);
            ps.setString(4, email.toLowerCase());
            ps.setString(5, PasswordUtil.hash(password, salt));
            ps.setString(6, salt);
            ps.executeUpdate();
        }
    }

    public void setActive(int userId, boolean active) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE USERS SET ACTIVE = ? WHERE USER_ID = ?")) {
            ps.setBoolean(1, active);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public void resetPassword(int userId, String newPassword) throws SQLException {
        String salt = PasswordUtil.newSalt();
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("UPDATE USERS SET PASSWORD_HASH = ?, SALT = ? WHERE USER_ID = ?")) {
            ps.setString(1, PasswordUtil.hash(newPassword, salt));
            ps.setString(2, salt);
            ps.setInt(3, userId);
            ps.executeUpdate();
        }
    }

    private List<User> query(String sql, Integer param) throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (param != null) {
                ps.setInt(1, param);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    private User map(ResultSet rs) throws SQLException {
        int room = rs.getInt("ROOM_ID");
        Integer roomId = rs.wasNull() ? null : room;
        return new User(rs.getInt("USER_ID"), rs.getString("FULL_NAME"), rs.getString("EMAIL"),
                rs.getInt("ROLE_ID"), rs.getString("ROLE_NAME"), roomId,
                rs.getString("ROOM_LABEL"), rs.getBoolean("ACTIVE"));
    }
}
