package supermarket;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/** A product sold in the store, with a unit price (EGP) and an available stock level. */
public class Product {

    private final int id;
    private final String name;
    private final BigDecimal price;
    private int stock;

    public Product(int id, String name, BigDecimal price, int stock) {
        if (id <= 0) {
            throw new IllegalArgumentException("Product id must be positive.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be empty.");
        }
        Objects.requireNonNull(price, "price");
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Stock cannot be negative.");
        }
        this.id = id;
        this.name = name.trim();
        this.price = price.setScale(2, RoundingMode.HALF_UP);
        this.stock = stock;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public int getStock() {
        return stock;
    }

    /**
     * Removes {@code quantity} units from stock.
     *
     * @return {@code true} if enough stock was available and it was reduced, otherwise {@code false}
     * @throws IllegalArgumentException if {@code quantity} is not positive
     */
    public boolean reduceStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        if (quantity > stock) {
            return false;
        }
        stock -= quantity;
        return true;
    }

    @Override
    public String toString() {
        return id + " - " + name + " (EGP " + price.toPlainString() + ")";
    }
}
