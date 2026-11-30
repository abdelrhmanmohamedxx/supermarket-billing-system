package supermarket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.Test;

public class StoreAndProductTest {

    private final Store store = new Store();

    @Test
    public void sampleCatalogueIsLoaded() {
        assertEquals(4, store.getProducts().size());
        assertEquals("Milk", store.getProducts().get(0).getName());
        assertEquals(new BigDecimal("65.00"), store.findById(3).getPrice());
        assertEquals(25, store.findById(4).getStock());
    }

    @Test
    public void findByIdReturnsProductOrNull() {
        assertEquals("Bread", store.findById(2).getName());
        assertNull(store.findById(0));
        assertNull(store.findById(99));
    }

    @Test
    public void findByNameIsCaseInsensitivePartialAndTrimmed() {
        assertEquals("Cheese", store.findByName("chee").get().getName());
        assertEquals("Rice", store.findByName("  RICE ").get().getName());
        assertSame(store.findById(1), store.findByName("milk").get());
    }

    @Test
    public void findByNameReturnsFirstMatchOrEmpty() {
        assertEquals("Bread", store.findByName("e").get().getName()); // Bread is the first name containing "e"
        assertFalse(store.findByName("coffee").isPresent());
        assertFalse(store.findByName("").isPresent());
        assertFalse(store.findByName("   ").isPresent());
        assertFalse(store.findByName(null).isPresent());
    }

    @Test
    public void productListIsReadOnly() {
        assertThrows(UnsupportedOperationException.class,
                () -> store.getProducts().add(new Product(9, "Tea", BigDecimal.ONE, 1)));
    }

    @Test
    public void duplicateProductIdsAreRejected() {
        Product a = new Product(1, "A", BigDecimal.ONE, 1);
        Product b = new Product(1, "B", BigDecimal.ONE, 1);
        assertThrows(IllegalArgumentException.class, () -> new Store(List.of(a, b)));
    }

    @Test
    public void reduceStockWithinAvailableQuantity() {
        Product cheese = store.findById(4);
        assertTrue(cheese.reduceStock(10));
        assertEquals(15, cheese.getStock());
        assertTrue(cheese.reduceStock(15));       // exactly the remaining stock
        assertEquals(0, cheese.getStock());
    }

    @Test
    public void reduceStockBeyondAvailableQuantityLeavesStockUnchanged() {
        Product cheese = store.findById(4);
        assertFalse(cheese.reduceStock(26));
        assertEquals(25, cheese.getStock());
    }

    @Test
    public void nonPositiveStockReductionIsRejected() {
        Product milk = store.findById(1);
        assertThrows(IllegalArgumentException.class, () -> milk.reduceStock(0));
        assertThrows(IllegalArgumentException.class, () -> milk.reduceStock(-5)); // would have increased stock
        assertEquals(50, milk.getStock());
    }

    @Test
    public void invalidProductsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Product(0, "X", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class, () -> new Product(1, " ", BigDecimal.ONE, 1));
        assertThrows(IllegalArgumentException.class, () -> new Product(1, "X", new BigDecimal("-1"), 1));
        assertThrows(IllegalArgumentException.class, () -> new Product(1, "X", BigDecimal.ONE, -1));
        assertThrows(NullPointerException.class, () -> new Product(1, "X", null, 1));
    }

    @Test
    public void productDisplayTextShowsTwoDecimalPrice() {
        assertEquals("1 - Milk (EGP 30.00)", store.findById(1).toString());
    }
}
