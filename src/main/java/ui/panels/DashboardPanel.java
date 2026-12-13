package ui.panels;

import dao.BookDAO;
import dao.BorrowDAO;
import model.Book;
import model.BorrowRecord;
import service.ReportService;
import service.ReturnService;
import ui.UITheme;
import util.DateUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class DashboardPanel extends JPanel {
    private final JPanel cards = new JPanel(new GridLayout(2, 3, 12, 12));
    private final DefaultTableModel recentTransactions = readOnlyModel(
            "Student", "Book", "Issue Date", "Due Date", "Status");
    private final DefaultTableModel overdue = readOnlyModel(
            "Student", "Book", "Due Date", "Overdue Days", "Fine");
    private final DefaultTableModel catalogue = readOnlyModel(
            "Category", "Titles", "Total Copies", "Available Copies");
    private final JLabel notice = new JLabel();

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setOpaque(false);
        JPanel welcome = new JPanel();
        welcome.setOpaque(false);
        welcome.setLayout(new BoxLayout(welcome, BoxLayout.Y_AXIS));
        welcome.add(UITheme.titleLabel("Welcome, Admin"));
        welcome.add(Box.createVerticalStrut(4));
        welcome.add(UITheme.subtitleLabel(
                "Your library operations and catalogue at a glance."));
        header.add(welcome, BorderLayout.WEST);
        JPanel context = new JPanel();
        context.setOpaque(false);
        context.setLayout(new BoxLayout(context, BoxLayout.Y_AXIS));
        JLabel date = new JLabel(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        date.setForeground(UITheme.TEXT);
        date.setAlignmentX(Component.RIGHT_ALIGNMENT);
        notice.setForeground(UITheme.ROYAL);
        notice.setAlignmentX(Component.RIGHT_ALIGNMENT);
        context.add(date);
        context.add(Box.createVerticalStrut(5));
        context.add(notice);
        header.add(context, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel sections = new JPanel();
        sections.setOpaque(false);
        sections.setLayout(new BoxLayout(sections, BoxLayout.Y_AXIS));
        cards.setOpaque(false);
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 228));
        sections.add(cards);
        sections.add(Box.createVerticalStrut(14));

        JPanel activityRow = new JPanel(new GridLayout(1, 2, 12, 12));
        activityRow.setOpaque(false);
        activityRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        activityRow.setPreferredSize(new Dimension(900, 290));
        activityRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 290));
        activityRow.add(tableCard("Recent Library Activities", recentTransactions));
        activityRow.add(tableCard("Overdue Books", overdue));
        sections.add(activityRow);
        sections.add(Box.createVerticalStrut(14));
        JPanel catalogueCard = tableCard("Catalogue Overview · Category Availability",
                catalogue);
        catalogueCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        catalogueCard.setPreferredSize(new Dimension(900, 260));
        catalogueCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 260));
        sections.add(catalogueCard);

        JScrollPane scroll = new JScrollPane(sections);
        scroll.setBorder(null);
        scroll.getViewport().setBackground(UITheme.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
        refresh();
    }

    public final void refresh() {
        cards.removeAll();
        recentTransactions.setRowCount(0);
        overdue.setRowCount(0);
        catalogue.setRowCount(0);
        try {
            ReportService reports = new ReportService();
            Map<String, Object> summary = reports.getDashboardSummary();
            cards.add(summaryCard("Total Books", summary.get("Total Books").toString(),
                    UITheme.ROYAL, "Catalogue copies"));
            cards.add(summaryCard("Available Books", summary.get("Available Books").toString(),
                    UITheme.GREEN, "Ready to borrow"));
            cards.add(summaryCard("Currently Issued", summary.get("Issued Books").toString(),
                    UITheme.ORANGE, "Active borrowings"));
            cards.add(summaryCard("Registered Students",
                    summary.get("Registered Students").toString(),
                    UITheme.NAVY, "Library members"));
            cards.add(summaryCard("Overdue Books", summary.get("Overdue Books").toString(),
                    UITheme.RED, "Require attention"));
            cards.add(summaryCard("Fine Collection",
                    String.format("$%.2f", summary.get("Collected Fines")),
                    UITheme.GREEN, "Paid fines"));

            List<BorrowRecord> records = new BorrowDAO().findAll();
            LocalDate today = LocalDate.now();
            double finePerDay = new ReturnService().getFinePerOverdueDay();
            int overdueCount = 0;
            for (BorrowRecord record : records) {
                if (recentTransactions.getRowCount() < 8) {
                    recentTransactions.addRow(new Object[]{
                            record.getStudentName(), record.getBookTitle(),
                            record.getIssueDate(), record.getDueDate(),
                            "RETURNED".equals(record.getStatus()) ? "Returned" : "Borrowed"
                    });
                }
                if ("BORROWED".equals(record.getStatus())
                        && record.getDueDate() != null
                        && record.getDueDate().isBefore(today)) {
                    long overdueDays = DateUtil.overdueDays(record.getDueDate(), today);
                    overdue.addRow(new Object[]{
                            record.getStudentName(), record.getBookTitle(),
                            record.getDueDate(), overdueDays,
                            String.format("$%.2f", overdueDays * finePerDay)
                    });
                    overdueCount++;
                }
            }
            for (ReportService.CategorySummary category : reports.getCategoryAvailability()) {
                catalogue.addRow(new Object[]{
                        category.category(), category.titles(),
                        category.totalCopies(), category.availableCopies()
                });
            }
            notice.setText(overdueCount == 0
                    ? "●  No overdue books"
                    : "●  " + overdueCount + " overdue notification"
                            + (overdueCount == 1 ? "" : "s"));
            notice.setForeground(overdueCount == 0 ? UITheme.GREEN : UITheme.RED);
        } catch (Exception ex) {
            cards.removeAll();
            cards.add(summaryCard("Dashboard", "Unavailable", UITheme.RED,
                    "Could not load library data"));
            notice.setText("Library data could not be refreshed.");
            notice.setForeground(UITheme.RED);
            UITheme.showError(this, "Could not load dashboard data: " + ex.getMessage());
        }
        cards.revalidate();
        cards.repaint();
        revalidate();
        repaint();
    }

    private JPanel summaryCard(String name, String value, Color color, String detail) {
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(0, 8));
        JLabel label = new JLabel(name);
        label.setForeground(UITheme.MUTED);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 25));
        number.setForeground(color);
        JLabel caption = new JLabel(detail);
        caption.setForeground(UITheme.MUTED);
        caption.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        card.add(label, BorderLayout.NORTH);
        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.add(number);
        center.add(Box.createVerticalStrut(4));
        center.add(caption);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private JPanel tableCard(String title, DefaultTableModel model) {
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(0, 8));
        JLabel heading = new JLabel(title);
        heading.setFont(new Font("Segoe UI Semibold", Font.BOLD, 15));
        heading.setForeground(UITheme.TEXT);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        table.setAutoCreateRowSorter(true);
        card.add(heading, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private static DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }
}
