package rental.repository;

import rental.model.Customer;
import rental.model.Rental;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TsvRentalRepository implements Repository<Rental> {
    private static final String HEADER =
            "id\tvehicleId\tcustomer\tstart\tdue\tdailyRate\treturnedOn\tlateFee";
    private final Path file;

    public TsvRentalRepository(Path file) {
        this.file = file.toAbsolutePath();
    }

    @Override
    public List<Rental> load() throws IOException {
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (NoSuchFileException ex) {
            return List.of();
        }
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IOException("Invalid rental file header in " + file);
        }

        List<Rental> rentals = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        for (int index = 1; index < lines.size(); index++) {
            try {
                Rental rental = parse(lines.get(index));
                if (!ids.add(rental.id())) {
                    throw new IllegalArgumentException("Duplicate rental ID");
                }
                rentals.add(rental);
            } catch (IllegalArgumentException | java.time.DateTimeException ex) {
                throw new IOException("Invalid rental data on line " + (index + 1) + " in " + file, ex);
            }
        }
        return rentals;
    }

    @Override
    public void save(List<Rental> rentals) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(HEADER);
        for (Rental rental : rentals) {
            lines.add(String.join("\t", Integer.toString(rental.id()),
                    Integer.toString(rental.vehicleId()), rental.customer().name(),
                    rental.start().toString(), rental.due().toString(),
                    Integer.toString(rental.dailyRate()),
                    rental.isOpen() ? "" : rental.returnedOn().toString(),
                    Long.toString(rental.lateFee())));
        }

        Files.createDirectories(file.getParent());
        Path temporary = Files.createTempFile(file.getParent(), "rentals-", ".tmp");
        try {
            Files.write(temporary, lines);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private Rental parse(String line) {
        String[] parts = line.split("\t", -1);
        if (parts.length != 8) {
            throw new IllegalArgumentException("Expected eight fields");
        }
        LocalDate returnedOn = parts[6].isEmpty() ? null : LocalDate.parse(parts[6]);
        return new Rental(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]),
                new Customer(parts[2]), LocalDate.parse(parts[3]), LocalDate.parse(parts[4]),
                Integer.parseInt(parts[5]), returnedOn, Long.parseLong(parts[7]));
    }
}
