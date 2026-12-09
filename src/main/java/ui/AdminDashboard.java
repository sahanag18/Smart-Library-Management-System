package ui;

import dao.UserDAO;
import model.User;
import org.mindrot.jbcrypt.BCrypt;
import ui.panels.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class AdminDashboard extends JFrame {
    private final CardLayout contentLayout = new CardLayout();
    private final JPanel content = new JPanel(contentLayout);
    private final DashboardPanel dashboardPanel = new DashboardPanel();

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
        add(createTopBar(), BorderLayout.NORTH);

        content.setBackground(UITheme.BACKGROUND);
        content.setBorder(new EmptyBorder(18, 20, 18, 20));
        content.add(dashboardPanel, "Dashboard");
        content.add(new BookPanel(), "Book Management");
        content.add(new StudentPanel(), "Student Management");
        content.add(new IssueBookPanel(), "Issue Books");
        content.add(new ReturnBookPanel(), "Return Books");
        content.add(new HistoryPanel(), "Borrowing History");
        content.add(new FinePanel(), "Fine Management");
        content.add(new ReportsPanel(), "Reports");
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
                "Dashboard", "Book Management", "Student Management", "Issue Books",
                "Return Books", "Borrowing History", "Fine Management", "Reports",
                "Settings", "Logout"
        };
        String[] icons = {
                "⌂", "▦", "♙", "＋", "↩", "▤", "$", "▥", "⚙", "⇦"
        };
        for (String item : items) {
            JButton button = new JButton(icons[findItemIndex(items, item)] + "  " + item);
            button.setAlignmentX(Component.LEFT_ALIGNMENT);
            button.setMaximumSize(new Dimension(196, 42));
            button.setHorizontalAlignment(SwingConstants.LEFT);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setContentAreaFilled(false);
            button.setForeground(new Color(215, 225, 238));
            button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            if ("Logout".equals(item)) {
                button.addActionListener(event -> {
                    if (JOptionPane.showConfirmDialog(this,
                            "Log out of Smart Library?",
                            "Confirm Logout",
                            JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                        dispose();
                        new LoginFrame().setVisible(true);
                    }
                });
            } else {
                button.addActionListener(event -> {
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
                                && "Issue Books".equals(item)) {
                            ((IssueBookPanel) component).refreshChoices();
                        } else if (component instanceof ReturnBookPanel
                                && "Return Books".equals(item)) {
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
                });
            }
            sidebar.add(button);
            sidebar.add(Box.createVerticalStrut(4));
        }
        return sidebar;
    }

    private int findItemIndex(String[] items, String item) {
        for (int index = 0; index < items.length; index++) {
            if (items[index].equals(item)) {
                return index;
            }
        }
        return 0;
    }

    private JPanel createTopBar() {
        JPanel top = new JPanel(new BorderLayout());
        top.setPreferredSize(new Dimension(0, 64));
        top.setBackground(Color.WHITE);
        top.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(230, 234, 240)),
                new EmptyBorder(10, 20, 10, 20)));

        JLabel date = new JLabel(LocalDate.now().format(
                DateTimeFormatter.ofPattern("dd MMM yyyy")));
        date.setForeground(UITheme.MUTED);
        top.add(date, BorderLayout.WEST);

        JPanel profile = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        profile.setOpaque(false);
        profile.add(new JLabel("Administrator"));
        JLabel avatar = new JLabel("A", SwingConstants.CENTER);
        avatar.setPreferredSize(new Dimension(34, 34));
        avatar.setOpaque(true);
        avatar.setBackground(UITheme.ROYAL);
        avatar.setForeground(Color.WHITE);
        profile.add(avatar);
        top.add(profile, BorderLayout.EAST);
        return top;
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
        card.add(new JLabel("Fine: $5 per overdue day"));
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
