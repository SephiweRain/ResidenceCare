package com.residencecare.dao;

import com.residencecare.model.Category;
import com.residencecare.model.Option;
import com.residencecare.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Reads reference data (roles, statuses, rooms, categories). */
public class LookupDao {

    public List<Option> roles() throws SQLException {
        return options("SELECT ROLE_ID, ROLE_NAME FROM ROLES ORDER BY ROLE_ID");
    }

    public List<Option> statuses() throws SQLException {
        return options("SELECT STATUS_ID, STATUS_NAME FROM STATUSES ORDER BY STATUS_ID");
    }

    public List<Option> rooms() throws SQLException {
        return options("SELECT RM.ROOM_ID, RS.RESIDENCE_NAME || ' - Room ' || RM.ROOM_NUMBER " +
                "FROM ROOMS RM JOIN RESIDENCES RS ON RM.RESIDENCE_ID = RS.RESIDENCE_ID " +
                "ORDER BY RS.RESIDENCE_NAME, RM.ROOM_NUMBER");
    }

    public int statusId(String statusName) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement("SELECT STATUS_ID FROM STATUSES WHERE STATUS_NAME = ?")) {
            ps.setString(1, statusName);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Unknown status: " + statusName);
                }
                return rs.getInt(1);
            }
        }
    }

    public List<Category> categories() throws SQLException {
        String sql = "SELECT C.CATEGORY_ID, C.CATEGORY_NAME, C.DESCRIPTION, C.HANDLER_ROLE_ID, R.ROLE_NAME " +
                "FROM CATEGORIES C JOIN ROLES R ON C.HANDLER_ROLE_ID = R.ROLE_ID ORDER BY C.CATEGORY_NAME";
        List<Category> list = new ArrayList<>();
        try (Connection c = Db.get();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Category(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getInt(4), rs.getString(5)));
            }
        }
        return list;
    }

    public void addCategory(String name, String description, int handlerRoleId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO CATEGORIES (CATEGORY_NAME, DESCRIPTION, HANDLER_ROLE_ID) VALUES (?, ?, ?)")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, handlerRoleId);
            ps.executeUpdate();
        }
    }

    public void updateCategory(int id, String name, String description, int handlerRoleId) throws SQLException {
        try (Connection c = Db.get();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE CATEGORIES SET CATEGORY_NAME = ?, DESCRIPTION = ?, HANDLER_ROLE_ID = ? WHERE CATEGORY_ID = ?")) {
            ps.setString(1, name);
            ps.setString(2, description);
            ps.setInt(3, handlerRoleId);
            ps.setInt(4, id);
            ps.executeUpdate();
        }
    }

    private List<Option> options(String sql) throws SQLException {
        List<Option> list = new ArrayList<>();
        try (Connection c = Db.get();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(new Option(rs.getInt(1), rs.getString(2)));
            }
        }
        return list;
    }
}
