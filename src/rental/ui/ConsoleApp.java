package rental.ui;

import rental.model.Car;
import rental.model.Customer;
import rental.model.Motorcycle;
import rental.model.Rental;
import rental.model.Suv;
import rental.model.Truck;
import rental.model.Vehicle;
import rental.repository.TsvRentalRepository;
import rental.service.InvalidRentalPeriodException;
import rental.service.RentalService;
import rental.service.VehicleUnavailableException;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public final class ConsoleApp {
    private final RentalService service;
    private final Scanner input;

    private ConsoleApp(RentalService service, Scanner input) {
        this.service = service;
        this.input = input;
    }

    public static void main(String[] args) {
        Path file = Path.of(args.length == 0 ? "data/rentals.tsv" : args[0]);
        List<Vehicle> catalog = List.of(new Car(1, "Toyota Camry"),
                new Suv(2, "Hyundai Tucson"), new Truck(3, "Isuzu NPR"),
                new Motorcycle(4, "Honda CB500F"));

        try (TsvRentalRepository repository = new TsvRentalRepository(file);
             Scanner scanner = new Scanner(System.in)) {
            RentalService service = new RentalService(catalog, repository);
            new ConsoleApp(service, scanner).run();
        } catch (IOException ex) {
            System.err.println("Cannot load rental records. " + ex.getMessage());
            System.exit(1);
        }
    }

    private void run() {
        System.out.println("A7 Car Rental Service");
        while (true) {
            System.out.println("""

                    1. Vehicle catalog
                    2. Find available vehicles
                    3. Rent a vehicle
                    4. Return a vehicle
                    5. Show open rentals
                    6. Show total revenue
                    0. Exit""");
            try {
                switch (prompt("Choose")) {
                    case "1" -> displayVehicles(service.catalog());
                    case "2" -> displayVehicles(service.available(date("Pickup date"), date("Planned return")));
                    case "3" -> rent();
                    case "4" -> returnVehicle();
                    case "5" -> displayOpenRentals();
                    case "6" -> System.out.printf("Closed rental revenue: %d KZT%n", service.totalRevenue());
                    case "0" -> { return; }
                    default -> System.out.println("Choose a number from 0 to 6.");
                }
            } catch (DateTimeParseException ex) {
                System.out.println("Enter a valid date using YYYY-MM-DD.");
            } catch (NumberFormatException ex) {
                System.out.println("Enter a whole number for the ID.");
            } catch (InvalidRentalPeriodException | VehicleUnavailableException
                     | IllegalArgumentException ex) {
                System.out.println(ex.getMessage());
            } catch (IOException ex) {
                System.out.println("Could not save rental records. " + ex.getMessage());
            } catch (NoSuchElementException ex) {
                return;
            }
        }
    }

    private void rent() throws InvalidRentalPeriodException, VehicleUnavailableException, IOException {
        int vehicleId = Integer.parseInt(prompt("Vehicle ID"));
        Customer customer = new Customer(prompt("Customer name"));
        Rental rental = service.rent(vehicleId, customer, date("Pickup date"), date("Planned return"));
        System.out.printf("Rental #%d created. Base cost: %d KZT%n", rental.id(), rental.baseCost());
    }

    private void returnVehicle() throws InvalidRentalPeriodException, IOException {
        int rentalId = Integer.parseInt(prompt("Rental ID"));
        Rental rental = service.returnVehicle(rentalId, date("Actual return"));
        System.out.printf("Rental #%d closed. Late fee: %d KZT. Total: %d KZT%n",
                rental.id(), rental.lateFee(), rental.totalCost());
        for (Rental conflict : service.openConflictsWith(rental)) {
            System.out.printf("Warning: late return overlaps rental #%d (%s to %s).%n",
                    conflict.id(), conflict.start(), conflict.due());
        }
    }

    private void displayVehicles(List<Vehicle> vehicles) {
        if (vehicles.isEmpty()) {
            System.out.println("No vehicles available for those dates.");
            return;
        }
        for (Vehicle vehicle : vehicles) {
            System.out.printf("#%d %s (%s) - %d KZT/day%n",
                    vehicle.id(), vehicle.model(), vehicle.type(), vehicle.dailyRate());
        }
    }

    private void displayOpenRentals() {
        List<Rental> rentals = service.openRentals();
        if (rentals.isEmpty()) {
            System.out.println("No open rentals.");
            return;
        }
        for (Rental rental : rentals) {
            String warning = service.hasLateReturnConflict(rental) ? " | Late return conflict" : "";
            System.out.printf("Rental #%d | vehicle #%d | %s | %s to %s%s%n",
                    rental.id(), rental.vehicleId(), rental.customer().name(), rental.start(), rental.due(), warning);
        }
    }

    private LocalDate date(String label) {
        return LocalDate.parse(prompt(label + " (YYYY-MM-DD)"));
    }

    private String prompt(String label) {
        System.out.print(label + ": ");
        return input.nextLine().strip();
    }
}
