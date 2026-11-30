package supermarket;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The current customer's bill: a cart of product ids and quantities, plus VAT and receipt calculations.
 * All amounts are calculated with {@link BigDecimal} and rounded to 2 decimal places (half-up).
 */
public class Bill {

    private static final int MONEY_SCALE = 2;

    private final Map<Integer, Integer> cart = new LinkedHashMap<>();
    private final BigDecimal vatRate;

    /**
     * @param vatRate VAT rate as a fraction, e.g. {@code 0.14} for 14%; must be between 0 and 1
     */
    public Bill(BigDecimal vatRate) {
        Objects.requireNonNull(vatRate, "vatRate");
        if (vatRate.signum() < 0 || vatRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("VAT rate must be between 0 and 1.");
        }
        this.vatRate = vatRate;
    }

    public BigDecimal getVatRate() {
        return vatRate;
    }

    /** Returns a read-only view of the cart (product id to quantity, in insertion order). */
    public Map<Integer, Integer> getCart() {
        return Collections.unmodifiableMap(cart);
    }

    public boolean isEmpty() {
        return cart.isEmpty();
    }

    /** Adds {@code quantity} units of a product; repeated additions of the same product are merged. */
    public void addToCart(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        cart.merge(productId, quantity, Math::addExact);
    }

    public void clear() {
        cart.clear();
    }

    public BigDecimal lineTotal(Store store, int productId) {
        Product product = requireProduct(store, productId);
        return product.getPrice().multiply(BigDecimal.valueOf(cart.getOrDefault(productId, 0)))
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal subTotal(Store store) {
        BigDecimal sum = BigDecimal.ZERO.setScale(MONEY_SCALE);
        for (Integer productId : cart.keySet()) {
            sum = sum.add(lineTotal(store, productId));
        }
        return sum;
    }

    public BigDecimal vat(Store store) {
        return subTotal(store).multiply(vatRate).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal total(Store store) {
        return subTotal(store).add(vat(store));
    }

    /** Builds a plain-text receipt with aligned columns and amounts in EGP. */
    public String buildReceipt(Store store) {
        String rule = "-".repeat(44) + "\n";
        StringBuilder sb = new StringBuilder();
        sb.append("----------------- RECEIPT ------------------\n");
        sb.append(String.format("%-16s %5s %9s %11s%n", "Item", "Qty", "Price", "Amount"));
        sb.append(rule);
        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            Product product = requireProduct(store, entry.getKey());
            sb.append(String.format("%-16s %5d %9s %11s%n",
                    truncate(product.getName(), 16), entry.getValue(),
                    product.getPrice().toPlainString(), lineTotal(store, entry.getKey()).toPlainString()));
        }
        sb.append(rule);
        String vatPercent = vatRate.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString();
        sb.append(String.format("%-28s %11s EGP%n", "Subtotal:", subTotal(store).toPlainString()));
        sb.append(String.format("%-28s %11s EGP%n", "VAT (" + vatPercent + "%):", vat(store).toPlainString()));
        sb.append(String.format("%-28s %11s EGP%n", "TOTAL:", total(store).toPlainString()));
        sb.append(rule);
        return sb.toString();
    }

    private static Product requireProduct(Store store, int productId) {
        Product product = store.findById(productId);
        if (product == null) {
            throw new IllegalStateException("Cart contains an unknown product id: " + productId);
        }
        return product;
    }

    private static String truncate(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 1) + "…";
    }
}
