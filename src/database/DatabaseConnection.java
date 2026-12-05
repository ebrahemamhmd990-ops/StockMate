package database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String DEFAULT_DATABASE_PATH = "data/stockmate.db";

    // The path can be overridden for isolated tests without changing the
    // normal application database location.
    private static Path getDatabasePath() {
        String configuredPath = System.getProperty(
            "stockmate.db.path",
            DEFAULT_DATABASE_PATH
        );
        return Paths.get(configuredPath).toAbsolutePath().normalize();
    }

    // Connect to the configured SQLite database.
    public static Connection getConnection() throws SQLException {
        String url = "jdbc:sqlite:" + getDatabasePath();
        return DriverManager.getConnection(url);
    }

    // Create the database and its tables.
    public static void initializeDatabase()
            throws SQLException, IOException {

        Path databasePath = getDatabasePath();
        Path parentDirectory = databasePath.getParent();

        if (parentDirectory != null) {
            Files.createDirectories(parentDirectory);
        }

        String productsTable = """
            CREATE TABLE IF NOT EXISTS products (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                quantity INTEGER NOT NULL CHECK(quantity >= 0),
                price REAL NOT NULL CHECK(price >= 0)
            )
            """;

        String movementsTable = """
            CREATE TABLE IF NOT EXISTS stock_movements (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                product_id INTEGER NOT NULL,
                product_name TEXT NOT NULL,
                movement_type TEXT NOT NULL
                    CHECK(movement_type IN ('IN', 'OUT')),
                quantity INTEGER NOT NULL CHECK(quantity > 0),
                previous_quantity INTEGER NOT NULL
                    CHECK(previous_quantity >= 0),
                new_quantity INTEGER NOT NULL
                    CHECK(new_quantity >= 0),
                movement_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """;

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(productsTable);
            statement.execute(movementsTable);

            statement.execute("""
                CREATE INDEX IF NOT EXISTS
                idx_movements_product_id
                ON stock_movements(product_id)
                """);

            statement.execute("""
                CREATE INDEX IF NOT EXISTS
                idx_movements_date
                ON stock_movements(movement_date)
                """);
        }
    }
}
