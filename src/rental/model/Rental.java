package rental.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public record Rental(int id, int vehicleId, Customer customer, LocalDate start,
                     LocalDate due, int dailyRate, LocalDate returnedOn, long lateFee) {
    public Rental {
        Objects.requireNonNull(customer);
        Objects.requireNonNull(start);
        Objects.requireNonNull(due);

        if (id < 1 || vehicleId < 1 || dailyRate < 1 || !start.isBefore(due)
                || lateFee < 0 || (returnedOn == null && lateFee != 0)
                || (returnedOn != null && returnedOn.isBefore(start))) {
            throw new IllegalArgumentException("Invalid rental record.");
        }
    }

    public boolean isOpen() {
        return returnedOn == null;
    }

    public boolean overlaps(LocalDate from, LocalDate to) {
        LocalDate end = isOpen() ? due : returnedOn;
        return start.isBefore(end) && start.isBefore(to) && from.isBefore(end);
    }

    public long baseCost() {
        return baseCost(start, due, dailyRate);
    }

    public static long baseCost(LocalDate start, LocalDate due, int dailyRate) {
        return ChronoUnit.DAYS.between(start, due) * dailyRate;
    }

    public long totalCost() {
        return baseCost() + lateFee;
    }

    public Rental finish(LocalDate date, long fee) {
        return new Rental(id, vehicleId, customer, start, due, dailyRate, date, fee);
    }
}
