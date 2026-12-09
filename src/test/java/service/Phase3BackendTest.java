package service;

import dao.BookDAO;
import dao.BorrowDAO;
import dao.FineDAO;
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
        LocalDate issueDate = LocalDate.now();
        LocalDate dueDate = issueDate.plusDays(BorrowService.BORROWING_DAYS);
        LocalDate overdueDueDate = issueDate.minusDays(3);
        borrowService.issueBook(storedStudent.getId(), storedBook.getId(),
                issueDate, dueDate);

        BorrowRecord record = findLatestBorrow(
                storedStudent.getId(), storedBook.getId());
        assertNotNull(record);
        assertEquals("BORROWED", record.getStatus());
        assertEquals(1, availableQuantity(storedBook.getId()));

        ReturnService returnService = new ReturnService();
        double fine = returnService.returnBook(record.getId(), overdueDueDate);
        assertEquals(15.0, fine);
        assertEquals(2, availableQuantity(storedBook.getId()));

        FineDAO fineDAO = new FineDAO();
        FineRecord fineRecord = fineDAO.findAll().stream()
                .filter(item -> item.getBorrowRecordId() == record.getId())
                .findFirst()
                .orElse(null);
        assertNotNull(fineRecord);
        assertEquals(15.0, fineRecord.getAmount());
        assertEquals("PENDING", fineRecord.getStatus());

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
    void fineDaoAndReportServiceCalculateTotals() throws Exception {
        FineDAO fineDAO = new FineDAO();
        ReportService reportService = new ReportService();

        Map<String, Object> summary = reportService.getDashboardSummary();
        assertTrue(summary.containsKey("Total Books"));
        assertTrue(summary.containsKey("Issued Books"));
        assertTrue(summary.containsKey("Pending Fines"));
        assertNotNull(fineDAO.findAll());
        assertTrue(fineDAO.sumPending() >= 0.0);
        assertTrue(fineDAO.sumCollected() >= 0.0);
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
        returnService.returnBook(record.getId(), today.plusDays(14));
        LibraryException duplicateReturnError = assertThrows(
                LibraryException.class,
                () -> returnService.returnBook(
                        record.getId(), today.plusDays(14)));
        assertTrue(duplicateReturnError.getMessage()
                .contains("already been returned"));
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
