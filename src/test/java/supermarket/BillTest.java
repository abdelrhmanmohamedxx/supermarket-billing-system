package supermarket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

public class BillTest {

    private Store store;
    private Bill bill;

    @Before
    public void setUp() {
        store = new Store();                       // Milk 30, Bread 10, Rice 65, Cheese 45
        bill = new Bill(new BigDecimal("0.14"));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    @Test
    public void emptyCartHasZeroTotals() {
        assertTrue(bill.isEmpty());
        assertEquals(money("0.00"), bill.subTotal(store));
        assertEquals(money("0.00"), bill.vat(store));
        assertEquals(money("0.00"), bill.total(store));
    }

    @Test
    public void subtotalVatAndTotalForMixedCart() {
        bill.addToCart(1, 2);                      // Milk 2 x 30 = 60
        bill.addToCart(4, 3);                      // Cheese 3 x 45 = 135
        assertEquals(money("195.00"), bill.subTotal(store));
        assertEquals(money("27.30"), bill.vat(store));
        assertEquals(money("222.30"), bill.total(store));
    }

    @Test
    public void vatIsExactWhereDoubleArithmeticWasNot() {
        bill.addToCart(4, 1);                      // 45 * 0.14 = 6.300000000000001 with double
        assertEquals(money("6.30"), bill.vat(store));
        assertEquals(money("51.30"), bill.total(store));
    }

    @Test
    public void vatIsRoundedHalfUpToTwoDecimals() {
        Store custom = new Store(List.of(new Product(1, "Gum", money("0.05"), 10)));
        Bill b = new Bill(money("0.14"));
        b.addToCart(1, 5);                         // 0.25 * 0.14 = 0.035 -> 0.04
        assertEquals(money("0.25"), b.subTotal(custom));
        assertEquals(money("0.04"), b.vat(custom));
        assertEquals(money("0.29"), b.total(custom));
    }

    @Test
    public void vatRateIsConfigurable() {
        Bill zeroVat = new Bill(BigDecimal.ZERO);
        zeroVat.addToCart(2, 3);                   // Bread 3 x 10
        assertEquals(money("0.00"), zeroVat.vat(store));
        assertEquals(money("30.00"), zeroVat.total(store));

        Bill fivePercent = new Bill(money("0.05"));
        fivePercent.addToCart(2, 3);
        assertEquals(money("1.50"), fivePercent.vat(store));
        assertEquals(money("31.50"), fivePercent.total(store));
    }

    @Test
    public void invalidVatRatesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Bill(money("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> new Bill(money("1.01")));
        assertThrows(NullPointerException.class, () -> new Bill(null));
    }

    @Test
    public void repeatedAdditionsOfSameProductAreMerged() {
        bill.addToCart(2, 2);
        bill.addToCart(2, 3);
        assertEquals(1, bill.getCart().size());
        assertEquals(Integer.valueOf(5), bill.getCart().get(2));
        assertEquals(money("50.00"), bill.lineTotal(store, 2));
    }

    @Test
    public void invalidQuantitiesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> bill.addToCart(1, 0));
        assertThrows(IllegalArgumentException.class, () -> bill.addToCart(1, -2));
        assertTrue(bill.isEmpty());
    }

    @Test
    public void cartIsReadOnlyFromOutside() {
        bill.addToCart(1, 1);
        assertThrows(UnsupportedOperationException.class, () -> bill.getCart().put(2, 1));
    }

    @Test
    public void clearEmptiesCart() {
        bill.addToCart(1, 1);
        bill.clear();
        assertTrue(bill.isEmpty());
        assertEquals(money("0.00"), bill.total(store));
    }

    @Test
    public void unknownProductInCartIsReported() {
        bill.addToCart(99, 1);
        assertThrows(IllegalStateException.class, () -> bill.subTotal(store));
    }

    @Test
    public void receiptListsItemsAndFormattedTotals() {
        bill.addToCart(1, 2);
        bill.addToCart(4, 3);
        String receipt = bill.buildReceipt(store);
        assertTrue(receipt.contains("RECEIPT"));
        assertTrue(receipt.matches("(?s).*Milk\\s+2\\s+30\\.00\\s+60\\.00.*"));
        assertTrue(receipt.matches("(?s).*Cheese\\s+3\\s+45\\.00\\s+135\\.00.*"));
        assertTrue(receipt.matches("(?s).*Subtotal:\\s+195\\.00 EGP.*"));
        assertTrue(receipt.matches("(?s).*VAT \\(14%\\):\\s+27\\.30 EGP.*"));
        assertTrue(receipt.matches("(?s).*TOTAL:\\s+222\\.30 EGP.*"));
    }
}
