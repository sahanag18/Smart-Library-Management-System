package ui;

import model.Student;
import model.User;
import service.BorrowService;
import service.FineService;
import dao.BookDAO;
import model.BorrowRecord;
import model.Book;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class StudentDashboard extends JFrame {
    private final CardLayout layout = new CardLayout();
    private final JPanel content = new JPanel(layout);
    private final Student student;

    public StudentDashboard(User user, Student student) {
        super("Smart Library - Student");
        if (user == null || user.getRole() != model.UserRole.STUDENT
                || student == null) {
            throw new IllegalArgumentException(
                    "Student access is required.");
        }
        this.student = student;
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(1000, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(createSidebar(), BorderLayout.WEST);

        content.setBackground(UITheme.BACKGROUND);
        content.setBorder(new EmptyBorder(18, 20, 18, 20));
        content.add(createDashboard(), "Dashboard");
        content.add(createBrowsePanel(), "Browse Books");
        content.add(createBrowsePanel(), "Search Books");
        content.add(createBorrowedPanel(), "My Borrowed Books");
        content.add(createHistoryPanel(), "Borrowing History");
        content.add(createProfilePanel(), "My Profile");
        add(content, BorderLayout.CENTER);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(210, 0));
        sidebar.setBackground(UITheme.NAVY);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(20, 12, 20, 12));
        JLabel brand = new JLabel("  SL  Student Portal");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brand.setBorder(new EmptyBorder(0, 4, 24, 4));
        sidebar.add(brand);

        String[] items = {
                "Dashboard", "Browse Books", "Search Books", "My Borrowed Books",
                "Borrowing History", "My Profile", "Logout"
        };
        for (String item : items) {
            JButton button = new JButton(item);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(186, 42));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setContentAreaFilled(false);
            button.setForeground(new Color(215, 225, 238));
            button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            if ("Logout".equals(item)) {
                button.addActionListener(event -> {
                    dispose();
                    new LoginFrame().setVisible(true);
                });
            } else {
                button.addActionListener(event -> layout.show(content, item));
            }
            sidebar.add(button);
            sidebar.add(Box.createVerticalStrut(4));
        }
        return sidebar;
    }

    private JPanel createDashboard() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(UITheme.BACKGROUND);
        JLabel title = UITheme.titleLabel("Welcome, " + student.getFullName());
        panel.add(title, BorderLayout.NORTH);
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 12));
        cards.setOpaque(false);
        try {
            int available = new BookDAO().countAvailable();
            List<BorrowRecord> records = new BorrowService().findByStudent(student.getId());
            long borrowed = records.stream().filter(r -> "BORROWED".equals(r.getStatus())).count();
            long overdue = records.stream()
                    .filter(r -> "BORROWED".equals(r.getStatus())
                            && r.getDueDate() != null
                            && r.getDueDate().isBefore(LocalDate.now()))
                    .count();
            double fines = new FineService().findAll().stream()
                    .filter(f -> f.getStudentId() == student.getId()
                            && "PENDING".equals(f.getStatus()))
                    .mapToDouble(f -> f.getAmount()).sum();
            cards.add(statCard("Available Books", String.valueOf(available), UITheme.GREEN));
            cards.add(statCard("Borrowed", String.valueOf(borrowed), UITheme.ROYAL));
            cards.add(statCard("Overdue", String.valueOf(overdue), UITheme.ORANGE));
            cards.add(statCard("Outstanding Fines", String.format("$%.2f", fines), UITheme.RED));
        } catch (Exception ex) {
            cards.add(statCard("Status", "Database unavailable", UITheme.RED));
        }
        panel.add(cards, BorderLayout.CENTER);
        return panel;
    }

    private JPanel statCard(String label, String value, Color color) {
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        JLabel name = new JLabel(label);
        name.setForeground(UITheme.MUTED);
        JLabel number = new JLabel(value);
        number.setFont(new Font("Segoe UI", Font.BOLD, 24));
        number.setForeground(color);
        card.add(name, BorderLayout.NORTH);
        card.add(number, BorderLayout.SOUTH);
        return card;
    }

    private JPanel createBrowsePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Browse Books"), BorderLayout.NORTH);
        JTextField searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(260, 36));
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Title", "Author", "Category", "Available"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JButton refresh = UITheme.primaryButton("Refresh");
        JButton search = UITheme.primaryButton("Search");
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField);
        toolbar.add(search);
        toolbar.add(refresh);
        JPanel tableCard = UITheme.card(14);
        tableCard.setLayout(new BorderLayout());
        tableCard.add(toolbar, BorderLayout.NORTH);
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(tableCard, BorderLayout.CENTER);
        Runnable loadBooks = () -> {
            model.setRowCount(0);
            try {
                String term = searchField.getText().trim().toLowerCase();
                for (Book book : new dao.BookDAO().findAll()) {
                    if (!term.isEmpty()
                            && !book.getTitle().toLowerCase().contains(term)
                            && !book.getAuthor().toLowerCase().contains(term)
                            && !book.getCategory().toLowerCase().contains(term)
                            && !book.getIsbn().toLowerCase().contains(term)) {
                        continue;
                    }
                    model.addRow(new Object[]{
                            book.getId(), book.getTitle(), book.getAuthor(),
                            book.getCategory(), book.getAvailableQuantity()
                    });
                }
            } catch (Exception ex) {
                UITheme.showError(panel, "Could not load books.");
            }
        };
        refresh.addActionListener(event -> loadBooks.run());
        search.addActionListener(event -> loadBooks.run());
        searchField.addActionListener(event -> loadBooks.run());
        loadBooks.run();
        return panel;
    }

    private JPanel createBorrowedPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("My Borrowed Books"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Transaction", "Book", "Issue Date", "Due Date", "Status"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        JButton refresh = UITheme.primaryButton("Refresh");
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        toolbar.setOpaque(false);
        toolbar.add(refresh);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        loadBorrowHistory(model, true);
        refresh.addActionListener(event -> loadBorrowHistory(model, true));
        return panel;
    }

    private JPanel createHistoryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Borrowing History"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Transaction", "Book", "Issue Date", "Due Date", "Return Date", "Fine"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        JButton refresh = UITheme.primaryButton("Refresh");
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        toolbar.setOpaque(false);
        toolbar.add(refresh);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        loadBorrowHistory(model, false);
        refresh.addActionListener(event -> loadBorrowHistory(model, false));
        return panel;
    }

    private void loadBorrowHistory(DefaultTableModel model, boolean borrowedOnly) {
        model.setRowCount(0);
        try {
            for (BorrowRecord record : new BorrowService().findByStudent(student.getId())) {
                if (borrowedOnly && !"BORROWED".equals(record.getStatus())) {
                    continue;
                }
                if (model.getColumnCount() == 5) {
                    model.addRow(new Object[]{
                            record.getId(), record.getBookTitle(), record.getIssueDate(),
                            record.getDueDate(), record.getStatus()
                    });
                } else {
                    model.addRow(new Object[]{
                            record.getId(), record.getBookTitle(), record.getIssueDate(),
                            record.getDueDate(), record.getReturnDate(),
                            String.format("$%.2f", record.getFineAmount())
                    });
                }
            }
        } catch (Exception ex) {
            UITheme.showError(this, "Could not load borrowing history.");
        }
    }

    private JPanel createProfilePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("My Profile"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new GridLayout(0, 2, 12, 12));
        card.add(new JLabel("Student ID"));
        card.add(new JLabel(String.valueOf(student.getId())));
        card.add(new JLabel("Full Name"));
        card.add(new JLabel(student.getFullName()));
        card.add(new JLabel("Email"));
        card.add(new JLabel(student.getEmail()));
        card.add(new JLabel("Phone"));
        card.add(new JLabel(student.getPhone()));
        card.add(new JLabel("Department"));
        card.add(new JLabel(student.getDepartment()));
        card.add(new JLabel("Username"));
        card.add(new JLabel(student.getUsername()));
        card.add(new JLabel("Eligible"));
        card.add(new JLabel(student.isEligible() ? "Yes" : "No"));
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }
}
