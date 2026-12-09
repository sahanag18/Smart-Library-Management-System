package ui.panels;

import exception.LibraryException;
import model.FineRecord;
import service.FineService;
import ui.UITheme;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class FinePanel extends JPanel {
    private final FineService fineService = new FineService();
    private final JTextField search = new JTextField();
    private final JComboBox<String> status =
            new JComboBox<>(new String[]{"All", "PENDING", "PAID"});
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"ID", "Transaction", "Student", "Amount", "Status", "Payment Date"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);

    public FinePanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Fine Management"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbar.setOpaque(false);
        search.setPreferredSize(new Dimension(240, 36));
        JButton searchButton = UITheme.primaryButton("Search");
        JButton pay = new JButton("Record Payment");
        toolbar.add(search);
        toolbar.add(status);
        toolbar.add(searchButton);
        toolbar.add(pay);
        UITheme.styleTable(table);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        searchButton.addActionListener(event -> refresh());
        status.addActionListener(event -> refresh());
        pay.addActionListener(event -> paySelected());
        refresh();
    }

    public final void refresh() {
        model.setRowCount(0);
        try {
            String term = search.getText().trim().toLowerCase();
            String selectedStatus = status.getSelectedItem().toString();
            for (FineRecord fine : fineService.findAll()) {
                if (!"All".equals(selectedStatus)
                        && !selectedStatus.equals(fine.getStatus())) {
                    continue;
                }
                if (!term.isEmpty()
                        && !fine.getStudentName().toLowerCase().contains(term)) {
                    continue;
                }
                model.addRow(new Object[]{
                        fine.getId(), fine.getBorrowRecordId(), fine.getStudentName(),
                        String.format("$%.2f", fine.getAmount()),
                        fine.getStatus(), fine.getPaymentDate()
                });
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }

    private void paySelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            UITheme.showError(this, "Select a fine record.");
            return;
        }
        if (!"PENDING".equals(model.getValueAt(row, 4).toString())) {
            UITheme.showError(this, "This fine is already paid.");
            return;
        }
        int fineId = Integer.parseInt(model.getValueAt(row, 0).toString());
        int result = JOptionPane.showConfirmDialog(
                this,
                "Record this fine as paid?",
                "Confirm Payment",
                JOptionPane.YES_NO_OPTION);
        if (result == JOptionPane.YES_OPTION) {
            try {
                fineService.markPaid(fineId);
                UITheme.showSuccess(this, "Fine payment recorded.");
                refresh();
            } catch (LibraryException ex) {
                UITheme.showError(this, ex.getMessage());
            }
        }
    }
}
