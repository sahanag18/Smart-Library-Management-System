package smoke;

import dao.BookDAO;
import database.DatabaseConnection;
import database.DatabaseInitializer;
import model.Book;
import model.User;
import service.AuthenticationService;
import service.ReportService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class DatabaseSmokeTest {
    private DatabaseSmokeTest() {
    }

    public static void main(String[] args) throws Exception {
        DatabaseInitializer.initialize();
        DatabaseInitializer.initialize();

        AuthenticationService authentication = new AuthenticationService();
        User admin = authentication.authenticate("admin", "admin123");
        User student = authentication.authenticate("student", "student123");
        ReportService reports = new ReportService();
        BookDAO books = new BookDAO();
        List<Book> sampleBooks = books.findAll();

        if (!"ADMIN".equals(admin.getRole().name())) {
            throw new AssertionError("Admin role was not authenticated");
        }
        if (!"STUDENT".equals(student.getRole().name())) {
            throw new AssertionError("Student role was not authenticated");
        }
        if (reports.getDashboardSummary().isEmpty()) {
            throw new AssertionError("Dashboard summary is empty");
        }
        if (sampleBooks.size() < 3) {
            throw new AssertionError("Sample books were not inserted and retrieved");
        }

        verifyTables();
        verifyForeignKeyConstraint();

        System.out.println("Database smoke test passed.");
        System.out.println(reports.getDashboardSummary());
        System.out.println("Retrieved sample books: " + sampleBooks.size());
    }

    private static void verifyTables() throws Exception {
        Set<String> required = Set.of(
                "users", "students", "books", "borrow_records", "fine_records");
        Set<String> found = new HashSet<>();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(
                             "SELECT name FROM sqlite_master "
                                     + "WHERE type = 'table' AND name NOT LIKE 'sqlite_%'");
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                found.add(result.getString("name"));
            }
        }
        if (!found.containsAll(required)) {
            throw new AssertionError("Missing database tables: " + required);
        }
    }

    private static void verifyForeignKeyConstraint() throws Exception {
        String sql = """
                INSERT INTO borrow_records(
                    student_id, book_id, issue_date, due_date,
                    return_date, fine_amount, status
                ) VALUES (?, ?, '2026-12-09', '2026-12-23', NULL, 0, 'BORROWED')
                """;

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, 999999);
            statement.setInt(2, 999999);
            try {
                statement.executeUpdate();
                throw new AssertionError("Foreign key constraint did not reject invalid IDs");
            } catch (SQLException exception) {
                if (!exception.getMessage().toLowerCase().contains("foreign key")) {
                    throw exception;
                }
            }
        }
    }
}
