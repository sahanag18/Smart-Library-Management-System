package dao;

import database.DatabaseConnection;
import model.Student;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {
    public int register(String username, String passwordHash, Student student) throws Exception {
        String userSql =
                "INSERT INTO users(username, password_hash, role) VALUES (?, ?, 'STUDENT')";
        String studentSql = """
                INSERT INTO students(user_id, full_name, email, phone, department, eligible)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        Connection connection = DatabaseConnection.getConnection();
        try {
            connection.setAutoCommit(false);
            int userId;
            try (PreparedStatement userStatement =
                         connection.prepareStatement(
                                 userSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                userStatement.setString(1, username);
                userStatement.setString(2, passwordHash);
                userStatement.executeUpdate();
                try (ResultSet keys = userStatement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new Exception("Could not create the student account.");
                    }
                    userId = keys.getInt(1);
                }
            }

            try (PreparedStatement studentStatement =
                         connection.prepareStatement(
                                 studentSql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                studentStatement.setInt(1, userId);
                studentStatement.setString(2, student.getFullName());
                studentStatement.setString(3, student.getEmail());
                studentStatement.setString(4, student.getPhone());
                studentStatement.setString(5, student.getDepartment());
                studentStatement.setInt(6, student.isEligible() ? 1 : 0);
                studentStatement.executeUpdate();
                try (ResultSet keys = studentStatement.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new Exception("Could not create the student profile.");
                    }
                    connection.commit();
                    return keys.getInt(1);
                }
            }
        } catch (Exception exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
            connection.close();
        }
    }

    public int create(int userId, Student student) throws Exception {
        String sql = """
                INSERT INTO students(user_id, full_name, email, phone, department, eligible)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
            statement.setInt(1, userId);
            statement.setString(2, student.getFullName());
            statement.setString(3, student.getEmail());
            statement.setString(4, student.getPhone());
            statement.setString(5, student.getDepartment());
            statement.setInt(6, student.isEligible() ? 1 : 0);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        }
    }

    public void update(Student student) throws Exception {
        String sql = """
                UPDATE students
                SET full_name = ?, email = ?, phone = ?, department = ?, eligible = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, student.getFullName());
            statement.setString(2, student.getEmail());
            statement.setString(3, student.getPhone());
            statement.setString(4, student.getDepartment());
            statement.setInt(5, student.isEligible() ? 1 : 0);
            statement.setInt(6, student.getId());
            statement.executeUpdate();
        }
    }

    public void delete(int studentId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement studentStatement =
                     connection.prepareStatement("SELECT user_id FROM students WHERE id = ?");
             PreparedStatement historyStatement =
                     connection.prepareStatement(
                             "SELECT 1 FROM borrow_records WHERE student_id = ? LIMIT 1");
             PreparedStatement deleteStatement =
                     connection.prepareStatement("DELETE FROM users WHERE id = ?")) {
            historyStatement.setInt(1, studentId);
            try (ResultSet history = historyStatement.executeQuery()) {
                if (history.next()) {
                    throw new Exception(
                            "Student has borrowing history and cannot be deleted.");
                }
            }
            studentStatement.setInt(1, studentId);
            try (ResultSet result = studentStatement.executeQuery()) {
                if (result.next()) {
                    deleteStatement.setInt(1, result.getInt("user_id"));
                    deleteStatement.executeUpdate();
                }
            }
        }
    }

    public Student findById(int id) throws Exception {
        String sql = """
                SELECT s.*, u.username
                FROM students s JOIN users u ON u.id = s.user_id
                WHERE s.id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapStudent(result) : null;
            }
        }
    }

    public Student findByUserId(int userId) throws Exception {
        String sql = """
                SELECT s.*, u.username
                FROM students s JOIN users u ON u.id = s.user_id
                WHERE s.user_id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? mapStudent(result) : null;
            }
        }
    }

    public List<Student> findAll() throws Exception {
        List<Student> students = new ArrayList<>();
        String sql = """
                SELECT s.*, u.username
                FROM students s JOIN users u ON u.id = s.user_id
                ORDER BY s.full_name
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                students.add(mapStudent(result));
            }
        }
        return students;
    }

    public boolean emailExists(String email) throws Exception {
        String sql = "SELECT 1 FROM students WHERE LOWER(email) = LOWER(?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    public boolean emailExistsExcludingId(String email, int studentId) throws Exception {
        String sql = """
                SELECT 1 FROM students
                WHERE LOWER(email) = LOWER(?) AND id <> ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            statement.setInt(2, studentId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        }
    }

    private Student mapStudent(ResultSet result) throws Exception {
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
