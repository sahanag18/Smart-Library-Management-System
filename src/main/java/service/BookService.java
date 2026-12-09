package service;

import dao.BookDAO;
import exception.LibraryException;
import exception.DuplicateRecordException;
import model.Book;
import util.ValidationUtil;

import java.util.List;

public class BookService {
    private final BookDAO bookDAO = new BookDAO();

    public void addBook(Book book) throws LibraryException {
        validateBook(book);
        try {
            if (bookDAO.isbnExists(book.getIsbn())) {
                throw new DuplicateRecordException("A book with this ISBN already exists.");
            }
            bookDAO.create(book);
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException("Could not add the book.", ex);
        }
    }

    public void updateBook(Book book) throws LibraryException {
        if (book == null) {
            throw new LibraryException("Book details are required.");
        }
        validateBook(book);
        try {
            Book existing = bookDAO.findById(book.getId());
            if (existing != null
                    && !existing.getIsbn().equalsIgnoreCase(book.getIsbn())) {
                if (bookDAO.isbnExists(book.getIsbn())) {
                    throw new DuplicateRecordException(
                            "A book with this ISBN already exists.");
                }
            }
            bookDAO.update(book);
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException("Could not update the book.", ex);
        }
    }

    public void deleteBook(int bookId) throws LibraryException {
        try {
            if (!bookDAO.delete(bookId)) {
                throw new LibraryException(
                        "This book has borrowing history and cannot be deleted.");
            }
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException("Could not delete the book.", ex);
        }
    }

    public Book findById(int id) throws LibraryException {
        try {
            return bookDAO.findById(id);
        } catch (Exception ex) {
            throw new LibraryException("Could not load the book.", ex);
        }
    }

    public List<Book> findAll() throws LibraryException {
        try {
            return bookDAO.findAll();
        } catch (Exception ex) {
            throw new LibraryException("Could not load books.", ex);
        }
    }

    public List<Book> search(String search, String category) throws LibraryException {
        try {
            return bookDAO.search(search, category);
        } catch (Exception ex) {
            throw new LibraryException("Could not search books.", ex);
        }
    }

    private void validateBook(Book book) throws LibraryException {
        if (book == null) {
            throw new LibraryException("Book details are required.");
        }
        if (ValidationUtil.isBlank(book.getIsbn())
                || ValidationUtil.isBlank(book.getTitle())
                || ValidationUtil.isBlank(book.getAuthor())
                || ValidationUtil.isBlank(book.getPublisher())
                || ValidationUtil.isBlank(book.getCategory())) {
            throw new LibraryException("Complete all required book fields.");
        }
        if (book.getPublicationYear() < 1450 || book.getPublicationYear() > 2100) {
            throw new LibraryException("Enter a valid publication year.");
        }
        if (book.getTotalQuantity() < 1) {
            throw new LibraryException("Total quantity must be at least 1.");
        }
        if (book.getAvailableQuantity() < 0
                || book.getAvailableQuantity() > book.getTotalQuantity()) {
            throw new LibraryException("Available quantity must be between 0 and total quantity.");
        }
    }
}
