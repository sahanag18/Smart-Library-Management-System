package ui;

import javax.swing.*;
import java.awt.*;

public class SplashScreen extends JWindow {
    public SplashScreen() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(UITheme.NAVY);
        panel.setBorder(BorderFactory.createLineBorder(new Color(69, 99, 140), 2));

        JLabel logo = new JLabel("SL", SwingConstants.CENTER);
        logo.setPreferredSize(new Dimension(560, 150));
        logo.setFont(new Font("Segoe UI", Font.BOLD, 54));
        logo.setForeground(Color.WHITE);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder(0, 20, 45, 20));
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Smart Library");
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("Management System");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 17));
        subtitle.setForeground(new Color(190, 205, 225));
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        JProgressBar progress = new JProgressBar();
        progress.setIndeterminate(true);
        progress.setPreferredSize(new Dimension(250, 5));
        progress.setMaximumSize(new Dimension(250, 5));
        progress.setBorderPainted(false);
        progress.setForeground(UITheme.ROYAL);

        text.add(title);
        text.add(Box.createVerticalStrut(8));
        text.add(subtitle);
        text.add(Box.createVerticalStrut(24));
        text.add(progress);
        panel.add(logo, BorderLayout.NORTH);
        panel.add(text, BorderLayout.CENTER);
        setContentPane(panel);
        setSize(560, 340);
        setLocationRelativeTo(null);
    }

    public void showAndExit(Runnable onComplete) {
        setVisible(true);
        Timer timer = new Timer(1800, event -> {
            ((Timer) event.getSource()).stop();
            dispose();
            onComplete.run();
        });
        timer.setRepeats(false);
        timer.start();
    }
}
