package ui.panels;

import exception.LibraryException;
import model.BorrowRecord;
import service.BorrowService;
import service.ReturnService;
import ui.UITheme;
import util.DateUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellEditor;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.LocalDate;
import java.util.Locale;

public class ReturnBookPanel extends JPanel {
    private final JTextField searchField = new JTextField();
    private final Runnable afterReturn;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Borrow Record ID", "Student ID", "Student Name",
                    "Book Title", "Issue Date", "Due Date", "Overdue Days",
                    "Fine Amount", "Status", "Action"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 9;
        }
    };
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Student Name", "Student ID", "Book Title", "Issue Date",
                    "Due Date", "Actual Return Date", "Fine Amount", "Return Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTable historyTable = new JTable(historyModel);
    private final JComboBox<String> filter =
            new JComboBox<>(new String[]{"All Active Borrowings", "Due Soon",
                    "Due Today", "Overdue"});
    private final JLabel activeCount = new JLabel("0");
    private final JLabel overdueCount = new JLabel("0");
    private final JLabel dueTodayCount = new JLabel("0");
    private final JLabel returnedTodayCount = new JLabel("0");
    private final JTextArea details = new JTextArea(5, 36);

    public ReturnBookPanel() {
        this(() -> { });
    }

    public ReturnBookPanel(Runnable afterReturn) {
        this.afterReturn = afterReturn;
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(UITheme.titleLabel("Return Book"));
        header.add(Box.createVerticalStrut(4));
        header.add(UITheme.subtitleLabel(
                "Search active loans, process returns, and review return history."));
        add(header, BorderLayout.NORTH);

        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JButton returnButton = UITheme.primaryButton("Return Selected Book");
        JButton refreshButton = UITheme.secondaryButton("Refresh");
        JButton clearButton = UITheme.secondaryButton("Clear Search");
        searchField.setPreferredSize(new Dimension(270, 36));
        searchField.setToolTipText(
                "Search by student name, student ID, book title, or borrow record ID");
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField);
        toolbar.add(filter);
        toolbar.add(refreshButton);
        toolbar.add(clearButton);
        toolbar.add(returnButton);
        card.add(toolbar, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 10));
        stats.setOpaque(false);
        stats.add(statCard("Active Borrowings", activeCount, UITheme.ROYAL));
        stats.add(statCard("Overdue Borrowings", overdueCount, UITheme.RED));
        stats.add(statCard("Due Today", dueTodayCount, UITheme.ORANGE));
        stats.add(statCard("Returned Today", returnedTodayCount, UITheme.GREEN));
        card.add(stats, BorderLayout.CENTER);

        UITheme.styleTable(table);
        UITheme.styleTable(historyTable);
        table.setAutoCreateRowSorter(true);
        historyTable.setAutoCreateRowSorter(true);
        table.getColumnModel().getColumn(9).setCellRenderer(new ActionButtonRenderer());
        table.getColumnModel().getColumn(9).setCellEditor(new ActionButtonEditor());
        table.getColumnModel().getColumn(0).setPreferredWidth(110);
        table.getColumnModel().getColumn(3).setPreferredWidth(210);
        table.getColumnModel().getColumn(9).setPreferredWidth(85);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Active Borrowings", new JScrollPane(table));
        tabs.addTab("Return History", new JScrollPane(historyTable));

        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        details.setBackground(new Color(249, 251, 254));
        JPanel detailCard = UITheme.card(12);
        detailCard.setLayout(new BorderLayout(8, 8));
        detailCard.add(UITheme.subtitleLabel("Selected borrowing details"),
                BorderLayout.NORTH);
        detailCard.add(new JScrollPane(details), BorderLayout.CENTER);
        detailCard.setPreferredSize(new Dimension(0, 130));

        JPanel lower = new JPanel(new BorderLayout(10, 10));
        lower.setOpaque(false);
        lower.add(tabs, BorderLayout.CENTER);
        lower.add(detailCard, BorderLayout.SOUTH);
        card.add(lower, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        returnButton.addActionListener(event -> {
            int viewRow = table.getSelectedRow();
            if (viewRow < 0) {
                UITheme.showError(this, "Select a borrowing record.");
                return;
            }
            returnSelected(table.convertRowIndexToModel(viewRow));
        });
        searchField.addActionListener(event -> refresh());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            filter.setSelectedIndex(0);
            refresh();
        });
        refreshButton.addActionListener(event -> refresh());
        filter.addActionListener(event -> refresh());
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                showSelectedDetails();
            }
        });
        refresh();
    }

    private JPanel statCard(String label, JLabel value, Color color) {
        JPanel panel = UITheme.card(12);
        panel.setLayout(new BorderLayout(0, 8));
        JLabel name = new JLabel(label);
        name.setForeground(UITheme.MUTED);
        value.setFont(new Font("Segoe UI", Font.BOLD, 20));
        value.setForeground(color);
        panel.add(name, BorderLayout.NORTH);
        panel.add(value, BorderLayout.SOUTH);
        return panel;
    }

    public final void refresh() {
        model.setRowCount(0);
        historyModel.setRowCount(0);
        try {
            String term = searchField.getText().trim().toLowerCase(Locale.ROOT);
            String selectedFilter = String.valueOf(filter.getSelectedItem());
            LocalDate today = LocalDate.now();
            int active = 0;
            int overdue = 0;
            int dueToday = 0;
            int returnedToday = 0;
            double finePerDay = new ReturnService().getFinePerOverdueDay();
            for (BorrowRecord record : new BorrowService().findAll()) {
                if ("BORROWED".equals(record.getStatus())) {
                    active++;
                    if (record.getDueDate().isBefore(today)) {
                        overdue++;
                    } else if (record.getDueDate().isEqual(today)) {
                        dueToday++;
                    }
                    if (!matches(record, term)) {
                        continue;
                    }
                    String status = activeStatus(record, today);
                    if ("Due Soon".equals(selectedFilter)
                            && !"Due Soon".equals(status)) {
                        continue;
                    }
                    if ("Due Today".equals(selectedFilter)
                            && !"Due Today".equals(status)) {
                        continue;
                    }
                    if ("Overdue".equals(selectedFilter)
                            && !"Overdue".equals(status)) {
                        continue;
                    }
                    long overdueDays = DateUtil.overdueDays(record.getDueDate(), today);
                    model.addRow(new Object[]{
                            record.getId(), record.getStudentId(), record.getStudentName(),
                            record.getBookTitle(), record.getIssueDate(), record.getDueDate(),
                            overdueDays, String.format("$%.2f", overdueDays * finePerDay),
                            status, "Return"
                    });
                } else if ("RETURNED".equals(record.getStatus())) {
                    if (record.getReturnDate() != null
                            && record.getReturnDate().isEqual(today)) {
                        returnedToday++;
                    }
                    if (matches(record, term)) {
                        historyModel.addRow(new Object[]{
                                record.getStudentName(), record.getStudentId(),
                                record.getBookTitle(), record.getIssueDate(),
                                record.getDueDate(), record.getReturnDate(),
                                String.format("$%.2f", record.getFineAmount()), "Returned"
                        });
                    }
                }
            }
            activeCount.setText(String.valueOf(active));
            overdueCount.setText(String.valueOf(overdue));
            dueTodayCount.setText(String.valueOf(dueToday));
            returnedTodayCount.setText(String.valueOf(returnedToday));
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private boolean matches(BorrowRecord record, String term) {
        return term.isEmpty()
                || String.valueOf(record.getId()).contains(term)
                || String.valueOf(record.getStudentId()).contains(term)
                || record.getStudentName().toLowerCase(Locale.ROOT).contains(term)
                || record.getBookTitle().toLowerCase(Locale.ROOT).contains(term);
    }

    private String activeStatus(BorrowRecord record, LocalDate today) {
        if (record.getDueDate().isBefore(today)) {
            return "Overdue";
        }
        if (record.getDueDate().isEqual(today)) {
            return "Due Today";
        }
        long days = java.time.temporal.ChronoUnit.DAYS.between(
                today, record.getDueDate());
        return days <= 3 ? "Due Soon" : "Borrowed";
    }

    private void showSelectedDetails() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            details.setText("");
            return;
        }
        int row = table.convertRowIndexToModel(viewRow);
        details.setText("Borrow Record ID: " + model.getValueAt(row, 0)
                + "\nStudent: " + model.getValueAt(row, 2)
                + " (ID " + model.getValueAt(row, 1) + ")"
                + "\nBook: " + model.getValueAt(row, 3)
                + "\nIssue Date: " + model.getValueAt(row, 4)
                + "\nDue Date: " + model.getValueAt(row, 5)
                + "\nStatus: " + model.getValueAt(row, 8)
                + "  ·  Fine due: " + model.getValueAt(row, 7));
    }

    private void returnSelected(int modelRow) {
        if (modelRow < 0 || modelRow >= model.getRowCount()) {
            UITheme.showError(this, "Select a valid active borrowing record.");
            return;
        }
        int borrowId = Integer.parseInt(model.getValueAt(modelRow, 0).toString());
        String confirmation = "Return this book?\n\n"
                + "Student: " + model.getValueAt(modelRow, 2)
                + "\nBook: " + model.getValueAt(modelRow, 3)
                + "\nIssue Date: " + model.getValueAt(modelRow, 4)
                + "\nDue Date: " + model.getValueAt(modelRow, 5)
                + "\nOverdue days: " + model.getValueAt(modelRow, 6)
                + "\nFine: " + model.getValueAt(modelRow, 7);
        if (JOptionPane.showConfirmDialog(this, confirmation, "Confirm Return",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            double fine = new ReturnService().returnBook(borrowId);
            UITheme.showSuccess(this, fine > 0
                    ? String.format("Book returned successfully. Late fine: $%.2f", fine)
                    : "Book returned successfully.");
            refresh();
            afterReturn.run();
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private final class ActionButtonRenderer extends JButton
            implements TableCellRenderer {
        private ActionButtonRenderer() {
            super("Return");
            setForeground(UITheme.ROYAL);
            setBackground(Color.WHITE);
            setOpaque(true);
            setFont(new Font("Segoe UI Semibold", Font.BOLD, 12));
            setFocusPainted(false);
        }

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value,
                                                       boolean selected, boolean focused,
                                                       int row, int column) {
            return this;
        }
    }

    private final class ActionButtonEditor extends AbstractCellEditor
            implements TableCellEditor, ActionListener {
        private final JButton button = UITheme.primaryButton("Return");
        private int modelRow;

        private ActionButtonEditor() {
            button.addActionListener(this);
        }

        @Override
        public Component getTableCellEditorComponent(JTable source, Object value,
                                                     boolean selected, int row,
                                                     int column) {
            modelRow = source.convertRowIndexToModel(row);
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return "Return";
        }

        @Override
        public void actionPerformed(ActionEvent event) {
            int selectedModelRow = modelRow;
            fireEditingStopped();
            returnSelected(selectedModelRow);
        }
    }
}
