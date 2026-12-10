package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class PurchaseCatalogueDAO {
    public List<PurchaseItem> findActive() throws Exception {
        String sql = """
                SELECT id, title, author, category, price_text, purchase_url
                FROM purchase_catalogue
                WHERE active = 1
                ORDER BY title
                """;
        List<PurchaseItem> items = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                items.add(new PurchaseItem(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("author"),
                        result.getString("category"),
                        result.getString("price_text"),
                        result.getString("purchase_url")));
            }
        }
        return items;
    }

    public void recordPurchase(int studentId, int itemId) throws Exception {
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement item = connection.prepareStatement(
                         "SELECT 1 FROM purchase_catalogue WHERE id = ? AND active = 1");
                 PreparedStatement insert = connection.prepareStatement("""
                         INSERT INTO purchase_history(student_id, purchase_item_id, purchase_date)
                         VALUES (?, ?, ?)
                         """)) {
                item.setInt(1, itemId);
                try (ResultSet result = item.executeQuery()) {
                    if (!result.next()) {
                        throw new Exception("Purchase item is no longer available.");
                    }
                }
                insert.setInt(1, studentId);
                insert.setInt(2, itemId);
                insert.setString(3, LocalDate.now().toString());
                insert.executeUpdate();
                connection.commit();
            } catch (Exception ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    public record PurchaseItem(int id, String title, String author,
                               String category, String priceText,
                               String purchaseUrl) {
    }
}
