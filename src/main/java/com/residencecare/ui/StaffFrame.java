package com.residencecare.ui;

import com.residencecare.model.Request;
import com.residencecare.model.User;
import com.residencecare.service.RequestService;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** Maintenance and IT support staff: work on the requests assigned to them. */
public class StaffFrame extends DashboardFrame {
    private final RequestService service = new RequestService();
    private final RequestTablePanel table = new RequestTablePanel();

    public StaffFrame(User user) {
        super(user.roleName().equals("IT_SUPPORT") ? "IT Support" : "Maintenance", user);

        JButton start = new JButton("Start work");
        start.addActionListener(e -> startWork());
        JButton resolve = new JButton("Mark resolved...");
        resolve.addActionListener(e -> markResolved());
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
        top.add(start);
        top.add(resolve);
        top.add(history);
        top.add(refresh);

        JPanel center = new JPanel(new BorderLayout());
        center.add(top, BorderLayout.NORTH);
        center.add(table, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        refresh();
        showWindow(1000, 560);
    }

    private void refresh() {
        Ui.attempt(this, () -> table.setRequests(service.forStaff(user)));
    }

    private void startWork() {
        Request r = table.selected();
        if (r == null) {
            return;
        }
        Ui.attempt(this, () -> {
            service.changeStatus(user, r.id(), RequestService.IN_PROGRESS, "Work started");
            refresh();
        });
    }

    private void markResolved() {
        Request r = table.selected();
        if (r == null) {
            return;
        }
        String note = JOptionPane.showInputDialog(this, "What was done to resolve " + r.reference() + "? (optional)");
        if (note == null) {
            return;
        }
        Ui.attempt(this, () -> {
            service.changeStatus(user, r.id(), RequestService.RESOLVED, note.isBlank() ? "Resolved" : note);
            refresh();
        });
    }
}
