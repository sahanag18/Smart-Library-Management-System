package service;

import dao.FineDAO;
import exception.LibraryException;
import model.FineRecord;

import java.util.List;

public class FineService {
    private final FineDAO fineDAO = new FineDAO();

    public List<FineRecord> findAll() throws LibraryException {
        try {
            return fineDAO.findAll();
        } catch (Exception ex) {
            throw new LibraryException("Could not load fine records.", ex);
        }
    }

    public void markPaid(int fineId) throws LibraryException {
        if (fineId < 1) {
            throw new LibraryException("Select a fine record.");
        }
        try {
            fineDAO.markPaid(fineId);
        } catch (Exception ex) {
            throw new LibraryException("Could not record fine payment.", ex);
        }
    }

    public double sumPending() throws LibraryException {
        try {
            return fineDAO.sumPending();
        } catch (Exception ex) {
            throw new LibraryException("Could not calculate pending fines.", ex);
        }
    }

    public double sumCollected() throws LibraryException {
        try {
            return fineDAO.sumCollected();
        } catch (Exception ex) {
            throw new LibraryException("Could not calculate collected fines.", ex);
        }
    }
}
