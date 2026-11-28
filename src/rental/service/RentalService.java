package rental.service;

import rental.model.Customer;
import rental.model.Rental;
import rental.model.Vehicle;
import rental.repository.Repository;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class RentalService {
    private static final LateFeePolicy STANDARD_FEE = (rate, days) -> rate * days;
    private static final LateFeePolicy EXTENDED_FEE = (rate, days) -> rate * days * 3 / 2;

    private final Map<Integer, Vehicle> vehicles = new LinkedHashMap<>();
    private final Repository<Rental> repository;
    private List<Rental> rentals;

    public RentalService(List<Vehicle> catalog, Repository<Rental> repository) throws IOException {
        for (Vehicle vehicle : catalog) {
            if (vehicles.putIfAbsent(vehicle.id(), vehicle) != null) {
                throw new IllegalArgumentException("Duplicate vehicle ID " + vehicle.id());
            }
        }
        this.repository = repository;
        rentals = repository.load();
        for (Rental rental : rentals) {
            if (!vehicles.containsKey(rental.vehicleId())) {
                throw new IOException("Unknown vehicle in saved rental #" + rental.id());
            }
        }
    }

    public List<Vehicle> catalog() {
        return vehicles.values().stream().sorted().toList();
    }

    public List<Vehicle> available(LocalDate from, LocalDate to) throws InvalidRentalPeriodException {
        validatePeriod(from, to);
        Set<Integer> reservedIds = rentals.stream()
                .filter(rental -> rental.overlaps(from, to))
                .map(Rental::vehicleId)
                .collect(Collectors.toSet());
        return vehicles.values().stream()
                .filter(vehicle -> !reservedIds.contains(vehicle.id()))
                .sorted(Comparator.comparingInt(Vehicle::dailyRate).thenComparingInt(Vehicle::id))
                .toList();
    }

    public Rental rent(int vehicleId, Customer customer, LocalDate from, LocalDate to)
            throws InvalidRentalPeriodException, VehicleUnavailableException, IOException {
        validatePeriod(from, to);
        Vehicle vehicle = vehicles.get(vehicleId);
        if (vehicle == null) {
            throw new VehicleUnavailableException("No vehicle with ID " + vehicleId + ".");
        }
        if (rentals.stream().anyMatch(rental ->
                rental.vehicleId() == vehicleId && rental.overlaps(from, to))) {
            throw new VehicleUnavailableException("This vehicle is booked for those dates.");
        }

        int id = rentals.stream().mapToInt(Rental::id).max().orElse(0) + 1;
        Rental rental = new Rental(id, vehicleId, customer, from, to, vehicle.dailyRate(), null, 0);
        List<Rental> updated = new ArrayList<>(rentals);
        updated.add(rental);
        persist(updated);
        return rental;
    }

    public Rental returnVehicle(int rentalId, LocalDate date)
            throws InvalidRentalPeriodException, IOException {
        Rental rental = rentals.stream()
                .filter(item -> item.id() == rentalId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Rental ID not found."));
        if (!rental.isOpen()) {
            throw new IllegalArgumentException("This rental is already closed.");
        }
        if (date.isBefore(rental.start())) {
            throw new InvalidRentalPeriodException("Return date cannot precede pickup.");
        }

        long lateDays = Math.max(0, ChronoUnit.DAYS.between(rental.due(), date));
        LateFeePolicy feePolicy = lateDays > 2 ? EXTENDED_FEE : STANDARD_FEE;
        Rental returned = rental.finish(date, feePolicy.calculate(rental.dailyRate(), lateDays));
        List<Rental> updated = new ArrayList<>(rentals);
        updated.set(updated.indexOf(rental), returned);
        persist(updated);
        return returned;
    }

    public List<Rental> openRentals() {
        return rentals.stream().filter(Rental::isOpen).toList();
    }

    public List<Rental> openConflictsWith(Rental returned) {
        return openRentals().stream().filter(open -> overlapsLateReturn(open, returned)).toList();
    }

    public boolean hasLateReturnConflict(Rental open) {
        return rentals.stream().anyMatch(returned -> overlapsLateReturn(open, returned));
    }

    private boolean overlapsLateReturn(Rental open, Rental returned) {
        return open.vehicleId() == returned.vehicleId()
                && !returned.isOpen() && returned.due().isBefore(returned.returnedOn())
                && open.start().isBefore(returned.returnedOn()) && returned.due().isBefore(open.due());
    }

    public long totalRevenue() {
        return rentals.stream()
                .filter(rental -> !rental.isOpen())
                .mapToLong(Rental::totalCost)
                .sum();
    }

    private void persist(List<Rental> updated) throws IOException {
        repository.save(updated);
        rentals = updated;
    }

    private void validatePeriod(LocalDate from, LocalDate to) throws InvalidRentalPeriodException {
        if (!from.isBefore(to)) {
            throw new InvalidRentalPeriodException("Planned return date must be after pickup.");
        }
    }
}
