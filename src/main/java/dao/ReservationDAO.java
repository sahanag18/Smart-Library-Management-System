package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {
    public void reserve(int studentId, int bookId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement student = connection.prepareStatement(
                         "SELECT 1 FROM students WHERE id = ?");
                 PreparedStatement book = connection.prepareStatement(
                         "SELECT 1 FROM books WHERE id = ?");
             PreparedStatement duplicate = connection.prepareStatement("""
                     SELECT 1 FROM reservations
                     WHERE student_id = ? AND book_id = ? AND status IN ('WAITING','AVAILABLE')
                     """);
             PreparedStatement insert = connection.prepareStatement("""
                     INSERT INTO reservations(student_id, book_id, reservation_date, status)
                     VALUES (?, ?, ?, 'WAITING')
                     """)) {
            student.setInt(1, studentId);
            try (ResultSet result = student.executeQuery()) {
                if (!result.next()) {
                    throw new Exception("Student was not found.");
                }
            }
            book.setInt(1, bookId);
            try (ResultSet result = book.executeQuery()) {
                if (!result.next()) {
                    throw new Exception("Book was not found.");
                }
            }
            duplicate.setInt(1, studentId);
            duplicate.setInt(2, bookId);
            try (ResultSet result = duplicate.executeQuery()) {
                if (result.next()) {
                    throw new Exception("You already have an active reservation for this book.");
                }
            }
            insert.setInt(1, studentId);
            insert.setInt(2, bookId);
            insert.setString(3, LocalDate.now().toString());
            insert.executeUpdate();
            connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public void cancel(int reservationId, int studentId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     UPDATE reservations SET status = 'CANCELLED'
                     WHERE id = ? AND student_id = ?
                       AND status IN ('WAITING','AVAILABLE')
                     """)) {
            statement.setInt(1, reservationId);
            statement.setInt(2, studentId);
            if (statement.executeUpdate() != 1) {
                throw new Exception("Reservation could not be cancelled.");
            }
        }
    }

    public List<ReservationRow> findByStudent(int studentId) throws Exception {
        String sql = """
                SELECT r.id, r.reservation_date, r.status, b.title, b.author
                FROM reservations r JOIN books b ON b.id = r.book_id
                WHERE r.student_id = ?
                ORDER BY r.reservation_date DESC, r.id DESC
                """;
        List<ReservationRow> rows = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    rows.add(new ReservationRow(
                            result.getInt("id"),
                            result.getString("title"),
                            result.getString("author"),
                            result.getString("reservation_date"),
                            result.getString("status")));
                }
            }
        }
        return rows;
    }

    public record ReservationRow(int id, String title, String author,
                                 String reservationDate, String status) {
    }
}
