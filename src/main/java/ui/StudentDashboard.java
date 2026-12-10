package ui;

import model.Student;
import model.User;
import service.BorrowService;
import service.FineService;
import service.ReturnService;
import dao.BookDAO;
import dao.DigitalResourceDAO;
import dao.NotificationDAO;
import dao.PurchaseCatalogueDAO;
import dao.ReservationDAO;
import model.BorrowRecord;
import model.Book;
import util.DateUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.Desktop;
import java.net.URI;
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
        content.add(createBrowsePanel("Browse Books"), "Browse Books");
        content.add(createBrowsePanel("Search Books"), "Search Books");
        content.add(createBorrowedPanel(), "My Borrowed Books");
        content.add(createHistoryPanel(), "Borrowing History");
        content.add(createReservationsPanel(), "My Reservations");
        content.add(createDigitalLibraryPanel(), "Digital Library");
        content.add(createPurchasePanel(), "Purchase Books");
        content.add(createNotificationsPanel(), "Notifications");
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
                "Borrowing History", "My Reservations", "Digital Library",
                "Purchase Books", "Notifications", "My Profile", "Logout"
        };
        String[] icons = {
                "D", "B", "S", "M", "H", "R",
                "E", "P", "N", "U", "X"
        };
        for (int index = 0; index < items.length; index++) {
            String item = items[index];
            JButton button = UITheme.navigationButton(icons[index], item, event -> {
            if ("Logout".equals(item)) {
                    dispose();
                    new LoginFrame().setVisible(true);
            } else {
                    layout.show(content, item);
            }
            });
            sidebar.add(button);
            sidebar.add(Box.createVerticalStrut(4));
        }
        return sidebar;
    }

    private JPanel createDashboard() {
        JPanel panel = new JPanel(new BorderLayout(14, 14));
        panel.setBackground(UITheme.BACKGROUND);
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(UITheme.titleLabel("Welcome, " + student.getFullName()));
        header.add(Box.createVerticalStrut(4));
        header.add(UITheme.subtitleLabel(
                "Your engineering library at a glance. Find, borrow and learn."));
        panel.add(header, BorderLayout.NORTH);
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

    private JPanel createBrowsePanel(String title) {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel(title), BorderLayout.NORTH);
        JTextField searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(260, 36));
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Cover", "ID", "Title", "Author", "Category", "Available"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        table.getColumnModel().getColumn(0).setPreferredWidth(64);
        table.getColumnModel().getColumn(0).setCellRenderer(UITheme.bookCoverRenderer());
        JButton refresh = UITheme.primaryButton("Refresh");
        JButton search = UITheme.primaryButton("Search");
        JButton borrow = UITheme.primaryButton("Borrow");
        JButton reserve = new JButton("Reserve");
        reserve.setFocusPainted(false);
        reserve.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(searchField);
        toolbar.add(search);
        toolbar.add(refresh);
        toolbar.add(borrow);
        toolbar.add(reserve);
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
                            book.getTitle(), book.getId(), book.getTitle(), book.getAuthor(),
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
        borrow.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                UITheme.showError(panel, "Select a book first.");
                return;
            }
            int bookId = (Integer) model.getValueAt(row, 1);
            int available = (Integer) model.getValueAt(row, 5);
            if (available < 1) {
                UITheme.showError(panel, "This book is currently unavailable.");
                return;
            }
            if (JOptionPane.showConfirmDialog(panel,
                    "Borrow \"" + model.getValueAt(row, 2) + "\"?",
                    "Confirm Borrow",
                    JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
                return;
            }
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() throws Exception {
                    new BorrowService().issueBook(student.getId(), bookId);
                    return null;
                }
                @Override
                protected void done() {
                    try {
                        get();
                        UITheme.showSuccess(panel, "Book borrowed successfully.");
                        loadBooks.run();
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                        UITheme.showError(panel,
                                cause.getMessage() == null
                                        ? "Could not borrow the book."
                                        : cause.getMessage());
                    }
                }
            };
            worker.execute();
        });
        reserve.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                UITheme.showError(panel, "Select a book first.");
                return;
            }
            int bookId = (Integer) model.getValueAt(row, 1);
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() throws Exception {
                    new ReservationDAO().reserve(student.getId(), bookId);
                    return null;
                }
                @Override
                protected void done() {
                    try {
                        get();
                        UITheme.showSuccess(panel, "Reservation created.");
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                        UITheme.showError(panel,
                                cause.getMessage() == null
                                        ? "Could not create the reservation."
                                        : cause.getMessage());
                    }
                }
            };
            worker.execute();
        });
        loadBooks.run();
        return panel;
    }

    private JPanel createBorrowedPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("My Borrowed Books"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Borrow ID", "Book", "Author", "Issue Date",
                        "Due Date", "Days Remaining", "Status", "Overdue Days",
                        "Fine Amount"}, 0);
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
                if (model.getColumnCount() == 9) {
                    long remaining = record.getDueDate() == null
                            ? 0 : java.time.temporal.ChronoUnit.DAYS.between(
                                    LocalDate.now(), record.getDueDate());
                    long overdue = record.getDueDate() == null
                            ? 0 : DateUtil.overdueDays(record.getDueDate());
                    String status = "Returned".equalsIgnoreCase(record.getStatus())
                            ? "Returned"
                            : record.getDueDate().isBefore(LocalDate.now())
                                    ? "Overdue"
                                    : record.getDueDate().isEqual(LocalDate.now())
                                            ? "Due Today"
                                            : remaining <= 3 ? "Due Soon" : "Borrowed";
                    double projectedFine = overdue * ReturnService.FINE_PER_OVERDUE_DAY;
                    model.addRow(new Object[]{
                            record.getId(), record.getBookTitle(), "",
                            record.getIssueDate(), record.getDueDate(),
                            remaining >= 0 ? remaining : 0, status,
                            overdue, String.format("$%.2f",
                                    record.getFineAmount() > 0
                                            ? record.getFineAmount() : projectedFine)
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

    private JPanel createReservationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("My Reservations"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Book", "Author", "Reserved", "Status"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JButton cancel = UITheme.primaryButton("Cancel Reservation");
        JButton refresh = new JButton("Refresh");
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        toolbar.setOpaque(false);
        toolbar.add(refresh);
        toolbar.add(cancel);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);

        Runnable load = () -> {
            model.setRowCount(0);
            try {
                List<ReservationDAO.ReservationRow> rows =
                        new ReservationDAO().findByStudent(student.getId());
                for (ReservationDAO.ReservationRow row : rows) {
                    model.addRow(new Object[]{
                            row.id(), row.title(), row.author(),
                            row.reservationDate(), row.status()
                    });
                }
                if (rows.isEmpty()) {
                    model.addRow(new Object[]{
                            "", "You don't have any active reservations.", "", "", ""
                    });
                }
            } catch (Exception ex) {
                UITheme.showError(panel, "Could not load reservations.");
            }
        };
        refresh.addActionListener(event -> load.run());
        cancel.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0 || model.getValueAt(row, 0).toString().isBlank()) {
                UITheme.showError(panel, "Select a reservation first.");
                return;
            }
            int reservationId = (Integer) model.getValueAt(row, 0);
            if (JOptionPane.showConfirmDialog(panel,
                    "Cancel this reservation?",
                    "Confirm Cancellation",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                SwingWorker<Void, Void> worker = new SwingWorker<>() {
                    @Override
                    protected Void doInBackground() throws Exception {
                        new ReservationDAO().cancel(reservationId, student.getId());
                        return null;
                    }
                    @Override
                    protected void done() {
                        try {
                            get();
                            UITheme.showSuccess(panel, "Reservation cancelled.");
                            load.run();
                        } catch (Exception ex) {
                            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                            UITheme.showError(panel, cause.getMessage());
                        }
                    }
                };
                worker.execute();
            }
        });
        load.run();
        return panel;
    }

    private JPanel createDigitalLibraryPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Digital Library"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Title", "Author", "Category", "Language"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        JButton open = UITheme.primaryButton("Open Authorized Resource");
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(open, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);

        try {
            for (DigitalResourceDAO.DigitalResource resource :
                    new DigitalResourceDAO().findActive()) {
                model.addRow(new Object[]{
                        resource.id(), resource.title(), resource.author(),
                        resource.category(), resource.language()
                });
            }
        } catch (Exception ex) {
            UITheme.showError(panel, "Could not load authorized digital resources.");
        }
        open.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                UITheme.showError(panel, "Select a digital resource.");
                return;
            }
            int resourceId = (Integer) model.getValueAt(row, 0);
            try {
                DigitalResourceDAO.DigitalResource resource =
                        new DigitalResourceDAO().findActive().stream()
                                .filter(item -> item.id() == resourceId)
                                .findFirst()
                                .orElseThrow(() -> new Exception("Resource is unavailable."));
                openBrowser(panel, resource.resourceUrl());
            } catch (Exception ex) {
                UITheme.showError(panel, ex.getMessage());
            }
        });
        return panel;
    }

    private JPanel createPurchasePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Purchase Books"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Title", "Author", "Category", "Price"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        table.getColumnModel().getColumn(0).setMinWidth(0);
        table.getColumnModel().getColumn(0).setMaxWidth(0);
        JButton open = UITheme.primaryButton("Open Store");
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(open, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);

        try {
            for (PurchaseCatalogueDAO.PurchaseItem item :
                    new PurchaseCatalogueDAO().findActive()) {
                model.addRow(new Object[]{
                        item.id(), item.title(), item.author(),
                        item.category(), item.priceText()
                });
            }
        } catch (Exception ex) {
            UITheme.showError(panel, "Could not load the purchase catalogue.");
        }
        open.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0) {
                UITheme.showError(panel, "Select a book first.");
                return;
            }
            int itemId = (Integer) model.getValueAt(row, 0);
            try {
                PurchaseCatalogueDAO.PurchaseItem item =
                        new PurchaseCatalogueDAO().findActive().stream()
                                .filter(entry -> entry.id() == itemId)
                                .findFirst()
                                .orElseThrow(() -> new Exception("Catalogue item is unavailable."));
                new PurchaseCatalogueDAO().recordPurchase(student.getId(), item.id());
                openBrowser(panel, item.purchaseUrl());
            } catch (Exception ex) {
                UITheme.showError(panel, ex.getMessage());
            }
        });
        return panel;
    }

    private JPanel createNotificationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Notifications"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Title", "Message", "Status", "Time"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JButton markRead = UITheme.primaryButton("Mark as Read");
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(markRead, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        Runnable load = () -> {
            model.setRowCount(0);
            try {
                List<NotificationDAO.NotificationRow> rows =
                        new NotificationDAO().findByStudent(student.getId());
                for (NotificationDAO.NotificationRow row : rows) {
                    model.addRow(new Object[]{
                            row.id(), row.title(), row.message(),
                            row.read() ? "Read" : "Unread", row.createdAt()
                    });
                }
                if (rows.isEmpty()) {
                    model.addRow(new Object[]{"", "You're all caught up!", "", "Read", ""});
                }
            } catch (Exception ex) {
                UITheme.showError(panel, "Could not load notifications.");
            }
        };
        markRead.addActionListener(event -> {
            int row = table.getSelectedRow();
            if (row < 0 || model.getValueAt(row, 0).toString().isBlank()) {
                UITheme.showError(panel, "Select a notification.");
                return;
            }
            try {
                new NotificationDAO().markRead(
                        (Integer) model.getValueAt(row, 0), student.getId());
                load.run();
            } catch (Exception ex) {
                UITheme.showError(panel, "Could not update notification.");
            }
        });
        load.run();
        return panel;
    }

    private void openBrowser(Component parent, String url) {
        try {
            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
            } else {
                UITheme.showError(parent,
                        "This system cannot open a browser automatically.");
            }
        } catch (Exception ex) {
            UITheme.showError(parent, "Could not open the external resource.");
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
