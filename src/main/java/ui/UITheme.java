package ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionListener;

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

    public static JButton secondaryButton(String text) {
        JButton button = new JButton(text);
        button.setForeground(ROYAL);
        button.setFont(new Font("Segoe UI Semibold", Font.BOLD, 13));
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 210, 240)),
                new EmptyBorder(8, 14, 8, 14)));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton navigationButton(String glyph, String text,
                                            ActionListener listener) {
        JButton button = new JButton(text, new GlyphIcon(glyph));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(206, 42));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(10);
        button.setBorder(new EmptyBorder(8, 12, 8, 12));
        button.setContentAreaFilled(false);
        button.setForeground(new Color(215, 225, 238));
        button.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.addActionListener(listener);
        return button;
    }

    public static JPanel card(int radius) {
        JPanel panel = new JPanel() {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(CARD);
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                        radius, radius);
                g.setColor(new Color(228, 233, 240));
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1,
                        radius, radius);
                g.dispose();
            }
        };
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 16, 16, 16));
        return panel;
    }

    public static JLabel titleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.BOLD, 22));
        label.setForeground(TEXT);
        return label;
    }

    public static JLabel subtitleLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        label.setForeground(MUTED);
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

        DefaultTableCellRenderer cellRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                                                            boolean selected, boolean focused,
                                                            int row, int column) {
                Component component = super.getTableCellRendererComponent(
                        table, value, selected, focused, row, column);
                setHorizontalAlignment(SwingConstants.LEFT);
                if (!selected) {
                    component.setBackground(row % 2 == 0
                            ? Color.WHITE : new Color(249, 251, 254));
                    component.setForeground(TEXT);
                }
                return component;
            }
        };
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(cellRenderer);
        }
    }

    public static TableCellRenderer bookCoverRenderer() {
        return (table, value, selected, focused, row, column) -> {
            JLabel cover = new JLabel(initials(value == null ? "" : value.toString()),
                    SwingConstants.CENTER);
            cover.setOpaque(true);
            cover.setForeground(Color.WHITE);
            cover.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
            cover.setBackground(new Color(55 + (row * 17) % 70,
                    92 + (row * 13) % 70, 145 + (row * 9) % 65));
            cover.setBorder(new EmptyBorder(6, 8, 6, 8));
            return cover;
        };
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Smart Library",
                JOptionPane.ERROR_MESSAGE);
    }

    public static void showSuccess(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Smart Library",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private static final class GlyphIcon implements Icon {
        private final String glyph;

        private GlyphIcon(String glyph) {
            this.glyph = glyph;
        }

        @Override
        public int getIconWidth() {
            return 24;
        }

        @Override
        public int getIconHeight() {
            return 24;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(53, 91, 135));
            g.fillRoundRect(x, y, 24, 24, 8, 8);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Segoe UI Semibold", Font.BOLD, 11));
            FontMetrics metrics = g.getFontMetrics();
            int textX = x + (24 - metrics.stringWidth(glyph)) / 2;
            int textY = y + (24 - metrics.getHeight()) / 2 + metrics.getAscent();
            g.drawString(glyph, textX, textY);
            g.dispose();
        }

    }

    private static String initials(String title) {
        String[] words = title.trim().split("\\s+");
        if (words.length == 0 || title.isBlank()) {
            return "BK";
        }
        if (words.length == 1) {
            return words[0].substring(0, Math.min(2, words[0].length())).toUpperCase();
        }
        return (words[0].charAt(0) + words[1].substring(0, 1)).toUpperCase();
    }
}
