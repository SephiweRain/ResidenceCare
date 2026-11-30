package com.residencecare;

import com.residencecare.ui.LoginFrame;
import com.residencecare.util.Db;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Db.init();
            } catch (SQLException e) {
                JOptionPane.showMessageDialog(null, "Could not open the database:\n" + e.getMessage(),
                        "ResidenceCare", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            new LoginFrame().setVisible(true);
        });
    }
}
