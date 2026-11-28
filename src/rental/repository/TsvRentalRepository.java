package rental.repository;

import rental.model.Customer;
import rental.model.Rental;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class TsvRentalRepository implements Repository<Rental>, AutoCloseable {
    private static final String HEADER =
            "id\tvehicleId\tcustomer\tstart\tdue\tdailyRate\treturnedOn\tlateFee";
    private final Path file;
    private final FileChannel sessionLock;

    public TsvRentalRepository(Path file) throws IOException {
        Path absolute = file.toAbsolutePath().normalize();
        Path parent = absolute.getParent();
        if (parent == null) {
            throw new IOException("A rental data file is required.");
        }
        Files.createDirectories(parent);
        this.file = Files.isSymbolicLink(absolute)
                ? absolute.toRealPath()
                : parent.toRealPath().resolve(absolute.getFileName());
        Path lockFile = this.file.resolveSibling(this.file.getFileName() + ".lock");
        sessionLock = acquireLock(lockFile);
    }

    private static FileChannel acquireLock(Path lockFile) throws IOException {
        // A separate file keeps the lock valid when the data file is replaced.
        FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        try {
            if (channel.tryLock() != null) {
                return channel;
            }
        } catch (OverlappingFileLockException ex) {
            // Another repository in the same JVM holds the lock.
        } catch (IOException | RuntimeException ex) {
            try {
                channel.close();
            } catch (IOException closeError) {
                ex.addSuppressed(closeError);
            }
            throw ex;
        }
        channel.close();
        throw new IOException("Rental data file is already in use. Close the other session and try again.");
    }

    @Override
    public void close() throws IOException {
        sessionLock.close();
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
