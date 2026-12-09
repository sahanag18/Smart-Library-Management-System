package ui.panels;

import exception.LibraryException;
import model.BorrowRecord;
import service.BorrowService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class HistoryPanel extends JPanel {
    private final JTextField search = new JTextField();
    private final JComboBox<String> status = new JComboBox<>(
            new String[]{"All", "BORROWED", "RETURNED"});
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Student", "Book", "Issue Date", "Due Date",
                    "Return Date", "Fine", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    public HistoryPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Borrowing History"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.setOpaque(false);
        search.setPreferredSize(new Dimension(250, 36));
        JButton searchButton = UITheme.primaryButton("Search");
        toolbar.add(search);
        toolbar.add(status);
        toolbar.add(searchButton);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);
        searchButton.addActionListener(event -> refresh());
        status.addActionListener(event -> refresh());
        refresh();
    }

    public final void refresh() {
        model.setRowCount(0);
        try {
            String term = search.getText().trim().toLowerCase();
            String selectedStatus = status.getSelectedItem().toString();
            for (BorrowRecord record : new BorrowService().findAll()) {
                if (!"All".equals(selectedStatus)
                        && !selectedStatus.equals(record.getStatus())) {
                    continue;
                }
                if (!term.isEmpty()
                        && !record.getStudentName().toLowerCase().contains(term)
                        && !record.getBookTitle().toLowerCase().contains(term)) {
                    continue;
                }
                model.addRow(new Object[]{
                        record.getId(), record.getStudentName(), record.getBookTitle(),
                        record.getIssueDate(), record.getDueDate(), record.getReturnDate(),
                        String.format("$%.2f", record.getFineAmount()), record.getStatus()
                });
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }
}
