package com.residencecare.ui;

import com.residencecare.model.Request;
import com.residencecare.model.User;
import com.residencecare.service.RequestService;
import com.residencecare.service.UserService;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;

/** Residence administrators: see all requests, assign them to staff, or reject them. */
public class AdminFrame extends DashboardFrame {
    private static final String ALL = "All";

    private final RequestService service = new RequestService();
    private final UserService users = new UserService();
    private final RequestTablePanel table = new RequestTablePanel();
    private final JComboBox<String> statusFilter = new JComboBox<>(new String[]{
            ALL, RequestService.PENDING, RequestService.IN_PROGRESS,
            RequestService.RESOLVED, RequestService.REJECTED});
    private List<Request> all = new ArrayList<>();

    public AdminFrame(User user) {
        super("Residence Administrator", user);

        statusFilter.addActionListener(e -> applyFilter());
        JButton assign = new JButton("Assign...");
        assign.addActionListener(e -> assignSelected());
        JButton reject = new JButton("Reject...");
        reject.addActionListener(e -> rejectSelected());
        JButton history = new JButton("View history");
        history.addActionListener(e -> {
            Request r = table.selected();
            if (r != null) {
                RequestTablePanel.showHistory(this, r);
            }
        });
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> refresh());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Status:"));
        top.add(statusFilter);
        top.add(assign);
        top.add(reject);
        top.add(history);
        top.add(refresh);

        JPanel center = new JPanel(new BorderLayout());
        center.add(top, BorderLayout.NORTH);
        center.add(table, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        refresh();
        showWindow(1000, 600);
    }

    private void refresh() {
        Ui.attempt(this, () -> {
            all = service.allForAdmin(user);
            applyFilter();
        });
    }

    private void applyFilter() {
        String filter = (String) statusFilter.getSelectedItem();
        table.setRequests(all.stream()
                .filter(r -> ALL.equals(filter) || r.statusName().equals(filter))
                .toList());
    }

    private void assignSelected() {
        Request r = table.selected();
        if (r == null) {
            return;
        }
        Ui.attempt(this, () -> {
            List<User> staff = users.staffFor(r);
            if (staff.isEmpty()) {
                Ui.warn(this, "There is no active staff member who handles \"" + r.categoryName() + "\" requests.");
                return;
            }
            JComboBox<User> box = new JComboBox<>(staff.toArray(new User[0]));
            int choice = JOptionPane.showConfirmDialog(this, box, "Assign " + r.reference() + " to:",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            service.assign(user, r.id(), ((User) box.getSelectedItem()).id());
            refresh();
        });
    }

    private void rejectSelected() {
        Request r = table.selected();
        if (r == null) {
            return;
        }
        String reason = JOptionPane.showInputDialog(this, "Reason for rejecting " + r.reference() + ":");
        if (reason == null) {
            return;
        }
        Ui.attempt(this, () -> {
            service.changeStatus(user, r.id(), RequestService.REJECTED, reason);
            refresh();
        });
    }
}
