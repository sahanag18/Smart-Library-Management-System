package dao;

import database.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class DigitalResourceDAO {
    public List<DigitalResource> findActive() throws Exception {
        String sql = """
                SELECT id, title, author, category, language, description, resource_url
                FROM digital_resources
                WHERE active = 1
                ORDER BY title
                """;
        List<DigitalResource> resources = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                resources.add(new DigitalResource(
                        result.getInt("id"),
                        result.getString("title"),
                        result.getString("author"),
                        result.getString("category"),
                        result.getString("language"),
                        result.getString("description"),
                        result.getString("resource_url")));
            }
        }
        return resources;
    }

    public record DigitalResource(int id, String title, String author,
                                  String category, String language,
                                  String description, String resourceUrl) {
    }
}
