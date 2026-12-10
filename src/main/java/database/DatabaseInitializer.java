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
            migrateDatabase(connection);

            seedAdmin(statement);
            seedSampleStudent(connection);
            seedSampleBooks(connection);
            seedExpandedCatalogue(connection);
            seedCoverageBooks(connection);
            repairCatalogueMetadata(connection);
            seedDigitalResources(connection);
            seedPurchaseCatalogue(connection);
        }
    }

    private static void migrateDatabase(Connection connection) throws Exception {
        try (var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL UNIQUE
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS reservations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        student_id INTEGER NOT NULL,
                        book_id INTEGER NOT NULL,
                        reservation_date TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'WAITING'
                            CHECK(status IN ('WAITING','AVAILABLE','FULFILLED','CANCELLED')),
                        FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE,
                        FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE CASCADE
                    )
                    """);
            statement.execute("""
                    CREATE UNIQUE INDEX IF NOT EXISTS idx_active_reservation
                    ON reservations(student_id, book_id)
                    WHERE status IN ('WAITING', 'AVAILABLE')
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        student_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        message TEXT NOT NULL,
                        notification_type TEXT NOT NULL,
                        is_read INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL,
                        FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS library_settings (
                        key TEXT PRIMARY KEY,
                        value TEXT NOT NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS digital_resources (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        book_id INTEGER,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        category TEXT NOT NULL,
                        language TEXT NOT NULL DEFAULT 'English',
                        description TEXT,
                        resource_url TEXT,
                        active INTEGER NOT NULL DEFAULT 1,
                        FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE SET NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS purchase_catalogue (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        book_id INTEGER,
                        title TEXT NOT NULL,
                        author TEXT NOT NULL,
                        category TEXT NOT NULL,
                        price_text TEXT,
                        purchase_url TEXT,
                        active INTEGER NOT NULL DEFAULT 1,
                        FOREIGN KEY(book_id) REFERENCES books(id) ON DELETE SET NULL
                    )
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS purchase_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        student_id INTEGER NOT NULL,
                        purchase_item_id INTEGER NOT NULL,
                        purchase_date TEXT NOT NULL,
                        FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE,
                        FOREIGN KEY(purchase_item_id) REFERENCES purchase_catalogue(id)
                    )
                    """);

            addColumnIfMissing(connection, "books", "edition", "TEXT");
            addColumnIfMissing(connection, "books", "description", "TEXT");
            addColumnIfMissing(connection, "books", "language", "TEXT NOT NULL DEFAULT 'English'");
            addColumnIfMissing(connection, "books", "format", "TEXT NOT NULL DEFAULT 'Physical'");
            addColumnIfMissing(connection, "books", "shelf_location", "TEXT");
            addColumnIfMissing(connection, "books", "cover_path", "TEXT");

            addSetting(statement, "borrowing_limit", "5");
            addSetting(statement, "borrowing_days", "14");
            addSetting(statement, "fine_per_day", "5");

            String[] categories = {
                    "Programming", "Computer Science", "Artificial Intelligence",
                    "Machine Learning", "Data Science", "Career Development",
                    "English Novels", "Kannada Literature", "Web Development"
            };
            try (var insert = connection.prepareStatement(
                    "INSERT OR IGNORE INTO categories(name) VALUES (?)")) {
                for (String category : categories) {
                    insert.setString(1, category);
                    insert.executeUpdate();
                }
            }
        }
    }

    private static void addColumnIfMissing(Connection connection, String table,
                                           String column, String definition) throws Exception {
        boolean exists = false;
        try (var result = connection.createStatement().executeQuery(
                "PRAGMA table_info(" + table + ")")) {
            while (result.next()) {
                if (column.equalsIgnoreCase(result.getString("name"))) {
                    exists = true;
                    break;
                }
            }
        }
        if (!exists) {
            connection.createStatement().execute(
                    "ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        }
    }

    private static void addSetting(Statement statement, String key, String value)
            throws Exception {
        try (var insert = statement.getConnection().prepareStatement(
                "INSERT OR IGNORE INTO library_settings(key, value) VALUES (?, ?)")) {
            insert.setString(1, key);
            insert.setString(2, value);
            insert.executeUpdate();
        }
    }

    private static void seedExpandedCatalogue(Connection connection) throws Exception {
        Object[][] books = {
            {"SL-001","The C Programming Language","Brian W. Kernighan","Prentice Hall","Programming",1978,"English","Physical"},
            {"SL-002","C++ Primer","Stanley B. Lippman","Addison-Wesley","Programming",2012,"English","Physical"},
            {"SL-003","Head First Java","Kathy Sierra","O'Reilly Media","Programming",2005,"English","Physical"},
            {"SL-004","Python Crash Course","Eric Matthes","No Starch Press","Programming",2019,"English","Physical"},
            {"SL-005","JavaScript: The Definitive Guide","David Flanagan","O'Reilly Media","JavaScript",2020,"English","Physical"},
            {"SL-006","Clean Architecture","Robert C. Martin","Prentice Hall","Programming",2017,"English","Physical"},
            {"SL-007","Introduction to Algorithms","Thomas H. Cormen","MIT Press","Data Structures and Algorithms",2009,"English","Physical"},
            {"SL-008","Competitive Programming","Steven Halim","Lulu.com","Competitive Programming",2013,"English","Physical"},
            {"SL-009","HTML and CSS","Jon Duckett","John Wiley & Sons","Web Development",2011,"English","Physical"},
            {"SL-010","Learning React","Alex Banks","O'Reilly Media","Full Stack Development",2020,"English","Physical"},
            {"SL-011","Database System Concepts","Abraham Silberschatz","McGraw-Hill","Database Management Systems",2019,"English","Physical"},
            {"SL-012","Operating System Concepts","Abraham Silberschatz","John Wiley & Sons","Operating Systems",2018,"English","Physical"},
            {"SL-013","Computer Networks","Andrew S. Tanenbaum","Pearson","Computer Networks",2011,"English","Physical"},
            {"SL-014","Software Engineering","Ian Sommerville","Pearson","Software Engineering",2015,"English","Physical"},
            {"SL-015","Computer Organization and Design","David A. Patterson","Morgan Kaufmann","Computer Organization",2017,"English","Physical"},
            {"SL-016","Cloud Computing","Dan Marinescu","Morgan Kaufmann","Cloud Computing",2017,"English","Physical"},
            {"SL-017","Computer Security","William Stallings","Pearson","Cybersecurity",2018,"English","Physical"},
            {"SL-018","Compilers","Alfred V. Aho","Pearson","Compiler Design",2006,"English","Physical"},
            {"SL-019","Distributed Systems","Maarten van Steen","Pearson","Distributed Systems",2017,"English","Physical"},
            {"SL-020","Artificial Intelligence: A Modern Approach","Stuart Russell","Pearson","Artificial Intelligence",2021,"English","Physical"},
            {"SL-021","Pattern Recognition and Machine Learning","Christopher Bishop","Springer","Machine Learning",2006,"English","Physical"},
            {"SL-022","Deep Learning","Ian Goodfellow","MIT Press","Deep Learning",2016,"English","Physical"},
            {"SL-023","Data Science from Scratch","Joel Grus","O'Reilly Media","Data Science",2019,"English","Physical"},
            {"SL-024","Speech and Language Processing","Daniel Jurafsky","Stanford","Natural Language Processing",2023,"English","Physical"},
            {"SL-025","Computer Vision","Richard Szeliski","Springer","Computer Vision",2010,"English","Physical"},
            {"SL-026","Generative Deep Learning","David Foster","O'Reilly Media","Generative AI",2019,"English","Physical"},
            {"SL-027","Big Data","Anil Maheshwari","McGraw-Hill","Big Data Analytics",2019,"English","Physical"},
            {"SL-028","Neural Networks and Deep Learning","Michael Nielsen","Determination Press","Neural Networks",2015,"English","Physical"},
            {"SL-029","Machine Learning","Tom M. Mitchell","McGraw-Hill","Machine Learning",1997,"English","Physical"},
            {"SL-030","Communication Skills","Meenakshi Raman","Oxford University Press","Communication Skills",2015,"English","Physical"},
            {"SL-031","The 7 Habits of Highly Effective People","Stephen R. Covey","Free Press","Leadership",2013,"English","Physical"},
            {"SL-032","Eat That Frog!","Brian Tracy","Berrett-Koehler","Time Management",2017,"English","Physical"},
            {"SL-033","Problem Solving 101","Ken Watanabe","Penguin","Problem Solving",2009,"English","Physical"},
            {"SL-034","Cracking the Coding Interview","Gayle Laakmann McDowell","CareerCup","Interview Preparation",2015,"English","Physical"},
            {"SL-035","A Modern Approach to Verbal and Non-Verbal Reasoning","R. S. Aggarwal","S. Chand","Aptitude and Logical Reasoning",2017,"English","Physical"},
            {"SL-036","The Elements of Resume Design","Leslie D. Rye","Ten Speed Press","Resume Building",2018,"English","Physical"},
            {"SL-037","The Lean Startup","Eric Ries","Crown Business","Entrepreneurship",2011,"English","Physical"},
            {"SL-038","The Effective Executive","Peter F. Drucker","HarperBusiness","Professional Development",2006,"English","Physical"},
            {"SL-039","The Alchemist","Paulo Coelho","HarperOne","English Novels",2014,"English","Physical"},
            {"SL-040","Pride and Prejudice","Jane Austen","T. Egerton","English Novels",1813,"English","Physical"},
            {"SL-041","The Great Gatsby","F. Scott Fitzgerald","Charles Scribner's Sons","English Novels",1925,"English","Physical"},
            {"SL-042","The Adventures of Sherlock Holmes","Arthur Conan Doyle","George Newnes","English Novels",1892,"English","Physical"},
            {"SL-043","Harry Potter and the Philosopher's Stone","J. K. Rowling","Bloomsbury","English Novels",1997,"English","Physical"},
            {"SL-044","Harry Potter and the Chamber of Secrets","J. K. Rowling","Bloomsbury","English Novels",1998,"English","Physical"},
            {"SL-045","And Then There Were None","Agatha Christie","Collins Crime Club","English Novels",1939,"English","Physical"},
            {"SL-046","The Da Vinci Code","Dan Brown","Doubleday","English Novels",2003,"English","Physical"},
            {"SL-047","Dune","Frank Herbert","Chilton Books","English Novels",1965,"English","Physical"},
            {"SL-048","To Kill a Mockingbird","Harper Lee","J. B. Lippincott & Co.","English Novels",1960,"English","Physical"},
            {"SL-049","ಕರ್ವಾಲೋ","ಯು. ಆರ್. ಅನಂತಮೂರ್ತಿ","????","Kannada Literature",2010,"Kannada","Physical"},
            {"SL-050","ಮಲೆಗಳಲ್ಲಿ ಮದುಮಗಳು","ಕುವೆಂಪು","????","Kannada Literature",1980,"Kannada","Physical"},
            {"SL-051","ಸಂಸ್ಕಾರ","ಯು. ಆರ್. ಅನಂತಮೂರ್ತಿ","????","Kannada Literature",1965,"Kannada","Physical"},
            {"SL-052","ಪರ್ವ","ಎಸ್. एल. ಭೈರಪ್ಪ","????","Kannada Literature",1979,"Kannada","Physical"},
            {"SL-053","Selected Kannada Short Stories","Various Authors","????","Kannada Literature",2020,"Kannada","Physical"},
            {"SL-054","Kannada Kavithegalu","Various Authors","????","Kannada Literature",2020,"Kannada","Physical"},
            {"SL-055","Kannada Classic Literature","Various Authors","????","Kannada Literature",2020,"Kannada","Physical"},
            {"SL-056","Node.js Design Patterns","Mario Casciaro","Packt","Web Development",2020,"English","Physical"},
            {"SL-057","You Don't Know JS","Kyle Simpson","O'Reilly Media","JavaScript",2015,"English","Physical"},
            {"SL-058","Flask Web Development","Miguel Grinberg","O'Reilly Media","Web Development",2018,"English","Physical"},
            {"SL-059","Docker in Practice","Ian Miell","Manning","Full Stack Development",2019,"English","Physical"},
            {"SL-060","The Pragmatic Programmer","David Thomas","Addison-Wesley","Programming",2019,"English","Physical"}
        };

        String existsSql = "SELECT 1 FROM books WHERE isbn = ?";
        String insertSql = """
                INSERT INTO books(isbn, title, author, publisher, category,
                                  publication_year, total_quantity, available_quantity,
                                  language, format)
                VALUES (?, ?, ?, ?, ?, ?, 3, 3, ?, ?)
                """;
        try (PreparedStatement exists = connection.prepareStatement(existsSql);
             PreparedStatement insert = connection.prepareStatement(insertSql)) {
            for (Object[] book : books) {
                exists.setString(1, (String) book[0]);
                try (ResultSet result = exists.executeQuery()) {
                    if (result.next()) continue;
                }

                insert.setString(1, (String) book[0]);
                insert.setString(2, (String) book[1]);
                insert.setString(3, (String) book[2]);
                insert.setString(4, "????".equals(book[3]) ? "" : (String) book[3]);
                insert.setString(5, (String) book[4]);
                insert.setInt(6, (Integer) book[5]);
                insert.setString(7, (String) book[6]);
                insert.setString(8, (String) book[7]);
                insert.executeUpdate();
            }
        }

    }

    private static void seedDigitalResources(Connection connection) throws Exception {
            String sql = """
                    INSERT INTO digital_resources(
                        title, author, category, language, description, resource_url
                    )
                    SELECT ?, ?, ?, ?, ?, ?
                    WHERE NOT EXISTS (
                        SELECT 1 FROM digital_resources WHERE title = ?
                    )
                    """;
            Object[][] resources = {
                    {"The C Programming Language", "Brian W. Kernighan",
                            "Programming", "English", "Authorized reference resource",
                            "https://www.gutenberg.org/ebooks/search/?query=C+Programming"},
                    {"Pride and Prejudice", "Jane Austen", "English Novels",
                            "English", "Public-domain literary resource",
                            "https://www.gutenberg.org/ebooks/1342"},
                    {"The Adventures of Sherlock Holmes", "Arthur Conan Doyle",
                            "English Novels", "English", "Public-domain literary resource",
                            "https://www.gutenberg.org/ebooks/1661"}
            };
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                for (Object[] resource : resources) {
                    for (int index = 0; index < resource.length; index++) {
                        statement.setObject(index + 1, resource[index]);
                    }
                    statement.setString(7, (String) resource[0]);
                    statement.executeUpdate();
                }
            }
    }

        private static void seedPurchaseCatalogue(Connection connection) throws Exception {
            String sql = """
                    INSERT INTO purchase_catalogue(
                        book_id, title, author, category, price_text, purchase_url
                    )
                    SELECT b.id, b.title, b.author, b.category, 'See provider',
                           'https://www.google.com/search?tbm=shop&q='
                               || replace(b.title, ' ', '+')
                    FROM books b
                    WHERE NOT EXISTS (
                        SELECT 1 FROM purchase_catalogue p WHERE p.book_id = b.id
                    )
                    """;
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.executeUpdate();
            }
    }

    private static void repairCatalogueMetadata(Connection connection) throws Exception {
            String metadataSql = """
                    UPDATE books
                    SET description = CASE
                            WHEN description IS NULL OR trim(description) = ''
                            THEN title || ' by ' || author
                                 || '. A curated ' || category || ' resource.'
                            ELSE description
                        END,
                        cover_path = CASE
                            WHEN cover_path IS NULL OR trim(cover_path) = ''
                            THEN 'generated:' || lower(replace(category, ' ', '-'))
                            ELSE cover_path
                        END
                    WHERE description IS NULL OR trim(description) = ''
                       OR cover_path IS NULL OR trim(cover_path) = ''
                    """;
            try (PreparedStatement statement = connection.prepareStatement(metadataSql)) {
                statement.executeUpdate();
            }

            String[] knownKannadaBooks = {
                    "Malegalalli Madumagalu", "Kuvempu",
                    "Samskara", "U. R. Ananthamurthy",
                    "Mookajjiya Kanasugalu", "K. Shivaram Karanth",
                    "Chidambara Rahasya", "Poornachandra Tejaswi"
            };
            String repairSql = """
                    UPDATE books
                    SET title = ?, author = ?
                    WHERE isbn = ?
                    """;
            try (PreparedStatement statement = connection.prepareStatement(repairSql)) {
                for (int index = 0; index < knownKannadaBooks.length; index += 2) {
                    statement.setString(1, knownKannadaBooks[index]);
                    statement.setString(2, knownKannadaBooks[index + 1]);
                    statement.setString(3, String.format("SL-%03d", 49 + index / 2));
                    statement.addBatch();
                }
                statement.executeBatch();
            }
    }

    private static void seedCoverageBooks(Connection connection) throws Exception {
        String sql = """
                INSERT INTO books(
                    isbn, title, author, publisher, category,
                    publication_year, total_quantity, available_quantity,
                    language, format
                )
                SELECT ?, ?, ?, ?, ?, ?, 3, 3, ?, 'Physical'
                WHERE NOT EXISTS (SELECT 1 FROM books WHERE isbn = ?)
                """;
        Object[][] books = {
                {"SL-061", "Engineering Mechanics: Statics",
                        "J. L. Meriam and L. G. Kraige", "Wiley",
                        "Engineering", 2018, "English"},
                {"SL-062", "Designing Your Life",
                        "Bill Burnett and Dave Evans", "Knopf",
                        "Career Development", 2016, "English"}
        };
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (Object[] book : books) {
                statement.setString(1, (String) book[0]);
                statement.setString(2, (String) book[1]);
                statement.setString(3, (String) book[2]);
                statement.setString(4, (String) book[3]);
                statement.setString(5, (String) book[4]);
                statement.setInt(6, (Integer) book[5]);
                statement.setString(7, (String) book[6]);
                statement.setString(8, (String) book[0]);
                statement.addBatch();
            }
            statement.executeBatch();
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
