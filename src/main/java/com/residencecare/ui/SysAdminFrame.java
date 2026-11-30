package com.residencecare.ui;

import com.residencecare.dao.LookupDao;
import com.residencecare.model.Category;
import com.residencecare.model.Option;
import com.residencecare.model.Roles;
import com.residencecare.model.User;
import com.residencecare.service.ServiceException;
import com.residencecare.service.UserService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** System administrators: manage user accounts and issue categories. */
public class SysAdminFrame extends DashboardFrame {
    private final UserService userService = new UserService();
    private final LookupDao lookup = new LookupDao();

    private final DefaultTableModel userModel = readOnlyModel("Name", "Email", "Role", "Room", "Active");
    private final JTable userTable = new JTable(userModel);
    private List<User> shownUsers = new ArrayList<>();

    private final DefaultTableModel categoryModel = readOnlyModel("Category", "Description", "Handled by");
    private final JTable categoryTable = new JTable(categoryModel);
    private List<Category> shownCategories = new ArrayList<>();

    public SysAdminFrame(User user) {
        super("System Administrator", user);
        userTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        categoryTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Users", buildUsersTab());
        tabs.addTab("Categories", buildCategoriesTab());
        add(tabs, BorderLayout.CENTER);

        refreshUsers();
        refreshCategories();
        showWindow(900, 520);
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // ---------------- users ----------------

    private JPanel buildUsersTab() {
        JButton add = new JButton("Add user...");
        add.addActionListener(e -> addUser());
        JButton toggle = new JButton("Activate / deactivate");
        toggle.addActionListener(e -> toggleActive());
        JButton reset = new JButton("Reset password...");
        reset.addActionListener(e -> resetPassword());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(toggle);
        buttons.add(reset);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(new JScrollPane(userTable), BorderLayout.CENTER);
        return panel;
    }

    private void refreshUsers() {
        Ui.attempt(this, () -> {
            shownUsers = userService.listAll();
            userModel.setRowCount(0);
            for (User u : shownUsers) {
                userModel.addRow(new Object[]{u.fullName(), u.email(), u.roleName(),
                        u.roomLabel() == null ? "-" : u.roomLabel(), u.active() ? "Yes" : "No"});
            }
        });
    }

    private User selectedUser() {
        int row = userTable.getSelectedRow();
        if (row < 0) {
            Ui.warn(this, "Select a user in the table first.");
            return null;
        }
        return shownUsers.get(row);
    }

    private void addUser() {
        Ui.attempt(this, () -> {
            JTextField name = new JTextField(20);
            JTextField email = new JTextField(20);
            JPasswordField password = new JPasswordField(20);
            JComboBox<Option> role = new JComboBox<>(lookup.roles().toArray(new Option[0]));
            JComboBox<Option> room = new JComboBox<>();
            room.addItem(new Option(0, "(none)"));
            for (Option o : lookup.rooms()) {
                room.addItem(o);
            }

            FormPanel form = new FormPanel();
            form.addRow("Full name", name);
            form.addRow("Email", email);
            form.addRow("Password", password);
            form.addRow("Role", role);
            form.addRow("Room (students)", room);

            int choice = JOptionPane.showConfirmDialog(this, form, "Add user",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            userService.create(user, name.getText(), email.getText(), new String(password.getPassword()),
                    (Option) role.getSelectedItem(), (Option) room.getSelectedItem());
            refreshUsers();
        });
    }

    private void toggleActive() {
        User target = selectedUser();
        if (target == null) {
            return;
        }
        Ui.attempt(this, () -> {
            userService.setActive(user, target, !target.active());
            refreshUsers();
        });
    }

    private void resetPassword() {
        User target = selectedUser();
        if (target == null) {
            return;
        }
        Ui.attempt(this, () -> {
            JPasswordField password = new JPasswordField(20);
            FormPanel form = new FormPanel();
            form.addRow("New password", password);
            int choice = JOptionPane.showConfirmDialog(this, form, "Reset password for " + target.fullName(),
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            userService.resetPassword(user, target, new String(password.getPassword()));
            Ui.info(this, "Password updated.");
        });
    }

    // ---------------- categories ----------------

    private JPanel buildCategoriesTab() {
        JButton add = new JButton("Add category...");
        add.addActionListener(e -> categoryDialog(null));
        JButton edit = new JButton("Edit selected...");
        edit.addActionListener(e -> {
            int row = categoryTable.getSelectedRow();
            if (row < 0) {
                Ui.warn(this, "Select a category in the table first.");
                return;
            }
            categoryDialog(shownCategories.get(row));
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(add);
        buttons.add(edit);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(new JScrollPane(categoryTable), BorderLayout.CENTER);
        return panel;
    }

    private void refreshCategories() {
        Ui.attempt(this, () -> {
            shownCategories = lookup.categories();
            categoryModel.setRowCount(0);
            for (Category c : shownCategories) {
                categoryModel.addRow(new Object[]{c.name(), c.description(), c.handlerRoleName()});
            }
        });
    }

    /** Add a category (existing == null) or edit one. */
    private void categoryDialog(Category existing) {
        Ui.attempt(this, () -> {
            JTextField name = new JTextField(existing == null ? "" : existing.name(), 20);
            JTextField description = new JTextField(existing == null || existing.description() == null
                    ? "" : existing.description(), 20);
            List<Option> handlers = lookup.roles().stream()
                    .filter(o -> o.label().equals(Roles.MAINTENANCE) || o.label().equals(Roles.IT_SUPPORT))
                    .toList();
            JComboBox<Option> handler = new JComboBox<>(handlers.toArray(new Option[0]));
            if (existing != null) {
                for (Option o : handlers) {
                    if (o.id() == existing.handlerRoleId()) {
                        handler.setSelectedItem(o);
                    }
                }
            }

            FormPanel form = new FormPanel();
            form.addRow("Category name", name);
            form.addRow("Description", description);
            form.addRow("Handled by", handler);

            int choice = JOptionPane.showConfirmDialog(this, form,
                    existing == null ? "Add category" : "Edit category",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            if (name.getText().isBlank()) {
                throw new ServiceException("The category name is required.");
            }
            int handlerId = ((Option) handler.getSelectedItem()).id();
            if (existing == null) {
                lookup.addCategory(name.getText().trim(), description.getText().trim(), handlerId);
            } else {
                lookup.updateCategory(existing.id(), name.getText().trim(), description.getText().trim(), handlerId);
            }
            refreshCategories();
        });
    }
}
