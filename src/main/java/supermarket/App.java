package supermarket;

import javax.swing.SwingUtilities;

/** Application entry point. */
public class App {

    public static void main(String[] args) {
        // Swing components must be created and used on the Event Dispatch Thread.
        SwingUtilities.invokeLater(() -> {
            Store store = new Store();
            MainFrame frame = new MainFrame(store);
            frame.setVisible(true);
        });
    }
}
