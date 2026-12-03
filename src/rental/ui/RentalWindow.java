package rental.ui;

import rental.model.Customer;
import rental.model.Rental;
import rental.model.Vehicle;
import rental.service.InvalidRentalPeriodException;
import rental.service.RentalService;
import rental.service.VehicleUnavailableException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

final class RentalWindow extends JPanel {
    private static final long serialVersionUID = 1L;
    static final Color TEAL = new Color(0x0D695F);
    static final Color PAPER = new Color(0xF6F7F4);
    static final Color INK = new Color(0x182A27);
    private static final Color SELECTED = new Color(0xDCEFE9);
    private static final Color LINE = new Color(0xD5DFDA);
    private static final Color MUTED = new Color(0x50625D);
    private static final Color ERROR_COLOR = new Color(0x9E302B);
    private static final String AVAILABLE = "● Available";
    private static final String BOOKED = "● Booked";

    private final RentalService service;
    private final List<Vehicle> vehicles;
    private final Map<Integer, Vehicle> vehiclesById;
    private List<Rental> openRentals = List.of();
    private Set<Integer> availableIds = Set.of();
    private LocalDate start;
    private LocalDate due;

    private final ReadOnlyTableModel vehicleRows = new ReadOnlyTableModel("Vehicle", "Type", "Daily rate", "Status");
    private final ReadOnlyTableModel rentalRows = new ReadOnlyTableModel("Rental", "Vehicle", "Customer", "Pickup",
            "Planned return", "Status");
    private final JTable vehicleTable = table("vehicles", vehicleRows);
    private final JTable rentalTable = table("rentals", rentalRows);
    private final JTextField pickup = field("pickup", LocalDate.now().toString());
    private final JTextField plannedReturn = field("plannedReturn", LocalDate.now().plusDays(2).toString());
    private final JTextField customer = field("customer", "");
    private final JTextField actualReturn = field("actualReturn", LocalDate.now().toString());
    private final JLabel selectedVehicleLabel = label("Select a vehicle", 16, true);
    private final JLabel selectedRentalLabel = label("Select a rental", 16, true);
    private final JLabel quoteDetail = label(" ", 13, false);
    private final JLabel quote = label("—", 26, true);
    private final JLabel receiptTitle = label("Last return", 15, true);
    private final JLabel receiptBase = label(" ", 14, false);
    private final JLabel receiptFee = label(" ", 14, false);
    private final JLabel receiptTotal = label(" ", 23, true);
    private final JLabel revenue = label(" ", 15, true);
    private final JLabel bookingStatus = label(" ", 14, false);
    private final JLabel returnStatus = label(" ", 14, false);
    private final JButton book = button("Book vehicle", true);
    private final JButton returnButton = button("Return vehicle", true);
    private final JButton calendar = button("Calendar", false);

    RentalWindow(RentalService service) {
        super(new BorderLayout(0, 14));
        this.service = service;
        vehicles = service.catalog();
        vehiclesById = vehicles.stream().collect(Collectors.toMap(Vehicle::id, vehicle -> vehicle));
        setBackground(PAPER);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 20, 22));

        quote.setName("quote");
        receiptTotal.setName("receiptTotal");
        revenue.setName("revenue");
        bookingStatus.setName("bookingStatus");
        returnStatus.setName("returnStatus");
        setColumnWidths(vehicleTable, 178, 132, 116, 145);
        setColumnWidths(rentalTable, 55, 139, 135, 100, 124, 147);

        JLabel title = label("A7 Car Rental", 34, true);
        title.setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 0));
        add(title, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        tabs.addTab("Vehicles", vehiclesTab());
        tabs.addTab("Rentals", rentalsTab());
        add(tabs, BorderLayout.CENTER);

        vehicleTable.getSelectionModel().addListSelectionListener(event -> refreshQuote());
        rentalTable.getSelectionModel().addListSelectionListener(event -> refreshReturnForm());
        book.addActionListener(event -> bookVehicle());
        returnButton.addActionListener(event -> returnVehicle());
        calendar.addActionListener(event -> showCalendar());
        watchDates();
        refreshVehicles();
        refreshRentals();
    }

    private JPanel vehiclesTab() {
        JPanel panel = content();
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        JButton check = button("Check availability", true);
        check.addActionListener(event -> refreshVehicles());
        filters.add(fieldLabel("Pickup date", pickup));
        filters.add(pickup);
        filters.add(fieldLabel("Return date", plannedReturn));
        filters.add(plannedReturn);
        filters.add(check);
        filters.add(calendar);

        JPanel form = form("New rental");
        append(form, label("Vehicle", 13, false), selectedVehicleLabel);
        append(form, fieldLabel("Customer name", customer), customer);
        append(form, new JSeparator(), quoteDetail, quote);
        append(form, book);
        form.add(Box.createVerticalGlue());

        panel.add(filters, BorderLayout.NORTH);
        panel.add(scroll(vehicleTable), BorderLayout.CENTER);
        panel.add(scrollForm(form), BorderLayout.EAST);
        panel.add(bookingStatus, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel rentalsTab() {
        JPanel panel = content();
        JPanel form = form("Return vehicle");
        append(form, selectedRentalLabel);
        append(form, fieldLabel("Actual return date", actualReturn), actualReturn, returnButton);
        append(form, new JSeparator(), receiptTitle, receiptBase, receiptFee, receiptTotal);
        form.add(Box.createVerticalGlue());

        panel.add(revenue, BorderLayout.NORTH);
        panel.add(scroll(rentalTable), BorderLayout.CENTER);
        panel.add(scrollForm(form), BorderLayout.EAST);
        panel.add(returnStatus, BorderLayout.SOUTH);
        return panel;
    }

    private void watchDates() {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent event) {
                refreshVehicles();
            }

            @Override
            public void removeUpdate(DocumentEvent event) {
                refreshVehicles();
            }

            @Override
            public void changedUpdate(DocumentEvent event) {
                refreshVehicles();
            }
        };
        pickup.getDocument().addDocumentListener(listener);
        plannedReturn.getDocument().addDocumentListener(listener);
    }

    private void refreshVehicles() {
        int selected = vehicleTable.getSelectedRow();
        try {
            LocalDate from = readDate(pickup);
            LocalDate to = readDate(plannedReturn);
            availableIds = service.available(from, to).stream().map(Vehicle::id).collect(Collectors.toSet());
            start = from;
            due = to;
            status(bookingStatus, availableIds.size() + " of " + vehicles.size() + " vehicles available.", false);
        } catch (DateTimeParseException ex) {
            clearPeriod("Enter both dates as YYYY-MM-DD.");
        } catch (InvalidRentalPeriodException ex) {
            clearPeriod(ex.getMessage());
        }
        vehicleRows.setRowCount(0);
        for (Vehicle vehicle : vehicles) {
            String state = start == null ? "—" : availableIds.contains(vehicle.id()) ? AVAILABLE : BOOKED;
            vehicleRows.addRow(new Object[]{vehicle.model(), vehicle.type(), money(vehicle.dailyRate()), state});
        }
        if (!vehicles.isEmpty()) {
            int row = Math.max(0, selected);
            vehicleTable.setRowSelectionInterval(row, row);
        }
        refreshQuote();
    }

    private void clearPeriod(String message) {
        availableIds = Set.of();
        start = null;
        due = null;
        status(bookingStatus, message, true);
    }

    private void refreshQuote() {
        Vehicle vehicle = selectedVehicle();
        calendar.setEnabled(vehicle != null);
        boolean canBook = vehicle != null && availableIds.contains(vehicle.id());
        book.setEnabled(canBook);
        selectedVehicleLabel.setText(vehicle == null ? "Select a vehicle" : vehicle.model());
        if (canBook) {
            long days = ChronoUnit.DAYS.between(start, due);
            quoteDetail.setText(days + (days == 1 ? " day × " : " days × ") + money(vehicle.dailyRate()));
            quote.setText(money(Rental.baseCost(start, due, vehicle.dailyRate())));
        } else {
            quoteDetail.setText(vehicle != null && start != null ? "Booked for the selected dates" : " ");
            quote.setText("—");
        }
    }

    private void bookVehicle() {
        Vehicle vehicle = selectedVehicle();
        if (vehicle == null || !availableIds.contains(vehicle.id())) {
            return;
        }
        try {
            Rental rental = service.rent(vehicle.id(), new Customer(customer.getText()), start, due);
            customer.setText("");
            refreshVehicles();
            refreshRentals();
            status(bookingStatus, "Rental #" + rental.id() + " booked. Base cost: " + money(rental.baseCost()) + ".", false);
        } catch (IllegalArgumentException | InvalidRentalPeriodException | VehicleUnavailableException ex) {
            status(bookingStatus, ex.getMessage(), true);
        } catch (IOException ex) {
            status(bookingStatus, "Could not save the booking. " + ex.getMessage(), true);
        }
    }

    private void refreshRentals() {
        openRentals = service.openRentals();
        rentalRows.setRowCount(0);
        for (Rental rental : openRentals) {
            String state = service.hasLateReturnConflict(rental) ? "Late return conflict" : "Open";
            rentalRows.addRow(new Object[]{"#" + rental.id(), vehiclesById.get(rental.vehicleId()).model(),
                    rental.customer().name(), rental.start(), rental.due(), state});
        }
        revenue.setText("Closed rental revenue: " + money(service.totalRevenue()));
        if (!openRentals.isEmpty()) {
            rentalTable.setRowSelectionInterval(0, 0);
        }
        refreshReturnForm();
        status(returnStatus, openRentals.isEmpty() ? "No open rentals." : "Select an open rental to return.", false);
    }

    private void refreshReturnForm() {
        Rental rental = selectedRental();
        returnButton.setEnabled(rental != null);
        selectedRentalLabel.setText(rental == null ? "Select a rental"
                : "#" + rental.id() + " " + vehiclesById.get(rental.vehicleId()).model());
    }

    private void returnVehicle() {
        Rental rental = selectedRental();
        if (rental == null) {
            return;
        }
        try {
            Rental closed = service.returnVehicle(rental.id(), readDate(actualReturn));
            String conflicts = service.openConflictsWith(closed).stream()
                    .map(item -> "#" + item.id()).collect(Collectors.joining(", "));
            refreshVehicles();
            refreshRentals();
            rentalTable.clearSelection();
            receiptTitle.setText("Last return #" + closed.id());
            receiptBase.setText("Base cost: " + money(closed.baseCost()));
            receiptFee.setText("Late fee: " + money(closed.lateFee()));
            receiptTotal.setText("Total: " + money(closed.totalCost()));
            status(returnStatus, conflicts.isEmpty() ? "Rental #" + closed.id() + " closed."
                    : "Rental #" + closed.id() + " closed. Late return overlaps: " + conflicts + ".", !conflicts.isEmpty());
        } catch (DateTimeParseException ex) {
            status(returnStatus, "Enter the actual return date as YYYY-MM-DD.", true);
        } catch (IllegalArgumentException | InvalidRentalPeriodException ex) {
            status(returnStatus, ex.getMessage(), true);
        } catch (IOException ex) {
            status(returnStatus, "Could not save the return. " + ex.getMessage(), true);
        }
    }

    private void showCalendar() {
        Vehicle vehicle = selectedVehicle();
        if (vehicle != null) {
            LocalDate initial = start == null ? LocalDate.now() : start;
            AvailabilityCalendar.show(this, service, vehicle, initial, day -> {
                pickup.setText(day.toString());
                plannedReturn.setText(day.plusDays(1).toString());
            });
        }
    }

    private Vehicle selectedVehicle() {
        int row = vehicleTable.getSelectedRow();
        return row < 0 ? null : vehicles.get(row);
    }

    private Rental selectedRental() {
        int row = rentalTable.getSelectedRow();
        return row < 0 || row >= openRentals.size() ? null : openRentals.get(row);
    }

    private static LocalDate readDate(JTextField field) {
        return LocalDate.parse(field.getText().strip());
    }

    private static String money(long value) {
        return String.format(Locale.ROOT, "%,d", value).replace(',', ' ') + " ₸";
    }

    private static void status(JLabel label, String message, boolean error) {
        label.setText(message);
        label.setForeground(error ? ERROR_COLOR : MUTED);
    }

    private static JPanel content() {
        JPanel panel = new JPanel(new BorderLayout(16, 14));
        panel.setBackground(PAPER);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 9, 10, 9));
        return panel;
    }

    private static JPanel form(String title) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)));
        append(panel, label(title, 23, true));
        return panel;
    }

    private static void append(JPanel panel, JComponent... components) {
        for (JComponent component : components) {
            component.setAlignmentX(Component.LEFT_ALIGNMENT);
            if (component instanceof JLabel || component instanceof JButton) {
                component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
            }
            if (component instanceof JSeparator) {
                component.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
            }
            panel.add(component);
            panel.add(Box.createVerticalStrut(6));
        }
        panel.add(Box.createVerticalStrut(5));
    }

    static JLabel label(String text, int size, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(INK);
        label.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        return label;
    }

    private static JLabel fieldLabel(String text, JTextField field) {
        JLabel label = label(text, 14, false);
        label.setLabelFor(field);
        return label;
    }

    private static JTextField field(String name, String value) {
        JTextField field = new JTextField(value, 11);
        field.setName(name);
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(7, 8, 7, 8)));
        return field;
    }

    static JButton button(String title, boolean primary) {
        JButton button = new JButton(title);
        button.setName(title);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        button.setBackground(primary ? TEAL : Color.WHITE);
        button.setForeground(primary ? Color.WHITE : INK);
        button.setMargin(new java.awt.Insets(7, 13, 7, 13));
        return button;
    }

    private static JScrollPane scrollForm(JPanel form) {
        JScrollPane scroll = new JScrollPane(form, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setPreferredSize(new Dimension(278, 340));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private static void setColumnWidths(JTable table, int... widths) {
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
    }

    private static JScrollPane scroll(JTable table) {
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.setColumnHeaderView(table.getTableHeader());
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    private static JTable table(String name, DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setName(name);
        table.setRowHeight(38);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(SELECTED);
        table.setSelectionForeground(INK);
        table.setShowVerticalLines(false);
        table.setGridColor(LINE);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        table.getTableHeader().setBackground(new Color(0xEAF0ED));
        table.getTableHeader().setForeground(INK);
        table.getTableHeader().setPreferredSize(new Dimension(0, 36));
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                    boolean focused, int row, int column) {
                JLabel cell = (JLabel) super.getTableCellRendererComponent(
                        source, value, selected, focused, row, column);
                cell.setBorder(BorderFactory.createEmptyBorder(0, 9, 0, 7));
                cell.setBackground(selected ? SELECTED : Color.WHITE);
                cell.setToolTipText(value == null ? null : value.toString());
                cell.setForeground(AVAILABLE.equals(value) ? TEAL
                        : BOOKED.equals(value) ? MUTED : "Late return conflict".equals(value) ? ERROR_COLOR : INK);
                return cell;
            }
        });
        return table;
    }

    private static final class ReadOnlyTableModel extends DefaultTableModel {
        private static final long serialVersionUID = 1L;

        ReadOnlyTableModel(String... columns) {
            super(columns, 0);
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    }
}
