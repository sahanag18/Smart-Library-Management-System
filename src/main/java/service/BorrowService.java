package service;

import dao.BorrowDAO;
import exception.LibraryException;
import exception.InvalidOperationException;
import model.BorrowRecord;

import java.time.LocalDate;
import java.util.List;

public class BorrowService {
    public static final int BORROWING_DAYS = 14;
    public static final int BORROWING_LIMIT = 5;

    private final BorrowDAO borrowDAO = new BorrowDAO();

    public void issueBook(int studentId, int bookId) throws LibraryException {
        LocalDate issueDate = LocalDate.now();
        issueBook(studentId, bookId, issueDate, issueDate.plusDays(BORROWING_DAYS));
    }

    public void issueBook(int studentId, int bookId,
                          LocalDate issueDate, LocalDate dueDate) throws LibraryException {
        if (studentId < 1 || bookId < 1) {
            throw new InvalidOperationException("Select both a student and a book.");
        }
        if (issueDate == null || dueDate == null || dueDate.isBefore(issueDate)) {
            throw new InvalidOperationException("Borrow dates are invalid.");
        }
        try {
            borrowDAO.issue(studentId, bookId, issueDate, dueDate);
        } catch (Exception ex) {
            throw new LibraryException(ex.getMessage(), ex);
        }
    }

    public List<BorrowRecord> findAll() throws LibraryException {
        try {
            return borrowDAO.findAll();
        } catch (Exception ex) {
            throw new LibraryException("Could not load borrowing history.", ex);
        }
    }

    public List<BorrowRecord> findByStudent(int studentId) throws LibraryException {
        try {
            return borrowDAO.findByStudent(studentId);
        } catch (Exception ex) {
            throw new LibraryException("Could not load student borrowing history.", ex);
        }
    }
}
