package supermarket;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Drives the real Swing window by clicking its buttons on the Event Dispatch Thread.
 * Requires a display (or a virtual one such as Xvfb); it is skipped automatically in headless mode.
 * Dialog messages are captured instead of shown, so no user interaction is needed.
 */
public class MainFrameGuiTest {

    private final List<String> dialogs = new ArrayList<>();
    private Store store;
    private MainFrame frame;

    @Before
    public void openWindow() throws Exception {
        assumeFalse("No display available", GraphicsEnvironment.isHeadless());
        store = new Store();
        SwingUtilities.invokeAndWait(() -> {
            frame = new MainFrame(store) {
                @Override
                protected void showMessage(String message, String title, int messageType) {
                    dialogs.add(title + ": " + message);
                }
            };
            frame.setVisible(true);
        });
    }

    @After
    public void closeWindow() throws Exception {
        if (frame != null) {
            SwingUtilities.invokeAndWait(frame::dispose);
        }
    }

    private <T extends Component> T find(Class<T> type, String name) {
        return type.cast(find(frame.getContentPane(), c -> type.isInstance(c) && name.equals(c.getName())));
    }

    private AbstractButton button(String text) {
        return (AbstractButton) find(frame.getContentPane(),
                c -> c instanceof AbstractButton && text.equals(((AbstractButton) c).getText()));
    }

    private static Component find(Container root, java.util.function.Predicate<Component> test) {
        for (Component c : root.getComponents()) {
            if (test.test(c)) {
                return c;
            }
            if (c instanceof Container) {
                Component found = find((Container) c, test);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void onEdt(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    @Test
    public void searchAddAndCheckoutProducesReceipt() throws Exception {
        JTextField search = find(JTextField.class, "searchField");
        JTextField qty = find(JTextField.class, "qtyField");
        @SuppressWarnings("unchecked")
        JComboBox<Product> box = find(JComboBox.class, "productBox");
        JTextArea output = find(JTextArea.class, "outputArea");

        onEdt(() -> { search.setText("chee"); button("Search").doClick(); });
        assertEquals("Cheese", ((Product) box.getSelectedItem()).getName());

        onEdt(() -> { qty.setText("3"); button("Add Item").doClick(); });
        assertEquals(22, store.findById(4).getStock());
        // The selection must not jump back to the first product after adding.
        assertEquals("Cheese", ((Product) box.getSelectedItem()).getName());

        onEdt(() -> { box.setSelectedIndex(0); qty.setText("2"); button("Add Item").doClick(); });
        onEdt(() -> button("Checkout").doClick());

        String text = output.getText();
        assertTrue(text.contains("Search Found: Cheese"));
        assertTrue(text.contains("Added: Cheese | Qty: 3 | Remaining stock: 22"));
        assertTrue(text.matches("(?s).*TOTAL:\\s+222\\.30 EGP.*"));
        assertTrue(dialogs.contains("Success: Checkout completed successfully!"));
        assertEquals("1", qty.getText());
    }

    @Test
    public void invalidInputsShowErrorsAndChangeNothing() throws Exception {
        JTextField qty = find(JTextField.class, "qtyField");
        JTextField search = find(JTextField.class, "searchField");

        onEdt(() -> { qty.setText("abc"); button("Add Item").doClick(); });
        onEdt(() -> { qty.setText("0"); button("Add Item").doClick(); });
        onEdt(() -> { qty.setText("51"); button("Add Item").doClick(); });   // Milk has 50 in stock
        onEdt(() -> button("Checkout").doClick());
        onEdt(() -> { search.setText(" "); button("Search").doClick(); });
        onEdt(() -> { search.setText("coffee"); button("Search").doClick(); });

        assertEquals(List.of(
                "Input Error: Quantity must be a whole number.",
                "Input Error: Quantity must be greater than zero.",
                "Stock Error: Not enough stock available. In stock: 50.",
                "Checkout Error: Cart is empty. Please add items first.",
                "Search Error: Please type a product name to search.",
                "Search Result: No product found with this name."), dialogs);
        assertEquals(50, store.findById(1).getStock());
    }

    @Test
    public void clearScreenClearsMessages() throws Exception {
        JTextArea output = find(JTextArea.class, "outputArea");
        onEdt(() -> { button("Add Item").doClick(); button("Clear Screen").doClick(); });
        assertEquals("", output.getText());
    }
}
