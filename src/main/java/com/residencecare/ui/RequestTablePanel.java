package com.residencecare.ui;

import com.residencecare.dao.RequestDao;
import com.residencecare.model.HistoryEntry;
import com.residencecare.model.Request;

import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/** A table of requests with a description box underneath. Used by the student, admin and staff screens. */
final class RequestTablePanel extends JPanel {
    private static final String[] COLUMNS =
            {"Reference", "Title", "Category", "Student", "Room", "Status", "Assigned to", "Created"};

    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTextArea detail = new JTextArea(4, 40);
    private List<Request> shown = new ArrayList<>();

    RequestTablePanel() {
        super(new BorderLayout(0, 6));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Request r = selectedQuietly();
                detail.setText(r == null ? "" : r.description());
                detail.setCaretPosition(0);
            }
        });

        detail.setEditable(false);
        detail.setLineWrap(true);
        detail.setWrapStyleWord(true);
        JScrollPane detailScroll = new JScrollPane(detail);
        detailScroll.setBorder(BorderFactory.createTitledBorder("Description of selected request"));

        add(new JScrollPane(table), BorderLayout.CENTER);
        add(detailScroll, BorderLayout.SOUTH);
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
    }

    void setRequests(List<Request> requests) {
        shown = new ArrayList<>(requests);
        model.setRowCount(0);
        for (Request r : shown) {
            model.addRow(new Object[]{r.reference(), r.title(), r.categoryName(), r.studentName(), r.roomInfo(),
                    r.statusName(), r.assignedName() == null ? "-" : r.assignedName(), Ui.fmt(r.createdAt())});
        }
        detail.setText("");
    }

    /** Returns the selected request, or shows a message and returns null if nothing is selected. */
    Request selected() {
        Request r = selectedQuietly();
        if (r == null) {
            Ui.warn(this, "Select a request in the table first.");
        }
        return r;
    }

    private Request selectedQuietly() {
        int row = table.getSelectedRow();
        if (row < 0) {
            return null;
        }
        int index = table.convertRowIndexToModel(row);
        return index < shown.size() ? shown.get(index) : null;
    }

    /** Shows the status-change history of a request in a dialog. */
    static void showHistory(Component parent, Request r) {
        Ui.attempt(parent, () -> {
            List<HistoryEntry> entries = new RequestDao().history(r.id());
            DefaultTableModel m = new DefaultTableModel(new String[]{"When", "Status", "By", "Note"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            for (HistoryEntry h : entries) {
                m.addRow(new Object[]{Ui.fmt(h.changedAt()), h.statusName(), h.updatedBy(), h.note()});
            }
            JScrollPane scroll = new JScrollPane(new JTable(m));
            scroll.setPreferredSize(new Dimension(650, 220));
            JOptionPane.showMessageDialog(parent, scroll, "History - " + r.reference(), JOptionPane.PLAIN_MESSAGE);
        });
    }
}
