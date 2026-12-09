package ui.panels;

import exception.LibraryException;
import service.ReportService;
import ui.UITheme;
import util.CSVExportUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Map;

public class ReportsPanel extends JPanel {
    private final DefaultTableModel model =
            new DefaultTableModel(new Object[]{"Report Item", "Value"}, 0);
    private final JTable table = new JTable(model);

    public ReportsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(UITheme.BACKGROUND);
        add(UITheme.titleLabel("Reports"), BorderLayout.NORTH);
        JPanel card = UITheme.card(14);
        card.setLayout(new BorderLayout(10, 10));
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        toolbar.setOpaque(false);
        JButton refresh = UITheme.primaryButton("Refresh");
        JButton export = new JButton("Export CSV");
        toolbar.add(refresh);
        toolbar.add(export);
        UITheme.styleTable(table);
        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        add(card, BorderLayout.CENTER);

        refresh.addActionListener(event -> loadReport());
        export.addActionListener(event ->
                CSVExportUtil.exportTable(table, "library-report",
                        (JFrame) SwingUtilities.getWindowAncestor(this)));
        loadReport();
    }

    public final void loadReport() {
        model.setRowCount(0);
        try {
            Map<String, Object> summary =
                    new ReportService().getDashboardSummary();
            for (Map.Entry<String, Object> entry : summary.entrySet()) {
                model.addRow(new Object[]{entry.getKey(), entry.getValue()});
            }
        } catch (LibraryException ex) {
            UITheme.showError(this, ex.getMessage());
        }
    }
}
