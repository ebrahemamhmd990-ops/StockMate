package controller;

import database.ProductStorage;
import java.util.ArrayList;
import model.Product;

public class ProductManager {

    private ArrayList<Product> products;

    public ProductManager() {
        // Do not silently continue with an empty list if the database cannot
        // be read. The application must show the startup error instead.
        products = ProductStorage.loadProducts();
    }

    public boolean addProduct(Product product) {
        if (!isValidProduct(product) || searchProduct(product.getId()) != null) {
            return false;
        }

        ArrayList<Product> updatedProducts = new ArrayList<>(products);
        updatedProducts.add(product);

        if (!save(updatedProducts)) {
            return false;
        }

        products = updatedProducts;
        return true;
    }

    public ArrayList<Product> getAllProducts() {
        // Protect the manager's internal collection from external changes.
        return new ArrayList<>(products);
    }

    public Product searchProduct(int id) {
        for (Product product : products) {
            if (product.getId() == id) {
                return product;
            }
        }
        return null;
    }

    public ArrayList<Product> searchProducts(String keyword) {
        ArrayList<Product> results = new ArrayList<>();

        if (keyword == null || keyword.trim().isEmpty()) {
            return results;
        }

        String searchText = keyword.trim().toLowerCase();

        for (Product product : products) {
            boolean nameMatches =
                product.getName().toLowerCase().contains(searchText);
            boolean categoryMatches =
                product.getCategory().toLowerCase().contains(searchText);

            if (nameMatches || categoryMatches) {
                results.add(product);
            }
        }

        return results;
    }

    public boolean updateProduct(int id, String name, String category,
                                 int quantity, double price) {
        Product updatedProduct = new Product(id, name, category, quantity, price);

        if (!isValidProduct(updatedProduct)) {
            return false;
        }

        int index = -1;
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getId() == id) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            return false;
        }

        ArrayList<Product> updatedProducts = new ArrayList<>(products);
        updatedProducts.set(index, updatedProduct);

        if (!save(updatedProducts)) {
            return false;
        }

        products = updatedProducts;
        return true;
    }

    public boolean deleteProduct(int id) {
        int index = -1;
        for (int i = 0; i < products.size(); i++) {
            if (products.get(i).getId() == id) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            return false;
        }

        ArrayList<Product> updatedProducts = new ArrayList<>(products);
        updatedProducts.remove(index);

        if (!save(updatedProducts)) {
            return false;
        }

        products = updatedProducts;
        return true;
    }

    private boolean isValidProduct(Product product) {
        return product != null
            && product.getId() > 0
            && product.getName() != null
            && !product.getName().trim().isEmpty()
            && product.getCategory() != null
            && !product.getCategory().trim().isEmpty()
            && product.getQuantity() >= 0
            && Double.isFinite(product.getPrice())
            && product.getPrice() >= 0;
    }

    private boolean save(ArrayList<Product> updatedProducts) {
        return ProductStorage.saveProducts(updatedProducts);
    }
}
