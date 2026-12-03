package rental.ui;

import rental.repository.TsvRentalRepository;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;

public final class DesktopApp {
    private DesktopApp() {
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("A7 Desktop requires a graphical session and a desktop JDK.");
            System.exit(1);
            return;
        }
        SwingUtilities.invokeLater(() -> open(RentalApplication.dataPath(args)));
    }

    private static void open(Path file) {
        try {
            TsvRentalRepository repository = new TsvRentalRepository(file);
            try {
                showWindow(repository);
            } catch (IOException | RuntimeException ex) {
                try {
                    repository.close();
                } catch (IOException closeError) {
                    ex.addSuppressed(closeError);
                }
                throw ex;
            }
        } catch (IOException | RuntimeException ex) {
            String message = "Cannot open A7 Car Rental. " + ex.getMessage();
            System.err.println(message);
            JOptionPane.showMessageDialog(null, message, "A7 Car Rental", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private static void showWindow(TsvRentalRepository repository) throws IOException {
        JFrame window = new JFrame("A7 Car Rental");
        window.setContentPane(new RentalWindow(RentalApplication.service(repository)));
        window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent event) {
                try {
                    repository.close();
                } catch (IOException ex) {
                    System.err.println("Cannot close rental data. " + ex.getMessage());
                }
            }
        });
        window.setMinimumSize(new Dimension(850, 635));
        window.setSize(1060, 705);
        window.setLocationRelativeTo(null);
        window.setVisible(true);
    }
}
