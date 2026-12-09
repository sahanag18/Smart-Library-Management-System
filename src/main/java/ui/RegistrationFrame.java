package ui;

import exception.LibraryException;
import model.Student;
import service.StudentService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class RegistrationFrame extends JDialog {
    public RegistrationFrame(Frame owner) {
        super(owner, "Student Registration", true);
        setSize(560, 650);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.NAVY);
        header.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel title = new JLabel("Create Student Account");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        header.add(title, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(new EmptyBorder(24, 24, 24, 24));
        form.setBackground(Color.WHITE);

        JTextField name = new JTextField();
        JTextField email = new JTextField();
        JTextField phone = new JTextField();
        JTextField department = new JTextField();
        JTextField username = new JTextField();
        JPasswordField password = new JPasswordField();
        JPasswordField confirm = new JPasswordField();

        form.add(labeled("Full Name", name));
        form.add(labeled("Department", department));
        form.add(labeled("Email", email));
        form.add(labeled("Phone", phone));
        form.add(labeled("Username", username));
        form.add(labeled("Password", password));
        form.add(labeled("Confirm Password", confirm));
        form.add(new JLabel());
        add(form, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setBackground(Color.WHITE);
        JButton cancel = new JButton("Cancel");
        JButton register = UITheme.primaryButton("Register");
        actions.add(cancel);
        actions.add(register);
        add(actions, BorderLayout.SOUTH);

        cancel.addActionListener(event -> dispose());
        register.addActionListener(event -> {
            if (!new String(password.getPassword())
                    .equals(new String(confirm.getPassword()))) {
                UITheme.showError(this, "Passwords do not match.");
                return;
            }
            Student student = new Student();
            student.setFullName(name.getText().trim());
            student.setEmail(email.getText().trim());
            student.setPhone(phone.getText().trim());
            student.setDepartment(department.getText().trim());
            student.setEligible(true);

            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() throws Exception {
                    new StudentService().register(
                            student,
                            username.getText().trim(),
                            new String(password.getPassword()));
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        get();
                        UITheme.showSuccess(RegistrationFrame.this,
                                "Student account created successfully.");
                        dispose();
                    } catch (Exception ex) {
                        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                        UITheme.showError(RegistrationFrame.this,
                                cause instanceof LibraryException
                                        ? cause.getMessage()
                                        : "Registration failed.");
                    }
                }
            };
            worker.execute();
        });
    }

    private JPanel labeled(String labelText, JComponent field) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        JLabel label = new JLabel(labelText);
        label.setForeground(UITheme.TEXT);
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(field);
        return panel;
    }
}
