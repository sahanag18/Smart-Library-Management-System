package service;

import dao.BorrowDAO;
import exception.LibraryException;
import exception.InvalidOperationException;
import model.BorrowRecord;
import util.DateUtil;

import java.time.LocalDate;

public class ReturnService {
    public static final double FINE_PER_OVERDUE_DAY = 5.0;
    private final BorrowDAO borrowDAO = new BorrowDAO();

    public double returnBook(int borrowId) throws LibraryException {
        if (borrowId < 1) {
            throw new InvalidOperationException("Select a valid borrowing record.");
        }
        LocalDate returnDate = LocalDate.now();
        try {
            BorrowRecord record = borrowDAO.findById(borrowId);
            if (record == null) {
                throw new InvalidOperationException("Borrowing record was not found.");
            }
            if (!"BORROWED".equals(record.getStatus())) {
                throw new InvalidOperationException("This book has already been returned.");
            }
            long overdueDays = DateUtil.overdueDays(record.getDueDate(), returnDate);
            double fineAmount = overdueDays * borrowDAO.getFinePerDay();
            borrowDAO.returnBook(borrowId, returnDate, fineAmount);
            return fineAmount;
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException(ex.getMessage(), ex);
        }
    }

    public double getFinePerOverdueDay() throws LibraryException {
        try {
            return borrowDAO.getFinePerDay();
        } catch (Exception ex) {
            throw new LibraryException("Could not load the library fine setting.", ex);
        }
    }

    /**
     * Kept for source compatibility with older callers. The persisted due date
     * is authoritative so callers cannot alter the fine calculation.
     */
    public double returnBook(int borrowId, LocalDate ignoredDueDate) throws LibraryException {
        return returnBook(borrowId);
    }
}
