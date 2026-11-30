package com.residencecare.util;

import com.residencecare.model.Roles;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Table definitions and demo data.
 * Note: "USER" is a reserved word in Derby, so the users table is called USERS (tables are plural throughout).
 */
final class Schema {
    private Schema() {}

    private static final String[] DDL = {
        "CREATE TABLE ROLES (" +
            "ROLE_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "ROLE_NAME VARCHAR(30) NOT NULL UNIQUE)",

        "CREATE TABLE RESIDENCES (" +
            "RESIDENCE_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "RESIDENCE_NAME VARCHAR(80) NOT NULL, " +
            "ADDRESS VARCHAR(200))",

        "CREATE TABLE ROOMS (" +
            "ROOM_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "RESIDENCE_ID INT NOT NULL REFERENCES RESIDENCES(RESIDENCE_ID), " +
            "ROOM_NUMBER VARCHAR(10) NOT NULL, " +
            "UNIQUE (RESIDENCE_ID, ROOM_NUMBER))",

        "CREATE TABLE USERS (" +
            "USER_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "ROLE_ID INT NOT NULL REFERENCES ROLES(ROLE_ID), " +
            "ROOM_ID INT REFERENCES ROOMS(ROOM_ID), " +
            "FULL_NAME VARCHAR(100) NOT NULL, " +
            "EMAIL VARCHAR(120) NOT NULL UNIQUE, " +
            "PASSWORD_HASH VARCHAR(100) NOT NULL, " +
            "SALT VARCHAR(40) NOT NULL, " +
            "ACTIVE BOOLEAN DEFAULT TRUE NOT NULL)",

        // HANDLER_ROLE_ID says which staff role handles this category (Wi-Fi -> IT_SUPPORT, etc.)
        "CREATE TABLE CATEGORIES (" +
            "CATEGORY_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "CATEGORY_NAME VARCHAR(50) NOT NULL UNIQUE, " +
            "DESCRIPTION VARCHAR(200), " +
            "HANDLER_ROLE_ID INT NOT NULL REFERENCES ROLES(ROLE_ID))",

        "CREATE TABLE STATUSES (" +
            "STATUS_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "STATUS_NAME VARCHAR(30) NOT NULL UNIQUE)",

        "CREATE TABLE REQUESTS (" +
            "REQUEST_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "REFERENCE_NO VARCHAR(20) NOT NULL UNIQUE, " +
            "STUDENT_ID INT NOT NULL REFERENCES USERS(USER_ID), " +
            "CATEGORY_ID INT NOT NULL REFERENCES CATEGORIES(CATEGORY_ID), " +
            "ASSIGNED_TO INT REFERENCES USERS(USER_ID), " +
            "STATUS_ID INT NOT NULL REFERENCES STATUSES(STATUS_ID), " +
            "TITLE VARCHAR(120) NOT NULL, " +
            "DESCRIPTION VARCHAR(2000) NOT NULL, " +
            "CREATED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL)",

        "CREATE TABLE ASSIGNMENTS (" +
            "ASSIGNMENT_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "REQUEST_ID INT NOT NULL REFERENCES REQUESTS(REQUEST_ID), " +
            "STAFF_ID INT NOT NULL REFERENCES USERS(USER_ID), " +
            "ASSIGNED_BY INT NOT NULL REFERENCES USERS(USER_ID), " +
            "ASSIGNED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL)",

        "CREATE TABLE STATUS_HISTORY (" +
            "HISTORY_ID INT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, " +
            "REQUEST_ID INT NOT NULL REFERENCES REQUESTS(REQUEST_ID), " +
            "STATUS_ID INT NOT NULL REFERENCES STATUSES(STATUS_ID), " +
            "UPDATED_BY INT NOT NULL REFERENCES USERS(USER_ID), " +
            "CHANGED_AT TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL, " +
            "NOTE VARCHAR(500))"
    };

    static void create(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            for (String ddl : DDL) {
                st.executeUpdate(ddl);
            }
        }
    }

    /** Demo data so you can log in straight away. Remove the demo users before real use. */
    static void seed(Connection c) throws SQLException {
        for (String r : new String[]{Roles.STUDENT, Roles.RESIDENCE_ADMIN, Roles.MAINTENANCE,
                Roles.IT_SUPPORT, Roles.SYSTEM_ADMIN}) {
            exec(c, "INSERT INTO ROLES (ROLE_NAME) VALUES (?)", r);
        }
        for (String s : new String[]{"Submitted", "Pending Assignment", "In Progress", "Resolved", "Rejected"}) {
            exec(c, "INSERT INTO STATUSES (STATUS_NAME) VALUES (?)", s);
        }

        exec(c, "INSERT INTO RESIDENCES (RESIDENCE_NAME, ADDRESS) VALUES (?, ?)", "Sample Residence", "Sample address");
        int resId = idOf(c, "SELECT RESIDENCE_ID FROM RESIDENCES WHERE RESIDENCE_NAME = ?", "Sample Residence");
        for (int i = 101; i <= 105; i++) {
            exec(c, "INSERT INTO ROOMS (RESIDENCE_ID, ROOM_NUMBER) VALUES (?, ?)", resId, String.valueOf(i));
        }

        int maint = roleId(c, Roles.MAINTENANCE);
        int it = roleId(c, Roles.IT_SUPPORT);
        String sql = "INSERT INTO CATEGORIES (CATEGORY_NAME, DESCRIPTION, HANDLER_ROLE_ID) VALUES (?, ?, ?)";
        exec(c, sql, "Plumbing", "Leaks, blocked drains, hot water", maint);
        exec(c, sql, "Electrical", "Lights, plugs, power faults", maint);
        exec(c, sql, "Furniture & Fixtures", "Beds, desks, doors, windows", maint);
        exec(c, sql, "Wi-Fi", "Wi-Fi and network connection problems", it);
        exec(c, sql, "Hardware", "Computers and other technology", it);

        addUser(c, "System Admin", "admin@rc.local", "Admin@123", Roles.SYSTEM_ADMIN, null);
        addUser(c, "Residence Admin", "resadmin@rc.local", "Admin@123", Roles.RESIDENCE_ADMIN, null);
        addUser(c, "Maintenance Staff", "maint@rc.local", "Staff@123", Roles.MAINTENANCE, null);
        addUser(c, "IT Support Staff", "it@rc.local", "Staff@123", Roles.IT_SUPPORT, null);
        addUser(c, "Demo Student", "student@rc.local", "Student@123", Roles.STUDENT, "101");
    }

    private static void addUser(Connection c, String name, String email, String password,
                                String roleName, String roomNumber) throws SQLException {
        String salt = PasswordUtil.newSalt();
        Integer roomId = roomNumber == null ? null
                : idOf(c, "SELECT ROOM_ID FROM ROOMS WHERE ROOM_NUMBER = ?", roomNumber);
        exec(c, "INSERT INTO USERS (ROLE_ID, ROOM_ID, FULL_NAME, EMAIL, PASSWORD_HASH, SALT) VALUES (?, ?, ?, ?, ?, ?)",
                roleId(c, roleName), roomId, name, email, PasswordUtil.hash(password, salt), salt);
    }

    private static int roleId(Connection c, String roleName) throws SQLException {
        return idOf(c, "SELECT ROLE_ID FROM ROLES WHERE ROLE_NAME = ?", roleName);
    }

    private static void exec(Connection c, String sql, Object... params) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                if (params[i] == null) {
                    ps.setNull(i + 1, java.sql.Types.INTEGER);
                } else {
                    ps.setObject(i + 1, params[i]);
                }
            }
            ps.executeUpdate();
        }
    }

    private static int idOf(Connection c, String sql, Object param) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}
