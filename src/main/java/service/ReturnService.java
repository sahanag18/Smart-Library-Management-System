package service;

import dao.BorrowDAO;
import exception.LibraryException;
import exception.InvalidOperationException;
import util.DateUtil;

import java.time.LocalDate;

public class ReturnService {
    public static final double FINE_PER_OVERDUE_DAY = 5.0;
    private final BorrowDAO borrowDAO = new BorrowDAO();

    public double returnBook(int borrowId, LocalDate dueDate) throws LibraryException {
        if (borrowId < 1) {
            throw new InvalidOperationException("Select a valid borrowing record.");
        }
        LocalDate returnDate = LocalDate.now();
        long overdueDays = DateUtil.overdueDays(dueDate, returnDate);
        double fineAmount = overdueDays * FINE_PER_OVERDUE_DAY;
        try {
            borrowDAO.returnBook(borrowId, returnDate, fineAmount);
            return fineAmount;
        } catch (Exception ex) {
            throw new LibraryException(ex.getMessage(), ex);
        }
    }
}
