package smoke;

import dao.BorrowDAO;
import database.DatabaseConnection;
import database.DatabaseInitializer;
import model.Admin;
import model.Book;
import model.BorrowRecord;
import model.FineRecord;
import model.Student;
import model.User;
import service.AuthenticationService;
import service.BookService;
import service.BorrowService;
import service.FineService;
import service.ReturnService;
import service.StudentService;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;

public final class BackendSmokeTest {
    private BackendSmokeTest() {
    }

    public static void main(String[] args) throws Exception {
        DatabaseInitializer.initialize();

        AuthenticationService authentication = new AuthenticationService();
        User admin = authentication.authenticate("admin", "admin123");
        if (!(admin instanceof Admin)) {
            throw new AssertionError("Runtime polymorphism did not return an Admin.");
        }
        if (!"ADMIN".equals(admin.getRole().name())) {
            throw new AssertionError("Administrator authentication failed.");
        }

        StudentService studentService = new StudentService();
        String username = "backend_test_" + System.currentTimeMillis();
        Student student = new Student();
        student.setFullName("Backend Test Student");
        student.setEmail(username + "@library.local");
        student.setPhone("9876543210");
        student.setDepartment("Computer Science");
        student.setEligible(true);
        studentService.register(student, username, "test1234");

        Student foundStudent = studentService.findById(
                findStudentIdByUsername(username));
        if (foundStudent == null || !"Backend Test Student".equals(foundStudent.getFullName())) {
            throw new AssertionError("Student CRUD create/retrieve failed.");
        }
        foundStudent.setDepartment("Information Technology");
        studentService.update(foundStudent);
        if (!"Information Technology".equals(
                studentService.findById(foundStudent.getId()).getDepartment())) {
            throw new AssertionError("Student CRUD update failed.");
        }

        BookService bookService = new BookService();
        Book testBook = new Book();
        testBook.setIsbn("TEST-" + System.currentTimeMillis());
        testBook.setTitle("Backend Test Book");
        testBook.setAuthor("Test Author");
        testBook.setPublisher("Test Publisher");
        testBook.setCategory("Testing");
        testBook.setPublicationYear(2026);
        testBook.setTotalQuantity(2);
        testBook.setAvailableQuantity(2);
        bookService.addBook(testBook);

        testBook = findBookByIsbn(testBook.getIsbn());
        testBook.setTitle("Updated Backend Test Book");
        bookService.updateBook(testBook);
        if (!"Updated Backend Test Book".equals(
                bookService.findById(testBook.getId()).getTitle())) {
            throw new AssertionError("Book CRUD update failed.");
        }

        BorrowService borrowService = new BorrowService();
        LocalDate issueDate = LocalDate.now();
        LocalDate normalDueDate = issueDate.plusDays(BorrowService.BORROWING_DAYS);
        LocalDate overdueDueDate = issueDate.minusDays(3);
        borrowService.issueBook(foundStudent.getId(), testBook.getId(),
                issueDate, normalDueDate);

        BorrowRecord borrowed = findLatestBorrow(
                foundStudent.getId(), testBook.getId());
        if (borrowed == null || !"BORROWED".equals(borrowed.getStatus())) {
            throw new AssertionError("Borrowing operation failed.");
        }
        if (!testBookMatchesAvailableQuantity(testBook.getId(), 1)) {
            throw new AssertionError("Book quantity was not reduced after borrowing.");
        }

        ReturnService returnService = new ReturnService();
        double fine = returnService.returnBook(borrowed.getId(), overdueDueDate);
        if (fine <= 0) {
            throw new AssertionError("Overdue fine calculation failed.");
        }
        if (!testBookMatchesAvailableQuantity(testBook.getId(), 2)) {
            throw new AssertionError("Book quantity was not restored after returning.");
        }

        FineService fineService = new FineService();
        FineRecord fineRecord = findFineByBorrowId(borrowed.getId());
        if (fineRecord == null) {
            throw new AssertionError("Fine record was not created.");
        }
        fineService.markPaid(fineRecord.getId());

        if (authentication.authenticate(username, "test1234").getRole().name()
                .equals("STUDENT") == false) {
            throw new AssertionError("Registered student authentication failed.");
        }

        cleanupBorrowAndFine(borrowed.getId());
        bookService.deleteBook(testBook.getId());
        studentService.delete(foundStudent.getId());

        System.out.println("Backend smoke test passed.");
        System.out.println("Administrator authentication: passed");
        System.out.println("Student CRUD: passed");
        System.out.println("Book CRUD: passed");
        System.out.println("Borrow/return: passed");
        System.out.println("Fine calculation/payment: passed");
        System.out.println("Calculated fine: " + fine);
    }

    private static int findStudentIdByUsername(String username) throws Exception {
        String sql = """
                SELECT s.id
                FROM students s JOIN users u ON u.id = s.user_id
                WHERE u.username = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, username);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new AssertionError("Registered student was not found.");
                }
                return result.getInt("id");
            }
        }
    }

    private static Book findBookByIsbn(String isbn) throws Exception {
        String sql = "SELECT * FROM books WHERE isbn = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, isbn);
            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new AssertionError("Inserted book was not found.");
                }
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
    }

    private static BorrowRecord findLatestBorrow(int studentId, int bookId)
            throws Exception {
        BorrowDAO borrowDAO = new BorrowDAO();
        for (BorrowRecord record : borrowDAO.findAll()) {
            if (record.getStudentId() == studentId
                    && record.getBookId() == bookId
                    && "BORROWED".equals(record.getStatus())) {
                return record;
            }
        }
        return null;
    }

    private static boolean testBookMatchesAvailableQuantity(int bookId, int expected)
            throws Exception {
        String sql = "SELECT available_quantity FROM books WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, bookId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next()
                        && result.getInt("available_quantity") == expected;
            }
        }
    }

    private static FineRecord findFineByBorrowId(int borrowId) throws Exception {
        FineService fineService = new FineService();
        for (FineRecord fine : fineService.findAll()) {
            if (fine.getBorrowRecordId() == borrowId) {
                return fine;
            }
        }
        return null;
    }

    private static void cleanupBorrowAndFine(int borrowId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement fine =
                         connection.prepareStatement(
                                 "DELETE FROM fine_records WHERE borrow_record_id = ?");
                 PreparedStatement borrow =
                         connection.prepareStatement(
                                 "DELETE FROM borrow_records WHERE id = ?")) {
                fine.setInt(1, borrowId);
                fine.executeUpdate();
                borrow.setInt(1, borrowId);
                borrow.executeUpdate();
                connection.commit();
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }
}
