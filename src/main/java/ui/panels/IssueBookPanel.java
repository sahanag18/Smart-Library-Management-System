package ui.panels;

import exception.LibraryException;
import model.Book;
import model.Student;
import service.BookService;
import service.BorrowService;
import service.StudentService;
import ui.UITheme;

import javax.swing.*;
import java.awt.*;

public class IssueBookPanel extends JPanel {
    private final JComboBox<IdNameItem> studentCombo = new JComboBox<>();
    private final JComboBox<IdNameItem> bookCombo = new JComboBox<>();

    public IssueBookPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Issue Books"), BorderLayout.NORTH);

        JPanel card = UITheme.card(14);
        card.setLayout(new GridBagLayout());
        JPanel form = new JPanel(new GridLayout(0, 2, 14, 14));
        form.setOpaque(false);
        form.setPreferredSize(new Dimension(620, 220));
        form.add(fieldLabel("Select Student"));
        form.add(studentCombo);
        form.add(fieldLabel("Select Available Book"));
        form.add(bookCombo);

        JLabel due = new JLabel();
        due.setForeground(UITheme.MUTED);
        due.setText("Due date: " + java.time.LocalDate.now()
                .plusDays(BorrowService.BORROWING_DAYS)
                .format(java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy")));
        form.add(fieldLabel("Borrowing Period"));
        form.add(due);

        JButton issue = UITheme.primaryButton("Confirm Issue");
        form.add(new JLabel());
        form.add(issue);
        card.add(form);
        add(card, BorderLayout.CENTER);

        refreshChoices();
        issue.addActionListener(event -> issueBook());
    }

    private JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        label.setForeground(UITheme.TEXT);
        return label;
    }

    public final void refreshChoices() {
        studentCombo.removeAllItems();
        bookCombo.removeAllItems();
        try {
            for (Student student : new StudentService().findAll()) {
                if (student.isEligible()) {
                    studentCombo.addItem(new IdNameItem(
                            student.getId(), student.getFullName() + " (" + student.getId() + ")"));
                }
            }
            for (Book book : new BookService().findAll()) {
                if (book.getAvailableQuantity() > 0) {
                    bookCombo.addItem(new IdNameItem(
                            book.getId(),
                            book.getTitle() + " - " + book.getAvailableQuantity() + " available"));
                }
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void issueBook() {
        IdNameItem student = (IdNameItem) studentCombo.getSelectedItem();
        IdNameItem book = (IdNameItem) bookCombo.getSelectedItem();
        if (student == null || book == null) {
            UITheme.showError(this, "Select both a student and an available book.");
            return;
        }
        int result = JOptionPane.showConfirmDialog(
                this,
                "Issue this book to " + student.name + "?",
                "Confirm Issue",
                JOptionPane.YES_NO_OPTION);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            new BorrowService().issueBook(student.id, book.id);
            UITheme.showSuccess(this, "Book issued successfully.");
            refreshChoices();
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private static class IdNameItem {
        private final int id;
        private final String name;

        private IdNameItem(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
