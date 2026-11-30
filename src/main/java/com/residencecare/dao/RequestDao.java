package com.residencecare.dao;

import com.residencecare.model.HistoryEntry;
import com.residencecare.model.Request;
import com.residencecare.util.Db;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** All SQL for requests, assignments and status history. Always uses prepared statements. */
public class RequestDao {
    private static final String SELECT =
            "SELECT Q.REQUEST_ID, Q.REFERENCE_NO, Q.TITLE, Q.DESCRIPTION, Q.STUDENT_ID, S.FULL_NAME AS STUDENT_NAME, " +
            "RS.RESIDENCE_NAME || ' - Room ' || RM.ROOM_NUMBER AS ROOM_INFO, " +
            "Q.CATEGORY_ID, C.CATEGORY_NAME, C.HANDLER_ROLE_ID, Q.STATUS_ID, ST.STATUS_NAME, " +
            "Q.ASSIGNED_TO, A.FULL_NAME AS ASSIGNED_NAME, Q.CREATED_AT " +
            "FROM REQUESTS Q " +
            "JOIN USERS S ON Q.STUDENT_ID = S.USER_ID " +
            "LEFT JOIN ROOMS RM ON S.ROOM_ID = RM.ROOM_ID " +
            "LEFT JOIN RESIDENCES RS ON RM.RESIDENCE_ID = RS.RESIDENCE_ID " +
            "JOIN CATEGORIES C ON Q.CATEGORY_ID = C.CATEGORY_ID " +
            "JOIN STATUSES ST ON Q.STATUS_ID = ST.STATUS_ID " +
            "LEFT JOIN USERS A ON Q.ASSIGNED_TO = A.USER_ID ";
    private static final String ORDER = " ORDER BY Q.CREATED_AT DESC, Q.REQUEST_ID DESC";

    public List<Request> forStudent(int studentId) throws SQLException {
        return query(" WHERE Q.STUDENT_ID = ?", studentId);
    }

    public List<Request> forStaff(int staffId) throws SQLException {
        return query(" WHERE Q.ASSIGNED_TO = ?", staffId);
    }

    public List<Request> all() throws SQLException {
        return query("", null);
    }

    public Request findById(int requestId) throws SQLException {
        List<Request> list = query(" WHERE Q.REQUEST_ID = ?", requestId);
        return list.isEmpty() ? null : list.get(0);
    }

    /** Saves a new request plus its first two history rows in one transaction. Returns the reference number. */
    public String create(int studentId, int categoryId, String title, String description,
                         int submittedStatusId, int pendingStatusId) throws SQLException {
        return inTransaction(c -> {
            int id;
            String insert = "INSERT INTO REQUESTS (REFERENCE_NO, STUDENT_ID, CATEGORY_ID, STATUS_ID, TITLE, DESCRIPTION) " +
                    "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(insert, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, "TMP-" + UUID.randomUUID().toString().substring(0, 8));
                ps.setInt(2, studentId);
                ps.setInt(3, categoryId);
                ps.setInt(4, pendingStatusId);
                ps.setString(5, title);
                ps.setString(6, description);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    id = keys.getInt(1);
                }
            }
            String reference = String.format("RC-%d-%05d", Year.now().getValue(), id);
            try (PreparedStatement ps = c.prepareStatement("UPDATE REQUESTS SET REFERENCE_NO = ? WHERE REQUEST_ID = ?")) {
                ps.setString(1, reference);
                ps.setInt(2, id);
                ps.executeUpdate();
            }
            addHistory(c, id, submittedStatusId, studentId, "Request submitted");
            addHistory(c, id, pendingStatusId, studentId, "Waiting for an administrator to assign it");
            return reference;
        });
    }

    /** Sets the current assignee, records the assignment event and logs it in the history. */
    public void assign(int requestId, int staffId, String staffName, int adminId, int currentStatusId) throws SQLException {
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE REQUESTS SET ASSIGNED_TO = ? WHERE REQUEST_ID = ?")) {
                ps.setInt(1, staffId);
                ps.setInt(2, requestId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO ASSIGNMENTS (REQUEST_ID, STAFF_ID, ASSIGNED_BY) VALUES (?, ?, ?)")) {
                ps.setInt(1, requestId);
                ps.setInt(2, staffId);
                ps.setInt(3, adminId);
                ps.executeUpdate();
            }
            addHistory(c, requestId, currentStatusId, adminId, "Assigned to " + staffName);
            return null;
        });
    }

    public void changeStatus(int requestId, int newStatusId, int userId, String note) throws SQLException {
        inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement("UPDATE REQUESTS SET STATUS_ID = ? WHERE REQUEST_ID = ?")) {
                ps.setInt(1, newStatusId);
                ps.setInt(2, requestId);
                ps.executeUpdate();
            }
            addHistory(c, requestId, newStatusId, userId, note);
            return null;
        });
    }

    public List<HistoryEntry> history(int requestId) throws SQLException {
        String sql = "SELECT H.CHANGED_AT, S.STATUS_NAME, U.FULL_NAME, H.NOTE FROM STATUS_HISTORY H " +
                "JOIN STATUSES S ON H.STATUS_ID = S.STATUS_ID JOIN USERS U ON H.UPDATED_BY = U.USER_ID " +
                "WHERE H.REQUEST_ID = ? ORDER BY H.HISTORY_ID";
        List<HistoryEntry> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String note = rs.getString(4);
                    list.add(new HistoryEntry(rs.getTimestamp(1), rs.getString(2), rs.getString(3),
                            note == null ? "" : note));
                }
            }
        }
        return list;
    }

    // ---- helpers ----

    private void addHistory(Connection c, int requestId, int statusId, int userId, String note) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO STATUS_HISTORY (REQUEST_ID, STATUS_ID, UPDATED_BY, NOTE) VALUES (?, ?, ?, ?)")) {
            ps.setInt(1, requestId);
            ps.setInt(2, statusId);
            ps.setInt(3, userId);
            ps.setString(4, note);
            ps.executeUpdate();
        }
    }

    private List<Request> query(String where, Integer param) throws SQLException {
        List<Request> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(SELECT + where + ORDER)) {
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

    private Request map(ResultSet rs) throws SQLException {
        int assigned = rs.getInt("ASSIGNED_TO");
        Integer assignedTo = rs.wasNull() ? null : assigned;
        String room = rs.getString("ROOM_INFO");
        return new Request(rs.getInt("REQUEST_ID"), rs.getString("REFERENCE_NO"), rs.getString("TITLE"),
                rs.getString("DESCRIPTION"), rs.getInt("STUDENT_ID"), rs.getString("STUDENT_NAME"),
                room == null ? "-" : room, rs.getInt("CATEGORY_ID"), rs.getString("CATEGORY_NAME"),
                rs.getInt("HANDLER_ROLE_ID"), rs.getInt("STATUS_ID"), rs.getString("STATUS_NAME"),
                assignedTo, rs.getString("ASSIGNED_NAME"), rs.getTimestamp("CREATED_AT"));
    }

    @FunctionalInterface
    private interface TxWork<T> {
        T run(Connection c) throws SQLException;
    }

    private <T> T inTransaction(TxWork<T> work) throws SQLException {
        try (Connection c = Db.get()) {
            c.setAutoCommit(false);
            try {
                T result = work.run(c);
                c.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }
}
