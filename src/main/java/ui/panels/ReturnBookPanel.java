package ui.panels;

import exception.LibraryException;
import model.BorrowRecord;
import service.BorrowService;
import service.ReturnService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class ReturnBookPanel extends JPanel {
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Transaction", "Student", "Book", "Issue Date", "Due Date", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public ReturnBookPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Return Books"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JButton returnButton = UITheme.primaryButton("Confirm Return");
        JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        top.setOpaque(false);
        top.add(returnButton);
        card.add(top, BorderLayout.NORTH);
        UITheme.styleTable(table);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        returnButton.addActionListener(event -> returnSelected());
        refresh();
    }

    public final void refresh() {
        model.setRowCount(0);
        try {
            for (BorrowRecord record : new BorrowService().findAll()) {
                if ("BORROWED".equals(record.getStatus())) {
                    model.addRow(new Object[]{
                            record.getId(), record.getStudentName(), record.getBookTitle(),
                            record.getIssueDate(), record.getDueDate(), record.getStatus()
                    });
                }
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void returnSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showError(this, "Select a borrowing record.");
            return;
        }
        int borrowId = Integer.parseInt(model.getValueAt(row, 0).toString());
        java.time.LocalDate dueDate =
                java.time.LocalDate.parse(model.getValueAt(row, 4).toString());
        int result = JOptionPane.showConfirmDialog(
                this,
                "Confirm return of this book?",
                "Confirm Return",
                JOptionPane.YES_NO_OPTION);
        if (result != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            double fine = new ReturnService().returnBook(borrowId, dueDate);
            if (fine > 0) {
                UITheme.showSuccess(this,
                        String.format("Book returned successfully. Late fine: $%.2f", fine));
            } else {
                UITheme.showSuccess(this, "Book returned successfully.");
            }
            refresh();
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }
}
