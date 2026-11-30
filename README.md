# Supermarket Billing System

A Java Swing desktop application for supermarket checkout. It lets a cashier search for products, add items to a cart with stock validation, and check out with a formatted receipt that includes VAT. All money calculations use `BigDecimal`, so amounts are exact to the cent.

![Java](https://img.shields.io/badge/Java-17%2B-007396?logo=openjdk&logoColor=white)
![GUI](https://img.shields.io/badge/GUI-Swing-orange)
![Tests](https://img.shields.io/badge/tests-JUnit%204-25A162)
![Build](https://img.shields.io/badge/build-javac%20%7C%20Maven-blue)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

![Supermarket Billing System after a checkout](docs/screenshot.png)

*Screenshot of the running application on a virtual display, taken after searching for "chee", adding 3 × Cheese and 2 × Milk, and checking out. The window was enlarged from its default 750 × 450 to show more of the receipt.*

---

## Table of Contents

- [Project Overview](#project-overview)
- [Features](#features)
- [Java, Swing, and OOP Concepts](#java-swing-and-oop-concepts)
- [Class Architecture](#class-architecture)
- [How It Works](#how-it-works)
- [Project Structure](#project-structure)
- [Installation and Running](#installation-and-running)
- [Example Transactions](#example-transactions)
- [Testing](#testing)
- [Limitations](#limitations)
- [Future Improvements](#future-improvements)
- [Author and License](#author-and-license)

---

## Project Overview

The application models a small supermarket checkout:

| Step | What happens |
|---|---|
| Browse or search | Choose a product from the drop-down, or search by name (case-insensitive, partial match) |
| Add to cart | Enter a quantity; it is validated and checked against available stock, and the stock is reduced |
| Checkout | A receipt lists each item, the subtotal, the VAT (14% by default), and the total in EGP |
| Next customer | The cart is emptied and the quantity resets to 1; the reduced stock levels remain |

## Features

- **Product catalogue** with four sample products (Milk, Bread, Rice, Cheese), each with an id, name, price (EGP), and stock level
- **Product search:** finds the first product whose name contains the search text, ignoring case and surrounding spaces, and selects it in the drop-down
- **Inventory management:** stock is checked and reduced when an item is added. Requests above the available stock are refused, and the message shows how much is left
- **Shopping cart:** repeated additions of the same product are merged into one line, in the order they were first added
- **Checkout and receipt:** aligned item columns (quantity, unit price, line amount) and 2-decimal amounts in EGP
- **Configurable VAT:** 14% by default (`MainFrame.DEFAULT_VAT_RATE`). Any rate from 0 to 1 can be passed to `new MainFrame(store, vatRate)` or `new Bill(vatRate)`
- **Input validation** with clear dialog messages: non-numeric, zero, or negative quantities; insufficient stock; empty cart at checkout; empty search; product not found
- **Messages & Receipt** panel with a session log, plus a **Clear Screen** button that empties the panel

## Java, Swing, and OOP Concepts

| Concept | Where it is used |
|---|---|
| **Encapsulation** | Private fields with getters. Stock can only change through `Product.reduceStock()`. The cart and product list are exposed as read-only views |
| **Validation in the model** | Constructors and methods reject invalid states: negative price or stock, blank name, duplicate ids, non-positive quantities, and VAT outside 0–1 |
| **Composition** | `MainFrame` *has a* `Store` and a `Bill`; a `Bill` refers to products by id and looks them up in the `Store` |
| **Inheritance** | `MainFrame extends JFrame`; the GUI test overrides `showMessage()` to capture dialogs |
| **Collections** | `ArrayList` for the catalogue; `LinkedHashMap` keeps cart lines in insertion order; `Map.merge` combines quantities; `Optional` for search results |
| **Exact money arithmetic** | `BigDecimal` with 2-decimal half-up rounding (`RoundingMode.HALF_UP`), instead of `double` |
| **Swing** | `JFrame`, `JPanel`, `JComboBox`, `JTextField`, `JTextArea`, `JScrollPane`, `JOptionPane`, `BorderLayout` / `FlowLayout`, and lambda `ActionListener`s |
| **Thread safety** | The UI is created on the Event Dispatch Thread with `SwingUtilities.invokeLater` |

## Class Architecture

```mermaid
classDiagram
    direction LR
    class App {
        +main(String[] args)$
    }
    class MainFrame {
        +DEFAULT_VAT_RATE: BigDecimal$
        -store: Store
        -bill: Bill
        +MainFrame(Store)
        +MainFrame(Store, BigDecimal vatRate)
        -searchProduct()
        -addItem()
        -checkout()
        #showMessage(String, String, int)
    }
    class Store {
        -products: List~Product~
        +Store()
        +Store(List~Product~)
        +getProducts() List~Product~
        +findById(int) Product
        +findByName(String) Optional~Product~
    }
    class Product {
        -id: int
        -name: String
        -price: BigDecimal
        -stock: int
        +reduceStock(int) boolean
        +getId() int
        +getName() String
        +getPrice() BigDecimal
        +getStock() int
    }
    class Bill {
        -cart: Map~Integer, Integer~
        -vatRate: BigDecimal
        +addToCart(int productId, int quantity)
        +lineTotal(Store, int) BigDecimal
        +subTotal(Store) BigDecimal
        +vat(Store) BigDecimal
        +total(Store) BigDecimal
        +buildReceipt(Store) String
        +clear()
    }
    App ..> MainFrame : creates on EDT
    App ..> Store : creates
    MainFrame --|> JFrame
    MainFrame --> Store
    MainFrame --> Bill
    Store "1" o-- "*" Product
    Bill ..> Store : looks up products
```

| Class | Responsibility |
|---|---|
| `App` | Entry point; creates the `Store` and the window on the Event Dispatch Thread |
| `MainFrame` | Swing window: search, product selection, quantity input, buttons, and the messages/receipt area |
| `Store` | Product catalogue; lookup by id and search by name |
| `Product` | Product data and stock control |
| `Bill` | Cart contents, line totals, subtotal, VAT, total, and receipt text |

## How It Works

**Adding an item**

1. The quantity must be a whole number greater than zero.
2. `Product.reduceStock(qty)` succeeds only if `qty ≤ stock`. Otherwise stock is unchanged and an error is shown.
3. `Bill.addToCart(id, qty)` merges the quantity into the cart line for that product.

**Calculations** (each amount rounded to 2 decimals, half-up):

$$\text{line} = \text{price} \times \text{qty}, \qquad \text{subtotal} = \sum \text{line}, \qquad \text{VAT} = \text{subtotal} \times r, \qquad \text{total} = \text{subtotal} + \text{VAT}$$

Here $r$ is the VAT rate (0.14 by default).

**Stock model:** stock is reserved when an item is added to the cart, and the cart is emptied at checkout. There is no way to remove items from the cart (see [Limitations](#limitations)).

## Project Structure

```
supermarket-billing-system/
├── src/
│   ├── main/java/supermarket/
│   │   ├── App.java               # Entry point (starts the UI on the EDT)
│   │   ├── MainFrame.java         # Swing user interface
│   │   ├── Store.java             # Product catalogue and search
│   │   ├── Product.java           # Product and stock
│   │   └── Bill.java              # Cart, VAT, totals, and receipt
│   └── test/java/supermarket/
│       ├── BillTest.java          # Billing, VAT, rounding, cart, and receipt tests
│       ├── StoreAndProductTest.java  # Lookup, search, stock, and validation tests
│       └── MainFrameGuiTest.java  # GUI tests that drive the real window (need a display)
├── docs/
│   └── screenshot.png
├── pom.xml                        # Maven build (Java 17, JUnit 4.13.2)
├── LICENSE
└── .gitignore
```

## Installation and Running

**Requirements:** JDK 17 or newer, and a desktop environment (Swing needs a display).

```bash
git clone https://github.com/abdelrhmanmohamedxx/supermarket-billing-system.git
cd supermarket-billing-system
```

**Option 1: plain `javac` (no build tool)**

```bash
javac -d out src/main/java/supermarket/*.java
java -cp out supermarket.App
```

**Option 2: Maven**

```bash
mvn package                 # compiles, runs the tests, and builds the JAR
java -jar target/supermarket-billing-system-1.0.0.jar
```

The project can also be opened in IntelliJ IDEA or Eclipse as a Maven project. Run `supermarket.App`.

## Example Transactions

**Transaction 1:** search "chee", add 3 × Cheese, then select Milk and add 2 × Milk, then **Checkout**.

```text
Search Found: Cheese
Added: Cheese | Qty: 3 | Remaining stock: 22
Added: Milk | Qty: 2 | Remaining stock: 48

----------------- RECEIPT ------------------
Item               Qty     Price      Amount
--------------------------------------------
Cheese               3     45.00      135.00
Milk                 2     30.00       60.00
--------------------------------------------
Subtotal:                         195.00 EGP
VAT (14%):                         27.30 EGP
TOTAL:                            222.30 EGP
--------------------------------------------
```

**Transaction 2:** add 1 × Cheese and check out. The receipt shows **VAT 6.30 EGP** and **TOTAL 51.30 EGP**. With the original `double` arithmetic, the same VAT was printed as `6.300000000000001`.

**Rejected inputs** (a dialog is shown and nothing changes):

| Input | Message |
|---|---|
| Quantity `abc` | Quantity must be a whole number. |
| Quantity `0` or `-2` | Quantity must be greater than zero. |
| 51 × Milk (50 in stock) | Not enough stock available. In stock: 50. |
| Checkout with an empty cart | Cart is empty. Please add items first. |
| Empty search | Please type a product name to search. |
| Search "coffee" | No product found with this name. |

## Testing

```bash
# Maven (on Linux without a display, prefix with: xvfb-run -a)
mvn clean test
mvn clean verify            # tests + builds target/supermarket-billing-system-1.0.0.jar
java -jar target/supermarket-billing-system-1.0.0.jar

# Or plain JDK + JUnit 4 (junit-4.13.2.jar and hamcrest-core-1.3.jar)
javac -d out src/main/java/supermarket/*.java
javac -cp out:junit-4.13.2.jar -d out-test src/test/java/supermarket/*.java
java -cp out:out-test:junit-4.13.2.jar:hamcrest-core-1.3.jar org.junit.runner.JUnitCore \
     supermarket.BillTest supermarket.StoreAndProductTest supermarket.MainFrameGuiTest
```

(On Windows, use `;` instead of `:` in classpaths.)

| Test class | Type | Covers |
|---|---|---|
| `BillTest` (12 tests) | Unit, headless | Subtotal/VAT/total; exact VAT (6.30 rather than 6.300000000000001); half-up rounding; configurable VAT (0%, 5%, 14%); invalid VAT rates; merging cart lines; invalid quantities; read-only cart; clearing the cart; unknown product ids; receipt formatting |
| `StoreAndProductTest` (11 tests) | Unit, headless | Sample catalogue; lookup by id; case-insensitive partial and trimmed search; empty or no-match search; read-only product list; duplicate ids; stock reduction at and beyond the limit; rejection of non-positive reductions; product validation; price display |
| `MainFrameGuiTest` (3 tests) | **GUI**, needs a display | Opens the real `MainFrame` and clicks its buttons on the EDT: search → add → checkout → receipt; all six error dialogs; the selected product stays selected after adding; Clear Screen. Skipped automatically when no display is available |

**Results:** all **26 tests pass** on JDK 21 (compiled with `--release 17`):

- **Headless run:** 23 unit tests executed; the 3 GUI tests were skipped automatically.
- **Virtual display (Xvfb):** all 26 tests executed, including the 3 GUI tests against the real Swing window.
- **Maven (GitHub Actions, JDK 17 Temurin, Ubuntu, Xvfb):** the [Maven build workflow](.github/workflows/maven.yml) runs `mvn clean test` and `mvn clean verify`. Both report `Tests run: 26, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`, and `target/supermarket-billing-system-1.0.0.jar` is built. `java -jar` on that JAR keeps the application running until the 10-second check stops it, with no startup errors.
- **Not tested:** manual interaction on Windows or macOS. Dialogs are captured by the GUI tests rather than displayed.

## Limitations

- The catalogue is **hard-coded in memory**, and stock changes are lost when the program closes. There is no database or file storage.
- Items **cannot be removed** from the cart, and the cart cannot be cancelled. Stock is reduced when an item is added and is not restored if the customer does not check out.
- **Clear Screen** clears only the message area; it does not empty the cart.
- Search selects the **first** matching product only.
- There is one fixed currency (EGP), and the VAT rate is set in code rather than in the UI.
- Receipts are shown on screen only; they cannot be printed or saved.

## Future Improvements

- Remove or update cart lines, and cancel a sale (restoring the reserved stock)
- Load and save products from a file or database, with an inventory management screen
- A cart table (`JTable`) showing a running total
- Print or export receipts (for example as text or PDF), with numbered receipts
- Show all search results, and allow the VAT rate and currency to be set in the UI

## Author and License

**Abdelrhman Mohamed** · [GitHub](https://github.com/abdelrhmanmohamedxx)

Released under the [MIT License](LICENSE).
