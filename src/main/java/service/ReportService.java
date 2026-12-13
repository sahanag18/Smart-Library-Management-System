package service;

import dao.BookDAO;
import dao.BorrowDAO;
import dao.FineDAO;
import dao.StudentDAO;
import exception.LibraryException;
import java.time.LocalDate;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import database.DatabaseConnection;

import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ReportService {
    private final BookDAO bookDAO = new BookDAO();
    private final BorrowDAO borrowDAO = new BorrowDAO();
    private final StudentDAO studentDAO = new StudentDAO();
    private final FineDAO fineDAO = new FineDAO();

    public Map<String, Object> getDashboardSummary() throws LibraryException {
        try {
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("Total Books", bookDAO.countTotal());
            summary.put("Available Books", bookDAO.countAvailable());
            summary.put("Issued Books", borrowDAO.countIssued());
            summary.put("Registered Students", studentDAO.findAll().size());
            summary.put("Pending Fines", fineDAO.sumPending());
            summary.put("Collected Fines", fineDAO.sumCollected());
            summary.put("Overdue Books", countOverdue());
            return summary;
        } catch (Exception ex) {
            throw new LibraryException("Could not load dashboard summary.", ex);
        }
    }

    public Map<String, Integer> getCategoryCounts() throws LibraryException {
        Map<String, Integer> categories = new LinkedHashMap<>();
        String sql = """
                SELECT category, COUNT(*) AS total
                FROM books
                GROUP BY category
                ORDER BY category
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                categories.put(
                        result.getString("category"),
                        result.getInt("total"));
            }
            return categories;
        } catch (Exception ex) {
            throw new LibraryException("Could not load category totals.", ex);
        }
    }

    public List<CategorySummary> getCategoryAvailability() throws LibraryException {
        String sql = """
                SELECT category, COUNT(*) AS titles,
                       COALESCE(SUM(total_quantity), 0) AS total_copies,
                       COALESCE(SUM(available_quantity), 0) AS available_copies
                FROM books
                GROUP BY category
                ORDER BY category
                """;
        List<CategorySummary> categories = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                categories.add(new CategorySummary(
                        result.getString("category"),
                        result.getInt("titles"),
                        result.getInt("total_copies"),
                        result.getInt("available_copies")));
            }
            return categories;
        } catch (Exception ex) {
            throw new LibraryException("Could not load catalogue availability.", ex);
        }
    }

    public record CategorySummary(String category, int titles, int totalCopies,
                                  int availableCopies) {
    }

    private int countOverdue() throws Exception {
        String sql = """
                SELECT COUNT(*) AS total
                FROM borrow_records
                WHERE status = 'BORROWED' AND due_date < ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, LocalDate.now().toString());
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("total") : 0;
            }
                }
            }
}
