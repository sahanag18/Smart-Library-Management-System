package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {
    public void create(int studentId, String title, String message,
                       String notificationType) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     INSERT INTO notifications(
                         student_id, title, message, notification_type, is_read, created_at
                     ) VALUES (?, ?, ?, ?, 0, ?)
                     """)) {
            statement.setInt(1, studentId);
            statement.setString(2, title);
            statement.setString(3, message);
            statement.setString(4, notificationType);
            statement.setString(5, LocalDateTime.now().toString());
            statement.executeUpdate();
        }
    }

    public List<NotificationRow> findByStudent(int studentId) throws Exception {
        String sql = """
                SELECT id, title, message, notification_type, is_read, created_at
                FROM notifications WHERE student_id = ?
                ORDER BY created_at DESC
                """;
        List<NotificationRow> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new NotificationRow(
                            result.getInt("id"),
                            result.getString("title"),
                            result.getString("message"),
                            result.getString("notification_type"),
                            result.getInt("is_read") == 1,
                            result.getString("created_at")));
                }
            }
        }
        return rows;
    }

    public int countUnread(int studentId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM notifications "
                             + "WHERE student_id = ? AND is_read = 0")) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt(1) : 0;
            }
        }
    }

    public void markRead(int notificationId, int studentId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE notifications SET is_read = 1 "
                             + "WHERE id = ? AND student_id = ?")) {
            statement.setInt(1, notificationId);
            statement.setInt(2, studentId);
            if (statement.executeUpdate() != 1) {
                throw new Exception("Notification could not be updated.");
            }
        }
    }

    public record NotificationRow(int id, String title, String message,
                                  String type, boolean read, String createdAt) {
    }
}
