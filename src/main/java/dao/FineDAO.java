package dao;

import database.DatabaseConnection;
import model.FineRecord;
import util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FineDAO {
    public List<FineRecord> findAll() throws Exception {
        String sql = """
                SELECT f.*, s.full_name
                FROM fine_records f
                JOIN students s ON s.id = f.student_id
                ORDER BY f.id DESC
                """;
        List<FineRecord> fines = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                fines.add(mapFine(result));
            }
        }
        return fines;
    }

    public void markPaid(int fineId) throws Exception {
        String sql = """
                UPDATE fine_records
                SET status = 'PAID', payment_date = ?
                WHERE id = ? AND status = 'PENDING'
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, DateUtil.toIso(LocalDate.now()));
            statement.setInt(2, fineId);
            if (statement.executeUpdate() != 1) {
                throw new Exception("Fine record was not found or was already paid.");
            }
        }
    }

    public double sumCollected() throws Exception {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total "
                + "FROM fine_records WHERE status = 'PAID'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getDouble("total") : 0;
        }
    }

    public double sumPending() throws Exception {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total "
                + "FROM fine_records WHERE status = 'PENDING'";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            return result.next() ? result.getDouble("total") : 0;
        }
    }

    private FineRecord mapFine(ResultSet result) throws Exception {
        FineRecord fine = new FineRecord();
        fine.setId(result.getInt("id"));
        fine.setBorrowRecordId(result.getInt("borrow_record_id"));
        fine.setStudentId(result.getInt("student_id"));
        fine.setStudentName(result.getString("full_name"));
        fine.setAmount(result.getDouble("amount"));
        fine.setStatus(result.getString("status"));
        fine.setPaymentDate(DateUtil.fromIso(result.getString("payment_date")));
        return fine;
    }
}
