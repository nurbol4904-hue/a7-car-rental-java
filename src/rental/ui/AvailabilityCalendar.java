package rental.ui;

import rental.model.Vehicle;
import rental.service.InvalidRentalPeriodException;
import rental.service.RentalService;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Consumer;

final class AvailabilityCalendar extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color FREE = new Color(0xDBEFE6);
    private static final Color TAKEN = new Color(0xE7EBE9);
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMMM uuuu", Locale.ENGLISH);
    private final RentalService service;
    private final Vehicle vehicle;
    private final Consumer<LocalDate> selectDay;
    private final JPanel grid = new JPanel(new GridLayout(7, 7, 5, 5));
    private final JLabel title = RentalWindow.label("", 19, true);
    private final JButton previous = RentalWindow.button("‹", false);
    private final JButton next = RentalWindow.button("›", false);
    private YearMonth month;

    static void show(JComponent owner, RentalService service, Vehicle vehicle,
            LocalDate initial, Consumer<LocalDate> selectDay) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(owner),
                vehicle.model() + " availability", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(new AvailabilityCalendar(service, vehicle, YearMonth.from(initial), day -> {
            dialog.dispose();
            selectDay.accept(day);
        }));
        dialog.setSize(570, 453);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    AvailabilityCalendar(RentalService service, Vehicle vehicle, YearMonth month, Consumer<LocalDate> selectDay) {
        super(new BorderLayout(0, 12));
        this.service = service;
        this.vehicle = vehicle;
        this.month = month;
        this.selectDay = selectDay;
        setBackground(RentalWindow.PAPER);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        grid.setOpaque(false);
        title.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel navigation = new JPanel(new BorderLayout());
        navigation.setOpaque(false);
        previous.getAccessibleContext().setAccessibleName("Previous month");
        next.getAccessibleContext().setAccessibleName("Next month");
        navigation.add(previous, BorderLayout.WEST);
        navigation.add(title, BorderLayout.CENTER);
        navigation.add(next, BorderLayout.EAST);
        previous.addActionListener(event -> changeMonth(-1));
        next.addActionListener(event -> changeMonth(1));

        add(navigation, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);
        add(RentalWindow.label("Green: available   Gray: booked   Select a day to set a one-day rental.", 13, false),
                BorderLayout.SOUTH);
        refresh();
    }

    private void changeMonth(int amount) {
        month = month.plusMonths(amount);
        refresh();
    }

    private void refresh() {
        title.setText(month.format(MONTH_LABEL));
        previous.setEnabled(!month.equals(YearMonth.from(LocalDate.MIN)));
        next.setEnabled(!month.equals(YearMonth.from(LocalDate.MAX)));
        grid.removeAll();
        for (String day : new String[]{"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"}) {
            JLabel heading = RentalWindow.label(day, 13, true);
            heading.setHorizontalAlignment(SwingConstants.CENTER);
            grid.add(heading);
        }

        int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
        for (int cell = 0; cell < 42; cell++) {
            int number = cell - offset + 1;
            if (number < 1 || number > month.lengthOfMonth()) {
                grid.add(new JLabel());
            } else {
                grid.add(dayButton(month.atDay(number)));
            }
        }
        grid.revalidate();
        grid.repaint();
    }

    private JButton dayButton(LocalDate date) {
        boolean selectable = !date.equals(LocalDate.MAX) && isAvailable(date);
        JButton button = RentalWindow.button(Integer.toString(date.getDayOfMonth()), false);
        button.setBackground(selectable ? FREE : TAKEN);
        button.setEnabled(selectable);
        String state = selectable ? "available" : "unavailable";
        button.setToolTipText(date + " is " + state);
        button.getAccessibleContext().setAccessibleName(date + " " + state);
        button.addActionListener(event -> selectDay.accept(date));
        return button;
    }

    private boolean isAvailable(LocalDate date) {
        try {
            return service.available(date, date.plusDays(1)).stream().anyMatch(item -> item.id() == vehicle.id());
        } catch (InvalidRentalPeriodException ex) {
            throw new IllegalStateException("The calendar must check a one-day period.", ex);
        }
    }
}
