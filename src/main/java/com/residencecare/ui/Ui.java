package com.residencecare.ui;

import com.residencecare.service.ServiceException;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;

/** Small helpers shared by all screens. */
final class Ui {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Ui() {}

    @FunctionalInterface
    interface Action {
        void run() throws Exception;
    }

    /** Runs the action and turns any exception into a friendly dialog. */
    static void attempt(Component parent, Action action) {
        try {
            action.run();
        } catch (ServiceException e) {
            warn(parent, e.getMessage());
        } catch (SQLException e) {
            String msg = "23505".equals(e.getSQLState())
                    ? "That value already exists (for example, a duplicate email or name)."
                    : "Database error: " + e.getMessage();
            JOptionPane.showMessageDialog(parent, msg, "Error", JOptionPane.ERROR_MESSAGE);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, "Unexpected error: " + e, "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "ResidenceCare", JOptionPane.INFORMATION_MESSAGE);
    }

    static String fmt(Timestamp ts) {
        return ts == null ? "" : ts.toLocalDateTime().format(FMT);
    }
}
