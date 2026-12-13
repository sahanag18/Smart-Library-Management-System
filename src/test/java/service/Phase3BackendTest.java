package service;

import dao.BookDAO;
import dao.BorrowDAO;
import dao.FineDAO;
import dao.NotificationDAO;
import dao.ReservationDAO;
import dao.DigitalResourceDAO;
import dao.PurchaseCatalogueDAO;
import dao.StudentDAO;
import dao.UserDAO;
import database.DatabaseConnection;
import database.DatabaseInitializer;
import model.Admin;
import model.Book;
import model.BorrowRecord;
import model.FineRecord;
import model.Student;
import model.User;
import exception.DuplicateRecordException;
import exception.LibraryException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class Phase3BackendTest {
    private static long suffix;

    @BeforeAll
    static void initializeDatabase() throws Exception {
        suffix = System.currentTimeMillis();
        DatabaseInitializer.initialize();
    }

    @AfterEach
    void cleanupTestData() throws Exception {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement fine = connection.prepareStatement(
                         "DELETE FROM fine_records WHERE student_id IN "
                                 + "(SELECT id FROM students WHERE email LIKE 'phase3_%')");
                 PreparedStatement borrow = connection.prepareStatement(
                         "DELETE FROM borrow_records WHERE student_id IN "
                                 + "(SELECT id FROM students WHERE email LIKE 'phase3_%')");
                 PreparedStatement student = connection.prepareStatement(
                         "DELETE FROM students WHERE email LIKE 'phase3_%'");
                 PreparedStatement book = connection.prepareStatement(
                         "DELETE FROM books WHERE isbn LIKE 'P3-%'");
                 PreparedStatement user = connection.prepareStatement(
                         "DELETE FROM users WHERE username LIKE 'phase3_%'")) {
                fine.executeUpdate();
                borrow.executeUpdate();
                student.executeUpdate();
                book.executeUpdate();
                user.executeUpdate();
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    @Test
    void userDaoAndAuthenticationUseBcrypt() throws Exception {
        UserDAO userDAO = new UserDAO();
        assertTrue(userDAO.usernameExists("admin"));

        User admin = userDAO.findByUsername("admin");
        assertTrue(admin instanceof Admin);
        assertEquals("ADMIN", admin.getRole().name());
        assertTrue(admin.getPasswordHash().startsWith("$2"));
        assertEquals(60, admin.getPasswordHash().length());
        assertTrue(BCrypt.checkpw("admin123", admin.getPasswordHash()));

        AuthenticationService authentication = new AuthenticationService();
        assertNotNull(authentication.authenticate("admin", "admin123"));
    }

    @Test
    void bookDaoAndServiceSupportCrudSearchAndDelete() throws Exception {
        String isbn = "P3-" + suffix;
        BookService service = new BookService();
        BookDAO dao = new BookDAO();

        Book book = createBook(isbn);
        service.addBook(book);
        Book stored = findBookByIsbn(isbn);
        assertNotNull(stored);
        assertEquals("Phase 3 Unit Book", stored.getTitle());

        stored.setTitle("Phase 3 Updated Book");
        service.updateBook(stored);
        assertEquals("Phase 3 Updated Book",
                dao.findById(stored.getId()).getTitle());
        assertTrue(service.search("Updated", "Testing").stream()
                .anyMatch(item -> isbn.equals(item.getIsbn())));

        service.deleteBook(stored.getId());
        assertNull(dao.findById(stored.getId()));
    }

    @Test
    void studentDaoAndServiceSupportRegistrationUpdateAndAuthentication()
            throws Exception {
        String username = "phase3_" + suffix;
        StudentService service = new StudentService();
        StudentDAO dao = new StudentDAO();

        Student student = createStudent();
        service.register(student, username, "test1234");

        Student stored = findStudentByUsername(username);
        assertNotNull(stored);
        assertEquals("Phase 3 Student", stored.getFullName());
        assertTrue(dao.findAll().stream()
                .anyMatch(item -> username.equals(item.getUsername())));

        stored.setDepartment("Software Engineering");
        service.update(stored);
        assertEquals("Software Engineering",
                dao.findById(stored.getId()).getDepartment());

        AuthenticationService authentication = new AuthenticationService();
        model.User authenticated =
                authentication.authenticate(username, "test1234");
        assertEquals("STUDENT", authenticated.getRole().name());
    }

    @Test
    void borrowingAndReturningUpdateAvailabilityAndCreateFine() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        Student student = createStudent();
        studentService.register(student, username, "test1234");
        Student storedStudent = findStudentByUsername(username);

        BookService bookService = new BookService();
        String isbn = "P3-" + suffix;
        Book book = createBook(isbn);
        bookService.addBook(book);
        Book storedBook = findBookByIsbn(isbn);

        BorrowService borrowService = new BorrowService();
        LocalDate issueDate = LocalDate.now().minusDays(17);
        LocalDate dueDate = issueDate.plusDays(BorrowService.BORROWING_DAYS);
        borrowService.issueBook(storedStudent.getId(), storedBook.getId(),
                issueDate, dueDate);

        BorrowRecord record = findLatestBorrow(
                storedStudent.getId(), storedBook.getId());
        assertNotNull(record);
        assertEquals("BORROWED", record.getStatus());
        assertEquals(1, availableQuantity(storedBook.getId()));

        ReturnService returnService = new ReturnService();
        double fine = returnService.returnBook(record.getId());
        assertEquals(15.0, fine);
        assertEquals(2, availableQuantity(storedBook.getId()));
        BorrowRecord returned = new BorrowDAO().findById(record.getId());
        assertNotNull(returned);
        assertEquals("RETURNED", returned.getStatus());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(15.0, returned.getFineAmount());

        FineDAO fineDAO = new FineDAO();
        FineRecord fineRecord = fineDAO.findAll().stream()
                .filter(item -> item.getBorrowRecordId() == record.getId())
                .findFirst()
                .orElse(null);
        assertNotNull(fineRecord);
        assertEquals(15.0, fineRecord.getAmount());
        assertEquals("PENDING", fineRecord.getStatus());
        assertTrue(new NotificationDAO().findByStudent(storedStudent.getId())
                .stream().anyMatch(notification ->
                        "RETURN_SUCCESS".equals(notification.type())));

        FineService fineService = new FineService();
        fineService.markPaid(fineRecord.getId());
        FineRecord paid = fineDAO.findAll().stream()
                .filter(item -> item.getId() == fineRecord.getId())
                .findFirst()
                .orElseThrow();
        assertEquals("PAID", paid.getStatus());
        assertTrue(fineDAO.sumCollected() >= 15.0);
    }

    @Test
    void normalReturnHasNoFineAndPersistsReturnDate() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        Student student = createStudent();
        studentService.register(student, username, "test1234");
        Student storedStudent = findStudentByUsername(username);

        BookService bookService = new BookService();
        String isbn = "P3-NORMAL-" + suffix;
        Book book = createBook(isbn);
        bookService.addBook(book);
        Book storedBook = findBookByIsbn(isbn);

        LocalDate issueDate = LocalDate.now().minusDays(2);
        new BorrowService().issueBook(storedStudent.getId(), storedBook.getId(),
                issueDate, issueDate.plusDays(14));
        BorrowRecord record = findLatestBorrow(
                storedStudent.getId(), storedBook.getId());
        assertNotNull(record);

        double fine = new ReturnService().returnBook(record.getId());
        assertEquals(0.0, fine);
        BorrowRecord returned = new BorrowDAO().findById(record.getId());
        assertEquals("RETURNED", returned.getStatus());
        assertEquals(LocalDate.now(), returned.getReturnDate());
        assertEquals(2, availableQuantity(storedBook.getId()));
        assertEquals(1, new FineDAO().findAll().stream()
                .filter(item -> item.getBorrowRecordId() == record.getId())
                .count());
    }

    @Test
    void duplicateAndInvalidReturnsAreRejected() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        Student student = createStudent();
        studentService.register(student, username, "test1234");
        Student storedStudent = findStudentByUsername(username);

        BookService bookService = new BookService();
        String isbn = "P3-DUP-" + suffix;
        Book book = createBook(isbn);
        bookService.addBook(book);
        Book storedBook = findBookByIsbn(isbn);

        LocalDate issueDate = LocalDate.now().minusDays(10);
        new BorrowService().issueBook(storedStudent.getId(), storedBook.getId(),
                issueDate, issueDate.plusDays(14));
        BorrowRecord record = findLatestBorrow(
                storedStudent.getId(), storedBook.getId());

        ReturnService returnService = new ReturnService();
        double fine = returnService.returnBook(record.getId());
        assertTrue(fine >= 0);
        assertThrows(LibraryException.class,
                () -> returnService.returnBook(record.getId()));
        assertThrows(LibraryException.class,
                () -> returnService.returnBook(-100));
        long fineRows = new FineDAO().findAll().stream()
                .filter(item -> item.getBorrowRecordId() == record.getId())
                .count();
        assertTrue(fineRows <= 1);
    }

    @Test
    void fineDaoAndReportServiceCalculateTotals() throws Exception {
        FineDAO fineDAO = new FineDAO();
        ReportService reportService = new ReportService();

        Map<String, Object> summary = reportService.getDashboardSummary();
        assertTrue(summary.containsKey("Total Books"));
        assertTrue(summary.containsKey("Issued Books"));
        assertTrue(summary.containsKey("Pending Fines"));
        assertEquals(new BookDAO().countTotal(), summary.get("Total Books"));
        assertEquals(new BorrowDAO().countIssued(), summary.get("Issued Books"));
        assertEquals(new StudentDAO().findAll().size(),
                summary.get("Registered Students"));
        assertEquals(5.0, new BorrowDAO().getFinePerDay(), 0.001);
        assertTrue(!reportService.getCategoryAvailability().isEmpty());
        assertNotNull(fineDAO.findAll());
        assertTrue(fineDAO.sumPending() >= 0.0);
        assertTrue(fineDAO.sumCollected() >= 0.0);
    }

    @Test
    void expandedCatalogueAndMigrationTablesAreAvailable() throws Exception {
        BookDAO bookDAO = new BookDAO();
        assertTrue(bookDAO.findAll().size() >= 60);
        assertTrue(bookDAO.findCategories().containsAll(java.util.Set.of(
                "Programming", "Data Structures and Algorithms",
                "Artificial Intelligence", "Machine Learning",
                "Database Management Systems", "Engineering",
                "Career Development", "English Novels", "Kannada Literature")));
        assertTrue(bookDAO.search("C++", "Programming").stream()
                .anyMatch(book -> book.getTitle().contains("C++")));
        assertTrue(bookDAO.search("Python", "Programming").stream()
                .anyMatch(book -> book.getTitle().contains("Python")));
        assertTrue(bookDAO.search("Artificial Intelligence", "Artificial Intelligence")
                .stream().findAny().isPresent());
        assertTrue(bookDAO.search("Samskara", "Kannada Literature").stream()
                .anyMatch(book -> "Samskara".equals(book.getTitle())));
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) AS total
                     FROM books
                     WHERE description IS NULL OR trim(description) = ''
                        OR cover_path IS NULL OR trim(cover_path) = ''
                     """);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertEquals(0, result.getInt("total"));
        }
        assertTrue(new DigitalResourceDAO().findActive().size() >= 3);
        assertTrue(new PurchaseCatalogueDAO().findActive().size() >= 60);
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*) AS total FROM sqlite_master
                     WHERE type = 'table' AND name IN (
                         'categories', 'reservations', 'notifications',
                         'library_settings', 'digital_resources',
                         'purchase_catalogue', 'purchase_history'
                     )
                     """);
             ResultSet result = statement.executeQuery()) {
            assertTrue(result.next());
            assertEquals(7, result.getInt("total"));
        }
    }

    @Test
    void purchaseCatalogueRecordsStudentPurchase() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        studentService.register(createStudent(), username, "test1234");
        Student student = findStudentByUsername(username);
        PurchaseCatalogueDAO.PurchaseItem item =
                new PurchaseCatalogueDAO().findActive().get(0);

        new PurchaseCatalogueDAO().recordPurchase(student.getId(), item.id());

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT COUNT(*) FROM purchase_history "
                             + "WHERE student_id = ? AND purchase_item_id = ?")) {
            statement.setInt(1, student.getId());
            statement.setInt(2, item.id());
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                assertEquals(1, result.getInt(1));
            }
        }
    }

    @Test
    void duplicateBookAndUnavailableBookAreRejected() throws Exception {
        String isbn = "P3-" + suffix;
        BookService bookService = new BookService();
        Book book = createBook(isbn);
        bookService.addBook(book);

        Book duplicate = createBook(isbn);
        DuplicateRecordException duplicateError = assertThrows(
                DuplicateRecordException.class,
                () -> bookService.addBook(duplicate));
        assertTrue(duplicateError.getMessage().contains("ISBN"));

        Book unavailable = createBook("P3-unavailable-" + suffix);
        unavailable.setAvailableQuantity(0);
        bookService.addBook(unavailable);
        Book storedUnavailable = findBookByIsbn(unavailable.getIsbn());

        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        studentService.register(createStudent(), username, "test1234");
        Student student = findStudentByUsername(username);

        LibraryException unavailableError = assertThrows(
                LibraryException.class,
                () -> new BorrowService().issueBook(
                        student.getId(), storedUnavailable.getId()));
        assertTrue(unavailableError.getMessage()
                .contains("unavailable"));
    }

    @Test
    void invalidDatesAndDuplicateReturnsAreRejected() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        studentService.register(createStudent(), username, "test1234");
        Student student = findStudentByUsername(username);

        String isbn = "P3-" + suffix;
        BookService bookService = new BookService();
        bookService.addBook(createBook(isbn));
        Book book = findBookByIsbn(isbn);

        LocalDate today = LocalDate.now();
        LibraryException invalidDateError = assertThrows(
                LibraryException.class,
                () -> new BorrowService().issueBook(
                        student.getId(), book.getId(),
                        today, today.minusDays(1)));
        assertTrue(invalidDateError.getMessage().contains("invalid"));

        BorrowService borrowService = new BorrowService();
        borrowService.issueBook(
                student.getId(), book.getId(),
                today, today.plusDays(BorrowService.BORROWING_DAYS));
        BorrowRecord record = findLatestBorrow(student.getId(), book.getId());
        assertNotNull(record);

        ReturnService returnService = new ReturnService();
        assertThrows(LibraryException.class,
                () -> returnService.returnBook(0));
        assertThrows(LibraryException.class,
                () -> returnService.returnBook(Integer.MAX_VALUE));
        returnService.returnBook(record.getId());
        LibraryException duplicateReturnError = assertThrows(
                LibraryException.class,
                () -> returnService.returnBook(record.getId()));
        assertTrue(duplicateReturnError.getMessage()
                .contains("already been returned"));
        assertEquals(2, availableQuantity(book.getId()));
        assertEquals(1, new NotificationDAO().findByStudent(student.getId())
                .stream().filter(notification ->
                        "RETURN_SUCCESS".equals(notification.type())).count());
        assertEquals(1, new FineDAO().findAll().stream()
                .filter(fine -> fine.getBorrowRecordId() == record.getId())
                .count());
    }

    @Test
    void reservationsAndNotificationsEnforceStudentOwnership() throws Exception {
        String username = "phase3_" + suffix;
        StudentService studentService = new StudentService();
        studentService.register(createStudent(), username, "test1234");
        Student student = findStudentByUsername(username);
        Student otherStudent = createStudent();
        otherStudent.setEmail("phase3_other_" + suffix + "@library.local");
        studentService.register(otherStudent, "phase3_other_" + suffix, "test1234");
        Student other = findStudentByUsername("phase3_other_" + suffix);

        BookService bookService = new BookService();
        String isbn = "P3-reservation-" + suffix;
        bookService.addBook(createBook(isbn));
        Book book = findBookByIsbn(isbn);

        ReservationDAO reservations = new ReservationDAO();
        reservations.reserve(student.getId(), book.getId());
        assertThrows(Exception.class,
                () -> reservations.reserve(student.getId(), book.getId()));
        int reservationId = reservations.findByStudent(student.getId()).get(0).id();
        assertThrows(Exception.class,
                () -> reservations.cancel(reservationId, other.getId()));

        reservations.cancel(reservationId, student.getId());

        NotificationDAO notifications = new NotificationDAO();
        notifications.create(student.getId(), "Test", "Test message", "TEST");
        int notificationId = notifications.findByStudent(student.getId()).get(0).id();
        assertThrows(Exception.class,
                () -> notifications.markRead(notificationId, other.getId()));
        notifications.markRead(notificationId, student.getId());
        assertEquals(0, notifications.countUnread(student.getId()));
    }

    @Test
    void studentDaoFindByUserAndIdOperationsWork() throws Exception {
        String username = "phase3_" + suffix;
        StudentService service = new StudentService();
        service.register(createStudent(), username, "test1234");

        Student student = findStudentByUsername(username);
        StudentDAO dao = new StudentDAO();
        assertNotNull(dao.findById(student.getId()));
        assertNotNull(dao.findByUserId(student.getUserId()));
    }

    private static Student createStudent() {
        Student student = new Student();
        student.setFullName("Phase 3 Student");
        student.setEmail("phase3_" + suffix + "@library.local");
        student.setPhone("9876543210");
        student.setDepartment("Computer Science");
        student.setEligible(true);
        return student;
    }

    private static Book createBook(String isbn) {
        Book book = new Book();
        book.setIsbn(isbn);
        book.setTitle("Phase 3 Unit Book");
        book.setAuthor("Phase 3 Author");
        book.setPublisher("Phase 3 Publisher");
        book.setCategory("Testing");
        book.setPublicationYear(2026);
        book.setTotalQuantity(2);
        book.setAvailableQuantity(2);
        return book;
    }

    private static Student findStudentByUsername(String username) throws Exception {
        String sql = """
                SELECT s.*, u.username
                FROM students s JOIN users u ON u.id = s.user_id
                WHERE u.username = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    return null;
                }
                Student student = new Student();
                student.setId(result.getInt("id"));
                student.setUserId(result.getInt("user_id"));
                student.setFullName(result.getString("full_name"));
                student.setEmail(result.getString("email"));
                student.setPhone(result.getString("phone"));
                student.setDepartment(result.getString("department"));
                student.setUsername(result.getString("username"));
                student.setEligible(result.getInt("eligible") == 1);
                return student;
            }
        }
    }

    private static Book findBookByIsbn(String isbn) throws Exception {
        return new BookDAO().findAll().stream()
                .filter(book -> isbn.equals(book.getIsbn()))
                .findFirst()
                .orElse(null);
    }

    private static BorrowRecord findLatestBorrow(int studentId, int bookId)
            throws Exception {
        for (BorrowRecord record : new BorrowDAO().findAll()) {
            if (record.getStudentId() == studentId
                    && record.getBookId() == bookId
                    && "BORROWED".equals(record.getStatus())) {
                return record;
            }
        }
        return null;
    }

    private static int availableQuantity(int bookId) throws Exception {
        String sql = "SELECT available_quantity FROM books WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, bookId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("available_quantity") : -1;
            }
        }
    }
}
