package com.residencecare.ui;

import com.residencecare.model.User;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;

/** Base window for every role: a header with the signed-in user and a Log out button. */
abstract class DashboardFrame extends JFrame {
    protected final User user;

    protected DashboardFrame(String title, User user) {
        super("ResidenceCare - " + title);
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        header.add(new JLabel("Signed in as " + user.fullName() + " (" + user.roleName() + ")"), BorderLayout.WEST);
        JButton logout = new JButton("Log out");
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame().setVisible(true);
        });
        header.add(logout, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);
    }

    protected void showWindow(int width, int height) {
        setSize(width, height);
        setLocationRelativeTo(null);
        setVisible(true);
    }
}
