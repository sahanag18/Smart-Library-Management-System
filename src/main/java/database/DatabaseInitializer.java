package database;

import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public final class DatabaseInitializer {
    private DatabaseInitializer() {
    }

    public static void initialize() throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE,
                        password_hash TEXT NOT NULL,
                        role TEXT NOT NULL CHECK(role IN ('ADMIN','STUDENT'))
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS students (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        user_id INTEGER NOT NULL UNIQUE,
                        full_name TEXT NOT NULL,
                        email TEXT NOT NULL UNIQUE,
                        phone TEXT NOT NULL,
                        department TEXT NOT NULL,
                        eligible INTEGER NOT NULL DEFAULT 1,
                        FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS books (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        isbn TEXT NOT NULL UNIQUE,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        publisher TEXT NOT NULL,
                        category TEXT NOT NULL,
                        publication_year INTEGER NOT NULL CHECK(publication_year > 0),
                        total_quantity INTEGER NOT NULL CHECK(total_quantity >= 0),
                        available_quantity INTEGER NOT NULL CHECK(
                            available_quantity >= 0
                            AND available_quantity <= total_quantity
                        )
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS borrow_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        student_id INTEGER NOT NULL,
                        book_id INTEGER NOT NULL,
                        issue_date TEXT NOT NULL,
                        due_date TEXT NOT NULL,
                        return_date TEXT,
                        fine_amount REAL NOT NULL DEFAULT 0,
                        status TEXT NOT NULL CHECK(status IN ('BORROWED','RETURNED')),
                        FOREIGN KEY(student_id) REFERENCES students(id),
                        FOREIGN KEY(book_id) REFERENCES books(id)
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS fine_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        borrow_record_id INTEGER NOT NULL UNIQUE,
                        student_id INTEGER NOT NULL,
                        amount REAL NOT NULL,
                        status TEXT NOT NULL CHECK(status IN ('PENDING','PAID')),
                        payment_date TEXT,
                        FOREIGN KEY(borrow_record_id) REFERENCES borrow_records(id),
                        FOREIGN KEY(student_id) REFERENCES students(id)
                    )
                    """);

            seedAdmin(statement);
            seedSampleStudent(connection);
            seedSampleBooks(connection);
        }
    }

    private static void seedAdmin(Statement statement) throws Exception {
        try (var result = statement.executeQuery(
                "SELECT COUNT(*) AS total FROM users WHERE role = 'ADMIN'")) {
            if (result.next() && result.getInt("total") == 0) {
                String hash = BCrypt.hashpw("admin123", BCrypt.gensalt());
                try (var insert = statement.getConnection().prepareStatement(
                        "INSERT INTO users(username, password_hash, role) VALUES (?, ?, ?)")) {
                    insert.setString(1, "admin");
                    insert.setString(2, hash);
                    insert.setString(3, "ADMIN");
                    insert.executeUpdate();
                }
            }
        }
    }

    private static void seedSampleStudent(Connection connection) throws Exception {
        var count = connection.createStatement().executeQuery(
                "SELECT COUNT(*) AS total FROM users WHERE role = 'STUDENT'");
        if (count.next() && count.getInt("total") == 0) {
            String hash = BCrypt.hashpw("student123", BCrypt.gensalt());
            connection.setAutoCommit(false);
            try (var userInsert = connection.prepareStatement(
                    "INSERT INTO users(username, password_hash, role) VALUES (?, ?, 'STUDENT')",
                    Statement.RETURN_GENERATED_KEYS);
                 var studentInsert = connection.prepareStatement(
                         "INSERT INTO students(user_id, full_name, email, phone, department, eligible) "
                                 + "VALUES (?, ?, ?, ?, ?, 1)")) {
                userInsert.setString(1, "student");
                userInsert.setString(2, hash);
                userInsert.executeUpdate();
                var keys = userInsert.getGeneratedKeys();
                keys.next();
                int userId = keys.getInt(1);

                studentInsert.setInt(1, userId);
                studentInsert.setString(2, "Sample Student");
                studentInsert.setString(3, "student@library.local");
                studentInsert.setString(4, "9876543210");
                studentInsert.setString(5, "Computer Science");
                studentInsert.executeUpdate();
                connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
                count.close();
            }
        } else {
            count.close();
        }
    }

    private static void seedSampleBooks(Connection connection) throws Exception {
        Object[][] books = {
                {"9780134685991", "Effective Java", "Joshua Bloch",
                        "Pearson", "Programming", 2018, 5, 5},
                {"9780132350884", "Clean Code", "Robert C. Martin",
                        "Pearson", "Programming", 2008, 4, 4},
                {"9780201633610", "Design Patterns", "Erich Gamma",
                        "Addison-Wesley", "Computer Science", 1994, 3, 3}
        };

        String existsSql = "SELECT 1 FROM books WHERE isbn = ?";
        String insertSql = """
                INSERT INTO books(
                    isbn, title, author, publisher, category,
                    publication_year, total_quantity, available_quantity
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try (PreparedStatement exists =
                     connection.prepareStatement(existsSql);
             PreparedStatement insert =
                     connection.prepareStatement(insertSql)) {
            for (Object[] book : books) {
                exists.setString(1, (String) book[0]);
                try (ResultSet result = exists.executeQuery()) {
                    if (result.next()) {
                        continue;
                    }
                }
                for (int index = 1; index <= 8; index++) {
                    insert.setObject(index, book[index - 1]);
                }
                insert.executeUpdate();
            }
        }
    }
}
