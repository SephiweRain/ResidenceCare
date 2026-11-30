package com.residencecare.ui;

import com.residencecare.model.Roles;
import com.residencecare.model.User;
import com.residencecare.service.UserService;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Font;

public class LoginFrame extends JFrame {
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passwordField = new JPasswordField(22);
    private final UserService users = new UserService();

    public LoginFrame() {
        super("ResidenceCare - Log in");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JLabel title = new JLabel("ResidenceCare", SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        title.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 4, 12));
        add(title, BorderLayout.NORTH);

        FormPanel form = new FormPanel();
        form.addRow("Email", emailField);
        form.addRow("Password", passwordField);
        add(form, BorderLayout.CENTER);

        JButton login = new JButton("Log in");
        login.addActionListener(e -> doLogin());
        getRootPane().setDefaultButton(login);
        JPanel south = new JPanel();
        south.add(login);
        add(south, BorderLayout.SOUTH);

        pack();
        setResizable(false);
        setLocationRelativeTo(null);
    }

    private void doLogin() {
        String email = emailField.getText();
        String password = new String(passwordField.getPassword());
        passwordField.setText("");
        Ui.attempt(this, () -> {
            User u = users.login(email, password);
            dispose();
            open(u);
        });
    }

    private static void open(User u) {
        switch (u.roleName()) {
            case Roles.STUDENT -> new StudentFrame(u);
            case Roles.RESIDENCE_ADMIN -> new AdminFrame(u);
            case Roles.MAINTENANCE, Roles.IT_SUPPORT -> new StaffFrame(u);
            case Roles.SYSTEM_ADMIN -> new SysAdminFrame(u);
            default -> throw new IllegalStateException("Unknown role: " + u.roleName());
        }
    }
}
