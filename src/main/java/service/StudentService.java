package service;

import dao.StudentDAO;
import dao.UserDAO;
import exception.LibraryException;
import model.Student;
import org.mindrot.jbcrypt.BCrypt;
import util.ValidationUtil;

import java.sql.SQLException;
import java.util.List;

public class StudentService {
    private final StudentDAO studentDAO = new StudentDAO();
    private final UserDAO userDAO = new UserDAO();

    public void register(Student student, String username, String password) throws LibraryException {
        if (student == null) {
            throw new LibraryException("Student details are required.");
        }
        validateStudent(student);
        if (ValidationUtil.isBlank(username) || ValidationUtil.isBlank(password)) {
            throw new LibraryException("Username and password are required.");
        }
        if (username.trim().length() < 3) {
            throw new LibraryException(
                    "Username must contain at least 3 characters.");
        }
        if (password.length() < 6) {
            throw new LibraryException("Password must contain at least 6 characters.");
        }
        try {
            if (userDAO.usernameExists(username.trim())) {
                throw new LibraryException("This username is already registered.");
            }
            if (studentDAO.emailExists(student.getEmail())) {
                throw new LibraryException("This email is already registered.");
            }
            String passwordHash = BCrypt.hashpw(password, BCrypt.gensalt());
            studentDAO.register(username.trim(), passwordHash, student);
        } catch (LibraryException ex) {
            throw ex;
        } catch (SQLException ex) {
            throw new LibraryException("Could not register student: " + ex.getMessage(), ex);
        } catch (Exception ex) {
            throw new LibraryException("Could not register student.", ex);
        }
    }

    public void update(Student student) throws LibraryException {
        if (student == null) {
            throw new LibraryException("Student details are required.");
        }
        validateStudent(student);
        try {
            if (studentDAO.emailExistsExcludingId(
                    student.getEmail(), student.getId())) {
                throw new LibraryException(
                        "This email is already registered.");
            }
            studentDAO.update(student);
        } catch (LibraryException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new LibraryException("Could not update student.", ex);
        }
    }

    public void delete(int studentId) throws LibraryException {
        try {
            studentDAO.delete(studentId);
        } catch (Exception ex) {
            throw new LibraryException("Could not delete student.", ex);
        }
    }

    public List<Student> findAll() throws LibraryException {
        try {
            return studentDAO.findAll();
        } catch (Exception ex) {
            throw new LibraryException("Could not load students.", ex);
        }
    }

    public Student findById(int id) throws LibraryException {
        try {
            return studentDAO.findById(id);
        } catch (Exception ex) {
            throw new LibraryException("Could not load student.", ex);
        }
    }

    public Student findByUserId(int userId) throws LibraryException {
        try {
            return studentDAO.findByUserId(userId);
        } catch (Exception ex) {
            throw new LibraryException("Could not load student profile.", ex);
        }
    }

    private void validateStudent(Student student) throws LibraryException {
        if (student == null) {
            throw new LibraryException("Student details are required.");
        }
        if (ValidationUtil.isBlank(student.getFullName())
                || ValidationUtil.isBlank(student.getEmail())
                || ValidationUtil.isBlank(student.getPhone())
                || ValidationUtil.isBlank(student.getDepartment())) {
            throw new LibraryException("Complete all student information fields.");
        }
        if (!ValidationUtil.isValidEmail(student.getEmail())) {
            throw new LibraryException("Enter a valid email address.");
        }
        if (!ValidationUtil.isValidPhone(student.getPhone())) {
            throw new LibraryException("Enter a valid phone number with 7 to 15 digits.");
        }
    }
}
