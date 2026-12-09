package service;

import dao.UserDAO;
import exception.LibraryException;
import org.mindrot.jbcrypt.BCrypt;

public class AuthenticationService {
    private final UserDAO userDAO = new UserDAO();

    public model.User authenticate(String username, String password) throws LibraryException {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new LibraryException("Enter both username and password.");
        }
        try {
            model.User user = userDAO.findByUsername(username.trim());
            if (user == null || !BCrypt.checkpw(password, user.getPasswordHash())) {
                throw new LibraryException("Invalid username or password.");
            }
            return user;
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException("Authentication failed: " + ex.getMessage(), ex);
        }
    }
}
