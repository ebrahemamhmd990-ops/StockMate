package database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.util.ArrayList;
import model.Product;

public class ProductStorage {

    private static final String LEGACY_FILE = "data/products.txt";

    // Save the complete product snapshot atomically. If any statement fails,
    // SQLite rolls the transaction back and the caller keeps its old state.
    public static boolean saveProducts(ArrayList<Product> products) {
        String sql = """
            INSERT INTO products (id, name, category, quantity, price)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);

            try (Statement deleteStatement = connection.createStatement();
                 PreparedStatement insertStatement = connection.prepareStatement(sql)) {

                deleteStatement.executeUpdate("DELETE FROM products");

                for (Product product : products) {
                    insertStatement.setInt(1, product.getId());
                    insertStatement.setString(2, product.getName());
                    insertStatement.setString(3, product.getCategory());
                    insertStatement.setInt(4, product.getQuantity());
                    insertStatement.setDouble(5, product.getPrice());
                    insertStatement.addBatch();
                }

                insertStatement.executeBatch();
                connection.commit();
                return true;

            } catch (SQLException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("Error saving products: " + e.getMessage());
            return false;
        }
    }

    // A database read failure is fatal to startup. Returning an empty list
    // here could make the UI look like all inventory records disappeared.
    public static ArrayList<Product> loadProducts() {
        ArrayList<Product> products = new ArrayList<>();

        String sql = """
            SELECT id, name, category, quantity, price
            FROM products
            ORDER BY id
            """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            migrateLegacyData(connection);

            try (Statement statement = connection.createStatement();
                 ResultSet result = statement.executeQuery(sql)) {

                while (result.next()) {
                    Product product = new Product(
                        result.getInt("id"),
                        result.getString("name"),
                        result.getString("category"),
                        result.getInt("quantity"),
                        result.getDouble("price")
                    );
                    products.add(product);
                }
            }

            return products;

        } catch (SQLException | IOException e) {
            throw new IllegalStateException(
                "Unable to load inventory data from SQLite. "
                    + "The application stopped to protect your records.",
                e
            );
        }
    }

    // Import the legacy text file only once.
    private static void migrateLegacyData(Connection connection)
            throws SQLException, IOException {

        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                CREATE TABLE IF NOT EXISTS app_settings (
                    setting_key TEXT PRIMARY KEY,
                    setting_value TEXT NOT NULL
                )
                """);
        }

        String checkSql = """
            SELECT setting_value
            FROM app_settings
            WHERE setting_key = 'legacy_import_done'
            """;

        try (Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(checkSql)) {
            if (result.next()) {
                return;
            }
        }

        String legacyPath = System.getProperty(
            "stockmate.legacy.path",
            LEGACY_FILE
        );
        Path path = Paths.get(legacyPath);

        if (Files.exists(path)) {
            String insertSql = """
                INSERT OR IGNORE INTO products
                (id, name, category, quantity, price)
                VALUES (?, ?, ?, ?, ?)
                """;

            try (PreparedStatement preparedStatement =
                     connection.prepareStatement(insertSql)) {

                for (String line : Files.readAllLines(path)) {
                    String[] data = line.split("\\|", -1);

                    if (data.length != 5) {
                        continue;
                    }

                    try {
                        int id = Integer.parseInt(data[0].trim());
                        String name = data[1].trim();
                        String category = data[2].trim();
                        int quantity = Integer.parseInt(data[3].trim());
                        double price = Double.parseDouble(data[4].trim());

                        if (id <= 0 || name.isEmpty() || category.isEmpty()
                                || quantity < 0 || !Double.isFinite(price)
                                || price < 0) {
                            continue;
                        }

                        preparedStatement.setInt(1, id);
                        preparedStatement.setString(2, name);
                        preparedStatement.setString(3, category);
                        preparedStatement.setInt(4, quantity);
                        preparedStatement.setDouble(5, price);
                        preparedStatement.executeUpdate();

                    } catch (NumberFormatException e) {
                        System.err.println("Skipped invalid legacy row.");
                    }
                }
            }
        }

        try (PreparedStatement preparedStatement =
                 connection.prepareStatement("""
                     INSERT INTO app_settings (setting_key, setting_value)
                     VALUES ('legacy_import_done', 'true')
                     """)) {
            preparedStatement.executeUpdate();
        }

        System.out.println("Legacy data migration completed.");
    }
}
