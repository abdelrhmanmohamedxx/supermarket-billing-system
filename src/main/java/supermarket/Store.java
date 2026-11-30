package supermarket;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The store's product catalogue (inventory). */
public final class Store {

    private final List<Product> products = new ArrayList<>();

    /** Creates a store with the built-in sample products. */
    public Store() {
        addProduct(new Product(1, "Milk", new BigDecimal("30"), 50));
        addProduct(new Product(2, "Bread", new BigDecimal("10"), 80));
        addProduct(new Product(3, "Rice", new BigDecimal("65"), 40));
        addProduct(new Product(4, "Cheese", new BigDecimal("45"), 25));
    }

    /** Creates a store with the given products. */
    public Store(List<Product> initialProducts) {
        for (Product product : initialProducts) {
            addProduct(product);
        }
    }

    private void addProduct(Product product) {
        if (findById(product.getId()) != null) {
            throw new IllegalArgumentException("Duplicate product id: " + product.getId());
        }
        products.add(product);
    }

    /** Returns a read-only view of the products. */
    public List<Product> getProducts() {
        return Collections.unmodifiableList(products);
    }

    /** Returns the product with the given id, or {@code null} if there is none. */
    public Product findById(int id) {
        for (Product product : products) {
            if (product.getId() == id) {
                return product;
            }
        }
        return null;
    }

    /**
     * Returns the first product whose name contains {@code query}, ignoring case and surrounding spaces.
     * An empty or blank query finds nothing.
     */
    public Optional<Product> findByName(String query) {
        if (query == null || query.isBlank()) {
            return Optional.empty();
        }
        String key = query.trim().toLowerCase(Locale.ROOT);
        for (Product product : products) {
            if (product.getName().toLowerCase(Locale.ROOT).contains(key)) {
                return Optional.of(product);
            }
        }
        return Optional.empty();
    }
}
