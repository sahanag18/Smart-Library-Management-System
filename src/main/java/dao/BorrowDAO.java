package dao;

import database.DatabaseConnection;
import model.BorrowRecord;
import util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BorrowDAO {
    public void issue(int studentId, int bookId, LocalDate issueDate, LocalDate dueDate) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement student =
                         connection.prepareStatement(
                                 "SELECT eligible FROM students WHERE id = ?");
                 PreparedStatement book =
                         connection.prepareStatement(
                                 "SELECT available_quantity FROM books WHERE id = ?");
                 PreparedStatement count =
                         connection.prepareStatement(
                                 "SELECT COUNT(*) AS active_count FROM borrow_records "
                                         + "WHERE student_id = ? AND status = 'BORROWED'");
                 PreparedStatement insert =
                         connection.prepareStatement("""
                                 INSERT INTO borrow_records(student_id, book_id, issue_date,
                                                            due_date, fine_amount, status)
                                 VALUES (?, ?, ?, ?, 0, 'BORROWED')
                                 """);
                 PreparedStatement update =
                         connection.prepareStatement(
                                 "UPDATE books SET available_quantity = available_quantity - 1 "
                                         + "WHERE id = ? AND available_quantity > 0");
                 PreparedStatement notification =
                         connection.prepareStatement("""
                                 INSERT INTO notifications(
                                     student_id, title, message, notification_type, is_read, created_at
                                 ) VALUES (?, 'Borrowing confirmed',
                                     'The book was issued successfully.', 'BORROW_SUCCESS', 0, ?)
                                 """)) {
                student.setInt(1, studentId);
                try (ResultSet studentResult = student.executeQuery()) {
                    if (!studentResult.next() || studentResult.getInt("eligible") != 1) {
                        throw new Exception("Student is not eligible to borrow.");
                    }
                }

                book.setInt(1, bookId);
                try (ResultSet bookResult = book.executeQuery()) {
                    if (!bookResult.next() || bookResult.getInt("available_quantity") < 1) {
                        throw new Exception("This book is unavailable.");
                    }
                }

                count.setInt(1, studentId);
                try (ResultSet countResult = count.executeQuery()) {
                    if (countResult.next() && countResult.getInt("active_count") >= 5) {
                        throw new Exception("Student has reached the borrowing limit.");
                    }
                }

                insert.setInt(1, studentId);
                insert.setInt(2, bookId);
                insert.setString(3, DateUtil.toIso(issueDate));
                insert.setString(4, DateUtil.toIso(dueDate));
                insert.executeUpdate();

                update.setInt(1, bookId);
                if (update.executeUpdate() != 1) {
                    throw new Exception("Could not update book quantity.");
                }
                notification.setInt(1, studentId);
                notification.setString(2, java.time.LocalDateTime.now().toString());
                notification.executeUpdate();
                connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public void returnBook(int borrowId, LocalDate returnDate, double fineAmount) throws Exception {
        if (borrowId < 1 || returnDate == null
                || !Double.isFinite(fineAmount) || fineAmount < 0) {
            throw new Exception("Return details are invalid.");
        }
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement record =
                         connection.prepareStatement(
                                 "SELECT book_id, status FROM borrow_records WHERE id = ?");
                 PreparedStatement updateRecord =
                         connection.prepareStatement("""
                                 UPDATE borrow_records
                                 SET return_date = ?, fine_amount = ?, status = 'RETURNED'
                                 WHERE id = ? AND status = 'BORROWED'
                                 """);
                 PreparedStatement updateBook =
                         connection.prepareStatement(
                                 "UPDATE books SET available_quantity = available_quantity + 1 "
                                         + "WHERE id = ? AND available_quantity < total_quantity");
                 PreparedStatement fine =
                         connection.prepareStatement("""
                                 INSERT INTO fine_records(borrow_record_id, student_id, amount, status)
                                 SELECT id, student_id, ?, CASE WHEN ? > 0 THEN 'PENDING' ELSE 'PAID' END
                                 FROM borrow_records WHERE id = ?
                                 """);
                 PreparedStatement returnNotification =
                         connection.prepareStatement("""
                                 INSERT INTO notifications(
                                     student_id, title, message, notification_type, is_read, created_at
                                 )
                                 SELECT student_id, 'Return confirmed',
                                        'The book was returned successfully.', 'RETURN_SUCCESS', 0, ?
                                 FROM borrow_records WHERE id = ?
                                 """);
                 PreparedStatement reservation =
                         connection.prepareStatement("""
                                 SELECT id, student_id FROM reservations
                                 WHERE book_id = ? AND status = 'WAITING'
                                 ORDER BY reservation_date, id LIMIT 1
                                 """);
                 PreparedStatement markAvailable =
                         connection.prepareStatement("""
                                 UPDATE reservations SET status = 'AVAILABLE'
                                 WHERE id = ? AND status = 'WAITING'
                                 """);
                 PreparedStatement reservationNotification =
                         connection.prepareStatement("""
                                 INSERT INTO notifications(
                                     student_id, title, message, notification_type, is_read, created_at
                                 ) VALUES (?, 'Reservation available',
                                           'A reserved book is now available for borrowing.',
                                           'RESERVATION_AVAILABLE', 0, ?)
                                 """)) {
                record.setInt(1, borrowId);
                int bookId;
                try (ResultSet recordResult = record.executeQuery()) {
                    if (!recordResult.next()) {
                        throw new Exception("Borrowing record was not found.");
                    }
                    if (!"BORROWED".equals(recordResult.getString("status"))) {
                        throw new Exception("This book has already been returned.");
                    }
                    bookId = recordResult.getInt("book_id");
                }

                updateRecord.setString(1, DateUtil.toIso(returnDate));
                updateRecord.setDouble(2, fineAmount);
                updateRecord.setInt(3, borrowId);
                if (updateRecord.executeUpdate() != 1) {
                    throw new Exception("Could not update the borrowing record.");
                }

                updateBook.setInt(1, bookId);
                if (updateBook.executeUpdate() != 1) {
                    throw new Exception("Could not restore book quantity.");
                }

                fine.setDouble(1, fineAmount);
                fine.setDouble(2, fineAmount);
                fine.setInt(3, borrowId);
                fine.executeUpdate();
                returnNotification.setString(1, java.time.LocalDateTime.now().toString());
                returnNotification.setInt(2, borrowId);
                returnNotification.executeUpdate();

                reservation.setInt(1, bookId);
                try (ResultSet reservationResult = reservation.executeQuery()) {
                    if (reservationResult.next()) {
                        int reservationId = reservationResult.getInt("id");
                        int reservationStudentId = reservationResult.getInt("student_id");
                        markAvailable.setInt(1, reservationId);
                        markAvailable.executeUpdate();
                        reservationNotification.setInt(1, reservationStudentId);
                        reservationNotification.setString(
                                2, java.time.LocalDateTime.now().toString());
                        reservationNotification.executeUpdate();
                    }
                }
                connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            }
        }
    }

    public List<BorrowRecord> findAll() throws Exception {
        String sql = """
                SELECT br.*, s.full_name, b.title, b.author AS book_author
                FROM borrow_records br
                JOIN students s ON s.id = br.student_id
                JOIN books b ON b.id = br.book_id
                ORDER BY br.issue_date DESC, br.id DESC
                """;
        List<BorrowRecord> records = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                records.add(mapRecord(result));
            }
        }
        return records;
    }

    public BorrowRecord findById(int borrowId) throws Exception {
        String sql = """
                SELECT br.*, s.full_name, b.title, b.author AS book_author
                FROM borrow_records br
                JOIN students s ON s.id = br.student_id
                JOIN books b ON b.id = br.book_id
                WHERE br.id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, borrowId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapRecord(result) : null;
            }
        }
    }

    public List<BorrowRecord> findByStudent(int studentId) throws Exception {
        String sql = """
                SELECT br.*, s.full_name, b.title, b.author AS book_author
                FROM borrow_records br
                JOIN students s ON s.id = br.student_id
                JOIN books b ON b.id = br.book_id
                WHERE br.student_id = ?
                ORDER BY br.issue_date DESC
                """;
        List<BorrowRecord> records = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, studentId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    records.add(mapRecord(result));
                }
            }
        }
        return records;
    }

    public int countIssued() throws Exception {
        String sql = "SELECT COUNT(*) AS total FROM borrow_records WHERE status = 'BORROWED'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt("total") : 0;
        }
    }

    public double getFinePerDay() throws Exception {
        String sql = "SELECT value FROM library_settings WHERE key = 'fine_per_day'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new Exception("The library fine setting is missing.");
            }
            double finePerDay = Double.parseDouble(result.getString("value"));
            if (!Double.isFinite(finePerDay) || finePerDay < 0) {
                throw new Exception("The library fine setting is invalid.");
            }
            return finePerDay;
        }
    }

    private BorrowRecord mapRecord(ResultSet result) throws Exception {
        BorrowRecord record = new BorrowRecord();
        record.setId(result.getInt("id"));
        record.setStudentId(result.getInt("student_id"));
        record.setStudentName(result.getString("full_name"));
        record.setBookId(result.getInt("book_id"));
        record.setBookTitle(result.getString("title"));
        record.setBookAuthor(result.getString("book_author"));
        record.setIssueDate(DateUtil.fromIso(result.getString("issue_date")));
        record.setDueDate(DateUtil.fromIso(result.getString("due_date")));
        record.setReturnDate(DateUtil.fromIso(result.getString("return_date")));
        record.setFineAmount(result.getDouble("fine_amount"));
        record.setStatus(result.getString("status"));
        return record;
    }
}
