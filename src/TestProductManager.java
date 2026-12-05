import controller.ProductManager;
import database.DatabaseConnection;
import model.Product;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

public class TestProductManager {

    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        Path testDirectory = Files.createTempDirectory("stockmate-tests-");
        Path testDatabase = testDirectory.resolve("test-stockmate.db");
        Path isolatedLegacyFile = testDirectory.resolve("no-legacy-data.txt");

        // Set both paths before ProductStorage or DatabaseConnection is used.
        System.setProperty("stockmate.db.path", testDatabase.toString());
        System.setProperty("stockmate.legacy.path", isolatedLegacyFile.toString());

        try {
            DatabaseConnection.initializeDatabase();
            runProductManagerTests(testDatabase, testDirectory);
            System.out.println("\nAll " + passed + " StockMate tests passed.");
        } finally {
            System.clearProperty("stockmate.db.path");
            System.clearProperty("stockmate.legacy.path");
            deleteDirectory(testDirectory);
        }
    }

    private static void runProductManagerTests(
            Path testDatabase, Path testDirectory) throws Exception {

        ProductManager manager = new ProductManager();

        Product keyboard = new Product(
            100, "Keyboard", "Accessories", 10, 500
        );
        check(manager.addProduct(keyboard),
            "A valid product should be added");

        check(!manager.addProduct(new Product(
            100, "Duplicate", "Accessories", 2, 100
        )), "A duplicate product ID should be rejected");

        check(!manager.addProduct(new Product(
            101, "Invalid Quantity", "Electronics", -1, 100
        )), "A negative quantity should be rejected");

        check(!manager.addProduct(new Product(
            102, "Invalid Price", "Electronics", 1, -100
        )), "A negative price should be rejected");

        check(manager.searchProduct(100) != null,
            "Product should be searchable by ID");

        check(manager.searchProducts("key").size() == 1,
            "Product search should match its name");

        check(manager.searchProducts("access").size() == 1,
            "Product search should match its category");

        check(manager.searchProducts("not-found").isEmpty(),
            "An unmatched search should return no results");

        check(manager.updateProduct(
            100, "Gaming Keyboard", "Accessories", 15, 700
        ), "An existing product should be updated");

        Product updated = manager.searchProduct(100);
        check(updated != null && updated.getName().equals("Gaming Keyboard")
                && updated.getQuantity() == 15,
            "Updated values should be available in memory");

        // A returned list must not allow callers to mutate manager state.
        manager.getAllProducts().clear();
        check(manager.getAllProducts().size() == 1,
            "The returned product list should be a defensive copy");

        // Force a save failure by temporarily pointing SQLite at a directory.
        // The manager must keep its previous in-memory state.
        System.setProperty("stockmate.db.path", testDirectory.toString());
        check(!manager.addProduct(new Product(
            200, "Must Not Be Added", "Testing", 1, 1
        )), "A database write failure should be reported");
        check(manager.searchProduct(200) == null,
            "A failed save must not change in-memory inventory");

        // Restore the isolated database and verify persisted data.
        System.setProperty("stockmate.db.path", testDatabase.toString());
        ProductManager reloadedManager = new ProductManager();
        check(reloadedManager.searchProduct(100) != null
                && reloadedManager.searchProduct(100).getName()
                    .equals("Gaming Keyboard"),
            "Updated product data should persist after reloading");

        check(reloadedManager.deleteProduct(100),
            "An existing product should be deleted");
        check(reloadedManager.searchProduct(100) == null,
            "Deleted product should no longer be available");

        ProductManager afterDelete = new ProductManager();
        check(afterDelete.getAllProducts().isEmpty(),
            "Deletion should persist in the database");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
        passed++;
        System.out.println("PASS: " + message);
    }

    private static void deleteDirectory(Path directory) throws IOException {
        if (!Files.exists(directory)) {
            return;
        }

        try (var paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder())
                .forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException e) {
                        throw new RuntimeException(
                            "Could not clean up test file: " + path, e
                        );
                    }
                });
        }
    }
}
