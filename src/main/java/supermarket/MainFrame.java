package supermarket;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.util.Optional;

/** Main window: product search and selection, adding items to the cart, checkout, and the receipt area. */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Default VAT rate (14%). A different rate can be passed to {@link #MainFrame(Store, BigDecimal)}. */
    public static final BigDecimal DEFAULT_VAT_RATE = new BigDecimal("0.14");

    private final transient Store store;
    private final transient Bill bill;

    private JComboBox<Product> productBox;
    private JTextField qtyField;
    private JTextField searchField;
    private JTextArea outputArea;

    public MainFrame(Store store) {
        this(store, DEFAULT_VAT_RATE);
    }

    public MainFrame(Store store, BigDecimal vatRate) {
        this.store = store;
        this.bill = new Bill(vatRate);

        setTitle("Supermarket Billing System");
        setSize(750, 450);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
        loadProducts();
    }

    private void initUI() {
        getContentPane().setBackground(new Color(230, 240, 255));
        setLayout(new BorderLayout(10, 10));

        JLabel titleLabel = new JLabel("Supermarket Billing System", JLabel.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 20));
        titleLabel.setForeground(new Color(0, 70, 140));
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(titleLabel, BorderLayout.NORTH);

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        topPanel.setBackground(new Color(200, 220, 255));
        topPanel.setBorder(BorderFactory.createTitledBorder("Sales Panel"));

        searchField = new JTextField(10);
        searchField.setName("searchField");
        JButton searchBtn = new JButton("Search");

        productBox = new JComboBox<>();
        productBox.setName("productBox");

        qtyField = new JTextField("1", 5);
        qtyField.setName("qtyField");

        JButton addBtn = new JButton("Add Item");
        JButton checkoutBtn = new JButton("Checkout");
        JButton clearBtn = new JButton("Clear Screen");

        topPanel.add(new JLabel("Search:"));
        topPanel.add(searchField);
        topPanel.add(searchBtn);
        topPanel.add(new JLabel("Product:"));
        topPanel.add(productBox);
        topPanel.add(new JLabel("Quantity:"));
        topPanel.add(qtyField);
        topPanel.add(addBtn);
        topPanel.add(checkoutBtn);
        topPanel.add(clearBtn);

        add(topPanel, BorderLayout.CENTER);

        outputArea = new JTextArea();
        outputArea.setName("outputArea");
        outputArea.setEditable(false);
        outputArea.setFont(new Font("Monospaced", Font.PLAIN, 13));
        outputArea.setBackground(new Color(245, 245, 245));
        outputArea.setBorder(BorderFactory.createTitledBorder("Messages & Receipt"));

        JScrollPane scrollPane = new JScrollPane(outputArea);
        scrollPane.setPreferredSize(new Dimension(700, 200));
        add(scrollPane, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> addItem());
        checkoutBtn.addActionListener(e -> checkout());
        clearBtn.addActionListener(e -> outputArea.setText(""));
        searchBtn.addActionListener(e -> searchProduct());
    }

    private void loadProducts() {
        productBox.removeAllItems();
        for (Product product : store.getProducts()) {
            productBox.addItem(product);
        }
    }

    private void searchProduct() {
        String key = searchField.getText();
        if (key.isBlank()) {
            showMessage("Please type a product name to search.", "Search Error", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Optional<Product> match = store.findByName(key);
        if (match.isPresent()) {
            productBox.setSelectedItem(match.get());
            outputArea.append("Search Found: " + match.get().getName() + "\n");
        } else {
            showMessage("No product found with this name.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void addItem() {
        Product product = (Product) productBox.getSelectedItem();
        if (product == null) {
            showMessage("Please select a product.", "Selection Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int quantity;
        try {
            quantity = Integer.parseInt(qtyField.getText().trim());
        } catch (NumberFormatException ex) {
            showMessage("Quantity must be a whole number.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (quantity <= 0) {
            showMessage("Quantity must be greater than zero.", "Input Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (!product.reduceStock(quantity)) {
            showMessage("Not enough stock available. In stock: " + product.getStock() + ".",
                    "Stock Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        bill.addToCart(product.getId(), quantity);
        outputArea.append("Added: " + product.getName()
                + " | Qty: " + quantity
                + " | Remaining stock: " + product.getStock() + "\n");
        // The selected product stays selected, so several units can be added in a row.
    }

    private void checkout() {
        if (bill.isEmpty()) {
            showMessage("Cart is empty. Please add items first.", "Checkout Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        showMessage("Checkout completed successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);

        outputArea.append("\n");
        outputArea.append(bill.buildReceipt(store));
        outputArea.append("\n");

        bill.clear();
        qtyField.setText("1");
    }

    /** Shows a dialog. Kept in one place so the window can be exercised by automated GUI tests. */
    protected void showMessage(String message, String title, int messageType) {
        JOptionPane.showMessageDialog(this, message, title, messageType);
    }
}
