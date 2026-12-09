package ui;

import exception.LibraryException;
import model.Student;
import model.User;
import service.AuthenticationService;
import service.StudentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class LoginFrame extends JFrame {
    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton showPasswordButton = new JButton("Show");
    private final AuthenticationService authenticationService =
            new AuthenticationService();

    public LoginFrame() {
        super("Smart Library - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(920, 600));
        setSize(920, 600);
        setLocationRelativeTo(null);
        setLayout(new GridLayout(1, 2));

        JPanel welcome = new JPanel(new GridBagLayout());
        welcome.setBackground(UITheme.NAVY);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        JLabel logo = new JLabel("SL", SwingConstants.CENTER);
        logo.setPreferredSize(new Dimension(110, 110));
        logo.setOpaque(true);
        logo.setBackground(UITheme.ROYAL);
        logo.setForeground(Color.WHITE);
        logo.setFont(new Font("Segoe UI", Font.BOLD, 42));
        welcome.add(logo, gbc);
        gbc.gridy++;
        gbc.insets = new Insets(24, 20, 4, 20);
        JLabel title = new JLabel("Smart Library");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        welcome.add(title, gbc);
        gbc.gridy++;
        JLabel subtitle = new JLabel("Management System");
        subtitle.setForeground(new Color(190, 205, 225));
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        welcome.add(subtitle, gbc);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        JPanel formCard = new JPanel();
        formCard.setOpaque(false);
        formCard.setPreferredSize(new Dimension(330, 430));
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));

        JLabel heading = new JLabel("Welcome back");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 25));
        heading.setForeground(UITheme.TEXT);
        JLabel prompt = new JLabel("Sign in to continue");
        prompt.setForeground(UITheme.MUTED);

        formCard.add(heading);
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(prompt);
        formCard.add(Box.createVerticalStrut(36));
        formCard.add(fieldLabel("Username"));
        formCard.add(Box.createVerticalStrut(8));
        formCard.add(usernameField);
        formCard.add(Box.createVerticalStrut(18));
        formCard.add(fieldLabel("Password"));
        formCard.add(Box.createVerticalStrut(8));

        JPanel passwordRow = new JPanel(new BorderLayout());
        passwordRow.setMaximumSize(new Dimension(330, 42));
        passwordRow.setBackground(Color.WHITE);
        passwordRow.add(passwordField, BorderLayout.CENTER);
        passwordRow.add(showPasswordButton, BorderLayout.EAST);
        showPasswordButton.setBorder(new EmptyBorder(0, 10, 0, 10));
        showPasswordButton.setContentAreaFilled(false);
        showPasswordButton.setForeground(UITheme.ROYAL);
        formCard.add(passwordRow);
        formCard.add(Box.createVerticalStrut(24));

        JButton loginButton = UITheme.primaryButton("Login");
        loginButton.setMaximumSize(new Dimension(330, 44));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(loginButton);
        formCard.add(Box.createVerticalStrut(18));

        JButton registerButton = new JButton("Create a student account");
        registerButton.setBorderPainted(false);
        registerButton.setContentAreaFilled(false);
        registerButton.setForeground(UITheme.ROYAL);
        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        formCard.add(registerButton);

        form.add(formCard);
        add(welcome);
        add(form);

        loginButton.addActionListener(event -> login());
        passwordField.addActionListener(event -> login());
        registerButton.addActionListener(event ->
                new RegistrationFrame(this).setVisible(true));
        showPasswordButton.addActionListener(event -> togglePassword());
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(UITheme.TEXT);
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private void togglePassword() {
        if (passwordField.getEchoChar() == 0) {
            passwordField.setEchoChar('\u2022');
            showPasswordButton.setText("Show");
        } else {
            passwordField.setEchoChar((char) 0);
            showPasswordButton.setText("Hide");
        }
    }

    private void login() {
        SwingWorker<User, Void> worker = new SwingWorker<>() {
            @Override
            protected User doInBackground() throws Exception {
                return authenticationService.authenticate(
                        usernameField.getText(),
                        new String(passwordField.getPassword()));
            }

            @Override
            protected void done() {
                try {
                    User user = get();
                    setVisible(false);
                    if (user.getRole().name().equals("ADMIN")) {
                        new AdminDashboard(user).setVisible(true);
                    } else {
                        Student student = new StudentService().findByUserId(user.getId());
                        if (student == null) {
                            UITheme.showError(LoginFrame.this,
                                    "This student profile could not be found.");
                            setVisible(true);
                            return;
                        }
                        new StudentDashboard(user, student).setVisible(true);
                    }
                } catch (java.util.concurrent.ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    String message = cause == null
                            ? "Login failed."
                            : cause instanceof LibraryException
                                    ? cause.getMessage()
                                    : "Login failed: " + cause.getMessage();
                    UITheme.showError(LoginFrame.this, message);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    UITheme.showError(LoginFrame.this,
                            "Login was interrupted.");
                } catch (LibraryException ex) {
                    UITheme.showError(LoginFrame.this, ex.getMessage());
                }
            }
        };
        worker.execute();
    }
}
