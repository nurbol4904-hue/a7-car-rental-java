package rental.ui;

import rental.repository.TsvRentalRepository;
import rental.service.RentalService;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.concurrent.atomic.AtomicReference;

public final class DesktopWorkflowTest {
    private DesktopWorkflowTest() {
    }

    public static void main(String[] args) throws Exception {
        Path data = Path.of(args[0], "desktop-rentals.tsv");
        try (TsvRentalRepository repository = new TsvRentalRepository(data)) {
            RentalService service = RentalApplication.service(repository);
            SwingUtilities.invokeAndWait(() -> testBooking(service));
        }
        try (TsvRentalRepository repository = new TsvRentalRepository(data)) {
            RentalService service = RentalApplication.service(repository);
            SwingUtilities.invokeAndWait(() -> testReturn(service));
        }
        System.out.println("A7 desktop workflow test passed.");
    }

    private static void testBooking(RentalService service) {
        RentalWindow window = new RentalWindow(service);
        JButton book = require(window, JButton.class, "Book vehicle");
        JTextField pickup = require(window, JTextField.class, "pickup");
        JTextField due = require(window, JTextField.class, "plannedReturn");
        JTextField customer = require(window, JTextField.class, "customer");
        JTable vehicles = require(window, JTable.class, "vehicles");
        JLabel status = require(window, JLabel.class, "bookingStatus");

        pickup.setText("invalid");
        check(!book.isEnabled(), "Invalid dates must disable booking");
        pickup.setText("2026-12-01");
        due.setText("2026-12-03");
        check(require(window, JLabel.class, "quote").getText().equals("24 000 ₸"), "Two-day quote");
        book.doClick();
        check(status.getText().contains("customer name") && service.openRentals().isEmpty(), "Blank customer");
        customer.setText("Demo Customer");
        book.doClick();
        check(status.getText().contains("Rental #1 booked"), "Booking confirmation");
        check(!book.isEnabled() && vehicles.getValueAt(0, 3).toString().contains("Booked"), "Updated availability");

        AtomicReference<LocalDate> chosen = new AtomicReference<>();
        AvailabilityCalendar calendar = new AvailabilityCalendar(service, service.catalog().get(0),
                YearMonth.of(2026, 12), chosen::set);
        check(!require(calendar, JButton.class, "2").isEnabled(), "Booked calendar day");
        require(calendar, JButton.class, "3").doClick();
        check(LocalDate.of(2026, 12, 3).equals(chosen.get()), "Available calendar day");

        pickup.setText("2026-12-03");
        due.setText("2026-12-05");
        customer.setText("Next Customer");
        book.doClick();
        check(status.getText().contains("Rental #2 booked"), "Back-to-back booking");
    }

    private static void testReturn(RentalService service) {
        RentalWindow window = new RentalWindow(service);
        JTable rentals = require(window, JTable.class, "rentals");
        JTextField actual = require(window, JTextField.class, "actualReturn");
        JButton returnButton = require(window, JButton.class, "Return vehicle");
        JLabel status = require(window, JLabel.class, "returnStatus");

        check(rentals.getRowCount() == 2, "Bookings visible after reopening");
        rentals.setRowSelectionInterval(0, 0);
        actual.setText("2026-11-30");
        returnButton.doClick();
        check(status.getText().contains("cannot precede") && rentals.getRowCount() == 2, "Invalid return date");
        actual.setText("2026-12-06");
        returnButton.doClick();

        check(require(window, JLabel.class, "receiptTotal").getText().equals("Total: 78 000 ₸"), "Return receipt");
        check(require(window, JLabel.class, "revenue").getText().endsWith("78 000 ₸"), "Updated revenue");
        check(status.getText().contains("overlaps: #2"), "Late return warning");
        check(rentals.getRowCount() == 1 && rentals.getValueAt(0, 5).equals("Late return conflict"),
                "Affected booking stays marked");
    }

    private static <T extends Component> T require(Container root, Class<T> type, String name) {
        T component = find(root, type, name);
        if (component == null) {
            throw new AssertionError("Missing control: " + name);
        }
        return component;
    }

    private static <T extends Component> T find(Container root, Class<T> type, String name) {
        for (Component child : root.getComponents()) {
            if (type.isInstance(child) && name.equals(child.getName())) {
                return type.cast(child);
            }
            if (child instanceof Container container) {
                T match = find(container, type, name);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
