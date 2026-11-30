package com.residencecare.ui;

import com.residencecare.dao.LookupDao;
import com.residencecare.model.Category;
import com.residencecare.model.Request;
import com.residencecare.model.User;
import com.residencecare.service.RequestService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;

/** Students: report an issue, see their own requests and each request's history. */
public class StudentFrame extends DashboardFrame {
    private final RequestService service = new RequestService();
    private final LookupDao lookup = new LookupDao();
    private final RequestTablePanel table = new RequestTablePanel();
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private final JTextField titleField = new JTextField(30);
    private final JTextArea descriptionArea = new JTextArea(7, 30);

    public StudentFrame(User user) {
        super("Student", user);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Report an issue", buildReportTab());
        tabs.addTab("My requests", buildMyRequestsTab());
        add(tabs, BorderLayout.CENTER);

        Ui.attempt(this, () -> {
            for (Category c : lookup.categories()) {
                categoryBox.addItem(c);
            }
        });
        refresh();
        showWindow(900, 560);
    }

    private JPanel buildReportTab() {
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);

        FormPanel form = new FormPanel();
        form.addRow("Category", categoryBox);
        form.addRow("Title", titleField);
        form.addRow("Description", new JScrollPane(descriptionArea));

        JButton submit = new JButton("Submit request");
        submit.addActionListener(e -> Ui.attempt(this, () -> {
            String reference = service.submit(user, (Category) categoryBox.getSelectedItem(),
                    titleField.getText(), descriptionArea.getText());
            titleField.setText("");
            descriptionArea.setText("");
            Ui.info(this, "Your request was submitted.\nReference number: " + reference);
            refresh();
        }));

        JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        south.add(submit);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(form, BorderLayout.NORTH);
        panel.add(south, BorderLayout.CENTER);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        return panel;
    }

    private JPanel buildMyRequestsTab() {
        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(e -> refresh());
        JButton history = new JButton("View history");
        history.addActionListener(e -> {
            Request r = table.selected();
            if (r != null) {
                RequestTablePanel.showHistory(this, r);
            }
        });
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(refresh);
        buttons.add(history);

        JPanel panel = new JPanel(new BorderLayout());
        panel.add(buttons, BorderLayout.NORTH);
        panel.add(table, BorderLayout.CENTER);
        return panel;
    }

    private void refresh() {
        Ui.attempt(this, () -> table.setRequests(service.forStudent(user)));
    }
}
