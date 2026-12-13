package ui;

import dao.UserDAO;
import dao.DigitalResourceDAO;
import dao.PurchaseCatalogueDAO;
import model.User;
import org.mindrot.jbcrypt.BCrypt;
import ui.panels.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import database.DatabaseConnection;

public class AdminDashboard extends JFrame {
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel content = new JPanel(contentLayout);
    private final DashboardPanel dashboardPanel = new DashboardPanel();
    private final HistoryPanel historyPanel = new HistoryPanel();
    private final FinePanel finePanel = new FinePanel();

    public AdminDashboard(User user) {
        super("Smart Library - Administrator");
        if (user == null || user.getRole() != model.UserRole.ADMIN) {
            throw new IllegalArgumentException(
                    "Administrator access is required.");
        }
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createSidebar(), BorderLayout.WEST);
        add(createTopBar(user), BorderLayout.NORTH);

        content.setBackground(UITheme.BACKGROUND);
        content.setBorder(new EmptyBorder(18, 20, 18, 20));
        content.add(dashboardPanel, "Dashboard");
        content.add(new BookPanel(), "Book Management");
        content.add(new StudentPanel(), "Student Management");
        content.add(new IssueBookPanel(), "Issue Book");
        content.add(new ReturnBookPanel(this::refreshAfterReturn), "Return Book");
        content.add(historyPanel, "Borrowing History");
        content.add(finePanel, "Fine Management");
        content.add(new ReportsPanel(), "Reports");
        content.add(createReservationsPanel(), "Reservations");
        content.add(createDigitalResourcesPanel(), "Digital Library");
        content.add(createPurchaseCataloguePanel(), "Purchase Catalogue");
        content.add(createSettingsPanel(user), "Settings");
        add(content, BorderLayout.CENTER);
    }

    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(220, 0));
        sidebar.setBackground(UITheme.NAVY);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(20, 12, 20, 12));

        JLabel brand = new JLabel("  SL  Smart Library");
        brand.setForeground(Color.WHITE);
        brand.setFont(new Font("Segoe UI", Font.BOLD, 15));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setBorder(new EmptyBorder(0, 4, 22, 4));
        sidebar.add(brand);

        String[] items = {
                "Dashboard", "Book Management", "Student Management",
                "Issue Book", "Return Book", "Borrowing History",
                "Fine Management", "Digital Library", "Reservations",
                "Purchase Catalogue", "Reports", "Settings", "Logout"
        };
        String[] icons = {
                "D", "B", "S", "I", "R", "H",
                "F", "L", "Q", "P", "A", "G", "X"
        };
        for (int index = 0; index < items.length; index++) {
            String item = items[index];
            JButton button = UITheme.navigationButton(icons[index], item, event -> {
                if ("Logout".equals(item)) {
                    if (JOptionPane.showConfirmDialog(this,
                            "Log out of Smart Library?",
                            "Confirm Logout",
                            JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        dispose();
                        new LoginFrame().setVisible(true);
                    }
                } else {
                    contentLayout.show(content, item);
                    for (Component component : content.getComponents()) {
                        if (component instanceof DashboardPanel
                                && "Dashboard".equals(item)) {
                            ((DashboardPanel) component).refresh();
                        } else if (component instanceof BookPanel
                                && "Book Management".equals(item)) {
                            ((BookPanel) component).refresh();
                        } else if (component instanceof StudentPanel
                                && "Student Management".equals(item)) {
                            ((StudentPanel) component).refresh();
                        } else if (component instanceof IssueBookPanel
                                && "Issue Book".equals(item)) {
                            ((IssueBookPanel) component).refreshChoices();
                        } else if (component instanceof ReturnBookPanel
                                && "Return Book".equals(item)) {
                            ((ReturnBookPanel) component).refresh();
                        } else if (component instanceof HistoryPanel
                                && "Borrowing History".equals(item)) {
                            ((HistoryPanel) component).refresh();
                        } else if (component instanceof FinePanel
                                && "Fine Management".equals(item)) {
                            ((FinePanel) component).refresh();
                        } else if (component instanceof ReportsPanel
                                && "Reports".equals(item)) {
                            ((ReportsPanel) component).loadReport();
                        }
                    }
                }
            });
            sidebar.add(button);
            sidebar.add(Box.createVerticalStrut(4));
        }
        JScrollPane scroll = new JScrollPane(sidebar);
        scroll.setBorder(null);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setPreferredSize(new Dimension(220, 0));
        wrapper.setBackground(UITheme.NAVY);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private void refreshAfterReturn() {
        dashboardPanel.refresh();
        historyPanel.refresh();
        finePanel.refresh();
    }

    private JPanel createTopBar(User user) {
        JPanel top = new JPanel(new BorderLayout());
        top.setPreferredSize(new Dimension(0, 64));
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 234, 240)),
                new EmptyBorder(10, 20, 10, 20)));

        JPanel context = new JPanel();
        context.setOpaque(false);
        context.setLayout(new BoxLayout(context, BoxLayout.Y_AXIS));
        JLabel heading = new JLabel("Administrator workspace");
        heading.setFont(new Font("Segoe UI Semibold", Font.BOLD, 14));
        heading.setForeground(UITheme.TEXT);
        JLabel date = new JLabel(LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        date.setForeground(UITheme.MUTED);
        context.add(heading);
        context.add(date);
        top.add(context, BorderLayout.WEST);

        JPanel profile = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        profile.setOpaque(false);
        profile.add(new JLabel(user.getDisplayName()));
        JLabel avatar = new JLabel("A", SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(34, 34));
        avatar.setOpaque(true);
        avatar.setBackground(UITheme.ROYAL);
        avatar.setForeground(Color.WHITE);
        profile.add(avatar);
        top.add(profile, BorderLayout.EAST);
        return top;
    }

    private JPanel createReservationsPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Reservations"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"ID", "Student", "Book", "Date", "Status"}, 0);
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
        Runnable load = () -> {
            model.setRowCount(0);
            try (Connection connection = DatabaseConnection.getConnection();
                 PreparedStatement statement = connection.prepareStatement("""
                         SELECT r.id, s.full_name, b.title, r.reservation_date, r.status
                         FROM reservations r
                         JOIN students s ON s.id = r.student_id
                         JOIN books b ON b.id = r.book_id
                         ORDER BY r.reservation_date DESC, r.id DESC
                         """);
                 ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    model.addRow(new Object[]{
                            result.getInt("id"),
                            result.getString("full_name"),
                            result.getString("title"),
                            result.getString("reservation_date"),
                            result.getString("status")
                    });
                }
            } catch (Exception ex) {
                UITheme.showError(panel, "Could not load reservations.");
            }
        };
        refresh.addActionListener(event -> load.run());
        load.run();
        return panel;
    }

    private JPanel createDigitalResourcesPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Digital Library"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Title", "Author", "Category", "Language", "Status"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        try {
            for (DigitalResourceDAO.DigitalResource resource :
                    new DigitalResourceDAO().findActive()) {
                model.addRow(new Object[]{
                        resource.title(), resource.author(), resource.category(),
                        resource.language(), "Authorized"
                });
            }
        } catch (Exception ex) {
            UITheme.showError(panel, "Could not load digital resources.");
        }
        return panel;
    }

    private JPanel createPurchaseCataloguePanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(UITheme.BACKGROUND);
        panel.add(UITheme.titleLabel("Purchase Catalogue"), BorderLayout.NORTH);
        DefaultTableModel model = new DefaultTableModel(
                new Object[]{"Title", "Author", "Category", "Provider"}, 0);
        JTable table = new JTable(model);
        UITheme.styleTable(table);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout());
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(card, BorderLayout.CENTER);
        try {
            for (PurchaseCatalogueDAO.PurchaseItem item :
                    new PurchaseCatalogueDAO().findActive()) {
                model.addRow(new Object[]{
                        item.title(), item.author(), item.category(),
                        item.priceText()
                });
            }
        } catch (Exception ex) {
            UITheme.showError(panel, "Could not load the purchase catalogue.");
        }
        return panel;
    }

    private JPanel createSettingsPanel(User user) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UITheme.BACKGROUND);
        JLabel title = UITheme.titleLabel("Settings");
        panel.add(title, BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.add(new JLabel("Borrowing period: 14 days"));
        card.add(Box.createVerticalStrut(10));
        card.add(new JLabel("Borrowing limit: 5 books"));
        card.add(Box.createVerticalStrut(10));
        JLabel fineSetting = new JLabel();
        try {
            fineSetting.setText(String.format("Fine: $%.2f per overdue day",
                    new service.ReturnService().getFinePerOverdueDay()));
        } catch (Exception ex) {
            fineSetting.setText("Fine setting unavailable");
            UITheme.showError(panel,
                    "Could not load the fine setting: " + ex.getMessage());
        }
        card.add(fineSetting);
        card.add(Box.createVerticalStrut(18));
        card.add(new JLabel("Change administrator password"));
        JPasswordField password = new JPasswordField();
        JPasswordField confirm = new JPasswordField();
        password.setMaximumSize(new Dimension(300, 36));
        confirm.setMaximumSize(new Dimension(300, 36));
        card.add(password);
        card.add(Box.createVerticalStrut(8));
        card.add(confirm);
        card.add(Box.createVerticalStrut(10));
        JButton changePassword = UITheme.primaryButton("Change Password");
        changePassword.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(changePassword);
        changePassword.addActionListener(event -> {
            String first = new String(password.getPassword());
            String second = new String(confirm.getPassword());
            if (first.length() < 6) {
                UITheme.showError(panel, "Password must contain at least 6 characters.");
                return;
            }
            if (!first.equals(second)) {
                UITheme.showError(panel, "Passwords do not match.");
                return;
            }
            try {
                new UserDAO().updatePassword(
                        user.getId(),
                        BCrypt.hashpw(first, BCrypt.gensalt()));
                password.setText("");
                confirm.setText("");
                UITheme.showSuccess(panel, "Administrator password updated.");
            } catch (Exception ex) {
                UITheme.showError(panel,
                        "Could not update password: " + ex.getMessage());
            }
        });
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }
}
