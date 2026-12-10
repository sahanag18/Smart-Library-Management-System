package dao;

import database.DatabaseConnection;
import model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class BookDAO {
    public int create(Book book) throws Exception {
        String sql = """
                INSERT INTO books(isbn, title, author, publisher, category,
                                  publication_year, total_quantity, available_quantity)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            bindBook(statement, book);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public void update(Book book) throws Exception {
        String sql = """
                UPDATE books
                SET isbn = ?, title = ?, author = ?, publisher = ?, category = ?,
                    publication_year = ?, total_quantity = ?, available_quantity = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindBook(statement, book);
            statement.setInt(9, book.getId());
            statement.executeUpdate();
        }
    }

    public boolean delete(int bookId) throws Exception {
        String historyCheck =
                "SELECT 1 FROM borrow_records WHERE book_id = ? LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement history = connection.prepareStatement(historyCheck);
             PreparedStatement delete =
                     connection.prepareStatement("DELETE FROM books WHERE id = ?")) {
            history.setInt(1, bookId);
            try (ResultSet result = history.executeQuery()) {
                if (result.next()) {
                    return false;
                }
            }
            delete.setInt(1, bookId);
            delete.executeUpdate();
            return true;
        }
    }

    public Book findById(int id) throws Exception {
        String sql = "SELECT * FROM books WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapBook(result) : null;
            }
        }
    }

    public List<Book> findAll() throws Exception {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY title";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                books.add(mapBook(result));
            }
        }
        return books;
    }

    public List<Book> search(String search, String category) throws Exception {
        List<Book> books = new ArrayList<>();
        StringBuilder sql = new StringBuilder("SELECT * FROM books WHERE 1 = 1");
        List<String> parameters = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sql.append(" AND (title LIKE ? OR author LIKE ? OR isbn LIKE ?)");
            String term = "%" + search.trim() + "%";
            parameters.add(term);
            parameters.add(term);
            parameters.add(term);
        }
        if (category != null && !category.isBlank() && !"All".equals(category)) {
            sql.append(" AND category = ?");
            parameters.add(category);
        }
        sql.append(" ORDER BY title");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setString(i + 1, parameters.get(i));
            }
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    books.add(mapBook(result));
                }
            }
        }
        return books;
    }

    public List<String> findCategories() throws Exception {
        List<String> categories = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM books ORDER BY category";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                categories.add(result.getString("category"));
            }
        }
        return categories;
    }

    public boolean isbnExists(String isbn) throws Exception {
        String sql = "SELECT 1 FROM books WHERE LOWER(isbn) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, isbn);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public Book findByIsbn(String isbn) throws Exception {
        String sql = "SELECT * FROM books WHERE LOWER(isbn) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, isbn);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapBook(result) : null;
            }
        }
    }

    public int countAvailable() throws Exception {
        String sql = "SELECT COALESCE(SUM(available_quantity), 0) AS total FROM books";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt("total") : 0;
        }
    }

    public int countTotal() throws Exception {
        String sql = "SELECT COALESCE(SUM(total_quantity), 0) AS total FROM books";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getInt("total") : 0;
        }
    }

    private void bindBook(PreparedStatement statement, Book book) throws Exception {
        statement.setString(1, book.getIsbn());
        statement.setString(2, book.getTitle());
        statement.setString(3, book.getAuthor());
        statement.setString(4, book.getPublisher());
        statement.setString(5, book.getCategory());
        statement.setInt(6, book.getPublicationYear());
        statement.setInt(7, book.getTotalQuantity());
        statement.setInt(8, book.getAvailableQuantity());
    }

    private Book mapBook(ResultSet result) throws Exception {
        Book book = new Book();
        book.setId(result.getInt("id"));
        book.setIsbn(result.getString("isbn"));
        book.setTitle(result.getString("title"));
        book.setAuthor(result.getString("author"));
        book.setPublisher(result.getString("publisher"));
        book.setCategory(result.getString("category"));
        book.setPublicationYear(result.getInt("publication_year"));
        book.setTotalQuantity(result.getInt("total_quantity"));
        book.setAvailableQuantity(result.getInt("available_quantity"));
        return book;
    }
}
