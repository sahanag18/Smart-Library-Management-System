package ui.panels;

import dao.BookDAO;
import dao.BorrowDAO;
import model.Book;
import model.BorrowRecord;
import service.ReportService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.Map;

public class DashboardPanel extends JPanel {
    private final JPanel cards = new JPanel(new GridLayout(1, 4, 14, 14));
    private final DefaultTableModel recentBooks =
            new DefaultTableModel(new Object[]{"Book", "Author", "Category", "Available"}, 0);
    private final DefaultTableModel recentTransactions =
            new DefaultTableModel(new Object[]{"Student", "Book", "Status", "Due Date"}, 0);
    private final DefaultTableModel overdue =
            new DefaultTableModel(new Object[]{"Student", "Book", "Due Date", "Status"}, 0);

    public DashboardPanel() {
        setLayout(new BorderLayout(0, 16));
        setBackground(UITheme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(UITheme.titleLabel("Library Overview"), BorderLayout.WEST);
        JLabel date = new JLabel(LocalDate.now().format(
                java.time.format.DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        date.setForeground(UITheme.MUTED);
        header.add(date, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(14, 14));
        center.setOpaque(false);
        cards.setOpaque(false);
        center.add(cards, BorderLayout.NORTH);

        JPanel tables = new JPanel(new GridLayout(1, 2, 14, 14));
        tables.setOpaque(false);
        tables.add(tableCard("Recently Added Books", recentBooks));
        tables.add(tableCard("Recent Transactions", recentTransactions));

        JPanel lower = new JPanel(new GridLayout(1, 2, 14, 14));
        lower.setOpaque(false);
        lower.add(tableCard("Overdue Books", overdue));
        lower.add(categoryCard());
        center.add(tables, BorderLayout.CENTER);
        center.add(lower, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        refresh();
    }

    public final void refresh() {
        cards.removeAll();
        try {
            Map<String, Object> summary = new ReportService().getDashboardSummary();
            cards.add(summaryCard("Total Books", summary.get("Total Books").toString(), UITheme.ROYAL));
            cards.add(summaryCard("Available Books", summary.get("Available Books").toString(), UITheme.GREEN));
            cards.add(summaryCard("Issued Books", summary.get("Issued Books").toString(), UITheme.ORANGE));
            cards.add(summaryCard("Registered Students", summary.get("Registered Students").toString(), UITheme.NAVY));

            recentBooks.setRowCount(0);
            for (Book book : new BookDAO().findAll()) {
                recentBooks.addRow(new Object[]{
                        book.getTitle(), book.getAuthor(), book.getCategory(),
                        book.getAvailableQuantity()
                });
                if (recentBooks.getRowCount() >= 5) {
                    break;
                }
            }

            recentTransactions.setRowCount(0);
            overdue.setRowCount(0);
            for (BorrowRecord record : new BorrowDAO().findAll()) {
                recentTransactions.addRow(new Object[]{
                        record.getStudentName(), record.getBookTitle(), record.getStatus(),
                        record.getDueDate()
                });
                if ("BORROWED".equals(record.getStatus())
                        && record.getDueDate() != null
                        && record.getDueDate().isBefore(LocalDate.now())) {
                    overdue.addRow(new Object[]{
                            record.getStudentName(), record.getBookTitle(),
                            record.getDueDate(), "Overdue"
                    });
                }
                if (recentTransactions.getRowCount() >= 8) {
                    break;
                }
            }
        } catch (Exception ex) {
            cards.removeAll();
            cards.add(summaryCard("Database", "Unavailable", UITheme.RED));
        }
        cards.revalidate();
        cards.repaint();
        revalidate();
        repaint();
    }

    private JPanel summaryCard(String name, String value, Color color) {
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        JLabel label = new JLabel(name);
        label.setForeground(UITheme.MUTED);
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 28));
        number.setForeground(color);
        card.add(label, BorderLayout.NORTH);
        card.add(number, BorderLayout.SOUTH);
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
        card.add(heading, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(0, 190));
        return card;
    }

    private JPanel categoryCard() {
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        JLabel heading = new JLabel("Book Categories");
        heading.setFont(new Font("Segoe UI Semibold", Font.BOLD, 15));
        heading.setForeground(UITheme.TEXT);
        JPanel chart = new JPanel();
        chart.setOpaque(false);
        chart.setLayout(new BoxLayout(chart, BoxLayout.Y_AXIS));
        try {
            java.util.Map<String, Integer> categories =
                    new ReportService().getCategoryCounts();
            if (categories.isEmpty()) {
                chart.add(new JLabel("No categories available"));
            } else {
                for (java.util.Map.Entry<String, Integer> entry :
                        categories.entrySet()) {
                    JLabel line = new JLabel(
                            entry.getKey() + ": " + entry.getValue());
                    line.setForeground(UITheme.MUTED);
                    chart.add(line);
                }
            }
        } catch (Exception ex) {
            chart.add(new JLabel("Category data unavailable"));
        }
        card.add(heading, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        card.setPreferredSize(new Dimension(0, 190));
        return card;
    }
}
