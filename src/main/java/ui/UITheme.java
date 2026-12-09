package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;

public final class UITheme {
    public static final Color NAVY = new Color(18, 38, 63);
    public static final Color ROYAL = new Color(45, 105, 210);
    public static final Color BACKGROUND = new Color(244, 247, 251);
    public static final Color CARD = Color.WHITE;
    public static final Color TEXT = new Color(45, 55, 72);
    public static final Color MUTED = new Color(112, 128, 144);
    public static final Color GREEN = new Color(39, 174, 96);
    public static final Color ORANGE = new Color(240, 153, 51);
    public static final Color RED = new Color(210, 74, 74);

    private UITheme() {
    }

    public static void configure() {
        try {
            UIManager.setLookAndFeel("com.formdev.flatlaf.FlatLightLaf");
        } catch (Exception ignored) {
            UIManager.put("swing.boldMetal", Boolean.FALSE);
        }
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.rowHeight", 36);
        UIManager.put("Table.selectionBackground", new Color(225, 235, 252));
        UIManager.put("Table.selectionForeground", TEXT);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Component.arc", 10);
    }

    public static JButton primaryButton(String text) {
        JButton button = new JButton(text);
        button.setBackground(ROYAL);
        button.setForeground(Color.WHITE);
        button.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        button.setBorder(new EmptyBorder(9, 16, 9, 16));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JPanel card(int radius) {
        JPanel panel = new JPanel();
        panel.setBackground(CARD);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(228, 233, 240)),
                new EmptyBorder(16, 16, 16, 16)));
        return panel;
    }

    public static JLabel titleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 22));
        label.setForeground(TEXT);
        return label;
    }

    public static void styleTable(JTable table) {
        table.setRowHeight(36);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        header.setBackground(new Color(238, 243, 249));
        header.setForeground(TEXT);
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Smart Library",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Smart Library",
                JOptionPane.INFORMATION_MESSAGE);
    }
}
