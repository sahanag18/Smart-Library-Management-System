package ui.panels;

import exception.LibraryException;
import model.BorrowRecord;
import service.BorrowService;
import service.ReturnService;
import ui.UITheme;
import util.DateUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.Locale;

public class ReturnBookPanel extends JPanel {
    private final JTextField searchField = new JTextField();
    private final Runnable afterReturn;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Borrow ID", "Student ID", "Student Name", "Book ID",
                    "Book Title", "Issue Date", "Due Date", "Return Date",
                    "Status", "Days Remaining", "Fine"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final DefaultTableModel historyModel = new DefaultTableModel(
            new Object[]{"Borrow ID", "Student Name", "Student ID", "Book Title",
                    "Issue Date", "Due Date", "Return Date", "Days Overdue",
                    "Fine Amount", "Final Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JTable historyTable = new JTable(historyModel);
    private final JComboBox<String> filter =
            new JComboBox<>(new String[]{"All Active Borrowings", "Due Soon",
                    "Due Today", "Overdue", "Returned History"});
    private final JLabel activeCount = new JLabel("0");
    private final JLabel overdueCount = new JLabel("0");
    private final JLabel dueTodayCount = new JLabel("0");
    private final JLabel returnedTodayCount = new JLabel("0");
    private final JTextArea details = new JTextArea(7, 36);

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
        header.add(UITheme.titleLabel("Return a Book"));
        header.add(Box.createVerticalStrut(4));
        header.add(UITheme.subtitleLabel(
                "Manage active borrowing records and process book returns."));
        add(header, BorderLayout.NORTH);

        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JButton returnButton = UITheme.primaryButton("Return Selected Book");
        JButton refreshButton = UITheme.secondaryButton("Refresh");
        JButton clearButton = UITheme.secondaryButton("Clear Search");
        searchField.setPreferredSize(new Dimension(270, 36));
        searchField.setToolTipText(
                "Search by student name, student ID, book title, or borrow ID");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        top.setOpaque(false);
        top.add(searchField);
        top.add(filter);
        top.add(refreshButton);
        top.add(clearButton);
        top.add(returnButton);
        card.add(top, BorderLayout.NORTH);

        JPanel stats = new JPanel(new GridLayout(1, 4, 10, 10));
        stats.setOpaque(false);
        stats.add(statCard("Total Active Borrowings", activeCount, UITheme.ROYAL));
        stats.add(statCard("Overdue Borrowings", overdueCount, UITheme.RED));
        stats.add(statCard("Books Due Today", dueTodayCount, UITheme.ORANGE));
        stats.add(statCard("Books Returned Today", returnedTodayCount, UITheme.GREEN));
        card.add(stats, BorderLayout.CENTER);

        UITheme.styleTable(table);
        UITheme.styleTable(historyTable);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Active Borrowings", new JScrollPane(table));
        tabs.addTab("Return History", new JScrollPane(historyTable));
        tabs.addChangeListener(event -> {
            if (tabs.getSelectedIndex() == 1
                    && "Returned History".equals(filter.getSelectedItem())) {
                refresh();
            }
        });

        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JPanel detailCard = UITheme.card(12);
        detailCard.setLayout(new BorderLayout(8, 8));
        detailCard.add(UITheme.subtitleLabel("Selected borrowing details"),
                BorderLayout.NORTH);
        detailCard.add(new JScrollPane(details), BorderLayout.CENTER);
        detailCard.setPreferredSize(new Dimension(0, 145));

        JPanel lower = new JPanel(new BorderLayout(10, 10));
        lower.setOpaque(false);
        lower.add(tabs, BorderLayout.CENTER);
        lower.add(detailCard, BorderLayout.SOUTH);
        card.add(lower, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);

        returnButton.addActionListener(event -> returnSelected());
        searchField.addActionListener(event -> refresh());
        clearButton.addActionListener(event -> {
            searchField.setText("");
            filter.setSelectedIndex(0);
            refresh();
        });
        refreshButton.addActionListener(event -> {
            refresh();
        });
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
        panel.setLayout(new BorderLayout());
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
            for (BorrowRecord record : new BorrowService().findAll()) {
                boolean borrowed = "BORROWED".equals(record.getStatus());
                boolean returned = "RETURNED".equals(record.getStatus());
                if (borrowed) {
                    active++;
                    if (record.getDueDate().isBefore(today)) {
                        overdue++;
                    }
                    if (record.getDueDate().isEqual(today)) {
                        dueToday++;
                    }
                }
                if (returned && record.getReturnDate() != null
                        && record.getReturnDate().isEqual(today)) {
                    returnedToday++;
                }
                if (returned) {
                    long daysOverdue = record.getDueDate() == null
                            || record.getReturnDate() == null
                            ? 0 : DateUtil.overdueDays(
                                    record.getDueDate(), record.getReturnDate());
                    if (!term.isEmpty()
                            && !String.valueOf(record.getId()).contains(term)
                            && !String.valueOf(record.getStudentId()).contains(term)
                            && !record.getStudentName().toLowerCase(Locale.ROOT).contains(term)
                            && !record.getBookTitle().toLowerCase(Locale.ROOT).contains(term)) {
                    } else {
                    historyModel.addRow(new Object[]{
                            record.getId(), record.getStudentName(), record.getStudentId(),
                            record.getBookTitle(),
                            record.getIssueDate(), record.getDueDate(),
                            record.getReturnDate(), daysOverdue,
                            String.format("$%.2f", record.getFineAmount()), "Returned"
                    });
                    }
                }
                if (!borrowed) {
                    continue;
                }
                if (!term.isEmpty()
                        && !String.valueOf(record.getStudentId()).contains(term)
                        && !String.valueOf(record.getId()).contains(term)
                        && !record.getStudentName().toLowerCase(Locale.ROOT).contains(term)
                        && !record.getBookTitle().toLowerCase(Locale.ROOT).contains(term)
                        && !String.valueOf(record.getBookId()).contains(term)) {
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
                if ("Returned History".equals(selectedFilter)) {
                    continue;
                }
                long remaining = java.time.temporal.ChronoUnit.DAYS.between(
                        today, record.getDueDate());
                double fine = record.getDueDate().isBefore(today)
                        ? DateUtil.overdueDays(record.getDueDate(), today)
                                * ReturnService.FINE_PER_OVERDUE_DAY
                        : 0;
                model.addRow(new Object[]{
                        record.getId(), record.getStudentId(), record.getStudentName(),
                        record.getBookId(), record.getBookTitle(), record.getIssueDate(),
                        record.getDueDate(), "", status,
                        remaining >= 0 ? remaining : "Overdue " + Math.abs(remaining),
                        String.format("$%.2f", fine)
                });
            }
            activeCount.setText(String.valueOf(active));
            overdueCount.setText(String.valueOf(overdue));
            dueTodayCount.setText(String.valueOf(dueToday));
            returnedTodayCount.setText(String.valueOf(returnedToday));
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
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
        int row = table.getSelectedRow();
        if (row < 0) {
            details.setText("");
            return;
        }
        String text = "Borrow ID: " + model.getValueAt(row, 0)
                + "\nStudent: " + model.getValueAt(row, 2)
                + " (ID " + model.getValueAt(row, 1) + ")"
                + "\nBook: " + model.getValueAt(row, 4)
                + " (ID " + model.getValueAt(row, 3) + ")"
                + "\nIssue Date: " + model.getValueAt(row, 5)
                + "\nDue Date: " + model.getValueAt(row, 6)
                + "\nStatus: " + model.getValueAt(row, 8)
                + "\nFine: " + model.getValueAt(row, 10);
        details.setText(text);
    }

    private void returnSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showError(this, "Select a borrowing record.");
            return;
        }
        int borrowId = Integer.parseInt(model.getValueAt(row, 0).toString());
        String studentName = model.getValueAt(row, 2).toString();
        String bookTitle = model.getValueAt(row, 4).toString();
        String status = model.getValueAt(row, 8).toString();
        String issueDate = model.getValueAt(row, 5).toString();
        String dueDate = model.getValueAt(row, 6).toString();
        String confirmation = "Return this book?\n\n"
                + "Student: " + studentName
                + "\nBook: " + bookTitle
                + "\nIssue Date: " + issueDate
                + "\nDue Date: " + dueDate
                + "\nStatus: " + status;
        if ("Overdue".equals(status)) {
            confirmation += "\nFine: " + model.getValueAt(row, 10);
        }
        int result = JOptionPane.showConfirmDialog(
                this,
                confirmation,
                "Confirm Return",
                JOptionPane.YES_NO_OPTION);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            double fine = new ReturnService().returnBook(borrowId);
            if (fine > 0) {
                UITheme.showSuccess(this,
                        String.format("Book returned successfully. Late fine: $%.2f", fine));
            } else {
                UITheme.showSuccess(this, "Book returned successfully.");
            }
            refresh();
            afterReturn.run();
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }
}
