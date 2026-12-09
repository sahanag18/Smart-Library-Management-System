package util;

import javax.swing.*;
import javax.swing.table.TableModel;
import java.io.BufferedWriter;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class CSVExportUtil {
    private CSVExportUtil() {
    }

    public static void exportRows(Path file, List<String> headers,
                                  List<String[]> rows) throws Exception {
        try (BufferedWriter writer =
                     Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(headers.stream().map(CSVExportUtil::escape)
                    .reduce((left, right) -> left + "," + right).orElse(""));
            writer.newLine();
            for (String[] row : rows) {
                StringBuilder line = new StringBuilder();
                for (int index = 0; index < row.length; index++) {
                    if (index > 0) {
                        line.append(",");
                    }
                    line.append(escape(row[index] == null ? "" : row[index]));
                }
                writer.write(line.toString());
                writer.newLine();
            }
        }
    }

    public static void exportTable(JTable table, String reportName, JFrame parent) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(reportName + ".csv"));
        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getAbsolutePath() + ".csv");
        }

        TableModel model = table.getModel();
        try (BufferedWriter writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            for (int column = 0; column < model.getColumnCount(); column++) {
                writer.write(escape(model.getColumnName(column)));
                if (column < model.getColumnCount() - 1) {
                    writer.write(",");
                }
            }
            writer.newLine();
            for (int row = 0; row < model.getRowCount(); row++) {
                for (int column = 0; column < model.getColumnCount(); column++) {
                    Object value = model.getValueAt(row, column);
                    writer.write(escape(value == null ? "" : value.toString()));
                    if (column < model.getColumnCount() - 1) {
                        writer.write(",");
                    }
                }
                writer.newLine();
            }
            JOptionPane.showMessageDialog(parent, "Report exported successfully.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent,
                    "Could not export report: " + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String escape(String value) {
        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
